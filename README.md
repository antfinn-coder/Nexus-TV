# NEXUS TV

Launcher open-source untuk Android TV dan Google TV. Tanpa iklan, tanpa langganan, tanpa pelacakan.

> **Status: Phase 1 (TV Launcher).** Belum pernah diuji di perangkat TV. Aplikasi remote HP, pemindai jaringan, dan pemasang APK belum ada.

## Yang sudah ada di kode Phase 1

- Beranda: jam, tanggal, wallpaper dinamis, baris Favorit, Terakhir Dibuka, Aplikasi, dan Baru Dipasang.
- Semua Aplikasi: filter kategori, urutkan, aplikasi tersembunyi.
- Menu tekan lama (atau tombol Menu): buka, favorit, geser urutan, sembunyikan, ubah kategori, info aplikasi.
- Pengaturan: tema gelap/terang, wallpaper, ukuran ikon, jumlah per baris, kepekatan kartu, animasi, baris beranda, launcher utama.

## Belum ada dari daftar permintaan launcher

- Informasi cuaca (butuh izin internet dan sumber data).
- Shortcut aplikasi (pintasan ke bagian tertentu di dalam aplikasi).
- Animasi transisi antar layar (yang ada: animasi fokus dan wallpaper).
- Dashboard jaringan, penyimpanan, dan RAM (dijadwalkan di Phase 5).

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
