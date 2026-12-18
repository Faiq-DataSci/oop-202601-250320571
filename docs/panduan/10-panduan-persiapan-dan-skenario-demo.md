# 10. Panduan Persiapan dan Skenario Demo

Bab ini dirancang agar aplikasi **Aset-Pinjam** Anda **benar-benar siap didemokan** tanpa panik — baik untuk **rekaman video demo 5 menit** maupun **demo langsung / verifikasi lisan di depan dosen**.

> **Penegasan:** Demo dilakukan secara **individu** menggunakan repositori `oop-202601-<nim>` milik Anda sendiri, dengan data dan angka perhitungan denda/kuota/batas durasi yang sesuai **Varian NIM** Anda.

---

## 1. Checklist Kesiapan Pra-Demo (H-1 dan 15 Menit Sebelum Demo)

### H-1: Uji Keadaan Bersih dari Nol
1. Lakukan uji coba di folder clone baru (atau setelah `docker compose down -v`):
   - Salin `.env.example` menjadi `.env`, isi `DB_PASSWORD`.
   - Jalankan `docker compose up --build`.
   - Pastikan kedua service (`db` dan `api`) naik tanpa error manual apa pun.
2. Pastikan `core/src/main/resources/mahasiswa.properties` sudah berisi **NIM dan nama asli Anda**.
3. Pastikan seluruh tes lulus (`.\scripts\uji.ps1` atau `bash scripts/uji.sh`), perubahan terakhir sudah di-commit dan di-`push`, serta tab **Actions** di GitHub menunjukkan **centang hijau**.

### 15 Menit Sebelum Demo / Merekam
1. **Pastikan Docker Desktop berjalan** (*Engine running*) dan port `5432` maupun `8080` tidak bentrok dengan proses lain.
2. **Pre-cache build Docker agar demo tidak habis menunggu kompilasi Maven:**
   ```powershell
   docker compose build
   ```
   Setelah image ter-build sekali, saat kamera merekam atau dosen melihat Anda menjalankan `docker compose down -v` lalu `docker compose up`, container akan langsung menyala dalam hitungan detik.
3. **Siapkan layar bersih dan aman:**
   - Pastikan `git status` bersih (*nothing to commit, working tree clean*).
   - **Jangan** membuka berkas `.env` di layar rekaman agar kata sandi lokal Anda tidak terekam.
   - Perbesar ukuran huruf terminal dan zoom browser (`125%`–`150%`) agar JSON, status HTTP, dan log terbaca jelas.
   - Siapkan tab browser ke `http://localhost:8080/swagger-ui.html` dan jendela notepad berisi JSON contoh siap salin.

---

## 2. Paket Payload JSON dan Smoke Test Cepat (Kontrak Pasti)

Payload di bawah mengikuti kontrak resmi `AsetRequest` untuk `POST /api/aset`. Simpan di catatan lokal agar Anda tidak salah ketik saat demo.

### A. Payload Aset Valid (3 Jenis)

**1) Ruang (`RUANG`):**
```json
{
  "jenis": "RUANG",
  "kode": "R-DEMO-1",
  "nama": "Aula Seminar Utama",
  "kapasitas": 80
}
```

**2) Laptop (`LAPTOP`):**
```json
{
  "jenis": "LAPTOP",
  "kode": "L-DEMO-1",
  "nama": "Laptop Praktikum A",
  "spesifikasi": "Core i7 / 16GB RAM",
  "nomorInventaris": "INV-2026-001"
}
```

**3) Alat Lab (`ALAT_LAB`):**
```json
{
  "jenis": "ALAT_LAB",
  "kode": "A-DEMO-1",
  "nama": "Osiloskop Digital",
  "laboratorium": "Lab Elektronika",
  "tingkatRisiko": "SEDANG"
}
```

### B. Payload Kasus Negatif (Untuk Menunjukkan Validasi & `KesalahanApi`)

