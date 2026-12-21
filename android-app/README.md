# APK Kasir Mas Tarjo

APK ini hanya "bungkus": membuka https://kasir-mas-tarjo.web.app/ (Firebase Hosting) dan menyediakan sambungan langsung ke printer thermal Bluetooth + simpan file backup ke folder Download (plugin `Printer`).

- Nama paket `id.warung.kasir2` (mulai 21 Des 2026). Aplikasi lama `id.warung.kasir` (apk-1, "Kasir Warung", membuka GitHub Pages) ditandatangani kunci yang hilang, jadi tidak bisa ditimpa; APK baru dipasang berdampingan semalam, lalu yang lama dihapus setelah Pengaturan > Pindahan tablet & backup menunjukkan COCOK.

- Ubah tampilan/fitur kasir: cukup edit `index.html` di akar repository. APK tidak perlu dirakit ulang.
- Ubah sambungan printer atau izin Android: edit folder `android-app/`, GitHub Actions otomatis merakit APK baru di tab Releases.
- `keystore/debug.keystore` dipakai supaya setiap APK bertanda tangan sama, sehingga bisa dipasang menimpa versi lama tanpa menghapus data.
