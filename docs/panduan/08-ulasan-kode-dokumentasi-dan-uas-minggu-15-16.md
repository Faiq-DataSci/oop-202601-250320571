# 08. Ulasan Kode Sejawat, Dokumentasi, dan UAS (Minggu 15–16)

Dua minggu terakhir adalah tahap pematangan kualitas kode, dokumentasi, dan pembuktian penguasaan sistem secara individu.

---

## Bagian A — Minggu 15: Ulasan Kode Sejawat dan Dokumentasi

**Rujukan resmi:** [docs/minggu-15.md](../minggu-15.md) dan [docs/templates/rubrik-ulasan.md](../templates/rubrik-ulasan.md)

> **Catatan penting:** Mengulas kode rekan di Minggu 15 **bukan berarti tugas kelompok**. Setiap mahasiswa tetap memiliki dan dinilai pada repositorinya sendiri. Ulasan sejawat berfungsi melatih Anda membaca kode orang lain dan menerima masukan teknis untuk memperbaiki proyek Anda sendiri.

### 1. Membuka Pull Request di Repositori Anda Sendiri
1. Buat branch kerja dari posisi terbaru Anda (atau lakukan perbaikan dokumentasi/akhir di branch baru):
   ```powershell
   git checkout -b minggu-15-dokumentasi
   ```
2. Lakukan perbaikan dokumentasi (README, JavaDoc, OpenAPI), commit, lalu push branch tersebut:
   ```powershell
   git push -u origin minggu-15-dokumentasi
   ```
3. Buka repositori Anda di GitHub -> klik **Compare & pull request** -> targetkan ke branch `main` -> isi seluruh bagian template PR ([`.github/pull_request_template.md`](../../.github/pull_request_template.md)).

### 2. Mengulas Dua Pull Request Rekan
Dosen akan menentukan **dua PR rekan** yang harus Anda ulas. Berikan komentar di tab **Files changed** pada baris kode yang relevan mengikuti bobot [rubrik-ulasan.md](../templates/rubrik-ulasan.md):
- **Menemukan masalah nyata (35%)**
- **Ketepatan teknis (25%)**
- **Saran yang bisa ditindaklanjuti (20%)**
- **Bahasa dan sikap ilmiah (10%)**
- **Menanggapi ulasan yang diterima (10%)**

#### Empat Hal Wajib Diperiksa pada PR Rekan
1. **Kebocoran layer:** Apakah ada query SQL atau logika bisnis (cek bentrok/kuota/denda) yang terselip di dalam `Controller`?
2. **Aturan ambigu & tes:** Apakah `docs/asumsi.md` menjawab 6–7 aturan ambigu dan setiap keputusannya benar-benar dibuktikan oleh tes di `mahasiswa/`?
3. **Keamanan & kredensial:** Apakah ada file `.env`, password database, atau string SQL yang digabung dengan `+` (rawan SQL injection)?
4. **Kejujuran `catatan-ai`:** Apakah isi `catatan/minggu-NN.md` masuk akal dan selaras dengan kode di PR?

#### Contoh Komentar Ulasan yang Baik vs Lemah
- **Lemah (nilai rendah):** *"Sudah bagus kak, LGTM!"* atau tempelan daftar panjang salinan AI tanpa menunjuk baris nyata.
- **Baik:** *"Pada `PeminjamanController.java` baris 48, validasi bentrok jadwal masih ditulis langsung di controller. Sebaiknya pindahkan ke `PeminjamanService.ajukan(...)` agar lapisan controller bebas logika bisnis dan lebih mudah diuji unit test."*

### 3. Menanggapi Ulasan pada PR Anda
- Untuk saran yang tepat: perbaiki kodenya, commit perbaikan baru ke branch PR Anda, lalu balas komentar reviewer dengan menyertakan hash commit perbaikannya.
- Untuk saran yang Anda tolak (misalnya berbeda dengan asumsi Anda di `docs/asumsi.md`): balas dengan sopan, sebutkan alasannya secara teknis, dan rujuk entri asumsi atau tes yang sudah Anda buat.
- Setelah semua ulasan selesai ditanggapi dan CI hijau, lakukan merge PR ke `main` (jangan lupa buat `catatan/minggu-15.md` dan commit `minggu-15: ...`).

### 4. Checklist Dokumentasi Minggu 15
- **README utama:** pastikan orang lain (atau penilai) dapat menjalankan aplikasi Anda dari nol hanya dengan mengikuti langkah di `README.md` (termasuk cara salin `.env.example` ke `.env`, `docker compose up`, dan alamat Swagger UI).
- **JavaDoc:** tambahkan JavaDoc ringkas yang jelas (tujuan, parameter, return, exception yang dilempar) pada kelas dan metode publik penting di `core/` dan `api/`.
- **OpenAPI:** periksa tampilan `/swagger-ui.html` dan `/v3/api-docs`. Tambahkan anotasi ringkas seperti `@Operation(summary = "...")` bila perlu agar setiap endpoint peminjaman mudah dipahami.

---

## Bagian B — Minggu 16: Ujian Akhir Semester (UAS)

**Rujukan resmi:** [docs/minggu-16.md](../minggu-16.md)

UAS bernilai **20%** total mata kuliah, terdiri dari **Demo (10%)** dan **Change Request di Lab (10%)**, ditambah **Verifikasi Lisan**.

