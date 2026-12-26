# Laporan Singkat Minggu 14: Integrasi Individu

Nama / NIM: Faiq Atha Rulloh / `250320571`  
Varian NIM (digit akhir 1): denda dasar Rp 7.500/hari (Ruang 1x, Laptop 2x, Alat Lab 4x), batas durasi ruang 6 jam, dan kuota laptop aktif 2 unit.

## 1. Tujuan dan ruang lingkup

Di minggu 14 ini saya menyambungkan semua bagian proyek Aset-Pinjam yang dikerjakan sejak awal semester, mulai dari modul `core`, REST API di modul `api`, DAO JDBC, sampai database PostgreSQL, agar bisa dijalankan dari nol lewat perintah `docker compose up`. Selain integrasi database dan container, saya juga melengkapi alur peminjaman (FR-1 sampai FR-7), menjawab sisa aturan ambigu no. 2 sampai 6 di `docs/asumsi.md` lengkap dengan tesnya, lalu memperbarui diagram UML agar cocok dengan kode akhir.

## 2. Desain

Alur program tetap dibagi jadi lapisan Controller, Service, Repository, DAO, dan PostgreSQL. Semua urusan HTTP dan validasi format request ada di controller, aturan bisnis ditaruh di service dan modul `core`, sedangkan query SQL (`PreparedStatement`) cuma ada di kelas DAO.

Di modul `core`, saya menambahkan `hitungHariTerlambat(...)` di `LayananDenda` buat membulatkan keterlambatan parsial ke atas per 24 jam. Kelas `Peminjaman` saya tambah field `tanggalKembali`, `kondisiKembali`, dan `denda`, plus helper `apakahKondisiMemburuk(...)` dan `isPembatalanMendadak(...)`. Di `JadwalPeminjaman`, pengecekan batas durasi ruang 6 jam langsung ikut jalan di method `ajukan`, lalu ada `hitungLaptopAktif(...)` buat cek ulang kuota saat persetujuan dan `batalkanJikaAsetRusak(...)` untuk kasus aset rusak sebelum serah terima. Sementara itu `JdbcPeminjamanDAO` saya tambah method `semua()`, `cariByPeriode(...)`, dan `simpanPengembalian(...)` tanpa menyentuh interface `PeminjamanDAO` buatan dosen.

Di modul `api`, saya membuat `JdbcAsetRepository` yang membungkus `JdbcAsetDAO(Koneksi::baru)`. Kelas ini diberi `@Profile("jdbc")` dan `@Primary` supaya `InMemoryAsetRepository` tetap jalan waktu tes minggu 12 dan 13 dijalankan tanpa database. Karena interface `AsetRepository` dari dosen tidak punya method `perbarui`, saya pisah operasi update ke interface `AsetPembaruan`. Pola yang sama saya pakai di paket `api.peminjaman` (`PeminjamanRepository`, `InMemoryPeminjamanRepository`, `JdbcPeminjamanRepository`, `PeminjamanService`, `PeminjamanController`, `JenisDenda`, dan DTO). Untuk melengkapi FR-1, `AsetController` ditambah endpoint `PUT /api/aset/{kode}` dan filter `GET /api/aset?q=...&jenis=...` yang memakai `KatalogAset`. Untuk FR-7, `LaporanController` ditambah `GET /api/laporan/peminjaman?mulai=...&selesai=...` memakai Stream API. Semua error domain dan `DataAksesException` dirapikan di `GlobalExceptionHandler` supaya format responsnya selalu `KesalahanApi`.

Di sisi database dan Docker, tabel `peminjaman` pada `sql/schema.sql` ditambah tiga kolom baru: `tanggal_kembali`, `kondisi_kembali`, dan `denda BIGINT NOT NULL DEFAULT 0`. Build container memakai `Dockerfile` multi-stage (`maven:3-eclipse-temurin-21` lalu `eclipse-temurin:21-jre`) disertai `.dockerignore`. Pada `docker-compose.yml`, service `db` dilengkapi healthcheck `pg_isready`, dan service `api` baru menyala setelah database sehat dengan `SPRING_PROFILES_ACTIVE=jdbc` dan `DB_URL=jdbc:postgresql://db:5432/asetpinjam`. Diagram di `docs/uml/class-diagram.mmd`, `docs/uml/sequence-peminjaman.mmd`, dan `docs/uml/solid.md` juga sudah diperbarui mengikuti susunan akhir ini.

