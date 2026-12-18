# 09. Kamus Troubleshooting dan Checklist Akhir

Gunakan bab ini jika Anda menemui kendala teknis di terminal, IDE, Docker, Spring Boot, atau GitHub Actions CI, lalu gunakan daftar periksa di bagian bawah sebelum pengumpulan akhir dan UAS.

---

## 1. Masalah Java dan Maven

| Gejala Error | Penyebab Umum | Solusi Konkret |
|---|---|---|
| `'java' is not recognized` atau `'mvn' is not recognized` | `JAVA_HOME` / `MAVEN_HOME` belum masuk ke `Path`, atau terminal belum dibuka ulang setelah edit Environment Variables | Pastikan `%JAVA_HOME%\bin` dan folder `bin` Maven ada di `Path`, lalu **tutup semua jendela terminal/IDE** dan buka ulang. |
| `invalid target release: 21` atau `UnsupportedClassVersionError` | `mvn -v` masih memakai JDK 8/11/17, bukan JDK 21 | Cek `mvn -v`. Pastikan `JAVA_HOME` menunjuk ke folder JDK 21 dan posisinya di `Path` berada di atas instalasi Java lain. Di IntelliJ cek **Project Structure -> Project SDK**. |
| Perubahan di modul `core` tidak terbaca saat menjalankan `mvn -pl api spring-boot:run` | `api` membaca JAR `core` dari cache `~/.m2` lokal yang masih versi lama | Jalankan `mvn -pl core install -DskipTests` terlebih dahulu sebelum `mvn -pl api spring-boot:run` (atau jalankan `AsetPinjamApplication` langsung dari IDE). |

---

## 2. Masalah PowerShell, Skrip Tes, dan Identitas

| Gejala Error | Penyebab Umum | Solusi Konkret |
|---|---|---|
| `uji.ps1 cannot be loaded because running scripts is disabled on this system` | Kebijakan `ExecutionPolicy` Windows membatasi skrip lokal | Jalankan: `powershell -ExecutionPolicy Bypass -File .\scripts\uji.ps1` |
| `IllegalStateException: Isi nim dan nama di core/src/main/resources/mahasiswa.properties` | `mahasiswa.properties` masih kosong | Isi `nim=...` (digit terakhir angka) dan `nama=...` di `core/src/main/resources/mahasiswa.properties`. |
| `Minggu01Test` lulus lokal tetapi angka tes `Varian` berbeda dengan teman | Digit terakhir NIM berbeda memang menghasilkan tarif, batas durasi, dan kuota yang berbeda | **Ini normal!** Jangan menyalin nilai ekspektasi milik teman yang digit terakhir NIM-nya berbeda. |

---

## 3. Masalah Docker, PostgreSQL, dan JDBC (Minggu 11 & 14)

