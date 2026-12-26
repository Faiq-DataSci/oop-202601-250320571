# Laporan Singkat Minggu 11: Persistensi Data: DAO dan JDBC

Nama / NIM: Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Di minggu 11 saya memisahkan akses database PostgreSQL dari logika bisnis memakai pola DAO dan JDBC yang aman (`PreparedStatement`, try-with-resources, dan membungkus `SQLException` jadi `DataAksesException`). File yang dikerjakan antara lain `JdbcAsetDAO.java`, `JdbcPeminjamanDAO.java`, `DaoAsumsiTest.java`, entri `A-05` dan `A-06` di `docs/asumsi.md`, `catatan/minggu-11.md`, dan pembaruan `minggu-aktif.txt` ke `11`.

## 2. Desain
Di `JdbcAsetDAO`, method `simpan`, `cariByKode`, `semua`, `perbarui`, dan `hapus` tetap memakai satu tabel `aset` sesuai `sql/schema.sql` bawaan (*single-table inheritance*). Kolom `jenis` dipakai buat membedakan subclass (`RUANG`, `LAPTOP`, `ALAT_LAB`), sedangkan kolom milik jenis lain diisi `NULL` lewat `PreparedStatement.setNull`. Saat membaca hasil query, helper `petakanBaris` membuat objek lewat `AsetFactory.buat` lalu menyetel `status` dan `kondisi` dengan setter karena konstruktor model selalu mengawalinya dengan `TERSEDIA` dan `BAIK`. Kode ganda (SQLState `23505`) dan semua `SQLException` dibungkus ke `DataAksesException`.

Di `JdbcPeminjamanDAO`, konstruktor menerima `Supplier<Connection>` dan `AsetDAO`. Saat `simpan` dipanggil, keberadaan aset dicek dulu lewat `asetDao.cariByKode` (langsung lempar `DataAksesException` kalau belum ada), lalu data peminjam disisipkan pakai `INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING` sebelum `INSERT` ke `peminjaman`. Saat `cariById`, data peminjam diambil lewat `JOIN` dengan tabel `peminjam`, koneksi pertama ditutup dulu, baru aset dimuat lewat `asetDao.cariByKode` dan status dikembalikan lewat `setStatusDariPenyimpanan`.

Sebagai tambahan, saya menulis 3 tes di `DaoAsumsiTest` untuk menguji penyimpanan dan pembacaan `AlatLab` dalam satu tabel, penyimpanan peminjaman dengan peminjam baru otomatis tersimpan, serta penolakan simpan peminjaman bila asetnya belum ada di database.

## 3. Hasil
- Setelah Docker Desktop dan container PostgreSQL 16 dijalankan dari `docker-compose.yml` (dengan `DB_URL`, `DB_USER`, dan `DB_PASSWORD` dimuat dari `.env`), seluruh 13 tes DAO lulus (10 tes `Minggu11DaoTest` dan 3 tes `DaoAsumsiTest`) tanpa ada yang *skipped*, bersama 77 tes minggu 1 sampai 10 yang tetap hijau (sesuai catatan di `catatan/minggu-11.md` dan terkonfirmasi kembali di pengujian minggu 14).
- Tautan commit implementasi: [768067ba23e0924fee1de7dda4f6dcd982fb729a](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/768067ba23e0924fee1de7dda4f6dcd982fb729a) (`Minggu 11: Persistensi Data: DAO dan JDBC`, 17 Desember 2026).
- Tautan commit perbaikan catatan: [89b9ec1e1fd24cb59f9c127d2361a7d9a012d54e](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/89b9ec1e1fd24cb59f9c127d2361a7d9a012d54e) (`Minggu 11: Persistensi Data: DAO dan JDBC (Memperbaiki Catatan)`, 18 Desember 2026).

## 4. Keputusan dan asumsi
Dua keputusan utama minggu 11 dicatat di `docs/asumsi.md`. Pada `A-05`, hierarki `Aset` tetap dipetakan ke satu tabel `aset` bawaan tanpa mengubah `sql/schema.sql`, karena jenis aset cuma tiga dan atribut khususnya sedikit, jadi query tetap sederhana tanpa `JOIN` serta langsung cocok dengan pembersihan tabel di `Minggu11DaoTest`. Pada `A-06`, penanganan peminjam di `JdbcPeminjamanDAO` memakai `INSERT ... ON CONFLICT (id) DO NOTHING` saat `simpan` (karena belum ada `PeminjamDAO` khusus dan `seed.sql` cuma mengisi `P-01`), lalu memakai `JOIN` ke tabel `peminjam` saat `cariById`.

## 5. Kendala dan solusi
1. Kolom khusus yang boleh `NULL` saat `INSERT` dan `SELECT`. Karena kolom `kapasitas` bertipe `INTEGER` dan kosong untuk laptop atau alat lab, saya harus memastikan `setNull` memakai `Types.INTEGER` dan mengecek `rs.wasNull()` waktu membaca baris `RUANG` sebelum dikirim ke `AsetFactory.buat`.
2. Menahan dua koneksi database bersamaan di `cariById`. Kalau `asetDao.cariByKode` dipanggil langsung di dalam blok `ResultSet`, koneksi kedua akan terbuka selagi koneksi pertama belum ditutup. Solusinya, nilai kolom hasil query ditampung dulu ke variabel lokal, blok koneksi pertama ditutup, baru `asetDao.cariByKode` dipanggil.
3. Awalnya belum ada Docker maupun PostgreSQL di laptop. Pada percobaan pertama, 13 tes DAO ter-skip karena `DB_URL` belum diatur sehingga yang bisa dicek baru kompilasi dan 77 tes minggu 1 sampai 10. Setelah Docker Desktop dipasang, `.env` disiapkan, dan `docker compose up -d` dijalankan, `schema.sql` dan `seed.sql` otomatis jalan sehingga ke-13 tes DAO langsung lulus.

## 6. Refleksi
Kalau mengulang, saya akan memasang Docker Desktop sebelum minggu 11 dimulai dan langsung memisahkan `PeminjamDAO` sendiri supaya `JdbcPeminjamanDAO.simpan` tidak perlu ikut menyisipkan baris ke tabel `peminjam`.
