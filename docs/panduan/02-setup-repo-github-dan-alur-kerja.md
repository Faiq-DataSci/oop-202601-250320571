# 02. Setup Repo GitHub, Varian NIM, Tes, dan Alur Kerja

> **Ingat aturan main:** Proyek **Aset-Pinjam** adalah **tugas individu**. Satu mahasiswa wajib memiliki satu akun GitHub pribadi dan satu repositori fork bernama `oop-202601-<nim>`.

Bab ini membahas cara mengambil template repositori dosen ke akun GitHub Anda, mengatur identitas NIM (`Varian`), menjalankan tes otomatis, serta memahami ritme kerja mingguan dari Minggu 1 sampai Minggu 16.

---

## 1. Fork dan Clone Repositori

### Langkah di GitHub (Browser)

1. Masuk ke akun GitHub Anda (daftar di [https://github.com](https://github.com) jika belum punya).
2. Buka halaman repositori template dosen (tautan resmi tersedia di Moodle mata kuliah OOP, misalnya `https://github.com/mhbahara/oop-202601`).
3. Klik tombol **Fork** di pojok kanan atas.
4. Pada bagian **Repository name**, ubah nama menjadi:
   ```text
   oop-202601-<nim>
   ```
   Contoh: jika NIM Anda `240100123`, nama repositorinya adalah `oop-202601-240100123`.
   > Pastikan penamaan memuat NIM Anda karena skrip penilaian CI otomatis membaca nama repositori mahasiswa.
5. Pastikan visibilitas **Public** (agar GitHub Actions berjalan gratis tanpa batas ketat dan dapat diakses dosen/reviewer sesuai arahan kelas).
6. Klik **Create fork**.

### Clone ke Komputer Lokal

Pilih folder kerja yang bersih dan tanpa spasi di jalur folder (misalnya `C:\Project\oop\` atau `~/projects/`), lalu jalankan:

```powershell
# Ganti <username-anda> dan <nim> sesuai milik Anda
git clone https://github.com/<username-anda>/oop-202601-<nim>.git
cd oop-202601-<nim>
```

> **Autentikasi GitHub di Windows:** Saat pertama kali `git push`, Git for Windows akan memunculkan jendela **Git Credential Manager** untuk login ke browser. Gunakan tombol **Sign in with your browser** — tidak perlu mengetik password GitHub di terminal.

---

## 2. Tambahkan Remote `upstream` untuk Update Mingguan

Setiap minggu dosen dapat memperbarui `minggu-aktif.txt`, dokumen `docs/minggu-NN.md`, atau berkas tes baru di repositori pusat. Agar Anda bisa mengambil pembaruan tersebut tanpa kehilangan pekerjaan Anda:

1. Daftarkan repositori dosen sebagai remote `upstream` (cukup sekali di awal semester):

   ```powershell
   git remote add upstream <url-repo-template-dosen>.git
   git remote -v
   ```

   Pastikan muncul dua remote: `origin` (milik Anda) dan `upstream` (milik dosen).

2. Setiap awal minggu baru, tarik pembaruan dari `upstream`:

   ```powershell
   git fetch upstream
   git merge upstream/main
   ```

   > **Aturan aman:** Jangan mengubah kelas yang bertanda **`DISEDIAKAN dosen`** atau berkas tes bawaan dosen agar proses `git merge upstream/main` selalu mulus tanpa konflik.

---

## 3. Isi Identitas dan Pahami Sistem Varian NIM

Buka berkas `core/src/main/resources/mahasiswa.properties` dan isi dengan NIM dan nama Anda:

```properties
nim=240100123
nama=Budi Santoso
```

### Mengapa `mahasiswa.properties` Penting?

Kelas [`Varian`](../../core/src/main/java/id/ac/upb/asetpinjam/config/Varian.java) membaca digit terakhir NIM Anda (`digit mod 5`) dan menghasilkan tiga parameter unik untuk bisnis Anda (lihat juga [docs/varian.md](../varian.md)):

| Digit Terakhir NIM | Tarif Denda / Hari (Rp) | Batas Durasi Ruang (Jam) | Kuota Laptop Aktif |
|---|---:|---:|---:|
| `0` atau `5` | 5.000 | 4 | 1 |
| `1` atau `6` | 7.500 | 6 | 2 |
| `2` atau `7` | 10.000 | 8 | 3 |
| `3` atau `8` | 2.500 | 3 | 1 |
| `4` atau `9` | 6.000 | 5 | 2 |

Jika `mahasiswa.properties` masih kosong, semua tes akan langsung gagal dengan `IllegalStateException`.

---

## 4. Cara Menjalankan Tes Otomatis

Repositori menggunakan berkas `minggu-aktif.txt` untuk menandai sampai minggu ke berapa tes dijalankan (`week1` sampai `weekN`).

### Menjalankan Semua Tes sampai Minggu Aktif

- **Windows PowerShell:**
  ```powershell
  .\scripts\uji.ps1
  ```
  Jika muncul error *execution of scripts is disabled*, jalankan dengan bypass untuk sesi tersebut:
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\uji.ps1
  ```
  Untuk menguji sampai minggu tertentu secara manual (misalnya minggu 5):
  ```powershell
  .\scripts\uji.ps1 -Minggu 5
  ```

- **Git Bash / macOS / Linux:**
  ```bash
  bash scripts/uji.sh
  ```
  Atau untuk minggu tertentu:
  ```bash
  bash scripts/uji.sh 5
  ```

### Menjalankan Satu Kelas Tes Spesifik (Lebih Cepat Saat Debugging)

```powershell
# Tes di modul core
mvn -pl core test -Dtest=Minggu02AsetTest

# Tes di modul api
mvn -pl api test -Dtest=Minggu12AsetApiTest
```

Anda juga bisa menekan tombol **Run Test** (ikon segitiga hijau) langsung di samping nama metode/kelas tes pada IntelliJ IDEA atau VS Code.

---

## 5. Cara Membaca GitHub Actions CI

Setiap kali Anda melakukan `git push`, GitHub otomatis menjalankan skrip di `.github/workflows/ci.yml`:
1. Menjalankan container **PostgreSQL 16** sementara (`asetpinjam`).
2. Menyiapkan JDK **21** (Temurin) dan cache Maven.
3. Mengeksekusi `sql/schema.sql` dan `sql/seed.sql`.
4. Menjalankan `bash scripts/uji.sh` sesuai `minggu-aktif.txt`.
5. Mengunggah laporan Surefire (`target/surefire-reports/*.txt`) sebagai artifact `laporan-tes`.

**Cara memeriksa hasilnya:**
1. Buka repo Anda di GitHub -> klik tab **Actions**.
2. Klik workflow run terbaru pada commit terakhir Anda.
3. Centang hijau berarti seluruh tes terbuka lulus. Jika silang merah:
   - Klik job **tes** -> buka langkah **Jalankan tes sampai minggu aktif** untuk membaca baris error (AssertionError / Compilation failure).
   - Anda juga dapat mengunduh artifact **laporan-tes** di bagian bawah halaman workflow run.

---

## 6. Ritme Kerja Mingguan dan Pengumpulan

Ulangi 6 langkah ini di setiap pertemuan (Minggu 1–16):

1. **Sinkronkan:** `git fetch upstream` lalu `git merge upstream/main`.
2. **Baca spesifikasi:** Buka `docs/minggu-NN.md` dan pahami bagian **Yang dikerjakan** serta **Aturan pasti**.
3. **Kerjakan `TODO` secara bertahap:** Tulis kode pada bagian `TODO`, dan jika ada aturan ambigu, catat di `docs/asumsi.md` serta tulis tes pembuktinya di `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/`.
4. **Uji di lokal:** Pastikan `.\scripts\uji.ps1` (atau `bash scripts/uji.sh`) lulus **100% hijau**.
5. **Isi catatan mingguan:** Salin `catatan/_template.md` menjadi `catatan/minggu-NN.md` (dua digit, mis. `minggu-01.md`). Isi refleksi, keputusan desain, kendala, dan bagian **Penggunaan AI** secara jujur sesuai [docs/kebijakan-ai.md](../kebijakan-ai.md).
6. **Commit & Push dengan format baku:**

   ```powershell
   git status
   git add .
   git commit -m "minggu-01: implementasi hello tiga paradigma dan isi identitas"
   git push origin main
   ```

   > **Peringatan keamanan:** Jangan pernah melakukan `git add` pada berkas `.env` atau menuliskan password di kode/catatan. Pastikan `.env` selalu diabaikan oleh `.gitignore`.

---

**Navigasi:** [Sebelumnya: 01. Setup Environment](01-setup-environment-java-maven-git.md) | [Daftar Isi](README.md) | **Berikutnya:** [03. Panduan OOP Dasar (Minggu 1–7) & UTS](03-panduan-oop-dasar-minggu-01-07.md)
