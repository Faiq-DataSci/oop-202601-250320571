# Laporan Singkat Minggu 10: Design Pattern dan Testing

**Nama / NIM:** Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Minggu 10 bertujuan menerapkan pola **Factory** (`AsetFactory`) dan **Strategy** (`LayananDenda`), lalu menulis minimal 8 unit test buatan sendiri di folder `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/` termasuk yang membuktikan keputusan di `docs/asumsi.md`. Berkas yang dikerjakan meliputi `AsetFactory.java`, `AsetFactoryTest.java`, `LayananDendaTest.java`, `AsumsiJadwalTest.java`, `catatan/minggu-10.md`, dan pembaruan `minggu-aktif.txt` ke `10`.

## 2. Desain
- **`AsetFactory.buat(JenisAset, String, String, String...)`:** memakai `switch` langsung berdasarkan `JenisAset` lalu memanggil konstruktor `Ruang`, `Laptop`, atau `AlatLab` tanpa membuat kelas validator terpisah. Validasi isi dasar (kode/nama kosong, kapasitas <= 0) tetap di konstruktor model, sementara factory menjaga pengecekan `jenis` null, jumlah `atribut`, parsing angka kapasitas, dan konversi enum `TingkatRisiko` (semua kegagalan dilempar sebagai `IllegalArgumentException`).
- **`LayananDenda` (Strategy):** konstruktor menerima `AturanDenda` dan menolak `null`; implementasinya sudah dirapikan sejak minggu 6 sehingga minggu ini cukup diverifikasi ulang lewat tes.
- **Unit test di folder `mahasiswa/`:** dibagi menjadi tiga berkas agar tiap berkas fokus pada satu topik (total 13 tes baru, melebihi syarat minimal 8 tes):
  - `AsetFactoryTest` (7 tes): pembuatan `Ruang`, `Laptop`, `AlatLab`, penolakan `jenis` null, jumlah atribut salah, kapasitas tidak valid, dan `TingkatRisiko` tidak dikenal/null.
  - `LayananDendaTest` (3 tes): penolakan aturan `null`, perbandingan `DendaFlat` dan `DendaProgresif` (`A-02`), serta pembuktian strategi kustom (lambda) benar-benar dipakai.
  - `AsumsiJadwalTest` (3 tes): batas waktu bersambung vs overlap (`A-01`), kuota laptop hanya menghitung `DISETUJUI` dan `DIPINJAM` (`A-03`), dan slot `DITOLAK`/`DIBATALKAN` bisa dipinjam kembali (`A-04`).

Tes yang menurut saya paling penting adalah `AsumsiJadwalTest` dan pengecekan input `null`/tidak valid di `AsetFactoryTest`. `AsumsiJadwalTest` menjaga agar aturan bisnis yang saya putuskan sendiri tidak bergeser saat kode diubah nanti, sedangkan tes `null` di factory menangkap bug `NullPointerException` sebelum masuk ke lapisan di atasnya. Semua angka tarif dan kuota diambil dari `Varian.aktif()` agar tes tidak bergantung pada nilai tetap.

## 3. Hasil
- `Minggu10PatternTest` (7 tes) serta 13 tes baru di folder `mahasiswa/` (`AsetFactoryTest`: 7, `LayananDendaTest`: 3, `AsumsiJadwalTest`: 3) seluruhnya lulus; total 77 tes minggu 1 sampai 10 pada modul `core` hijau (termasuk tercatat pada `catatan/minggu-11.md` dan `.\scripts\uji.ps1`).
- Tautan commit: [93e5f5a367b98b23e8c71c3c5fb16bd08981b9b0](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/93e5f5a367b98b23e8c71c3c5fb16bd08981b9b0) (`Minggu 10: Design Pattern dan Testing`, 10 Desember 2026).
- Tangkapan layar tes / CI hijau di GitHub: **[TEMPEL SCREENSHOT HASIL TES / CI COMMIT `93e5f5a`]**.

## 4. Keputusan dan asumsi
Tes pada minggu ini secara langsung membuktikan keputusan yang sudah tercatat di `docs/asumsi.md`:
- `A-01`: peminjaman 09:00-11:00 dan 11:00-13:00 pada aset yang sama tidak bentrok (`AsumsiJadwalTest.batasWaktuBersambungTidakBentrokTetapiOverlapBentrok`).
- `A-02`: `DendaProgresif` sama dengan `DendaFlat` untuk hari 1-7 dan bertambah 10% per blok minggu setelahnya (`LayananDendaTest.hasilDendaFlatBedaDenganProgresifSetelahTujuhHari`).
- `A-03`: status `DIAJUKAN` tidak dihitung dalam kuota laptop (`AsumsiJadwalTest.kuotaLaptopHanyaHitungDisetujuiDanDipinjam`).
- `A-04`: status `DITOLAK` dan `DIBATALKAN` tidak lagi menempati jadwal (`AsumsiJadwalTest.slotDitolakAtauDibatalkanBisaDipinjamLagi`).

Manfaat testing yang paling terasa adalah lebih tenang saat memodifikasi kode dan lebih cepat menemukan kasus batas seperti `TingkatRisiko.valueOf(null)` yang ternyata melempar `NullPointerException`, bukan `IllegalArgumentException`. Dengan pola Strategy di `LayananDenda`, pengujian juga menjadi ringan karena aturan denda bisa diganti lambda sederhana tanpa perlu logika panjang.

## 5. Kendala dan solusi
1. **Parameter varargs `String... atribut` di `AsetFactory.buat` rawan `NullPointerException`.** Mengecek `atribut.length` saja belum cukup karena elemen `null` saat dipanggil ke `TingkatRisiko.valueOf(null)` atau `Integer.parseInt` tidak selalu menghasilkan `IllegalArgumentException`. Solusinya, tiap atribut dicek `null`/kosong dulu dan `NumberFormatException` ditangkap lalu dibungkus menjadi `IllegalArgumentException`.
2. **Pemfilteran tes dengan tag minggu di `scripts/uji.ps1`.** Jika lupa memasang `@Tag("week10")` pada kelas tes baru atau `minggu-aktif.txt` belum dinaikkan dari `9`, tes buatan sendiri bisa terlewat tanpa pesan error. Solusinya, ketiga berkas tes dipastikan memiliki `@Tag("week10")` dan `minggu-aktif.txt` dinaikkan ke `10`.
3. **Menjaga tes tidak memakai angka tetap.** Tarif denda dan kuota laptop berbeda per NIM (`250320571`: Rp 7.500/hari dan kuota 2). Solusinya, nilai di asersi diambil langsung dari `Varian.aktif()` dan `aset.hitungDenda()`.

## 6. Refleksi
Kalau mengulang, saya akan menulis unit test kasus batas (`null`, string kosong, angka negatif, dan nilai tepat di batas aturan) lebih dulu sebelum mengimplementasikan `AsetFactory.buat`, supaya pengecekan exception tidak baru ditemukan setelah kode selesai.