### 1. Panduan Video Demo 5 Menit (10%)
Anda merekam demo berdurasi **maksimal 5 menit**, mengunggahnya sesuai ketentuan Moodle, dan melampirkan tautan repositori Anda. Untuk naskah langkah demi langkah, paket payload JSON, dan skrip smoke test siap pakai sebelum merekam atau demo langsung, ikuti **[10. Panduan Persiapan dan Skenario Demo](10-panduan-persiapan-dan-skenario-demo.md)**.

#### Rencana Pembagian Waktu (Storyboard 5 Menit)
| Menit | Fokus Tampilan | Hal yang Wajib Ditunjukkan |
|---|---|---|
| **0:00 – 1:15** | Start dari Nol & CI | Tunjukkan commit terakhir & tab **Actions** CI hijau di GitHub, lalu di terminal jalankan `docker compose down -v` dilanjutkan `docker compose up --build` sampai log `Started AsetPinjamApplication` muncul. |
| **1:15 – 2:15** | CRUD Aset & Validasi | Buka `http://localhost:8080/swagger-ui.html`: buat aset `RUANG` dan `LAPTOP`, tampilkan daftar aset, dan tunjukkan contoh input tidak valid (`400` dengan `KesalahanApi`) atau kode ganda (`409`). |
| **2:15 – 3:45** | Alur Peminjaman & Aturan Bisnis | Ajukan peminjaman (`DIAJUKAN`), tunjukkan kasus **bentrok jadwal** ditolak, lalu setujui (`DISETUJUI`) dan lakukan serah terima (`DIPINJAM`). |
| **3:45 – 4:30** | Pengembalian & Denda | Kembalikan aset dengan simulasi keterlambatan (`DIKEMBALIKAN`), soroti perhitungan denda sesuai parameter **Varian NIM** Anda dan `AturanDenda`. |
| **4:30 – 5:00** | Laporan & Penutup | Tampilkan endpoint laporan (`/api/laporan/aset-per-jenis` & laporan periode), dan ringkas status akhir FR-1 s.d. FR-7. |

#### Tips Praktis Rekaman
- Siapkan dokumen JSON contoh di notepad sebelum merekam agar tidak habis waktu mengetik saat demo.
- Pastikan ukuran huruf terminal dan browser cukup besar agar mudah dibaca penilai.
- Jangan menampilkan isi `.env` atau kata sandi pribadi di layar rekaman.

### 2. Strategi Change Request di Lab Tanpa AI (10%)
Pada ujian lab, Anda diminta membuat satu perubahan aturan bisnis langsung pada kode tanpa bantuan AI (misalnya: menambah rumus `AturanDenda` baru, mengubah aturan batas durasi ruang, menambah jenis aset baru, atau menambah validasi pada peminjaman), lalu dinilai oleh tes tersembunyi.

**Cara latihan paling efektif sebelum UAS:**
1. Hafalkan peta lokasi komponen utama di proyek Anda sendiri:
   - Aturan denda -> `AturanDenda`, `DendaFlat`, `DendaProgresif`, `LayananDenda`
   - Parameter NIM -> `Varian.aktif()` (`dendaPerHari`, `batasDurasiJam`, `kuotaLaptop`)
   - Jadwal & bentrok -> `JadwalPeminjaman`
   - Pembuatan aset -> `AsetFactory` + subclass `Aset`
   - Validasi & HTTP error -> `AsetRequest` + `GlobalExceptionHandler`
2. Saat di lab, **baca spesifikasi perubahan sampai tuntas** sebelum mengetik, cek kelas mana saja yang terdampak, ubah bertahap, dan jalankan `mvn test` sesering mungkin setelah setiap perubahan.

### 3. Persiapan Verifikasi Lisan (3–5 Menit)
Dosen dapat memilih sampel mahasiswa (atau yang ditandai sistem) untuk wawancara singkat 3–5 menit mengenai kode di repo sendiri. Gagal menjelaskan kode sendiri menunda nilai demo.

Latih diri Anda menjawab pertanyaan-pertanyaan berikut dengan bahasa sendiri:
1. Mengapa `AsetService` bergantung pada interface `AsetRepository`, bukan langsung pada `JdbcAsetDAO`?
2. Bagaimana cara Anda memastikan tes Minggu 12–13 tetap hijau setelah menambahkan `JdbcAsetRepository` di Minggu 14?
3. Mengapa pada `docker-compose.yml` nilai `DB_URL` memakai host `db`, bukan `localhost`?
4. Mengapa di DAO wajib memakai `PreparedStatement` dan membungkus `SQLException` ke `DataAksesException`?
5. Bagaimana cara kerja pola **Strategy** pada `LayananDenda` dan **Factory** pada `AsetFactory` di proyek Anda?
6. Jelaskan salah satu keputusan Anda di `docs/asumsi.md` (`A-01` s.d. `A-07`) beserta unit test yang membuktikannya di folder `mahasiswa/`.
7. Mengapa di `Controller` tidak boleh ada SQL atau logika validasi bentrok/kuota?

---

**Navigasi:** [Sebelumnya: 07. Integrasi Akhir & Docker Compose](07-integrasi-akhir-dan-docker-compose-minggu-14.md) | [Daftar Isi](README.md) | **Berikutnya:** [09. Troubleshooting dan Checklist Akhir](09-troubleshooting-dan-checklist.md)
