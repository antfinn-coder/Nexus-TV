# Arsitektur

## Modul Phase 1

```
tv-launcher/app        Activity, manifest, navigasi layar
  ├─ launcher          Beranda, Semua Aplikasi, menu, ViewModel
  │    ├─ apps         Baca dan buka aplikasi (PackageManager)
  │    └─ settings     Penyimpanan (DataStore) dan layar pengaturan
  └─ ui                Tema, wallpaper, kartu, dialog, teks
shared/models          Model data dan logika murni (ada unit test)
```

Alur data satu arah: `AppRepository` dan `PrefsRepository` mengeluarkan Flow, `LauncherViewModel`
menggabungkannya menjadi `LauncherState`, layar Compose hanya menampilkan state dan mengirim aksi.

Room belum dipakai: data Phase 1 kecil dan cukup di DataStore. Room masuk bersama riwayat instalasi.

## Rencana tahap

| Phase | Isi | Modul baru |
|---|---|---|
| 1 | TV Launcher | yang di atas |
| 2 | Remote HP dan pairing | mobile-remote/app, remote; shared/networking, security |
| 3 | Pemindai jaringan (NSD/mDNS, SSDP) | mobile-remote/discovery; tv-launcher/network |
| 4 | Kirim dan pasang APK | mobile-remote/installer, transfer; Room |
| 5 | File manager, media center, dashboard TV | tv-launcher/dashboard |
| 6 | Pengaturan, keamanan, personalisasi lanjutan, backup | |
| 7 | Uji di Google TV, TV Stick, TV Box | |
| 8 | Rilis | |

## Keputusan yang harus diambil sebelum Phase 2

Aplikasi biasa di TV tidak boleh menekan tombol D-Pad atau Home di aplikasi lain. Pilihan jalurnya:

1. **ADB Wireless Debugging** (pairing resmi): remote penuh, tetapi pengguna harus mengaktifkan
   Developer Options, dan ketersediaannya berbeda antar perangkat.
2. **Aksesibilitas dan input method milik NEXUS TV**: tanpa ADB, tetapi tombol yang bisa ditiru terbatas
   dan bergantung versi Android.
3. **Protokol bawaan Android TV Remote**: tidak terdokumentasi resmi untuk aplikasi pihak ketiga.

## Versi

Compose BOM 2025.12.00 dan tv-material 1.0.1 dipilih agar cocok dengan compileSdk 36 dan AGP 8.13.
Compose 1.12 ke atas membutuhkan compileSdk 37 dan AGP 9; naik versi dilakukan sebagai pekerjaan terpisah.
