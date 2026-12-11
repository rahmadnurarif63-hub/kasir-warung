# Kasir Warung — Ayam Bakar Mas Tarjo

Catatan konteks proyek. Baca ini dulu sebelum mengubah apa pun.

## Pemilik & warung
- Pemilik: Rahmad (pakai bahasa santai "gw/lu"). Jawab dalam bahasa Indonesia santai.
- Warung: **Pondok Ayam Bakar Mas Tarjo**, Jl Kol Wahid Udin Lk1, Serasan Jaya, Sekayu, Musi Banyuasin, Sumatera Selatan. WA 081368535553.
- Pakai di 1 tablet Android (kasir) + laptop untuk cek. Diskusikan dulu kalau Rahmad bilang "diskusiin dulu, jangan langsung eksekusi".

## Arsitektur
- **Satu file** `index.html` (HTML+CSS+JS, tanpa build). Di-host di GitHub Pages (repo `rahmadnurarif63-hub/kasir-warung`, branch `main`).
- Data disimpan di **localStorage** key `kasirWarung.v1`, dan disinkron ke **Firebase Realtime Database** (project `kasir-mas-tarjo`, region Singapore, akun Google mastarjoayambakar@gmail.com).
- APK Android = Capacitor yang memuat halaman GitHub Pages (`android-app/`). Printer Bluetooth lewat plugin native `android-app/native/PrinterPlugin.java`. `MainActivity.java` mematikan cache WebView.
- `.github/workflows/apk.yml` build APK → GitHub Release (`apk-N`). Ditandatangani **paksa** dengan keystore repo (`android-app/keystore`, alias `androiddebugkey`, pass `android`, SHA-256 e755a074…).
  - ⚠️ APK yang terpasang di tablet sekarang (apk-1) ditandatangani kunci acak yang hilang → tidak bisa di-update ("paket bentrok"). **Jangan suruh uninstall** (data localStorage hilang). Perlu fitur backup/restore dulu sebelum ganti APK.
- Update otomatis: `version.txt` dicek tiap 2 menit & saat app dibuka; kalau beda dengan `APP_V` muncul tombol biru "Ada versi baru". `sw.js` (CACHE v2) fetch `no-store`.

## Cara deploy perubahan
1. Edit `index.html`, naikkan `const APP_V='YYYYMMDD-HHMM'`.
2. Tulis versi yang sama ke `version.txt`.
3. Cek sintaks: ambil `<script>` terakhir ke file lalu `node --check`.
4. Commit & push ke `main` (GitHub Pages otomatis update).
5. Tes dengan Playwright (Chrome headless): mode browser, mock printer native, tampilan HP.

## Konsep kode (nama fungsi penting)
- Event delegation pakai atribut `data-act` / `data-f`, ditangani `clickAct(a,v)`.
- Migrasi data bertahap pakai `IMG_V` (sekarang 10). `fixSt()` memperbaiki stasiun printer yang yatim (cocokkan berdasarkan nama).
- Jenis pesanan tampil sebagai **Dine in / Take away sudah dibayar / Take away belum bayar / Pesanan WA / Online** (opsi Antar dihapus 6 Des 2026) (helper `tl()`); nilai internal tetap `Makan di sini` / `Bungkus` / `Bungkus belum bayar` supaya data lama & logika aman.
- Nomor antrian: prefix **DI** (makan di sini) & **TA** (bungkus/take away); pesanan disimpan langsung dapat nomor (`takeNo`, `peekNo`, `cartNo`).
- Pembayaran: layar ala Kasir Pintar dengan keypad (`pay()`, `payParts()`, `dueAmt()`); tombol uang pas/nominal menambah.
- Layout kasir: menu kiri & panel pesanan kanan scroll sendiri, total+tombol terkunci di bawah (`layoutFix`). Latar **selalu putih** (`color-scheme:light`).

## Struk & printer
- 4 printer/stasiun: Kasir (struk pelanggan), Bakaran, Ala Carte, Minuman.
- **Bakaran dan Ala Carte isinya sama**: semua makanan + tambahan. Minuman dicetak di printer Ala Carte, di bawah garis `- - - sobek di sini - - -`, dengan jam & no antrian lagi.
- Job dikelompokkan per alamat printer, antre lewat `pQ` (jangan tolak saat sibuk).
- Penamaan dapur: pakai nasi → "Nasi Ayam Bakar Dada"; tanpa nasi → "Ayam Bakar Paha"; "(tanpa tempe)" hanya untuk opsi nasi tanpa tempe. Pilihan **Campur** tidak pernah dicetak/ditampilkan (helper `od()`): tiket jadi "Nasi Ayam Bakar"; tombolnya di pemilih tampil sebagai "Ayam · paha/dada bebas" (nama internal tetap `Campur` untuk logika stok).
- Tiket dapur pesanan web (`t.web` dari `preTicket` kalau `p.onl`): kotak `####` "PESANAN WEB", A/N nama besar, HP pembeli (08…), AMBIL JAM, LUNAS (QRIS)/BAYAR DI KASIR Rp…, dan penutup `####` "WEB: NAMA" di bawah (biar kelihatan walau distaples).
- Header tiket: `>> TAMBAHAN <<`, `>> BATAL <<`, `>> KOREKSI <<`, `>> PRE-ORDER hh:mm <<`; bagian `** MAKAN DI SINI **` / `** BUNGKUS **`.
- Struk pelanggan: logo (raster ESC/POS `GS v 0`, `LOGO_RAS`), tanpa baris nama, alamat + WA di atas.
- Hapus pesanan tersimpan → **tidak dicetak**.
- Rekap harian → Daftar transaksi: tombol **Lihat** hanya menampilkan struk & tiket (`showTx(t,false,true)`); cetak ulang lewat tombol "Cetak ulang…".

