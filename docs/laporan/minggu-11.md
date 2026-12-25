# Laporan Singkat Minggu 11: Persistensi Data: DAO dan JDBC

**Nama / NIM:** Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Minggu 11 bertujuan memisahkan akses data PostgreSQL dari logika bisnis menggunakan pola DAO dan JDBC yang aman (`PreparedStatement`, try-with-resources, serta membungkus `SQLException` ke `DataAksesException`). Berkas yang dikerjakan meliputi `JdbcAsetDAO.java`, `JdbcPeminjamanDAO.java`, `DaoAsumsiTest.java`, tambahan entri `A-05` dan `A-06` di `docs/asumsi.md`, `catatan/minggu-11.md`, dan pembaruan `minggu-aktif.txt` ke `11`.

## 2. Desain
- **`JdbcAsetDAO` (implementasi `AsetDAO`):** melayani `simpan`, `cariByKode`, `semua`, `perbarui`, dan `hapus` pada satu tabel `aset` sesuai `sql/schema.sql` bawaan (*single-table inheritance*). Kolom `jenis` menentukan subclass (`RUANG`, `LAPTOP`, `ALAT_LAB`), sedangkan kolom milik jenis lain diisi `NULL` memakai `PreparedStatement.setNull`. Saat membaca baris dari `ResultSet`, helper `petakanBaris` membangun objek lewat `AsetFactory.buat` lalu menyetel `status` dan `kondisi` dengan setter karena konstruktor model selalu mengawalinya dengan `TERSEDIA` dan `BAIK`. Kode ganda (SQLState `23505`) dan semua `SQLException` dibungkus menjadi `DataAksesException`.
- **`JdbcPeminjamanDAO` (implementasi `PeminjamanDAO`):** menerima `Supplier<Connection>` dan `AsetDAO` lewat konstruktor. Pada `simpan`, aset dicek lebih dulu lewat `asetDao.cariByKode` (lempar `DataAksesException` bila belum ada), lalu peminjam disisipkan memakai `INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING` sebelum `INSERT` ke `peminjaman`. Pada `cariById`, data peminjam diambil lewat `JOIN` dengan tabel `peminjam`, koneksi ditutup lebih dulu, baru aset dimuat lewat `asetDao.cariByKode` dan status dikembalikan via `setStatusDariPenyimpanan`.
- **`DaoAsumsiTest` (3 tes):** menguji penyimpanan dan pembacaan `AlatLab` dalam satu tabel, penyimpanan peminjaman dengan peminjam baru otomatis tersimpan, serta penolakan peminjaman bila aset belum ada di database.

## 3. Hasil
- Berdasarkan catatan pengujian lokal di `catatan/minggu-11.md` setelah Docker Desktop dan container PostgreSQL 16 dijalankan dari `docker-compose.yml` (dengan `DB_URL`, `DB_USER`, dan `DB_PASSWORD` dimuat dari `.env`), perintah `.\scripts\uji.ps1 -Minggu 11` meluluskan seluruh 13 tes DAO (10 tes `Minggu11DaoTest` dan 3 tes `DaoAsumsiTest`) tanpa ada yang di-skip, selain 77 tes minggu 1 sampai 10 yang tetap hijau.
- Tautan commit:
  - Implementasi utama: [768067ba23e0924fee1de7dda4f6dcd982fb729a](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/768067ba23e0924fee1de7dda4f6dcd982fb729a) (`Minggu 11: Persistensi Data: DAO dan JDBC`, 17 Desember 2026).
  - Perbaikan catatan: [89b9ec1e1fd24cb59f9c127d2361a7d9a012d54e](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/89b9ec1e1fd24cb59f9c127d2361a7d9a012d54e) (`Minggu 11: Persistensi Data: DAO dan JDBC (Memperbaiki Catatan)`, 18 Desember 2026).
- Tangkapan layar tes / CI hijau di GitHub: **[TEMPEL SCREENSHOT HASIL TES / CI COMMIT `768067b` / `89b9ec1`]**.

## 4. Keputusan dan asumsi
Keputusan minggu 11 dicatat di `docs/asumsi.md`:
- `A-05`: pemetaan hierarki `Aset` ke satu tabel `aset` bawaan tanpa mengubah `sql/schema.sql`, karena jenis aset hanya tiga dengan atribut khusus sedikit sehingga query tetap sederhana tanpa `JOIN` dan cocok dengan pembersihan tabel di `Minggu11DaoTest`.
- `A-06`: penanganan peminjam di `JdbcPeminjamanDAO` memakai `INSERT ... ON CONFLICT (id) DO NOTHING` saat `simpan` (karena belum ada `PeminjamDAO` khusus dan `seed.sql` hanya mengisi `P-01`), serta `JOIN` dengan tabel `peminjam` saat `cariById`.

## 5. Kendala dan solusi
1. **Penanganan kolom nullable khusus tiap jenis aset.** Kolom `kapasitas` bertipe `INTEGER` dan bisa `NULL` untuk laptop maupun alat lab. Solusinya, `setNull` dipanggil eksplisit dengan `Types.INTEGER` saat `INSERT`, dan saat membaca baris `RUANG` dilakukan pengecekan `rs.wasNull()` sebelum dikirim ke `AsetFactory.buat`.
2. **Menghindari penahanan dua koneksi DB bersamaan di `cariById`.** Memanggil `asetDao.cariByKode` langsung di dalam blok `ResultSet` akan membuka koneksi kedua selagi koneksi pertama masih terbuka. Solusinya, seluruh kolom hasil query disimpan dulu ke variabel lokal, blok try-with-resources koneksi pertama ditutup, baru `asetDao.cariByKode` dipanggil.
3. **Lingkungan lokal awalnya belum terpasang Docker maupun PostgreSQL.** Saat percobaan pertama, 13 tes DAO di-skip karena `DB_URL` belum diatur sehingga verifikasi awal baru memastikan kompilasi dan 77 tes minggu 1-10 hijau. Setelah memasang Docker Desktop, menyiapkan `.env`, dan menjalankan `docker compose up -d`, `schema.sql` dan `seed.sql` otomatis dijalankan PostgreSQL 16 sehingga ke-13 tes DAO berhasil dijalankan dan lulus.

## 6. Refleksi
Kalau mengulang, saya akan menyiapkan Docker Desktop sejak sebelum minggu 11 dimulai dan langsung memisahkan class mapper atau `PeminjamDAO` bila diperlukan agar `JdbcPeminjamanDAO.simpan` tidak perlu sekaligus menyisipkan data ke tabel `peminjam`.