| Gejala Error | Penyebab Umum | Solusi Konkret |
|---|---|---|
| `docker compose up` gagal: *error during connect / Docker daemon is not running* | Aplikasi Docker Desktop belum dinyalakan atau WSL 2 belum aktif | Buka **Docker Desktop**, tunggu sampai status **Engine running**. Di Windows, cek WSL via `wsl --status`. |
| `DB_PASSWORD: isi DB_PASSWORD di file .env` | Berkas `.env` belum dibuat di folder root proyek | Salin `.env.example` menjadi `.env` lalu isi `DB_PASSWORD`. |
| Port `5432` sudah dipakai (`Bind for 0.0.0.0:5432 failed`) | PostgreSQL bawaan Windows/lokal sudah berjalan di port `5432` | Hentikan sementara service PostgreSQL lokal lewat Windows **Services** (`postgresql-x64-...`), lalu jalankan ulang `docker compose up -d`. |
| `Minggu11DaoTest` menghasilkan `Tests run: 10, Skipped: 10` | Variabel lingkungan `DB_URL` belum diatur di terminal/IDE tempat Maven berjalan | Set `$env:DB_URL`, `$env:DB_USER`, `$env:DB_PASSWORD` di sesi PowerShell yang sama (lihat [Bab 05](05-setting-postgresql-docker-dan-jdbc-minggu-11.md)), lalu jalankan ulang tes. |
| Perubahan `sql/schema.sql` tidak muncul di tabel PostgreSQL | Volume database lama masih menyimpan skema sebelumnya | Jalankan `docker compose down -v` lalu `docker compose up -d` (peringatan: data uji di DB akan direset). |
| Di dalam container `api`, muncul `Connection to localhost:5432 refused` | `DB_URL` di `docker-compose.yml` masih memakai `localhost`, bukan nama service `db` | Ubah `DB_URL` pada service `api` di `docker-compose.yml` menjadi `jdbc:postgresql://db:5432/asetpinjam`. |
| Container `api` mati duluan dengan error koneksi DB saat `docker compose up` | `api` menyala sebelum PostgreSQL siap menerima koneksi | Tambahkan `healthcheck` (`pg_isready`) di service `db` dan gunakan `condition: service_healthy` pada `depends_on` di service `api`. |

---

## 4. Masalah Spring Boot dan Integrasi (Minggu 12–14)

| Gejala Error | Penyebab Umum | Solusi Konkret |
|---|---|---|
| `Web server failed to start. Port 8080 was already in use.` | Aplikasi Spring Boot sebelumnya masih berjalan atau aplikasi lain memakai port `8080` | Hentikan proses lama (`Ctrl+C` atau stop dari IDE / Task Manager), lalu jalankan ulang. |
| `NoUniqueBeanDefinitionException: expected single matching bean but found 2: inMemoryAsetRepository, jdbcAsetRepository` | Kedua implementasi `AsetRepository` sama-sama aktif di Spring context tanpa pemisah | Pasang `@Profile("jdbc")` dan `@Primary` pada `JdbcAsetRepository`, lalu aktifkan profil `jdbc` di `docker-compose.yml` (`SPRING_PROFILES_ACTIVE=jdbc`). |
| `Minggu12AsetApiTest` atau `Minggu13LanjutanApiTest` tiba-tiba gagal di Minggu 14 | `JdbcAsetRepository` aktif saat unit test berjalan tanpa pembersihan DB atau saat `DB_URL` tidak aktif | Pisahkan profil `jdbc` (untuk runtime Docker/integrasi) dan profil default in-memory untuk unit test controller/API. |
| Respons validasi `400` tidak memiliki field `kesalahan.kode` | Lupa menambahkan `@Valid` di parameter controller atau `@ExceptionHandler(MethodArgumentNotValidException.class)` di `GlobalExceptionHandler` | Pastikan `@Valid @RequestBody AsetRequest permintaan` terpasang di `AsetController` dan handler mengembalikan `KesalahanApi` dengan map `kesalahan`. |

---

## 5. Masalah Git dan GitHub Actions CI

| Gejala Error | Penyebab Umum | Solusi Konkret |
|---|---|---|
| Konflik saat `git merge upstream/main` | Berkas template dosen ikut diubah atau ada perbedaan di `minggu-aktif.txt` | Buka berkas yang berkonflik, pertahankan versi `upstream` untuk berkas tes/spesifikasi dosen (`DISEDIAKAN dosen`), pertahankan pekerjaan Anda untuk kode tugas, lalu `git add` dan `git commit`. |
| Berkas `.env` terlanjur masuk ke commit (`git add .`) | `.env` sempat di-commit sebelum `.gitignore` berlaku atau dipaksa `-f` | Keluarkan dari tracking Git tanpa menghapus file lokal: `git rm --cached .env`, commit, **ganti password** di `.env`, dan hindari menaruh password sensitif di riwayat Git publik. |
| Tes lulus di Windows tetapi merah di GitHub Actions (Linux) | Perbedaan huruf besar/kecil nama file (*case-sensitivity*) atau lupa commit berkas baru (mis. `docs/uml/` atau berkas di `mahasiswa/`) | Jalankan `git status` untuk memastikan semua berkas baru sudah di-`add` dan `commit`, serta periksa penamaan persis setiap path/berkas. |

