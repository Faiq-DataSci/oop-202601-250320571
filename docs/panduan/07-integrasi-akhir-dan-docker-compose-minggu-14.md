# 07. Integrasi Akhir dan Docker Compose (Minggu 14)

**Rujukan resmi:** [docs/minggu-14.md](../minggu-14.md) dan [docs/aturan-bisnis.md](../aturan-bisnis.md)

> **Penegasan:** Minggu 14 (Integrasi Terpadu) adalah **tugas akhir individu**, bukan proyek kelompok. Di luar kontrak yang sudah disediakan dosen, seluruh arsitektur endpoint peminjaman, implementasi repository JDBC, `Dockerfile`, `docker-compose.yml`, serta keputusan aturan ambigu adalah rancangan Anda sendiri.

Pada tahap ini Anda menyambungkan seluruh lapisan yang dibangun dari Minggu 1 sampai Minggu 13 agar aplikasi dapat dijalankan dari nol hanya dengan satu perintah: `docker compose up`.

```text
Klien / Swagger UI
       │ HTTP + JSON
       ▼
Controller (api)   <-- Dilarang ada SQL atau aturan bisnis di sini
       │ DTO / Domain
       ▼
Service (api)      <-- Orkestrasi aturan bisnis, bentrok, kuota, durasi, AturanDenda
       │
       ▼
Repository (api)   <-- Menghubungkan Service ke DAO
       │
       ▼
DAO (core)         <-- Satu-satunya tempat SQL & PreparedStatement
       │ JDBC
       ▼
PostgreSQL 16 (db)
```

---

## Langkah 1 — Menyambungkan `AsetRepository` ke JDBC Tanpa Merusak Tes Lama

Pada Minggu 12–13, `AsetService` memakai `InMemoryAsetRepository`. Di Minggu 14 Anda membuat implementasi baru `AsetRepository` (misalnya `JdbcAsetRepository`) yang membungkus `JdbcAsetDAO` dari modul `core`.

1. Buat kelas `JdbcAsetRepository` di paket `id.ac.upb.asetpinjam.api.aset` yang mengimplementasikan `AsetRepository`.
2. Di dalamnya, bungkus `JdbcAsetDAO` dengan `Koneksi::baru` sebagai `Supplier<Connection>`.
3. `AsetService` dan `AsetController` **tidak perlu diubah kontraknya**, karena keduanya bergantung pada interface `AsetRepository`, bukan kelas konkretnya (prinsip *Dependency Inversion*).

### Jebakan Kritis: Bentrok Bean & Tes Minggu 12–13

Ada dua masalah yang hampir pasti muncul jika Anda sekadar memberi anotasi `@Repository` pada `JdbcAsetRepository`:
1. **`NoUniqueBeanDefinitionException`:** Spring menemukan dua bean `AsetRepository` (`InMemoryAsetRepository` dan `JdbcAsetRepository`) dan gagal start.
2. **Tes Minggu 12–13 gagal:** [`Minggu12AsetApiTest`](../../api/src/test/java/id/ac/upb/asetpinjam/api/Minggu12AsetApiTest.java) dan [`Minggu13LanjutanApiTest`](../../api/src/test/java/id/ac/upb/asetpinjam/api/Minggu13LanjutanApiTest.java) memakai `@SpringBootTest` + `@DirtiesContext` dengan asumsi penyimpanan memori kosong di setiap tes (dan tidak membersihkan tabel database antar metode tes).

**Pola solusi yang bersih:**
- Pasang **`@Profile("jdbc")`** dan **`@Primary`** pada `JdbcAsetRepository`.
  - Saat tes Minggu 12–13 berjalan (profil default), hanya `InMemoryAsetRepository` yang aktif sehingga tes lama tetap **100% hijau**.
  - Saat aplikasi dijalankan dengan profil `jdbc` (baik di `docker-compose.yml` lewat `SPRING_PROFILES_ACTIVE=jdbc` maupun saat run lokal `mvn -pl api spring-boot:run "-Dspring-boot.run.profiles=jdbc"`), `JdbcAsetRepository` aktif dan otomatis diprioritaskan (`@Primary`) di atas `InMemoryAsetRepository`, tanpa menyentuh kelas `InMemoryAsetRepository` yang bertanda `DISEDIAKAN dosen`.
- Jika Anda juga menangani `DataAksesException` dari DAO di `GlobalExceptionHandler` (misalnya duplikat kode menjadi HTTP `409` atau kegagalan DB menjadi `500`/`503`), pastikan bentuk responsnya tetap memakai `KesalahanApi`.
- Jangan lupa menulis tes terpisah untuk jalur JDBC (atau uji end-to-end nyata lewat Docker Compose).

---

## Langkah 2 — Merancang Fitur & Endpoint Peminjaman (FR-2 s.d. FR-6)

Selain CRUD aset (`FR-1`) dan laporan (`FR-7`), sistem Anda harus melayani alur hidup peminjaman lengkap memakai `JadwalPeminjaman`, `PeminjamanDAO`, dan `AturanDenda`:

