#!/usr/bin/env bash
# Kunci tanda tangan APK rahasia (21 Des 2026).
# - Password HANYA ada di GitHub Secret APK_KEY_PASS (dibuat & dicatat Rahmad sendiri).
# - Run pertama: buat kunci baru, simpan TERENKRIPSI (AES-256, PBKDF2) di keystore/release.p12.enc.
# - Run berikutnya: buka kunci terenkripsi itu. Kunci asli tidak pernah disimpan tanpa enkripsi.
# Pakai: PASS=... ./kunci-apk.sh <output.p12>   -> keluar 0 kalau siap, 2 kalau kunci baru dibuat.
set -euo pipefail
OUT=${1:?file keluaran}
ENC="$(cd "$(dirname "$0")" && pwd)/keystore/release.p12.enc"
: "${PASS:=}"
if [ -z "$PASS" ]; then echo "::error::Secret APK_KEY_PASS belum diisi di GitHub (Settings > Secrets and variables > Actions). APK tidak dirakit."; exit 1; fi
if [ ${#PASS} -lt 16 ]; then echo "::error::APK_KEY_PASS terlalu pendek (minimal 16 karakter)."; exit 1; fi
NEW=0
if [ ! -f "$ENC" ]; then
  echo "Kunci rahasia belum ada -> membuat kunci baru"
  rm -f "$OUT"
  keytool -genkeypair -storetype PKCS12 -keystore "$OUT" -alias kasir -keyalg RSA -keysize 4096 -validity 36500 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=Kasir Mas Tarjo, O=Pondok Ayam Bakar Mas Tarjo, C=ID" >/dev/null 2>&1
  openssl enc -aes-256-cbc -pbkdf2 -iter 300000 -salt -in "$OUT" -out "$ENC" -pass env:PASS
  NEW=2
fi
openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -in "$ENC" -out "$OUT" -pass env:PASS 2>/dev/null \
  || { echo "::error::Kunci terenkripsi tidak bisa dibuka: APK_KEY_PASS beda dengan password waktu kunci dibuat."; exit 1; }
keytool -list -v -storetype PKCS12 -keystore "$OUT" -storepass "$PASS" -alias kasir 2>/dev/null | grep -E "SHA256:" | sed 's/^/Sidik kunci rahasia: /'
exit $NEW
