# Build dan pemasangan (Windows)

## 1. Unggah ke GitHub

1. Buat akun di github.com, lalu pasang **GitHub Desktop**.
2. Ekstrak `nexus-tv.zip`.
3. Di GitHub Desktop: **File > Add local repository**, pilih folder yang **langsung berisi** file
   `settings.gradle.kts` (ekstraksi Windows sering membuat folder `nexus-tv` di dalam `nexus-tv`),
   lalu ikuti tautan **create a repository**. Jangan centang pembuatan README, dan biarkan
   Git ignore serta License pada **None**. Lalu klik **Create repository**.
4. Klik **Publish repository**. Hilangkan centang "Keep this code private" bila ingin open-source.

## 2. Ambil APK

1. Buka repository di github.com, tab **Actions**, pilih proses **Build**.
2. Tunggu sampai centang hijau.
3. Di bagian bawah halaman, unduh **nexus-tv-debug-apk**, lalu ekstrak.

Jika tandanya merah, buka langkah yang gagal, salin pesan errornya, dan kirim untuk diperbaiki.

## 3. Pasang ke TV dengan ADB

1. Di TV: **Pengaturan > Sistem > Tentang**, tekan **Build** 7 kali. Letak menu berbeda antar merek.
2. Buka **Opsi Developer**, aktifkan **Debugging jaringan/USB** atau **Wireless debugging**.
3. Di PC, unduh **SDK Platform-Tools** dari developer.android.com, ekstrak, buka terminal di folder itu.
4. PC dan TV harus di Wi-Fi yang sama.

Untuk "Wireless debugging" (Android 11+), pilih **Pair device with pairing code**, lalu:

```
adb pair IP_TV:PORT_PAIRING
adb connect IP_TV:PORT_DEBUG
adb install app-debug.apk
```

Untuk "debugging jaringan" model lama: `adb connect IP_TV:5555`, setujui dialog di TV, lalu
`adb install app-debug.apk`.

Tanpa PC: salin APK lewat flashdisk, buka dengan file manager di TV, dan izinkan pemasangan.

Matikan debugging setelah selesai.

## 4. Launcher utama

Buka NEXUS TV, **Pengaturan NEXUS > Jadikan launcher utama**. Banyak perangkat Google TV menolak ini.
NEXUS TV tetap bisa dipakai sebagai aplikasi biasa. Jangan menonaktifkan launcher bawaan tanpa tahu cara
memulihkannya.

## 5. APK release bertanda tangan (opsional)

Buat keystore satu kali (perintah `keytool` ikut terpasang bersama JDK):

```
keytool -genkeypair -v -keystore nexus.jks -alias nexus -keyalg RSA -keysize 4096 -validity 10000
```

Ubah ke teks Base64 di PowerShell:

```
[Convert]::ToBase64String([IO.File]::ReadAllBytes("nexus.jks")) | Set-Clipboard
```

Di GitHub: **Settings > Secrets and variables > Actions**, buat `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` (isi `nexus`), dan `KEY_PASSWORD`. Buat tag `v0.1.0` untuk menerbitkan rilis.

Simpan `nexus.jks` dan kata sandinya di tempat aman, dan jangan pernah mengunggahnya ke repository.

## Daftar uji Phase 1

- [ ] Aplikasi TV dan aplikasi sideload muncul.
- [ ] OK membuka aplikasi; tekan lama membuka menu tanpa langsung memilih.
- [ ] Favorit, geser, sembunyikan, dan kategori tersimpan setelah TV dinyalakan ulang.
- [ ] Back di menu dan layar lain kembali dengan benar; fokus tidak hilang.
- [ ] Memasang atau mencopot aplikasi memperbarui daftar.
- [ ] Teks terbaca pada tema gelap dan terang.