### Status pemenuhan FR-1 sampai FR-7

| Kode | Kebutuhan                               | Status    | Catatan                                                                                                                                                                       |
| ---- | --------------------------------------- | --------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| FR-1 | Kelola aset (tambah, ubah, hapus, cari) | Terpenuhi | `POST`, `GET` (filter opsional `q` dan `jenis`), `GET /{kode}`, `PUT /{kode}`, `DELETE /{kode}`                                                                               |
| FR-2 | Ajukan peminjaman                       | Terpenuhi | `POST /api/peminjaman`, `GET /api/peminjaman`, `GET /api/peminjaman/{id}`                                                                                                     |
| FR-3 | Validasi bentrok, kuota, batas durasi   | Terpenuhi | Bentrok dan batas ruang 6 jam dicek saat `ajukan`; kuota laptop 2 dicek saat `ajukan` dan `setujui` (teruji di tes otomatis; screenshot Swagger `PJ-Q3 -> 409` belum diambil) |
| FR-4 | Persetujuan sesuai jenis aset           | Terpenuhi | Peran penyetuju divalidasi lewat query param opsional `peran` (`ADMIN`/`PETUGAS`/`KEPALA_LAB`). Sistem belum memakai login/autentikasi karena di luar lingkup modul           |
| FR-5 | Serah terima dan pengembalian           | Terpenuhi | Endpoint `setujui`, `tolak`, `batalkan`, `pinjam`, dan `kembalikan` ikut memperbarui status dan kondisi aset                                                                  |
| FR-6 | Hitung denda (Strategy)                 | Terpenuhi | Pilihan `FLAT` dan `PROGRESIF` lewat `JenisDenda` dan `LayananDenda`                                                                                                          |
| FR-7 | Laporan per periode dan per jenis       | Terpenuhi | `GET /api/laporan/aset-per-jenis` dan `GET /api/laporan/peminjaman?mulai=...&selesai=...`                                                                                     |

## 3. Hasil

- **Docker Compose dari nol:** log lengkap tersimpan di [assets/minggu-14/04-bukti-docker/bukti docker.txt](assets/minggu-14/04-bukti-docker/bukti%20docker.txt). Perintah `docker compose down -v` lalu `docker compose up --build` sukses membangun image `oop-202601-250320571-api`. PostgreSQL 16 otomatis menjalankan `01-schema.sql` serta `02-seed.sql` sampai berstatus `Healthy`. Setelah itu container `api` menyala dengan profil `"jdbc"` (`Started AsetPinjamApplication in 2.266 seconds`). Saat dijalankan `docker compose restart api`, aplikasi hidup lagi dalam `2.377 seconds` dan data di PostgreSQL tetap aman.
- **Semua tes minggu 1 sampai 14 lulus (`.\scripts\uji.ps1 -Minggu 14`):** setelah variabel `DB_URL`, `DB_USER`, dan `DB_PASSWORD` dimuat dari `.env` ke sesi PowerShell (26 Desember 2026 pukul 14:27), seluruh **122 tes** lulus tanpa gagal maupun _skipped_:
  - Modul `core`: 97 tes lulus, 0 gagal, 0 error, 0 _skipped_ (termasuk `Minggu11DaoTest`: 10, `DaoAsumsiTest`: 3, `AturanAmbiguMinggu14Test`: 7).
  - Modul `api`: 25 tes lulus, 0 gagal, 0 error, 0 _skipped_ (termasuk `JdbcRepositoryTest`: 2, `PeminjamanApiTest`: 7, `Minggu12AsetApiTest`: 6, `Minggu13LanjutanApiTest`: 7, `HalamanTest`: 3).
