package id.warung.kasir;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(PrinterPlugin.class);
        super.onCreate(savedInstanceState);
        // Selalu ambil tampilan kasir terbaru dari server setiap aplikasi dibuka.
        // Hanya cache halaman yang dibersihkan; data transaksi (localStorage) tidak tersentuh.
        try {
            WebView wv = getBridge().getWebView();
            wv.clearCache(true);
            wv.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
            wv.post(wv::reload);
        } catch (Exception ignored) {
        }
    }
}
