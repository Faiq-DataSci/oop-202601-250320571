# Catatan Minggu 10: Design Pattern dan Testing

## Yang saya kerjakan

Minggu ini saya melengkapi method `buat` di `AsetFactory` untuk membuat objek `Ruang`, `Laptop`, dan `AlatLab` sesuai `JenisAset`. Untuk `LayananDenda`, konstruktor dan method `hitung` sebenarnya sudah saya kerjakan di minggu 6. Jadi minggu ini saya cuma cek ulang supaya yakin strateginya memang disuntik lewat konstruktor dan menolak `null`. Selain itu, saya menulis 13 unit test baru di folder `mahasiswa/` dan menaikkan `minggu-aktif.txt` ke `10` agar skrip uji ikut menjalankan tes minggu ini.

## Keputusan desain

Di `AsetFactory.buat`, saya pakai `switch` biasa berdasarkan `JenisAset` lalu langsung memanggil konstruktor `Ruang`, `Laptop`, dan `AlatLab` yang sudah ada. Tidak ada kelas bantu atau validator terpisah supaya kodenya singkat dan enak dibaca. Validasi isi dasar seperti kode kosong, nama kosong, atau kapasitas nol dan negatif tetap ditangani oleh konstruktor modelnya masing-masing. Factory cukup menjaga pengecekan `jenis` null, jumlah `atribut`, parsing angka kapasitas, dan konversi enum `TingkatRisiko`.

Untuk unit test di folder `mahasiswa/`, saya pecah ke tiga berkas yaitu `AsetFactoryTest`, `LayananDendaTest`, dan `AsumsiJadwalTest` supaya tiap berkas fokus pada satu topik. Di situ saya ikut menguji keputusan yang sudah ditulis di `docs/asumsi.md`. Jadwal 09:00-11:00 dan 11:00-13:00 pada aset yang sama tidak bentrok, sedangkan jadwal yang overlap tetap bentrok (`A-01`). Denda progresif sama dengan denda flat sampai hari ke-7 lalu naik per kelipatan minggu (`A-02`), status `DIAJUKAN` tidak masuk kuota laptop (`A-03`), dan status `DITOLAK` atau `DIBATALKAN` membebaskan slot jadwal (`A-04`). Nilai tarif dan kuota di tes saya ambil dari `Varian.aktif()` dan `aset.hitungDenda()` supaya tidak menulis angka tetap di kode tes.

## Kendala

Bagian yang sempat bikin agak ragu ada di parameter varargs `String... atribut` pada `AsetFactory.buat`. Awalnya saya fokus mengecek `atribut.length`, tapi ternyata kalau `atribut[1]` pada `ALAT_LAB` berisi `null`, pemanggilan `TingkatRisiko.valueOf(null)` melempar `NullPointerException`, bukan `IllegalArgumentException`. Akhirnya saya tambah pengecekan `null` dulu sebelum parsing angka dan enum, termasuk menangkap `NumberFormatException` lalu melemparnya ulang sebagai `IllegalArgumentException`.

Hal lain yang perlu dicek adalah `@Tag("week10")` di setiap kelas tes baru dan angka di `minggu-aktif.txt`. Karena `scripts/uji.ps1` memfilter tes lewat tag minggu, tes buatan sendiri bisa terlewat kalau tag-nya lupa dipasang atau `minggu-aktif.txt` masih di minggu 9.

## Penggunaan AI

- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: implementasi `AsetFactory.buat`, pengecekan edge case validasi null dan parsing angka, serta penulisan unit test di `AsetFactoryTest`, `LayananDendaTest`, dan `AsumsiJadwalTest`
- Prompt utama: bantu implementasikan `AsetFactory.buat` sesuai aturan minggu 10 dengan gaya sederhana, cek apakah `LayananDenda` sudah sesuai pola Strategy, lalu buatkan minimal 8 unit test baru di folder `mahasiswa/` termasuk yang menguji keputusan di `docs/asumsi.md`
- Yang saya ubah atau tolak dari saran AI, dan alasannya: sejak awal di prompt sudah saya batasi supaya kode tetap sederhana tanpa kelas tambahan dan tidak mengubah `LayananDenda` yang sudah jalan sejak minggu 6, jadi tidak banyak yang perlu dibuang. Setelah jadi, saya baca lagi tiap cabang `switch` dan asersi tesnya untuk memastikan semuanya sesuai `docs/asumsi.md` dan `docs/aturan-bisnis.md`.
- Satu hal yang saya pahami lebih baik sekarang: dengan pola Strategy di `LayananDenda`, cara menghitung denda bisa ditukar lewat konstruktor tanpa mengubah isi kelas layanannya, dan menulis tes untuk kasus input aneh seperti `null` pada enum membantu menangkap `NullPointerException` lebih awal.
