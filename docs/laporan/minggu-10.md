# Laporan Singkat Minggu 10: Design Pattern dan Testing

Nama / NIM: Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Di minggu 10 saya menerapkan pola Factory (`AsetFactory`) dan memastikan pola Strategy (`LayananDenda`) sudah sesuai kontrak, lalu menulis minimal 8 unit test buatan sendiri di folder `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/` termasuk yang membuktikan keputusan di `docs/asumsi.md`. Berkas yang dikerjakan meliputi `AsetFactory.java`, `AsetFactoryTest.java`, `LayananDendaTest.java`, `AsumsiJadwalTest.java`, `catatan/minggu-10.md`, dan pembaruan `minggu-aktif.txt` ke `10`.

## 2. Desain
Di `AsetFactory.buat(JenisAset, String, String, String...)`, saya pakai `switch` biasa berdasarkan `JenisAset` lalu langsung memanggil konstruktor `Ruang`, `Laptop`, atau `AlatLab` tanpa bikin kelas validator terpisah biar kodenya singkat dan gampang dibaca. Validasi isi dasar (seperti kode kosong, nama kosong, atau kapasitas tidak positif) tetap ditangani konstruktor modelnya masing-masing. Factory cukup mengecek `jenis` tidak null, jumlah atribut sesuai jenis, parsing angka kapasitas, dan konversi enum `TingkatRisiko`, dengan semua kesalahan dilempar sebagai `IllegalArgumentException`. Sementara itu `LayananDenda` sudah dirapikan sejak minggu 6 untuk menerima `AturanDenda` lewat konstruktor dan menolak `null`, jadi minggu ini tinggal diuji ulang lewat tes.

Unit test buatan sendiri saya pecah ke tiga file biar fokus (total 13 tes baru, melebihi syarat minimal 8 tes). `AsetFactoryTest` berisi 7 tes untuk pembuatan `Ruang`, `Laptop`, `AlatLab`, serta kasus input salah (`jenis` null, jumlah atribut salah, kapasitas tidak valid, dan `TingkatRisiko` tidak dikenal/null). `LayananDendaTest` berisi 3 tes untuk penolakan aturan `null`, perbandingan `DendaFlat` dan `DendaProgresif` (`A-02`), serta pembuktian strategi kustom berupa lambda benar-benar dipakai. `AsumsiJadwalTest` berisi 3 tes untuk batas waktu bentrok (`A-01`), kuota laptop (`A-03`), dan pembebasan slot `DITOLAK`/`DIBATALKAN` (`A-04`).

Menurut saya, tes yang paling penting adalah `AsumsiJadwalTest` dan kasus input `null`/tidak valid di `AsetFactoryTest`. `AsumsiJadwalTest` menjaga keputusan aturan bisnis sendiri tidak diam-diam berubah waktu kode diedit, sedangkan tes `null` di factory langsung menangkap potensi `NullPointerException`. Semua nilai tarif dan kuota di tes saya ambil dari `Varian.aktif()` supaya tidak menulis angka tetap.

## 3. Hasil
- `Minggu10PatternTest` (7 tes) dan 13 tes baru di folder `mahasiswa/` (`AsetFactoryTest`: 7, `LayananDendaTest`: 3, `AsumsiJadwalTest`: 3) seluruhnya lulus. Secara keseluruhan, 77 tes minggu 1 sampai 10 di modul `core` hijau (terverifikasi juga pada `.\scripts\uji.ps1` di minggu 11 dan minggu 14).
- Tautan commit: [93e5f5a367b98b23e8c71c3c5fb16bd08981b9b0](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/93e5f5a367b98b23e8c71c3c5fb16bd08981b9b0) (`Minggu 10: Design Pattern dan Testing`, 10 Desember 2026).

## 4. Keputusan dan asumsi
Tes minggu ini langsung membuktikan keputusan yang sudah tercatat di `docs/asumsi.md`: `A-01` (jadwal bersambung 09:00-11:00 dan 11:00-13:00 pada aset sama tidak bentrok), `A-02` (`DendaProgresif` sama dengan `DendaFlat` di hari 1 sampai 7 lalu naik 10% per blok minggu setelahnya), `A-03` (status `DIAJUKAN` tidak dihitung kuota laptop), dan `A-04` (status `DITOLAK` atau `DIBATALKAN` tidak lagi menahan jadwal).

Manfaat testing yang paling saya rasakan adalah jadi lebih tenang pas mengubah kode dan lebih cepat ketemu bug kecil, misalnya `TingkatRisiko.valueOf(null)` yang ternyata melempar `NullPointerException` alih-alih `IllegalArgumentException`. Pola Strategy di `LayananDenda` juga bikin pengujiannya jauh lebih sederhana karena aturan denda bisa diganti lambda pendek.

## 5. Kendala dan solusi
1. Parameter varargs `String... atribut` pada `AsetFactory.buat` rawan `NullPointerException`. Mengecek `atribut.length` saja belum cukup karena kalau elemennya `null`, `TingkatRisiko.valueOf(null)` tidak melempar `IllegalArgumentException`. Solusinya, tiap atribut dicek `null` dulu dan `NumberFormatException` ditangkap lalu dibungkus ke `IllegalArgumentException`.
2. Pemfilteran tag minggu di `scripts/uji.ps1`. Kalau lupa memasang `@Tag("week10")` di file tes baru atau lupa menaikkan `minggu-aktif.txt` ke `10`, tes buatan sendiri bisa ikut terlewat tanpa pesan error. Solusinya, ketiga file tes dipastikan bertag `@Tag("week10")` dan `minggu-aktif.txt` dinaikkan ke `10`.
3. Menghindari angka tetap di kode tes karena tiap NIM punya varian berbeda (`250320571`: Rp 7.500/hari dan kuota 2). Solusinya, asersi langsung mengambil nilai dari `Varian.aktif()` dan `aset.hitungDenda()`.

## 6. Refleksi
Kalau mengulang, saya akan menulis unit test untuk input aneh (`null`, string kosong, angka negatif, dan nilai tepat di batas aturan) lebih dulu sebelum mengisi `AsetFactory.buat`, biar kekurangan validasi langsung ketahuan sejak awal.
