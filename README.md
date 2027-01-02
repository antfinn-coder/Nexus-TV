# NEXUS TV

Launcher open-source untuk Android TV dan Google TV. Tanpa iklan, tanpa langganan, tanpa pelacakan.

> **Status: Phase 1 (TV Launcher) dan bagian pertama Phase 2 (remote HP).** Belum diuji di perangkat. Network scanner (Phase 3) sudah ditulis; pemasang APK (Phase 4) sudah ditulis dan belum diuji.

## Yang sudah ada di kode Phase 1

- Beranda: jam, tanggal, wallpaper dinamis, baris Favorit, Terakhir Dibuka, Aplikasi, dan Baru Dipasang.
- Semua Aplikasi: filter kategori, urutkan, aplikasi tersembunyi.
- Menu tekan lama (atau tombol Menu): buka, favorit, geser urutan, sembunyikan, ubah kategori, info aplikasi.
- Pengaturan: tema gelap/terang, wallpaper, ukuran ikon, jumlah per baris, kepekatan kartu, animasi, baris beranda, launcher utama.

## NEXUS TV Remote (HP, Android 8+)

Sambung lewat alamat IP ke debugging jaringan (ADB) TV, lalu setujui dialog di TV.
Ada: tombol arah dan OK, touchpad, Back, Home, Menu, Play/Pause, volume, mute, daya, kirim teks, buka URL,
beberapa TV tersimpan, status online/offline, sambung ulang otomatis, daftar aplikasi TV (nama paket),
input suara lewat layanan suara HP, dan kirim clipboard dengan konfirmasi.

- TV harus membuka port debugging jaringan (biasanya 5555). Wireless debugging dengan kode pairing (Android 11+) belum didukung.
- Sambungan ADB model ini **tidak terenkripsi**. Pakai hanya di Wi-Fi rumah yang dipercaya, dan matikan debugging setelah selesai.
- Tiap tombol bisa terasa lambat di TV berspesifikasi rendah.
- Kirim teks hanya untuk huruf, angka, dan simbol ASCII.
- QR pairing dan PIN pairing belum ada. Daftar aplikasi menampilkan nama paket, bukan nama dan ikon.
- Memakai [dadb](https://github.com/mobile-dev-inc/dadb) (Apache 2.0).

## Network Scanner (HP)

Mendeteksi perangkat yang mengumumkan diri lewat mDNS (NSD) dan SSDP/UPnP, dengan tes ping dan tombol
sambung. Tidak menyapu seluruh alamat atau port, sehingga perangkat yang diam tidak muncul; pakai IP manual.
MAC address tidak ditampilkan karena Android tidak mengizinkan aplikasi membacanya.
Deteksi khusus TV yang menjalankan NEXUS TV belum ada.

## Pasang APK dari HP

Pilih APK, lihat nama paket, versi, ukuran, dan SHA-256, lalu:

- **Pasang sekarang**: kecocokan (versi Android dan prosesor) diperiksa, lalu diminta persetujuan di HP.
  Lewat ADB, TV tidak menampilkan dialog lagi.
- **Kirim saja**: APK disalin ke folder Download TV; buka dengan file manager di TV, installer Android
  meminta persetujuan di layar TV.

File gabungan (.apks, .xapk) belum didukung.

## File TV dan Dashboard (Phase 5)

- HP: jelajahi /sdcard TV, kirim file, simpan ke HP, hapus file (dengan konfirmasi), info penyimpanan.
- TV: Dashboard (jaringan, internet, IP, penyimpanan, RAM, perangkat) dan pintasan aplikasi media.
- Nama Wi-Fi tidak ditampilkan (butuh izin lokasi). Baterai remote dan cuaca belum ada.
- Penemuan media DLNA ada di network scanner HP; memutar dan subtitle dilakukan aplikasi pemutar.

## Belum ada dari daftar permintaan launcher

- Informasi cuaca (butuh izin internet dan sumber data).
- Shortcut aplikasi (pintasan ke bagian tertentu di dalam aplikasi).
- Animasi transisi antar layar (yang ada: animasi fokus dan wallpaper).

## Batasan yang perlu diketahui

- **Terakhir Dibuka** hanya mencatat aplikasi yang dibuka dari NEXUS TV. Melihat riwayat seluruh sistem butuh izin akses penggunaan, yang sengaja tidak diminta.
- **Baru Dipasang** menggantikan "rekomendasi": dihitung di TV dari tanggal pemasangan.
- **Kategori** ditebak dari nama paket dan info Android. Bisa diubah lewat menu aplikasi.
- **Launcher utama**: sebagian perangkat, terutama Google TV, tidak mengizinkannya.
- **Foto wallpaper** hanya bisa dipakai bila TV punya pemilih file sistem.

## Mulai

Lihat [docs/INSTALASI.md](docs/INSTALASI.md). Build lokal (butuh JDK 17 dan Android SDK 36):

```
gradlew.bat :tv-launcher:app:assembleDebug
```

## Dokumen

- [Arsitektur dan rencana tahap](docs/ARCHITECTURE.md)
- [Desain UI](docs/DESAIN-UI.md)

Lisensi MIT.