---

## Checklist Akhir Sebelum Pengumpulan & UAS

### A. Aturan Pasti & Kebutuhan Fungsional
- [ ] **FR-1:** Kelola aset (tambah, ubah, hapus, cari) berjalan lewat API dan tersimpan di PostgreSQL.
- [ ] **FR-2 & FR-3:** Pengajuan peminjaman memvalidasi bentrok jadwal, kuota laptop (`Varian.aktif().kuotaLaptop`), dan batas durasi ruang (`Varian.aktif().batasDurasiJam`).
- [ ] **FR-4 & FR-5:** Alur status lengkap: `ajukan` (`DIAJUKAN`) -> `setujui` (`DISETUJUI`) -> `pinjam` (`DIPINJAM`) -> `kembalikan` (`DIKEMBALIKAN`), lengkap dengan pencatatan kondisi.
- [ ] **FR-6:** Perhitungan denda memakai interface `AturanDenda` dan `LayananDenda` (pola Strategy) + tarif `Varian.aktif().dendaPerHari`.
- [ ] **FR-7:** Laporan aset per jenis (`/api/laporan/aset-per-jenis` memakai Java Stream) dan laporan peminjaman per periode tersedia (atau dicatat jujur kekurangannya di laporan bila belum penuh).

### B. Arsitektur, Keamanan, dan Reproduksibilitas
- [ ] **Pekerjaan individu:** seluruh kode merupakan karya sendiri dan Anda mampu menjelaskan setiap baris saat verifikasi lisan.
- [ ] **Layering bersih:** tidak ada SQL dan tidak ada aturan bisnis di dalam `Controller`; seluruh query SQL memakai `PreparedStatement` di DAO.
- [ ] **Zero secret leak:** tidak ada file `.env` atau kata sandi database di commit GitHub.
- [ ] **Jalan dari nol:** `docker compose down -v` lalu `docker compose up --build` (setelah menyalin `.env.example` -> `.env`) menjalankan `db` dan `api` hingga siap diakses di `http://localhost:8080/swagger-ui.html`.

### C. Dokumen, Tes, dan CI
- [ ] Seluruh tes Minggu 1–13 tetap hijau di lokal dan di **GitHub Actions CI**.
- [ ] `docs/asumsi.md` menjawab 6–7 aturan ambigu dan setiap keputusannya memiliki unit test di `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/`.
- [ ] `docs/uml/` (Class Diagram, Sequence Diagram, `solid.md`) diperbarui sesuai kode akhir.
- [ ] Laporan singkat (`docs/templates/laporan.md`) memuat minimal **3 kendala dan solusi** serta status jujur FR-1 s.d. FR-7.
- [ ] `catatan/minggu-NN.md` terisi untuk setiap minggu termasuk bagian **Penggunaan AI**.
- [ ] Minggu 15: membuka PR di repo sendiri, mengulas 2 PR rekan sesuai `rubrik-ulasan.md`, melengkapi `README.md`, JavaDoc, dan OpenAPI.
- [ ] Minggu 16: video demo 5 menit diunggah ke Moodle bersama tautan repo, dan siap mengikuti **Change Request di lab tanpa AI** serta **Verifikasi Lisan**.

---

**Navigasi:** [Sebelumnya: 08. Ulasan Kode, Dokumentasi & UAS](08-ulasan-kode-dokumentasi-dan-uas-minggu-15-16.md) | [Daftar Isi](README.md) | **Berikutnya:** [10. Panduan Persiapan dan Skenario Demo](10-panduan-persiapan-dan-skenario-demo.md)
