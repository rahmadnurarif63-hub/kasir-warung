package id.warung.kasir;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.os.Build;
import android.util.Base64;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Sambungan langsung ke printer thermal Bluetooth (ESC/POS, Bluetooth klasik / SPP).
 * Dipanggil dari halaman kasir lewat Capacitor.Plugins.Printer:
 *   list()                      -> { devices: [{ name, address }] }  (printer yang sudah di-pair)
 *   print({ address, data })    -> data = byte ESC/POS dalam base64
 *   saveFile({ name, text })    -> simpan file backup ke folder Download/Kasir Mas Tarjo,
 *                                  { path, bytes } (bytes dibaca ulang dari file untuk dicek)
 */
@CapacitorPlugin(
    name = "Printer",
    permissions = {
        @Permission(strings = { Manifest.permission.BLUETOOTH_CONNECT }, alias = "bt"),
        @Permission(strings = { Manifest.permission.WRITE_EXTERNAL_STORAGE }, alias = "storage")
    }
)
public class PrinterPlugin extends Plugin {

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final Object lock = new Object();

    private boolean needPermission() {
        return Build.VERSION.SDK_INT >= 31 && getPermissionState("bt") != PermissionState.GRANTED;
    }

    @PluginMethod
    public void list(PluginCall call) {
        if (needPermission()) { requestPermissionForAlias("bt", call, "listCallback"); return; }
        doList(call);
    }

    @PermissionCallback
    private void listCallback(PluginCall call) {
        if (needPermission()) { call.reject("Izin Bluetooth ditolak. Izinkan di Pengaturan Android > Aplikasi > Kasir Warung."); return; }
        doList(call);
    }

    private void doList(PluginCall call) {
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) { call.reject("Tablet ini tidak punya Bluetooth."); return; }
            if (!adapter.isEnabled()) { call.reject("Bluetooth tablet masih mati. Nyalakan dulu."); return; }
            JSArray arr = new JSArray();
            for (BluetoothDevice d : adapter.getBondedDevices()) {
                JSObject o = new JSObject();
                o.put("name", d.getName() == null ? "(tanpa nama)" : d.getName());
                o.put("address", d.getAddress());
                arr.put(o);
            }
            JSObject res = new JSObject();
            res.put("devices", arr);
            call.resolve(res);
        } catch (SecurityException e) {
            call.reject("Izin Bluetooth belum diberikan: " + e.getMessage());
        }
    }

    @PluginMethod
    public void print(PluginCall call) {
        if (needPermission()) { requestPermissionForAlias("bt", call, "printCallback"); return; }
        doPrint(call);
    }

    @PermissionCallback
    private void printCallback(PluginCall call) {
        if (needPermission()) { call.reject("Izin Bluetooth ditolak."); return; }
        doPrint(call);
    }

    private void doPrint(final PluginCall call) {
        final String address = call.getString("address");
        final String data = call.getString("data");
        if (address == null || address.isEmpty()) { call.reject("Printer belum dipilih."); return; }
        if (data == null) { call.reject("Tidak ada yang dicetak."); return; }
        final byte[] bytes = Base64.decode(data, Base64.DEFAULT);

        new Thread(() -> {
            // Satu cetakan dalam satu waktu, supaya Bluetooth tidak rebutan.
            synchronized (lock) {
                BluetoothSocket socket = null;
                try {
                    BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                    if (adapter == null || !adapter.isEnabled()) throw new Exception("Bluetooth tablet mati");
                    try { adapter.cancelDiscovery(); } catch (SecurityException ignored) { }
                    BluetoothDevice device = adapter.getRemoteDevice(address);
                    socket = connect(device);
                    OutputStream out = socket.getOutputStream();
                    // Kirim per potongan agar buffer printer murah tidak penuh.
                    int chunk = 512;
                    for (int i = 0; i < bytes.length; i += chunk) {
                        out.write(bytes, i, Math.min(chunk, bytes.length - i));
                        out.flush();
                        Thread.sleep(20);
                    }
                    Thread.sleep(400 + bytes.length / 4);
                    call.resolve();
                } catch (Exception e) {
                    String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                    call.reject("Printer tidak merespons (" + msg + "). Pastikan printer menyala dan dekat.");
                } finally {
                    if (socket != null) {
                        try { socket.close(); } catch (Exception ignored) { }
                    }
                }
            }
        }).start();
    }

    // ===== Backup ke file (21 Des 2026) =====
    private static final String DIR = "Kasir Mas Tarjo";

    private boolean needStorage() {
        return Build.VERSION.SDK_INT < 29 && getPermissionState("storage") != PermissionState.GRANTED;
    }

    @PluginMethod
    public void saveFile(PluginCall call) {
        if (needStorage()) { requestPermissionForAlias("storage", call, "saveCallback"); return; }
        doSave(call);
    }

    @PermissionCallback
    private void saveCallback(PluginCall call) {
        if (needStorage()) { call.reject("Izin penyimpanan ditolak. Izinkan di Pengaturan Android > Aplikasi > Kasir Mas Tarjo."); return; }
        doSave(call);
    }

    private void doSave(final PluginCall call) {
        final String name = call.getString("name", "kasir-backup.json").replaceAll("[\\\\/:*?\"<>|]", "_");
        final String text = call.getString("text");
        if (text == null || text.isEmpty()) { call.reject("Data backup kosong."); return; }
        new Thread(() -> {
            try {
                byte[] b = text.getBytes(StandardCharsets.UTF_8);
                long size = 0;
                String path;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentResolver cr = getContext().getContentResolver();
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                    v.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
                    v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + DIR);
                    Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    if (u == null) throw new Exception("tidak bisa membuat file di folder Download");
                    try (OutputStream o = cr.openOutputStream(u)) {
                        if (o == null) throw new Exception("tidak bisa menulis file");
                        o.write(b);
                        o.flush();
                    }
                    try (InputStream in = cr.openInputStream(u)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while (in != null && (n = in.read(buf)) > 0) size += n;
                    }
                    path = Environment.DIRECTORY_DOWNLOADS + "/" + DIR + "/" + name;
                } else {
                    File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DIR);
                    if (!dir.exists() && !dir.mkdirs()) throw new Exception("tidak bisa membuat folder " + dir);
                    File f = new File(dir, name);
                    try (FileOutputStream o = new FileOutputStream(f)) {
                        o.write(b);
                        o.getFD().sync();
                    }
                    size = f.length();
                    path = Environment.DIRECTORY_DOWNLOADS + "/" + DIR + "/" + name;
                }
                JSObject res = new JSObject();
                res.put("path", path);
                res.put("bytes", size);
                call.resolve(res);
            } catch (Exception e) {
                String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                call.reject("Gagal simpan backup: " + msg);
            }
        }).start();
    }

    private BluetoothSocket connect(BluetoothDevice device) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            BluetoothSocket s = null;
            try {
                s = device.createRfcommSocketToServiceRecord(SPP);
                s.connect();
                return s;
            } catch (Exception e) {
                last = e;
                if (s != null) try { s.close(); } catch (Exception ignored) { }
            }
            // Cara cadangan yang dibutuhkan sebagian printer murah.
            try {
                Method m = device.getClass().getMethod("createRfcommSocket", int.class);
                s = (BluetoothSocket) m.invoke(device, 1);
                s.connect();
                return s;
            } catch (Exception e) {
                last = e;
                if (s != null) try { s.close(); } catch (Exception ignored) { }
            }
            Thread.sleep(500);
        }
        throw last == null ? new Exception("gagal tersambung") : last;
    }
}
