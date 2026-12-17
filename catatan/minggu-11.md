# Catatan Minggu 11: Persistensi Data: DAO dan JDBC

## Yang saya kerjakan

Minggu ini saya mengimplementasikan `JdbcAsetDAO` dan `JdbcPeminjamanDAO` agar data aset dan peminjaman bisa disimpan ke PostgreSQL lewat JDBC. Di `JdbcAsetDAO`, saya melengkapi `simpan`, `cariByKode`, `semua`, `perbarui`, dan `hapus`, dengan pembuatan objek hasil query tetap lewat `AsetFactory.buat`. Di `JdbcPeminjamanDAO`, saya mengerjakan `simpan`, `cariById`, dan `perbaruiStatus` yang memanfaatkan `AsetDAO` untuk memuat aset dan `setStatusDariPenyimpanan` untuk mengembalikan status peminjaman. Saya juga menaikkan `minggu-aktif.txt` ke `11`, menambahkan catatan keputusan di `docs/asumsi.md` (`A-05` dan `A-06`), serta menulis tes tambahan `DaoAsumsiTest` di folder `mahasiswa/`.

## Keputusan desain

Untuk memetakan hierarki `Aset` (`Ruang`, `Laptop`, dan `AlatLab`) ke database, saya tetap memakai satu tabel `aset` bawaan dari `sql/schema.sql` tanpa menambah tabel atau kolom baru (dicatat di `A-05` pada `docs/asumsi.md`). Kolom `jenis` dipakai sebagai penanda subclass-nya, sedangkan kolom khusus milik jenis lain saya isi `NULL` lewat `PreparedStatement.setNull`. Cara ini bikin query `SELECT` jadi singkat tanpa `JOIN`, dan langsung cocok dengan kode pembersihan tabel di `Minggu11DaoTest`. Waktu membaca baris dari `ResultSet`, saya ambil kolom sesuai `JenisAset`, kirim ke `AsetFactory.buat`, lalu pasang lagi `status` dan `kondisi` lewat setter karena konstruktor model selalu mengawalinya dengan `TERSEDIA` dan `BAIK`.

Untuk `JdbcPeminjamanDAO`, saya harus memutuskan cara menangani data `Peminjam` karena di modul `core` belum ada `PeminjamDAO` dan `sql/seed.sql` hanya mengisi `P-01` (dicatat di `A-06` pada `docs/asumsi.md`). Saat `simpan` dipanggil, saya cek dulu keberadaan aset lewat `asetDao.cariByKode`; kalau belum ada di database, langsung melempar `DataAksesException`. Setelah itu, data peminjam saya sisipkan dengan `INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING` supaya peminjam baru tetap bisa disimpan tanpa menimpa data yang sudah ada. Di `cariById`, saya memilih `JOIN` antara `peminjaman` dan `peminjam` supaya tidak perlu menjalankan query terpisah untuk mengambil nama peminjam, sementara aset tetap dimuat lewat `asetDao.cariByKode`.

## Kendala

Bagian yang perlu paling teliti ada di pemetaan kolom khusus tiap jenis aset saat `INSERT` dan `SELECT`. Karena kolom `kapasitas` bertipe `INTEGER` dan bisa `NULL` untuk laptop atau alat lab, saya harus memastikan pemanggilan `setNull` memakai `Types.INTEGER` dan saat membaca `RUANG` mengecek `rs.wasNull()` sebelum mengubahnya ke `String` untuk `AsetFactory.buat`. Selain itu, saat menulis `cariById` di `JdbcPeminjamanDAO`, saya sempat berpikir untuk langsung memanggil `asetDao.cariByKode` di dalam blok `ResultSet`, tapi akhirnya saya pilih menampung nilai kolomnya dulu dan menutup koneksi pertama sebelum memanggil `asetDao` agar tidak menahan dua koneksi bersamaan.

Kendala lain ada di sisi lingkungan lokal. Di komputer yang saya pakai sekarang belum terpasang Docker maupun PostgreSQL lokal, jadi saya belum bisa menyalakan container database dari `docker-compose.yml` untuk mengeksekusi langsung `Minggu11DaoTest` dan `DaoAsumsiTest`. Untuk memastikan tidak ada salah ketik atau masalah kompilasi, saya jalankan `mvn clean test-compile` lalu `.\scripts\uji.ps1`; seluruh kode ter-compile dan 77 tes minggu 1 sampai 10 tetap hijau (termasuk `Minggu10PatternTest` dan `AsetFactoryTest`), sedangkan 13 tes DAO di-skip karena `DB_URL` belum diatur. Tes DAO baru benar-benar dieksekusi nanti di CI GitHub Actions atau saat dijalankan dengan PostgreSQL aktif.

## Penggunaan AI

- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: implementasi `JdbcAsetDAO`, `JdbcPeminjamanDAO`, penyusunan entri `A-05` dan `A-06` di `docs/asumsi.md`, serta pembuatan `DaoAsumsiTest`
- Prompt utama: bantu implementasikan `JdbcAsetDAO` dan `JdbcPeminjamanDAO` memakai `PreparedStatement`, try-with-resources, `DataAksesException`, dan `AsetFactory`, catat keputusan pemetaan aset dan peminjam di `docs/asumsi.md`, lalu verifikasi dengan `scripts/uji.ps1`
- Yang saya ubah atau tolak dari saran AI, dan alasannya: saya meminta kodenya dibuat sederhana tanpa kelas mapper atau abstraksi tambahan di luar kontrak DAO yang disediakan dosen, sehingga cukup satu helper `petakanBaris` di `JdbcAsetDAO` dan logika JDBC langsung di masing-masing kelas. Saya juga cek ulang semua nama kolom di query supaya persis dengan `sql/schema.sql`, serta memastikan tidak ada `SQLException` yang bocor dan tidak ada `.get()` pada `Optional` tanpa dicek dulu.
- Satu hal yang saya pahami lebih baik sekarang: pemakaian `PreparedStatement` dengan placeholder `?` membuat input teks apa pun diperlakukan sebagai data biasa bukan potongan perintah SQL, dan membungkus `SQLException` ke `DataAksesException` menjaga lapisan lain tidak bergantung langsung pada detail JDBC.