**1) Validasi input gagal (`400 Bad Request` dengan field `kesalahan`):**
```json
{
  "jenis": "RUANG",
  "kode": "",
  "nama": "",
  "kapasitas": 10
}
```

**2) Aturan domain dilanggar (`400 Bad Request` dengan `pesan`):**
```json
{
  "jenis": "RUANG",
  "kode": "R-NEG",
  "nama": "Ruang Salah",
  "kapasitas": -5
}
```

**3) Kode ganda (`409 Conflict`):** kirim ulang JSON `R-DEMO-1` untuk kedua kalinya.

### C. Smoke Test Cepat Sebelum Demo (10 Detik)

Setelah `docker compose up` berjalan, jalankan perintah ini untuk memastikan seluruh kontrak inti API merespons normal sebelum Anda mulai merekam atau presentasi.

**Windows PowerShell:**
```powershell
# 1. Cek OpenAPI & Swagger siap
(Invoke-WebRequest http://localhost:8080/v3/api-docs -UseBasicParsing).StatusCode

# 2. Tambah 2 aset (Ruang & Laptop)
Invoke-RestMethod -Uri http://localhost:8080/api/aset -Method Post -ContentType "application/json" -Body '{"jenis":"RUANG","kode":"R-SMOKE-1","nama":"Ruang Smoke","kapasitas":30}'
Invoke-RestMethod -Uri http://localhost:8080/api/aset -Method Post -ContentType "application/json" -Body '{"jenis":"LAPTOP","kode":"L-SMOKE-1","nama":"Laptop Smoke","spesifikasi":"i5/16GB","nomorInventaris":"INV-S1"}'

# 3. Cek daftar aset dan laporan stream
Invoke-RestMethod -Uri http://localhost:8080/api/aset -Method Get
Invoke-RestMethod -Uri http://localhost:8080/api/laporan/aset-per-jenis -Method Get

# 4. Bersihkan data smoke agar DB bersih lagi sebelum demo dimulai (opsional: docker compose down -v)
Invoke-RestMethod -Uri http://localhost:8080/api/aset/R-SMOKE-1 -Method Delete
Invoke-RestMethod -Uri http://localhost:8080/api/aset/L-SMOKE-1 -Method Delete
```

**Git Bash / macOS / Linux:**
```bash
curl -s -o /dev/null -w "OpenAPI HTTP: %{http_code}\n" http://localhost:8080/v3/api-docs
curl -i -s -X POST http://localhost:8080/api/aset -H "Content-Type: application/json" -d '{"jenis":"RUANG","kode":"R-SMOKE-1","nama":"Ruang Smoke","kapasitas":30}'
curl -i -s -X POST http://localhost:8080/api/aset -H "Content-Type: application/json" -d '{"jenis":"LAPTOP","kode":"L-SMOKE-1","nama":"Laptop Smoke","spesifikasi":"i5/16GB","nomorInventaris":"INV-S1"}'
curl -s http://localhost:8080/api/aset
curl -s http://localhost:8080/api/laporan/aset-per-jenis
curl -s -X DELETE http://localhost:8080/api/aset/R-SMOKE-1
curl -s -X DELETE http://localhost:8080/api/aset/L-SMOKE-1
```

---

## 3. Naskah Alur Demo Lengkap (Video 5 Menit & Demo Langsung)

Ikuti 5 babak ini agar seluruh aspek penilaian pada rubrik demo (start dari nol, persistensi database, aturan bisnis, denda varian, dan laporan) tampil lengkap dan terukur.

### Babak 1 (0:00 – 1:00) — Bukti Repo, CI Hijau, dan Start dari Nol
1. Tunjukkan halaman repo `oop-202601-<nim>` di GitHub -> klik tab **Actions** untuk memperlihatkan workflow **CI hijau** pada commit terbaru.
2. Buka terminal di folder proyek, lalu jalankan dari keadaan bersih:
   ```powershell
   docker compose down -v
   docker compose up
   ```
   *(Atau jalankan `docker compose up -d` jika Anda ingin terminal tetap bebas untuk cek `psql` dan `docker compose logs api`.)*