| Tindakan | Perpindahan Status | Validasi & Aturan yang Harus Dijalankan di Service |
|---|---|---|
| **Ajukan** | (baru) -> `DIAJUKAN` | Pastikan aset ada dan `bisaDipinjam()`; validasi peminjam ada; cek bentrok jadwal; cek kuota laptop (`Varian.aktif().kuotaLaptop`); cek **batas durasi ruang** (`Varian.aktif().batasDurasiJam` untuk jenis `RUANG`) |
| **Setujui / Tolak** | `DIAJUKAN` -> `DISETUJUI` / `DITOLAK` | Cek kuota laptop lagi saat disetujui bila kebijakan Anda menghitung kuota pada `DISETUJUI`; perbarui status lewat `Peminjaman.ubahStatus` lalu simpan ke `PeminjamanDAO` |
| **Pinjam (Serah Terima)** | `DISETUJUI` -> `DIPINJAM` | Pastikan aset masih `TERSEDIA` dan tidak `RUSAK_BERAT`; ubah status peminjaman dan pertimbangkan pembaruan status aset |
| **Kembalikan** | `DIPINJAM` / `TERLAMBAT` -> `DIKEMBALIKAN` | Catat kondisi aset saat kembali; hitung hari keterlambatan & denda memakai `LayananDenda` + `AturanDenda` (`DendaFlat` atau `DendaProgresif` sesuai keputusan/opsi); kembalikan status aset menjadi `TERSEDIA` (atau `RUSAK` jika rusak berat) |

### Aturan Lapisan yang Diperiksa Penilai
- **Controller:** hanya parsing JSON/path parameter, memanggil `@Valid`, memanggil `Service`, dan mengembalikan DTO response (`ResponseEntity`). **Dilarang menulis query SQL atau logika bisnis di controller.**
- **Service:** satu-satunya tempat orkestrasi validasi bentrok, kuota, batas durasi, perpindahan status, dan perhitungan denda.
- **DAO / Repository:** satu-satunya tempat SQL (`PreparedStatement`). Jika Anda menambah method di `JdbcPeminjamanDAO` (misalnya `semua()` atau `perAset()` untuk memuat jadwal dari PostgreSQL ke `JadwalPeminjaman`) atau menambah kolom di `sql/schema.sql` (misalnya `denda`, `tanggal_kembali`), catat perubahannya di `docs/asumsi.md`.

### Pemenuhan Kebutuhan Fungsional (FR-1 s.d. FR-7)
Periksa status ketujuh FR berikut:
- **FR-1:** Kelola aset (tambah, ubah, hapus, cari) — tambahkan endpoint `PUT`/`PATCH` ubah atau parameter cari jika belum ada di Minggu 12.
- **FR-2:** Ajukan peminjaman.
- **FR-3:** Validasi pengajuan: bentrok, kuota laptop, batas durasi ruang (`Varian.aktif().batasDurasiJam`).
- **FR-4:** Persetujuan sesuai jenis aset.
- **FR-5:** Serah terima (`pinjam`) dan pengembalian (`kembalikan`).
- **FR-6:** Hitung denda dengan aturan yang bisa diganti (**Strategy** `AturanDenda`).
- **FR-7:** Laporan per periode dan per jenis.

Jika ada bagian FR yang belum sempat terpenuhi 100%, **catat secara jujur beserta alasannya di laporan Minggu 14** — kejujuran teknis dinilai jauh lebih baik daripada klaim palsu.

---

## Langkah 3 — Menulis `Dockerfile` dan Memperluas `docker-compose.yml`

### A. `Dockerfile` untuk Modul `api`
Letakkan `Dockerfile` di root repositori (sejajar dengan `pom.xml` utama) agar Docker dapat menyalin modul `core` dan `api` sekaligus. Gunakan pola **multi-stage build** agar image akhir ringan:

```dockerfile
# Tahap 1: Build aplikasi dengan Maven dan JDK 21
FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY core/pom.xml core/pom.xml
COPY api/pom.xml api/pom.xml
COPY core/src core/src
COPY api/src api/src
RUN mvn -pl api -am package -DskipTests

# Tahap 2: Jalankan JAR hanya dengan JRE 21
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/api/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

> Buat juga berkas `.dockerignore` di root berisi minimal `target/`, `.git/`, `.env`, dan `*.md` agar proses `COPY` lebih cepat dan `.env` tidak pernah masuk ke dalam image Docker.

### B. Memperluas `docker-compose.yml`
Perluas `docker-compose.yml` yang sudah ada agar menjalankan **dua service (`db` dan `api`)**:

```yaml
services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: asetpinjam
      POSTGRES_USER: ${DB_USER:-asetpinjam}
      POSTGRES_PASSWORD: ${DB_PASSWORD:?isi DB_PASSWORD di file .env}
    ports:
      - "5432:5432"
    volumes:
      - ./sql/schema.sql:/docker-entrypoint-initdb.d/01-schema.sql:ro
      - ./sql/seed.sql:/docker-entrypoint-initdb.d/02-seed.sql:ro
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER:-asetpinjam} -d asetpinjam"]
      interval: 5s
      timeout: 5s
      retries: 10

  api:
    build: .
    depends_on:
      db:
        condition: service_healthy
    environment:
      SPRING_PROFILES_ACTIVE: jdbc
      DB_URL: jdbc:postgresql://db:5432/asetpinjam
      DB_USER: ${DB_USER:-asetpinjam}
      DB_PASSWORD: ${DB_PASSWORD:?isi DB_PASSWORD di file .env}
    ports:
      - "8080:8080"