- **Build JAR (`mvn -B -ntp -pl api -am package -DskipTests`):** sukses menghasilkan `api/target/asetpinjam-api-0.1.0.jar` (file asli dinamai ulang menjadi `.jar.original` sehingga wildcard `*.jar` di `Dockerfile` cuma menyalin satu JAR).
- **Tangkapan layar pengujian Swagger UI** (seluruh 35 file ada di `docs/laporan/assets/minggu-14/`, berikut cuplikan yang mewakili tiap fitur):

  FR-1 (daftar, ubah, dan filter aset):  
  ![Daftar aset tersimpan](assets/minggu-14/01-fr1-aset/05-get-aset-daftar-200.png)
  ![Ubah aset R-1](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/01-put-aset-R1-200.png)
  ![Filter aset laptop](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/02-get-aset-filter-laptop-200.png)

  FR-2 dan FR-3 (bentrok 409, durasi ruang lebih dari 6 jam ditolak 400, jadwal bersambung `A-01` diterima 201):  
  ![Bentrok ruang 409](assets/minggu-14/02-fr2-fr3-ajukan-dan-validasi/02-post-peminjaman-ruang-bentrok-PJ-R2-409.png)
  ![Durasi ruang melebihi 6 jam 400](assets/minggu-14/02-fr2-fr3-ajukan-dan-validasi/03-post-peminjaman-ruang-7jam-PJ-R3-400.png)
  ![Jadwal bersambung A-01 diterima 201](assets/minggu-14/02-fr2-fr3-ajukan-dan-validasi/04-post-peminjaman-ruang-bersambung-PJ-R4-201.png)

  FR-4 (persetujuan alat lab risiko `TINGGI` ditolak `PETUGAS` 400, diterima `KEPALA_LAB` 200):  
  ![Persetujuan alat lab tinggi ditolak petugas](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/09-post-setujui-PJ-A1-petugas-400.png)
  ![Persetujuan alat lab tinggi diterima kepala lab](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/10-post-setujui-PJ-A1-kepala-lab-200.png)

  FR-5, FR-6, `A-09`, `A-11`, dan `A-13` (denda `FLAT` telat 1 menit = Rp 15.000, `PROGRESIF` telat 15 hari = Rp 270.000 dengan `peminjamMenanggungBiaya: true`, batal `DIAJUKAN` 409, dan batal mendadak tanpa denda):  
  ![Pengembalian FLAT telat 1 menit](assets/minggu-14/03-fr5-fr6-alur-dan-denda/04-post-kembalikan-PJ-L2-TELAT-flat-1menit-15000-200.png)
  ![Pengembalian PROGRESIF telat 15 hari dan kondisi memburuk](assets/minggu-14/05-fr6-progresif-dan-a11/03-post-kembalikan-PJ-L1-progresif-15hari-270000-200.png)
  ![Pembatalan DIAJUKAN ditolak 409](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/11-post-batalkan-PJ-R4-diajukan-409.png)
  ![Pembatalan mendadak DISETUJUI tanpa denda](assets/minggu-14/07-opsional-fr1-fr3-fr4-a13/13-post-batalkan-PJ-R4-mendadak-200.png)

  FR-7 (laporan aset per jenis dan laporan peminjaman periode April 2026):  
  ![Laporan aset per jenis](assets/minggu-14/06-fr7-laporan/01-get-laporan-aset-per-jenis-200.png)
  ![Laporan peminjaman periode April 2026](assets/minggu-14/06-fr7-laporan/02-get-laporan-peminjaman-periode-200.png)

## 4. Keputusan dan asumsi

Semua tujuh aturan ambigu dari `docs/aturan-bisnis.md` dan keputusan teknis tambahan minggu 14 sudah dicatat di `docs/asumsi.md` lengkap dengan nama tes yang membuktikannya:

- No. 1 (`A-01`): jadwal bersambung (waktu selesai sama dengan waktu mulai) tidak dianggap bentrok.
- No. 2 (`A-09`): keterlambatan parsial dibulatkan ke atas per blok 24 jam penuh (telat 1 menit dihitung 1 hari, telat 25 jam dihitung 2 hari).
- No. 3 (`A-10`): satu peminjam boleh meminjam aset yang sama dua kali pada hari yang sama selama jadwalnya tidak bentrok.
- No. 4 (`A-11`): kalau kondisi aset saat kembali lebih buruk dan tidak ada saksi, biayanya ditanggung peminjam terakhir.
- No. 5 (`A-12`): pengajuan yang sudah `DISETUJUI` dibatalkan otomatis bila aset rusak sebelum serah terima.
- No. 6 (`A-13`): pembatalan kurang dari 1 jam sebelum mulai ditandai sebagai pembatalan mendadak tanpa denda uang; status `DIAJUKAN` tidak boleh langsung pindah ke `DIBATALKAN`.
- No. 7 (`A-03` dan `A-04`): status `DIAJUKAN` belum dihitung ke kuota laptop, sedangkan `DITOLAK` dan `DIBATALKAN` tidak lagi menahan jadwal.
- Keputusan tambahan: batas durasi ruang 6 jam ditaruh di `JadwalPeminjaman.ajukan` (`A-14`), lalu aturan profil `jdbc`, pemisahan `AsetPembaruan`, penambahan tiga kolom `sql/schema.sql`, filter laporan, pemetaan error API, dan aturan peran FR-4 dicatat di `A-15`.

## 5. Kendala dan solusi

1. **Bentrok bean repository dan risiko tes minggu 12-13 rusak.** `InMemoryAsetRepository` merupakan file bawaan dosen yang dipakai tes lama tanpa database, sehingga menambah implementasi JDBC dengan `@Repository` biasa langsung memicu `NoUniqueBeanDefinitionException`. Solusinya, saya memasang `@Profile("jdbc")` dan `@Primary` di `JdbcAsetRepository` serta `JdbcPeminjamanRepository`, lalu menambahkan `InMemoryPeminjamanRepository` untuk profil default.
2. **`AsetRepository` bawaan dosen tidak punya method `perbarui`.** Sementara itu `JdbcAsetDAO.simpan` hanya untuk `INSERT` dan menolak kode ganda. Supaya file dosen tetap utuh, saya membuat interface terpisah `AsetPembaruan` yang diimplementasikan `JdbcAsetRepository` dan dipanggil melalui `AsetService.simpanPerubahan(Aset)`.
3. **Bug kecil di `KatalogAset.cari` dan pengecekan aset rusak saat serah terima.** Memanggil `KatalogAset.cari(kata, null)` membuat hasil pencarian kosong karena membandingkan `aset.getJenis() == null`, jadi saat parameter `jenis` kosong saya arahkan ke overload `katalog.cari(kata)`. Di endpoint `pinjam`, kondisi `!aset.bisaDipinjam()` juga belum tentu berarti aset rusak karena bisa saja aset masih `DIPINJAM` sesi lain, sehingga pembatalan otomatis `DISETUJUI` dibatasi hanya saat `status == RUSAK` atau `kondisi == RUSAK_BERAT`.
4. **15 tes database sempat ter-skip di percobaan awal `.\scripts\uji.ps1 -Minggu 14`.** Waktu dijalankan pertama kali, meski container PostgreSQL sudah sehat, 13 tes `core` dan 2 tes `api` masih _skipped_ karena `DB_URL`, `DB_USER`, dan `DB_PASSWORD` belum dimuat ke sesi terminal PowerShell. Setelah ketiga variabel dimuat dari `.env` ke sesi terminal lalu skrip dijalankan ulang, seluruh 122 tes lulus tanpa satu pun yang _skipped_.
5. **Salah format tanggal dan melewatkan langkah `/pinjam` saat uji manual di Swagger.** Waktu mencoba pengembalian `PJ-L2 TELAT`, request sempat kena `400` karena penulisan jam tiga digit (`T010:01:00`), lalu sempat kena `409` karena statusnya masih `DISETUJUI` dan belum lewat `/pinjam`. Setelah format jam diperbaiki menjadi `T10:01:00` dan endpoint `/pinjam` dipanggil lebih dulu, validasi status dan perhitungan denda 1 hari (Rp 15.000) langsung berjalan sesuai harapan.

## 6. Refleksi

Kalau mengulang proyek ini dari awal, saya akan menyiapkan kolom pengembalian (`tanggal_kembali`, `kondisi_kembali`, `denda`) serta pemisahan method `perbarui` pada kontrak repository sejak minggu 11. Dengan begitu, saat masuk tahap integrasi di minggu 14 tidak perlu menambah adaptor baru atau mengubah skema tabel di tengah jalan.