3. Tunjukkan bahwa PostgreSQL menjadi `healthy` dan Spring Boot menampilkan `Started AsetPinjamApplication` dengan profil `jdbc`.

### Babak 2 (1:00 – 2:00) — CRUD Aset, Validasi, dan Bukti Persistensi PostgreSQL
1. Buka `http://localhost:8080/swagger-ui.html`.
2. Jalankan `POST /api/aset` untuk membuat `R-DEMO-1` (`RUANG`) dan `L-DEMO-1` (`LAPTOP`) -> tunjukkan respons `201 Created`.
3. Jalankan skenario gagal: kirim kode kosong (`400` dengan map `kesalahan`) dan kirim ulang `R-DEMO-1` (`409` dengan `KesalahanApi`).
4. **Buktikan data benar-benar tersimpan di PostgreSQL (bukan di memori):**
   - Jalankan di terminal kedua:
     ```powershell
     docker compose exec db psql -U asetpinjam -d asetpinjam -c "SELECT kode, nama, jenis, status FROM aset;"
     ```
   - Atau restart service `api` (`docker compose restart api`) lalu panggil `GET /api/aset` dan tunjukkan data `R-DEMO-1` & `L-DEMO-1` tetap ada.

### Babak 3 (2:00 – 3:30) — Siklus Peminjaman dan Penolakan Aturan Bisnis (FR-2 s.d. FR-5)
Karena bentuk endpoint peminjaman adalah keputusan arsitektur Anda sendiri, sesuaikan path dan nama field JSON di Swagger UI Anda dengan skenario berikut (gunakan peminjam `P-01` yang sudah tersedia dari `sql/seed.sql`, atau buat peminjam baru jika Anda menyediakan endpointnya):

1. **Ajukan peminjaman sah (`DIAJUKAN`):**
   - Ajukan `R-DEMO-1` untuk `P-01` dengan durasi di bawah `Varian.aktif().batasDurasiJam` (misal `09:00`–`11:00`, durasi 2 jam).
   - Catat ID peminjaman yang dikembalikan (misal `PJ-DEMO-1`).
2. **Tunjukkan validasi penolakan aturan bisnis (pilih minimal 2):**
   - **Bentrok jadwal:** Ajukan `R-DEMO-1` lagi pada jam yang tumpang tindih (`10:00`–`12:00`) -> tunjukkan API menolak (`PeminjamanBentrokException` -> HTTP `400`/`409` berbentuk `KesalahanApi`).
   - **Batas durasi ruang (`Varian`):** Ajukan `R-DEMO-1` dengan durasi melebihi `batasDurasiJam` milik NIM Anda -> tunjukkan penolakan.
   - **Kuota laptop (`Varian`):** Ajukan laptop melebihi `kuotaLaptop` milik NIM Anda -> tunjukkan `KuotaHabisException`.
3. **Setujui dan Serah Terima (`DISETUJUI` -> `DIPINJAM`):**
   - Panggil endpoint **setujui** untuk `PJ-DEMO-1` -> status berubah menjadi `DISETUJUI`.
   - Panggil endpoint **pinjam / serah terima** -> status berubah menjadi `DIPINJAM`.
   - *(Nilai tambah singkat)*: tunjukkan bahwa mencoba menyetujui ulang atau mengembalikan yang masih `DIAJUKAN` ditolak oleh `StatusTidakSahException`.