```

### Tiga Hal Krusial di `docker-compose.yml`
1. **Host database adalah `db`, bukan `localhost`!** Di dalam container `api`, `localhost` menunjuk ke container `api` itu sendiri, bukan ke PostgreSQL. Karena itu `DB_URL` di Compose wajib `jdbc:postgresql://db:5432/asetpinjam`.
2. **`healthcheck` + `condition: service_healthy`:** `depends_on: - db` saja hanya menunggu container `db` *mulai*, belum tentu PostgreSQL siap menerima koneksi. Dengan `healthcheck`, `api` baru menyala setelah `pg_isready` sukses.
3. **Kredensial tetap di `.env`:** Jangan menulis password langsung di `docker-compose.yml` maupun `Dockerfile`.

---

## Langkah 4 — Uji End-to-End dari Nol

Jalankan skenario bersih ini untuk membuktikan aturan pasti ("Sistem berjalan dari nol hanya dengan `docker compose up`"):

```powershell
# 1. Hentikan container & hapus volume lama untuk simulasi keadaan bersih dari nol
docker compose down -v

# 2. Bangun ulang image dan jalankan seluruh sistem
docker compose up --build
```

Setelah log menunjukkan PostgreSQL sehat dan `Started AsetPinjamApplication`:
1. Buka [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
2. Jalankan *smoke test* berurutan:
   - `POST /api/aset` -> buat satu `RUANG` dan satu `LAPTOP`.
   - `GET /api/aset` -> pastikan data tersimpan. Uji restart container `api` (`docker compose restart api`) dan pastikan data masih ada di PostgreSQL!
   - `POST` ajukan peminjaman (pakai `peminjamId: "P-01"` dari `seed.sql` jika belum membuat endpoint peminjam).
   - Uji kasus negatif: ajukan jadwal yang bentrok -> pastikan mendapat status HTTP error (`400`/`409`) dengan `KesalahanApi`, bukan `500`.
   - Setujui -> Pinjam -> Kembalikan (jika terlambat, periksa angka denda sesuai `Varian` NIM Anda).
   - Cek endpoint laporan (`GET /api/laporan/aset-per-jenis` dan laporan per periode).
3. **Uji di folder bersih:** Untuk memastikan tidak ada berkas atau langkah tersembunyi yang hanya ada di laptop Anda, lakukan `git clone` repo Anda ke folder sementara lain, salin `.env.example` -> `.env`, lalu jalankan `docker compose up --build`. Jika di folder baru langsung jalan, berarti sistem Anda benar-benar siap untuk demo dan penilaian!

---

## Langkah 5 — Tuntaskan `docs/asumsi.md`, UML, Laporan, dan Catatan

1. **Jawab 6–7 aturan ambigu di [docs/asumsi.md](../asumsi.md):**
   - Salin nomor 1 sampai 7 dari `docs/aturan-bisnis.md` ke `docs/asumsi.md` (`A-01` s.d. `A-07`).
   - Untuk setiap entri, isi: *Pertanyaan*, *Keputusan*, *Alasan*, *Dampak ke kode*, dan *Tes yang membuktikan*.
   - Pastikan setiap keputusan punya tes nyata di `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/`.
   - Tambahkan pula bagian `## Asumsi lain` untuk keputusan tambahan seperti rumus `DendaProgresif`, profil Spring `jdbc`, atau kolom SQL tambahan.
2. **Perbarui UML di `docs/uml/`:**
   - Sinkronkan Class Diagram dan Sequence Diagram dengan kode akhir (termasuk layer `api`, `AsetRepository`, `JdbcAsetRepository`, controller/service peminjaman, dan DAO).
3. **Laporan singkat Minggu 14:**
   - Gunakan template [docs/templates/laporan.md](../templates/laporan.md).
   - Wajib memuat **minimal 3 butir kendala nyata dan solusinya** serta status jujur pemenuhan FR-1 sampai FR-7.
4. **Isi `catatan/minggu-14.md` dan uji seluruh tes:**
   ```powershell
   .\scripts\uji.ps1 -Minggu 14
   ```
   Commit dengan format `minggu-14: ringkasan` dan pastikan CI di GitHub hijau.

---

**Navigasi:** [Sebelumnya: 06. Spring Boot & REST API](06-setting-spring-boot-dan-rest-api-minggu-12-13.md) | [Daftar Isi](README.md) | **Berikutnya:** [08. Ulasan Kode Sejawat, Dokumentasi, dan UAS (Minggu 15–16)](08-ulasan-kode-dokumentasi-dan-uas-minggu-15-16.md)
