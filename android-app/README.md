# APK Kasir Warung

APK ini hanya "bungkus": membuka https://rahmadnurarif63-hub.github.io/kasir-warung/ dan menyediakan sambungan langsung ke printer thermal Bluetooth (plugin `Printer`).

- Ubah tampilan/fitur kasir: cukup edit `index.html` di akar repository. APK tidak perlu dirakit ulang.
- Ubah sambungan printer atau izin Android: edit folder `android-app/`, GitHub Actions otomatis merakit APK baru di tab Releases.
- `keystore/debug.keystore` dipakai supaya setiap APK bertanda tangan sama, sehingga bisa dipasang menimpa versi lama tanpa menghapus data.