### Babak 4 (3:30 – 4:30) — Pengembalian dan Verifikasi Perhitungan Denda (FR-6)
1. Panggil endpoint **kembalikan** untuk `PJ-DEMO-1` (atau peminjaman lain yang disimulasikan terlambat, misalnya **3 hari terlambat**) dengan kondisi aset `BAIK` (atau `RUSAK_RINGAN`).
2. Sebutkan angka **digit terakhir NIM** Anda dan tunjukkan bahwa hasil denda di respons API cocok dengan rumus varian Anda:
   - Untuk `RUANG` (1x), `LAPTOP` (2x), `ALAT_LAB` (4x) x `hariTerlambat` x `Varian.aktif().dendaPerHari`.
   - Jika endpoint Anda mendukung pemilihan strategi (`DendaFlat` vs `DendaProgresif`), tunjukkan perbandingannya secara singkat.

### Babak 5 (4:30 – 5:00) — Laporan, OpenAPI, dan Penutup (FR-7)
1. Jalankan `GET /api/laporan/aset-per-jenis` -> tunjukkan jumlah per jenis yang dihitung memakai Java Stream.
2. Jalankan endpoint **laporan peminjaman per periode** (FR-7) sesuai desain Anda.
3. Tunjukkan sekilas `/v3/api-docs` dan tutup dengan ringkasan singkat status FR-1 sampai FR-7.

---

## 4. Navigasi Cepat Saat Demo Langsung & Verifikasi Lisan

Saat dosen meminta Anda membuka kode dan menjelaskan arsitektur secara langsung, siapkan 5 lokasi ini agar mudah dibuka dengan cepat di IDE:

| Pertanyaan Dosen | File yang Langsung Dibuka | Hal yang Ditunjukkan |
|---|---|---|
| Di mana bukti tidak ada SQL/logika di controller? | `AsetController.java` dan Controller Peminjaman | Hanya ada anotasi `@RestController`, `@Valid`, dan pemanggilan `Service`. |
| Di mana validasi bentrok, kuota, dan durasi? | `Service` peminjaman & `JadwalPeminjaman.java` | Orkestrasi pengecekan `bentrok`, `kuotaLaptop`, `batasDurasiJam`, dan lemparan exception domain. |
| Bagaimana JDBC menyambung ke `core`? | `JdbcAsetRepository.java`, `JdbcAsetDAO.java`, `JdbcPeminjamanDAO.java` | Delegasi `AsetRepository` -> `JdbcAsetDAO`, `PreparedStatement`, `try-with-resources`, `AsetFactory`. |
| Bagaimana Strategy & Factory dipakai? | `LayananDenda.java`, `AturanDenda.java`, `AsetFactory.java` | `AturanDenda` disuntik lewat konstruktor; pembuatan aset lewat satu pintu `AsetFactory.buat`. |
| Di mana bukti keputusan aturan ambigu? | `docs/asumsi.md` dan folder `core/src/test/.../mahasiswa/` | Tunjukkan entri `A-01` s.d. `A-07` beserta kelas unit test pasangannya. |

---

## 5. Rencana Darurat (Plan B) Jika Terjadi Masalah Saat Demo

- **Port `8080` atau `5432` bentrok mendadak:** Cek cepat proses yang memakai port di PowerShell:
  ```powershell
  Get-NetTCPConnection -LocalPort 8080,5432 -ErrorAction SilentlyContinue | Select-Object LocalPort, OwningProcess
  ```
  Matikan service PostgreSQL lokal atau proses Java lama sebelum menjalankan ulang `docker compose up`.
- **Database masih berisi data uji lama yang menyebabkan bentrok:** Jalankan `docker compose down -v` lalu `docker compose up` untuk mengembalikan database persis ke kondisi awal `schema.sql` + `seed.sql`.
- **Container `api` gagal konek ke `db`:** Periksa `DB_URL` pada `docker-compose.yml` (harus `db:5432`, bukan `localhost:5432`) dan pastikan `healthcheck` PostgreSQL aktif.

---

**Navigasi:** [Sebelumnya: 09. Troubleshooting & Checklist](09-troubleshooting-dan-checklist.md) | [Daftar Isi](README.md)