## Jenis pesanan & tambahan (8 Des 2026, keluhan pegawai)
- Tombol jenis pesanan di panel **dihapus**. Pesanan baru: pilih menu → Simpan/Bayar → popup **"Pesanan ini untuk?"** (`askType(mode)`, aksi `tpick`, `C.typeOk`) dengan kolom Nama/no. meja (wajib untuk Simpan). Simpan menawarkan Dine in / Take away belum bayar / Pesanan WA / Online; Tombol **Bayar** langsung (pesanan baru) = otomatis **Take away sudah dibayar** tanpa popup (label kecil di tombol), tapi `C.typeOk` TIDAK diset — kalau layar bayar ditutup lalu tekan Simpan, popup jenis tetap muncul; Dine in, WA, Online selalu lewat Simpan — keputusan Rahmad 8 Des 2026. Setelah dipilih, panel menampilkan label + "ubah" (`tclr`).
- **Tambahan ke pesanan tersimpan TIDAK otomatis dicetak ke dapur** (pembeli sering pesan tambahan langsung ke dapur → dobel). Simpan tambahan → dialog `showTam` dengan tombol merah besar "CETAK TAMBAHAN KE DAPUR" (`pTam` → `printDapur`) atau "Tidak perlu". Bayar pesanan tersimpan → toggle besar `kprint` (`C.kPrint`, default mati); `mkTx` memberi `kLines:[]` kalau tidak dicentang (struk pelanggan tetap dicetak). Pesanan baru tetap cetak dapur otomatis seperti biasa.

- Panel Pesanan dirampingkan (9 Des 2026): tombol **+ Biaya** dipindah ke **Rekap → Laba rugi** ("+ Catat biaya", `showCost`; belum pernah dipakai), teks petunjuk Dine in/Take away & "Tap menu…" dihapus, header Pesanan + tombol dikecilkan.

## Antrian dapur (9 Des 2026)
- `S.kq` (14 hari): tiap pesanan yang tiketnya masuk dapur → entri {t, src bill/tx/pre, ref, no, cust, cat di|tb|tu, n porsi makanan, sum}. Ditambah di: simpan pesanan baru, bayar langsung (kLines), `pTam`/kPrint tambahan, `prePrint` PO. Kategori: Dine in / Take away sudah bayar / Take away belum bayar+WA+Online+Pre-order (`kqCat`).
- Estimasi (patokan Rahmad, sengaja lebih lama): `kqBase` = 3 + 0,8×(porsi−1) + 1,2 kalau dine in (1 porsi 3 mnt, 6 porsi TA 7 mnt, 2 porsi DI 5 mnt), tanpa makanan 2 mnt. `kqF()` belajar dari waktu asli (median aktual/patokan, ≥10 data, 14 hari) tapi **hanya boleh memperlama** (f ≥ 1, maks 2,5).
- `kqPlan()` = antrian berurutan **siapa masuk duluan** (Rahmad 9 Des: pesanan sama menu tidak boleh dilangkahi; beda menu misal ikan boleh selesai duluan). Jadwal ideal `sch` = max(selesai sebelumnya, jam masuk)+waktu buat; **TELAT/merah = lewat `sch`** (bukan lewat waktu buat sendiri, tanpa toleransi +3). Perkiraan siap `prj`: yang sudah lewat jadwal +1 mnt, sisanya menunggu yang di depan. **Dapur dibagi (Rahmad 9 Des)**: 3 bagian penyiapan jalan barengan — Dine in (`di`), TA pakai nasi (`tn`), TA tanpa nasi (`tx`, semua TA tanpa nasi: sudah/belum bayar/online/PO ikut isinya) — + Minuman (`d`, dapur sendiri). **Tukang bakar 1 orang** (jalur `g`, urut pesanan masuk, 0,5+0,5/porsi; penyiapan selesai ≥1 mnt setelah bakar). Patokan: dine in 3+0,8(n−1)+1,2; TA nasi 3+0,8(n−1); TA tanpa nasi 2,5+0,7(n−1); minuman 1+0,5/gelas. Pesanan campur dipecah per jalur, siap = yang terlama (`kqParts` → {ln,g}; field entri `x` = porsi tanpa nasi via `kqNoRice`, `d` minuman). `kqPlan(extra)` bisa menyimulasikan pesanan keranjang (dipakai `kqCartHTML`). Kartu menampilkan chip jalur (`KQ_LN`, `.kqln`). Total pakai `kqMax(P)`. **On/off** langsung di bar hitam kasir (Rahmad 9 Des: Pengaturan terlalu ribet): tombol kecil "⏻ matikan" di samping tombol Antrian / tombol abu "🍳 Antrian: mati" → langsung ganti tanpa konfirmasi (aksi `kqtog`; Rahmad: tidak perlu validasi). Tiap kartu antrian punya tombol **Batal** (`kqbatal` → dialog `kqBatalDlg`, aksi `kqbx` id|q/del/po): pesanan tersimpan → pilih *batal di antrian saja* (bill diberi tanda merah `b.kqX` "Dibatalkan di antrian dapur jam hh:mm" di daftar Tersimpan) atau *hapus juga dari Tersimpan* (`delBill(id,'kq')`; kartu tambahan tidak bisa hapus bill, disuruh kurangi item di Tersimpan); PO → antrian saja / buka `showPreCancel`; sudah bayar → antrian saja + catatan refund di Rekap. `e.cancel`+`auto` → tidak dipakai belajar. **Edit pesanan tersimpan** (kurangi/hapus item, `simpan` wasBill) → `kqSyncBill(b)` mengurangi n/x/d entri antrian bill itu (dari kartu terbaru, sum + "(diubah)"); hapus bill di Tersimpan (`delBill`) ikut mengeluarkan dari antrian; tambahan masuk antrian hanya lewat tombol cetak `pTam` (sekarang dengan `ref` bill); juga masih ada di Pengaturan (`S.settings.kqOn`, `kqOn()`, data-f `setKqOn`, default nyala): mati = tombol Antrian, kotak perkiraan panel & ETA web disembunyikan, pencatatan tetap jalan (Rahmad 9 Des: pegawai masih masa percobaan). `kqEtaRef()` menyegarkan kotak perkiraan di panel saat Selesai & tiap menit. Tombol hijau **🍳 Antrian n · ±m mnt** di bar atas (merah berkedip kalau ada yang telat) → dialog 3 kolom + tombol **Selesai** (`kqdone`; untuk PO sekaligus centang sudah dibuat / status siap). Telat = lewat perkiraan +3 mnt. Lewat 30 mnt → selesai otomatis (`auto`, tidak dipakai belajar). `kBusy()` sekarang pakai antrian ini.
- Kartu antrian: "Masuk hh:mm · sudah X mnt · waktu buat ±Y mnt" + "Perkiraan siap jam hh:mm" (posisi antrian) atau "Lewat Z mnt dari perkiraan". Panel pesanan menampilkan otomatis `kqCartHTML()` (#kqEta): "Kalau dipesan sekarang" — kalau jenis belum dipilih tampil dua: Take away ±N mnt & Dine in ±M mnt (jam hh:mm), n pesanan di depan — buat dikabarkan ke pembeli sebelum pesan (permintaan Rahmad 9 Des).
- Web: saat status Dimasak, tablet menulis `online/<id>.eta` (kqTick tiap menit), web menampilkan "±X menit lagi" (dibulatkan ke atas per 5 menit).

- **Dua patokan beda** (Rahmad 11 Des): pre-order = borongan (kotak dibentang, bakar sekaligus) → 0,6 mnt/porsi (100 porsi ±1 jam) + 20 mnt kalau jam ramai 10:00–14:00; jualan lepas (dine in / take away) = patokan per pesanan `kqBase` (ada jeda, bakar dadakan). Kartu PO di antrian dapur (`src:'pre'`) ikut patokan PO (0,6n, min 10) dan tidak memakai jalur tukang bakar (`g:0`).

- **PO di antrian dapur baru dihitung saat jam mulai dikerjakan** (Rahmad 11 Des: tiket PO jam 14:00 yang tercetak jam 11 bikin antrian kasir kelihatan lama banget): `kqStart(e)` = max(jam tiket, `needBy(p)`); `kqPlan` hanya memuat entri yang `kqStart` ≤ sekarang (dan memakai jam itu sebagai jam masuk); dialog antrian menampilkan baris kecil "Pre-order yang tiketnya sudah dicetak tapi belum waktunya dikerjakan" (`kqLater`). `kplan` menghitung progres PO dari max(startAt, jam siapkan).

## Edit harga baris (`showEdit`/`saveEdit`)
- Tombol cepat −1.000…−5.000 dan **+1.000/+2.000** (11 Des: PO 300 Ayam pakai Aqua → Rp25.000, alasan "tambah mineral gelas"). "Berlaku untuk berapa porsi?" = isian angka `#eS` (default **semua**, tombol "1 porsi" / "Semua n", aksi `eSn`); kalau kurang dari semua, porsi itu dipisah jadi baris sendiri. Dulu hanya checkbox "1 porsi saja" yang tercentang default.

## Pesanan tersimpan (bill)
- Daftar dibagi "Sudah dipesan" dan "Tambahan". Tambah dari menu lewat tombol "Tambahan makan di sini / bungkus"; menu tanpa opsi pakai popup kecil.
- Item yang sudah dipesan dikunci (ikon gembok). Buka gembok → +/- mengoreksi baris itu langsung, **tanpa tiket dapur**, stok & transaksi ikut menyesuaikan (`corr`, `adjU`).
- Tombol **📋 Tersimpan** dibuat beda: biru kalau kosong, oranye + angka hitam kalau ada pesanan tersimpan (`.savedb`).
- **Undo** simpan terakhir (`undoSave`) — 7 Des 2026 pegawai tak sengaja menekan tombol Undo di atas daftar Tersimpan (dikira baris pesanan) → pesanan TA-65 hilang & tiket "KOREKSI / BATAL" tercetak. Sekarang: tombol Undo **hanya** berupa link kecil di bawah dialog "disimpan", harus ditekan **2x** (`undoArm`, 8 dtk), dan cuma berlaku 5 menit setelah simpan; tidak ada lagi di daftar Tersimpan. Jumlah bisa diketik manual.

## Stok & kloter masak (tab Stok)
- Stok Ayam / Taliwang / Ikan = **hanya yang sudah matang**, bertambah dari kloter. Ayam mentah tidak dihitung.
- Paha/Dada/Campur tetap jadi pilihan menu di kasir, tapi **stok & kloter digabung** (Ayam, Taliwang, Ikan) — tidak dihitung per potong.
- Kloter: bisa diedit, otomatis ditandai matang saat jamnya lewat, status matang bisa dibatalkan.
- Kloter bisa ditandai untuk pre-order tertentu (dimasak sehari sebelumnya) → **tidak ikut dijual**, dipakai saat PO diambil (`b.po`, `p.ready`).
- Papan/bar "bebas" (`free1`) = stok matang − jatah PO yang mulai disiapkan **sebelum kloter berikutnya matang (maks 2 jam ke depan)**; PO yang lebih jauh (misal sore) tidak memotong angka bebas pagi. Kalau kloter yang direncanakan hari itu kurang untuk semua PO (`freeDay` < 0), bar menampilkan "⚠ kurang X buat pre-order nanti, tambah kloter". Angka bebas tidak pernah ditampilkan minus (Rahmad 5 Des 2026: pegawai bingung lihat -86 karena PO jam 17:00).
- Tutup toko: isi "Sisa hari ini" → jadi stok awal besok. Selisih (tercatat aplikasi vs hitungan manual) disimpan di `S.closeLog` (per tanggal, 3 bulan; migrasi dari `S.closeCount` lama), muncul di dialog hasil, di **Rekap harian → "Selisih hitung sisa (tutup toko)"**, dan di teks rekap WA. Ada laporan sendiri **Rekap → Laporan selisih stok** (`vSelisih`, `rekapMode='selisih'`): periode (7 hari / bulan ini / bulan lalu / custom), total selisih per bahan (kurang/lebih & jumlah hari), tabel per hari + Rincian, daftar hari yang belum dihitung, tombol Salin laporan (`selText`). Tombol "Sisa kemarin" sengaja dihapus.
- **Alasan selisih kurang** (7 Des 2026): di dialog Sisa hari ini, tiap Ayam/Taliwang/Ikan yang kurang muncul isian Kecil / Diambil owner (makan) / Rusak saat proses (`WHY`, `whyInputs`, `whyUpd`, `whyRead`); sisanya "belum jelas". Disimpan `closeLog[].items[k].why`, tidak mengubah stok. Tampil di `closeTable` (+ tombol "Isi/Ubah alasan selisih" → aksi `selwhy`/`selwhyok`, bisa diisi belakangan), teks rekap WA, Laporan selisih (total per alasan + belum jelas, per hari, Salin).
- Sisa hari ini juga menghitung **Bakso / Pentol & Tempe** (`tkExtra`, `tkStock`, `tkNow`; key = nama stok). Alasan selisih untuk keduanya hanya Diambil owner / Rusak (opsi Kecil khusus Ayam/Taliwang/Ikan).
- **Ayam Hemat** (9 Des 2026): ayam supplier 170–180 gr (normal 200 gr). Stok terpisah `hemat` "Ayam Hemat" (famKey → keluarga 'Ayam Hemat', bukan 'Ayam'; `famKey` dipakai GRP/famOf/famOfName). Menu `m50` "Ayam Bakar Hemat" Rp22.000 (tanpa nasi 15rb, tanpa tempe 21rb; HPP normal−2000), opsi sama dengan Ayam Bakar, foto sama; ditambahkan lewat migrasi IMG_V 10. Kloter tetap masuk stok Ayam; tukang bakar menyortir → kasir tekan **🔀 Sortir ke Ayam Hemat** (hanya di tab Stok — Rahmad minta tidak ada di kasir; `hemDlg`, aksi `hemat`/`hemok`) memindah n potong Ayam → Ayam Hemat (atau balik), tercatat di riwayat stok. Ikut stok di web online & Sisa hari ini. Rahmad tidak mau nama "kecil" (kurang etis). 9 Des 08:05 pegawai tidak sengaja **menghapus bahan Ayam Hemat** (tab Stok → edit → Hapus bahan 2x) → tombol Sortir hilang & `m50.uses` kosong (terjual tanpa potong stok). Perbaikan: `hemRepair()` (jalan tiap buka app) memulihkan stok Ayam Hemat (qty = angka terakhir di `S.slog` − terjual sesudahnya) + `uses`; bahan yang **dipakai menu tidak bisa dihapus** lagi (tombol Hapus bahan diganti teks "Tidak bisa dihapus: dipakai menu …", `sdel` ikut menolak).
- Ganti hari → angka harian otomatis kosong.
- Riwayat perubahan stok (`S.slog`) ditampilkan per hari dengan pemilih tanggal + tombol ‹ › (`slogDate`, aksi `slogd`); disimpan 2 bulan (maks 3000 baris).

## Perbaikan Cek sanggup (11 Des 2026, keluhan Rahmad)
- Data belajar kacau: `kRate` jadi 2 mnt/porsi (startAt = tiket dicetak di jam "siapkan", centang "sudah dibuat" telat) & `kqF` 2,3x (tombol Selesai ditekan telat). Sekarang `kRate` buang sampel d > 1,5×(0,9n+10) dan dibatasi **0,4–0,9** mnt/porsi (patokan Rahmad 50 porsi 30 mnt, makan siang s/d 45 mnt); `kqF` maks **1,3**, sampel >3x patokan dibuang.
- `kBusy()` = antrian dapur **jualan biasa saja** (`kqPlan(null,true)`, PO tidak ikut karena dihitung di kplan) → sama dengan tombol Antrian; teks menampilkan "sampai sekitar jam hh:mm; n porsi masuk jam a–b".
- `kplan` urgent: mulai pakai cadangan stok kalau t ≥ jam ambil − buffer makan siang − sisa kerja/kapasitas efektif − 10 (dulu tanpa memperhitungkan kapasitas berkurang → selalu telat). Simulasi boleh mulai 30 mnt sebelum jadwal "siapkan" (`start` = min(st−30)); dulu PO yang dijadwal mepet (An sri 13:48 utk 14:00) dibilang telat.
- **Tanda "Masak X hari ini selesai"** (tab Stok di bawah tabel kloter, `S.kfin[tanggal][grup]`, aksi `kfin`, otomatis batal kalau kloter grup itu ditambah): Cek sanggup menulis "Masak X sudah ditandai selesai" atau "Kloter X berikutnya belum diinput…" (tidak lagi "Tidak ada kloter lagi hari ini" yang menebak).

- **Tidak bergantung ke tombol Selesai / centang "sudah dibuat"** (Rahmad 11 Des: pegawai sering tidak sempat klik): `kRate()` tetap 0,6 & `kqF()` tetap 1 (tidak belajar; fungsi lama jadi `kRateOld`/`kqFOld`); kartu antrian dianggap selesai otomatis 5 mnt setelah jam perkiraan (`kqTick`); pesanan yang lewat jadwal tidak mendorong antrian di belakangnya; di `kplan` PO yang sudah lewat jam ambil dianggap sudah dibuat, PO yang tiketnya sudah ke dapur (`startAt`) dianggap dikerjakan sejak itu.

- `prePorsi(p)` **tidak menghitung minuman** (11 Des: PO An daniella 300 Ayam + 300 Aqua Gelas dihitung 600 porsi → jadwal mundur `preSched` menyuruh PO An sri jam 14:00 disiapkan 11:18 & tiketnya tercetak 11:21).

## Pre-order (tab Pre-order)
- **Diantar** (11 Des, PO An daniella 300 porsi jam 18:30 diantar → Rahmad: mulai 14:50): form PO punya centang "🛵 Diantar · lama perjalanan [40] menit" (`p.antar` menit). `pDue(p)` = jam sampai − antar = batas dapur selesai; dipakai `lead`, `preSched`, `needBy`, `kplan`, papan bebas. Daftar PO menampilkan "diantar · berangkat hh:mm", tiket dapur "DIANTAR - BERANGKAT hh:mm". Kotak "Kalau dipesan sekarang" disembunyikan di mode/edit pre-order.
- Dibuat dari keranjang, bisa diedit. Tombol **+ Pre-order** dengan keranjang kosong → **mode pre-order** (`C.preMode`, `noStk()`): stok tidak dicek, menu yang habis tetap bisa dipilih (pagi hari sebelum kloter matang); tombol bawah jadi "Simpan pre-order". Tiket dapur dicetak otomatis saat waktu "siapkan" + alarm 15 menit sebelum & saat waktunya.
- Waktu kerja PO: **minimal 25 menit**, lebih dari itu 0,6 mnt/porsi (100 porsi ±1 jam) (`workOf`, `lead`, kartu antrian PO, `kplan` min 25). Jam ambil **10:00–14:00** (jam ramai): harus selesai **15 menit sebelum diambil** (`rushB`=15). Contoh Rahmad 11 Des: 20 porsi jam 14:00 → mulai 13:20 (25+15). Di luar jam ramai: selesai pas jam ambil (belum dikonfirmasi Rahmad).
- **Antrian dapur** (`preSched`): pre-order hari ini yang belum dicentang dibuat dikerjakan berurutan, dijadwalkan mundur dari jam ambil (`workOf`=0,6 mnt/porsi min 10, `rushB`=20 mnt buffer jam makan siang). `needBy(p)` (alarm & cetak tiket) ikut jadwal ini, jadi PO yang jamnya bentrok mulai lebih awal. Cek sanggup memasukkan calon pesanan ke antrian (yang sudah ada tetap di slot dekat jam ambil, calon baru di depannya) dan menandai `late` kalau jam mulai sudah lewat.
- **Cek sanggup sekarang pakai `kplan`** (simulasi menit per menit): dapur 1 jalur 0,6 mnt/porsi, tiap PO dipecah per bahan (Ayam/Taliwang/Ikan/lain), dikerjakan EDF (jam ambil terdekat dulu; kalau jam ambil sama, pesanan yang sudah ada didahulukan atas calon pesanan baru); kalau bahan belum matang dapur pindah ke bahan lain (misal ikan sambil nunggu kloter ayam); pakai stok hanya kalau tidak memakan cadangan jualan biasa sampai kloter berikut, kecuali sudah mendesak (sisa kerja ≥ waktu ke jam ambil). Output `kplanHTML`: rencana dapur per jam, jam siap tiap PO (mepet kalau lewat buffer makan siang), dampak ke jualan biasa (kurang/pas-pasan/aman), solusi. Rahmad mengoreksi model lama (blok per PO) 4 Des 2026 — dia benar: ayam dulu, ikan sambil nunggu kloter, lalu ayam lagi.
- "Cek sanggup" mensimulasikan stok vs pesanan. (logika lama `sim`/`cekStory` masih dipakai untuk papan "bebas dijual".) Bisa **banyak menu sekaligus** (baris + Tambah menu → `cekMultiHTML`, per jenis Ayam/Taliwang/Ikan, waktu siap dari total porsi via param `N`), Hasil ditulis sebagai poin-poin bahasa biasa (`cekStory`: matang sekarang, kloter, pesanan lain, mulai siapkan, stok paling tipis, sisa, solusi); tabel per jam disembunyikan di "Lihat hitungan per jam". Ada tombol **"Cek sanggup pesanan ini"** di form pre-order (pakai isi keranjang, hanya untuk tanggal hari ini). Jatah pesanan dihitung bertahap selama waktu siap (0,6 menit/porsi), bukan sekaligus di awal — jadi stok yang ada sekarang dipakai duluan, sisanya menunggu kloter berikut (cek di menit sebelum kloter matang).
- Notifikasi PO di bar atas kasir bisa diklik → daftar turun (urut waktu siapkan paling awal). Centang = **sudah dibuat** (`p.made`): hilang dari notifikasi, alarm/cetak otomatis berhenti, jatah stok tetap disimpan sampai diambil. Bisa "batal centang".
- Pembayaran: DP atau lunas, tunai atau transfer.
  - **DP tunai** disimpan terpisah, baru dihitung sebagai uang masuk **di hari H pengambilan**.
  - **Transfer** dihitung di hari transfer diterima.
- Panel menampilkan **sisa** yang harus dibayar (bukan total).
- Batal: 2 opsi — **refund** atau **DP hangus** — tercatat detail; PO batal bisa dihapus.
- Rekap menampilkan uang masuk per metode, DP hangus, DP tunai yang dipisah, daftar pembayaran PO.

## Menu (ringkas)
- Makanan: Nasi Ayam Bakar, Nasi Ikan Bakar, Ayam Bakar Taliwang, dll + tambahan (pentol bakar, nasi, tempe bacem, sambal terasi, sayur asam).
- Minuman: Es Susu, Es Tawar, Teh Hangat, Es Teh Susu, Teh Tawar (Rp5.000, foto sama dengan Teh Hangat), Jeruk Hangat, Kopi, Kopi Susu, Air Mineral, Aqua Gelas, Air Hangat. (Es Teh, Es Jeruk, Es Markisa sudah dihapus.)

## Dokumen
- Panduan pegawai: Claude Doc "Panduan Kasir Ayam Bakar Mas Tarjo" (https://claude.ai/artifact/G4TovEkBGpVJAMNnq6qd7X); PDF-nya ada di folder laptop "Ayam Bakar Mas Tarjo/Project Mesin Kasir".

## Sinkron (Firebase)
- Login Email/Password (sign-up publik dimatikan; akun dibuat di console). Rules: `kasir/` hanya `auth != null`.
- Config Firebase ada di `FB_CFG`; SDK compat 10.14.1 dari gstatic dimuat saat perlu. Setelan sinkron per perangkat di localStorage `kasirSync.v1` (role, nama, dev id).
- Peran: **utama** (tablet) = satu-satunya penulis data ke `kasir/data` (`k/<key>` JSON string, `c/tx|pre|costs/<id>` {o,d}, `m/prod/<tanggal>`), kirim diff tiap `save()`. **pantau** (laptop/HP) = baca live; perubahan pre-order & kloter dikirim sebagai op field-level ke `kasir/inbox`, tablet menerapkan lalu menghapusnya. Field milik tablet (pays, status, ready, cancel, txId; done/doneAt/auto/sisa kloter) tidak bisa ditimpa pantau.
- Mode pantau memblokir transaksi, pembayaran, stok, cetak, pengaturan menu (`SY_BLOCK`), dan `preTick` tidak jalan (tidak ada alarm/cetak/auto-matang di HP).
- Hanya 1 kasir utama (`meta/master`); kalau perangkat lain jadi utama, yang lama otomatis jadi pantau. Utama baru yang mendapati cloud sudah berisi data diminta pilih: pakai data cloud atau data perangkat ini.
- Tes: `/tmp/sytest.py` + mock Firebase `/tmp/fbmock.js` (3 perangkat, 18 cek).
- Cloud = backup: tablet bisa diinstal ulang lalu login sebagai utama → "Pakai data cloud".

## Laporan otomatis Google Sheets (8 Des 2026)
- Rahmad mau backup + laporan penjualan + laporan pajak otomatis tanpa repot. Pajak = **PBJT/PB1 restoran 10%, ditambahkan di struk** (setelan `tax`=10, `taxOn` sekarang masih false → laporan menampilkan "kurang pungut").
- Konfigurasi di Firebase `kasir/gs` {key, url, status} (bisa diisi dari laptop/pantau; tablet utama yang mengirim). Hash terkirim per baris disimpan lokal `kasirGS.v1`.
- `gsBuild()` (62 hari terakhir) → sheet **Transaksi** (upsert by ID kolom 14), **Harian** (upsert tanggal; uang masuk per metode, HPP, laba, pengeluaran, selisih), **Per menu** & **Selisih stok** (ganti per tanggal, `g`), **Pajak bulanan** (DPP = sub−disc, dipungut, terutang tarif%, kurang pungut, trx tanpa pajak). `gsFlush()` kirim yang berubah saja (maks ±250 baris/permintaan), dipicu `syOnSave` (20 dtk) + tiap 5 menit, retry 2 menit kalau gagal. `gsScript(key)` = kode Apps Script (doPost upsert/group, doGet tes). UI `gsHTML()` di Pengaturan (aksi gsinit/gscopy/gsurl/gstest/gsnow/gsall).
- Tes: `/tmp/gstest.py` (7 cek, mock endpoint) + `/tmp/appsrun.js` (Apps Script di node dengan mock).

## Versi latihan (artifact Claude)
- Artifact claude.ai (slug `f010cdd3-…`, https://claude.ai/artifact/WeNXGrwLJA6yyQCXyxffpr) = tempat latihan/coba-coba, data terpisah dari tablet.
- `const TRAIN_AT=''` di `<script>` pertama: kalau diisi 'HH:MM', jam aplikasi dimulai dari jam itu (`Date` dibayangi di dalam blok script utama `const Date=window.__TrainDate||window.Date`, global Date TIDAK diubah karena merusak viewer artifact; offset disimpan di localStorage `kasirTrain.v1`), ada bar oranye MODE LATIHAN + tombol ulang, dan sinkron dimatikan.
- GitHub (tablet) **selalu** `TRAIN_AT=''`. Artifact sekarang dipublish dengan `TRAIN_AT='07:00'` (permintaan Rahmad 3 Des 2026 untuk training pegawai) — kembalikan ke '' kalau dia minta "ubah ke jam sekarang".

## Web warung + pesan online
- Web pelanggan (link bio IG) sementara di `pesan/` repo ini → https://rahmadnurarif63-hub.github.io/kasir-warung/pesan/ . Rencana: pindah ke repo terpisah (misal `mastarjo`) biar nanti bisa pakai domain sendiri tanpa ganggu kasir — repo baru harus dibuat Rahmad (sesi ini tidak bisa bikin repo).
- Isi: logo, status buka/tutup (08.00–20.00), tombol Pesan Online, Chat WA (6281368535553), Lokasi (https://maps.app.goo.gl/P3aXpeRJ46jtv1jr6), Instagram @ayambakar_mastarjo, menu live dari kasir, keranjang, checkout (nama, WA, jam ambil hari ini ≥30 mnt lagi s/d tutup-15; pesan online terakhir = tutup-15-30 = 19:15, `canOrder` mensyaratkan `slots()` tidak kosong — bug 8 Des: jam 19:16–19:30 checkout terbuka tapi tanpa pilihan jam), status pesanan live (`?o=<id>`).
- **Jam pesan online 08:30–18:30** (Rahmad 9 Des 2026; setelan `onlFrom`/`onlTo` di Pengaturan → `pub/info` `ob`/`ot`). Web: `canOrder` hanya di jendela itu, jam ambil = sekarang+30 s/d `ot`+30 (maks tutup−15), status & info menampilkan jam pesan online.
- Ambil sendiri saja. Total ≥ Rp150rb (`S.settings.onlMin`) **wajib bayar QRIS di depan** + upload bukti (gambar diperkecil, disimpan base64 di `online/<id>/bukti`); di bawah itu bisa bayar di warung atau QRIS. QRIS statis Livin' Merchant (NMID ID1024360420565) di `pesan/img/qris.jpg`.
- Firebase: `pub/menu` & `pub/info` & `pub/img/<menuId>` ditulis tablet (kasir utama) lewat `onlPublish()` (menu + ketersediaan dari stok & bebas jual); `online/<pushId>` dibuat pelanggan (rules: hanya create dengan st 'baru', validasi field, nomor di `blk/` ditolak); tablet `onlStart()` mendengarkan, tombol merah "🛎 n pesanan online menunggu" (bip **terus tiap 4 detik** sampai diterima/ditolak — permintaan Rahmad 9 Des 2026; `beep` pakai 1 AudioContext), dialog Terima (jam siap, Cek sanggup, wajib centang QRIS sudah masuk) / Tolak (alasan, opsi blokir nomor). Diterima → jadi pre-order hari ini `type:'Pesanan online'`, cust "Nama (online)", QRIS dicatat lunas. Pengaturan: "Terima pesanan online" on/off + batas wajib QRIS.
- **Status pesanan online** (`p.onl`, `p.onlSt`, helper `onlSt(p,st)` → `online/<id>.st`): terima → masak (otomatis saat tiket ke dapur / tombol "🍳 Mulai dimasak") → siap (centang sudah dibuat / tombol "✅ Siap diambil") → selesai (diproses di kasir); batal kalau PO dibatalkan. Web menampilkan langkah Diterima–Dimasak–Siap diambil + jam, banner "Pesanan kamu" live, bunyi+getar saat dimasak/siap.
- **Cek otomatis pesanan online** (`onlAuto`/`onlAutoHTML`, cache `onlV` 60 dtk): kotak hijau/kuning/merah di atas tiap kartu + ringkasan di tombol merah. Cek: menu hilang, bukti QRIS, jam lewat, riwayat nomor pelanggan (`custHist`: baru / langganan / pernah tidak diambil / batal), `kplanCek` (keburu? pre-order lain telat? jualan biasa kurang?), jam alternatif (diisi otomatis ke "Siap jam"). Pegawai tetap yang tekan Terima.
- **Estimasi dari riwayat**: `kRate()` = kecepatan dapur menit/porsi dari PO 30 hari (`p.startAt` saat tiket ke dapur / mulai dimasak → `p.made`), minimal 5 data, buang outlier, batas 0,3–2; kalau belum cukup pakai 0,6. Dipakai `workOf`, `lead`, `kplan`. `walkProf()` = pola jualan biasa per jam (14 hari, min 2 hari) dipakai `kplan` untuk cadangan jualan biasa (kecuali diisi manual di "Atur perkiraan jualan biasa per jam").
- **Dapur rame** (7 Des 2026, pertanyaan Rahmad soal jam makan siang): tiap tiket jualan biasa yang masuk dapur dicatat di `S.klog` ({t,q porsi ayam/taliwang/ikan}, 3 jam; `kLogCart()` saat Simpan & Bayar non-PO). `kBusy()` = sisa antrian dapur (menit) dari klog. `kplan`: dapur 0 tenaga untuk PO selama antrian itu, lalu tenaga PO = 1 − beban jualan biasa per jam (`walkProf`, min 25%). Tiap pesanan minimal 10 menit dari mulai dikerjakan. `onlAuto` & `kplanHTML` menampilkan peringatan dapur rame / jam ramai.
- **Latihan pesanan online** (hanya `TRAIN_AT`): tombol "🛎 Coba pesanan online" di bar oranye → `trOnlMenu`/`trOnl(kind)` bikin pesanan pura-pura langsung ke `onl` lokal (biasa / besar QRIS + bukti gambar canvas / dadakan 85 porsi / nomor yang pernah tidak ambil — menambah PO kemarin yang tidak diambil). `onlUpd()` = update ke Firebase, atau lokal kalau mode latihan.
- Rules RTDB sekarang: kasir/ (auth), pub/ (read publik, write auth), blk/ (auth), online/ (.read auth + indexOn at; $id .read publik, create publik tervalidasi).
- Tes: `/tmp/onltest.py` + `/tmp/fbmock2.js` (18 cek).

## Belum dikerjakan / rencana
- **Batas penyimpanan tablet** (localStorage ±5 MB per origin di WebView). 8 Des 2026: data 733 rb karakter (≈1,4 MB; menu+foto 508 rb, transaksi ±813 karakter/trx, ±36 trx/hari) → perkiraan penuh dalam ±4–6 bulan. Sudah: `save()` tetap sinkron ke cloud walau simpan lokal gagal + toast peringatan, ukuran tampil di judul Pengaturan (`storeKB`). **Perlu**: arsip otomatis transaksi >3 bulan (simpan ke `kasir/arsip`, dikecualikan dari diff sinkron supaya tidak terhapus di cloud), atau pindah ke IndexedDB.
- Opsional: batas pergantian hari bisnis (misal jam 04:00).
- Nanti disambungkan dengan bot WhatsApp Business warung.
