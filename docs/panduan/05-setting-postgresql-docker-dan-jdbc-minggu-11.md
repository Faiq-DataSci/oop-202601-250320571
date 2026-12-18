# 05. Setting PostgreSQL, Docker, dan JDBC/DAO (Minggu 11)

Mulai Minggu 11, data aset dan peminjaman disimpan di **PostgreSQL 16** melalui **JDBC**. Bab ini memandu Anda menyiapkan Docker Desktop, menyalakan database, memeriksa isi skema, mengatur variabel lingkungan untuk `Koneksi`, lalu mengimplementasikan `JdbcAsetDAO` dan `JdbcPeminjamanDAO`.

---

## 1. Download dan Install Docker Desktop

### Windows
1. Pastikan fitur **WSL 2** aktif (Windows 10 versi 2004+ / Windows 11):
   Buka PowerShell sebagai **Administrator** dan jalankan:
   ```powershell
   wsl --install
   ```
   Restart komputer jika diminta.
2. Unduh **Docker Desktop for Windows** di [https://www.docker.com/products/docker-desktop/](https://www.docker.com/products/docker-desktop/).
3. Jalankan installer (biarkan opsi **Use WSL 2 instead of Hyper-V** aktif).
4. Buka aplikasi **Docker Desktop** dari Start Menu dan tunggu hingga status di pojok kiri bawah bertuliskan **Engine running**.

### macOS dan Linux
- **macOS:** Unduh Docker Desktop for Mac (pilih Apple Silicon atau Intel sesuai chip Mac Anda) atau gunakan OrbStack.
- **Linux (Ubuntu/Debian):** Pasang `docker.io` dan `docker-compose-plugin` dari dokumentasi resmi Docker (`docs.docker.com/engine/install/`), lalu tambahkan user Anda ke grup `docker`.

### Verifikasi Docker di Terminal
```powershell
docker --version
docker compose version
```

> **Alternatif jika laptop tidak kuat menjalankan Docker:** Anda dapat memasang **PostgreSQL 16** langsung di komputer (dari `postgresql.org`), membuat database `asetpinjam` dan user `asetpinjam`, lalu menjalankan manual berkas `sql/schema.sql` dan `sql/seed.sql`. Namun mulai Minggu 14, aturan pasti menuntut `docker compose up` dapat berjalan dari nol — jadi usahakan tetap menguji di Docker (atau di lab kampus).

---

## 2. Konfigurasi Berkas `.env` dan Menjalankan PostgreSQL

Repositori sudah menyediakan `docker-compose.yml` dan `.env.example`.

1. Salin `.env.example` menjadi `.env` di folder root proyek:
   - **Windows PowerShell:**
     ```powershell
     Copy-Item .env.example .env
     ```
   - **Git Bash / macOS / Linux:**
     ```bash
     cp .env.example .env
     ```
2. Buka `.env` dan ganti `DB_PASSWORD`:
   ```dotenv
   DB_URL=jdbc:postgresql://localhost:5432/asetpinjam
   DB_USER=asetpinjam
   DB_PASSWORD=rahasia-lokal-anda
   ```
3. Pastikan `.env` **tidak ikut terlacak Git**:
   ```powershell
   git status
   ```
   Berkas `.env` tidak boleh muncul pada daftar *Untracked files* (karena sudah tercantum di `.gitignore`).
4. Nyalakan container database di latar belakang:
   ```powershell
   docker compose up -d
   ```
5. Cek status container dan log startup:
   ```powershell
   docker compose ps
   docker compose logs db
   ```
   Pastikan muncul baris `database system is ready to accept connections` dan tidak ada error port.

---

## 3. Memeriksa Skema & Data Awal (`schema.sql` dan `seed.sql`)

Saat pertama kali volume database dibuat, Docker Compose otomatis menjalankan `sql/schema.sql` dan `sql/seed.sql` ke dalam database `asetpinjam`.

Anda dapat memeriksanya langsung lewat `psql` di dalam container:

```powershell
docker compose exec db psql -U asetpinjam -d asetpinjam
```

Di dalam prompt `asetpinjam=#`, coba perintah berikut:
```sql
\dt
\d aset
\d peminjaman
SELECT * FROM peminjam;
\q
```

Anda akan melihat 3 tabel (`aset`, `peminjam`, `peminjaman`) serta baris awal `P-01 | Peminjam Contoh` di tabel `peminjam`.

> **Tip Reset Skema Bersih:** Script init di `/docker-entrypoint-initdb.d/` hanya dijalankan saat volume PostgreSQL masih kosong. Jika Anda mengubah `sql/schema.sql` atau ingin mengulang database dari nol:
> ```powershell
> docker compose down -v
> docker compose up -d
> ```

Jika lebih nyaman memakai tampilan grafis (GUI), Anda juga dapat menghubungkan **DBeaver Community** atau tab **Database** di IntelliJ IDEA ke `localhost:5432`, database `asetpinjam`, user `asetpinjam`, dan password dari `.env`.

---

## 4. Setting Variabel Lingkungan untuk JDBC (`Koneksi.baru()`)

Kelas [`Koneksi`](../../core/src/main/java/id/ac/upb/asetpinjam/dao/Koneksi.java) membaca koneksi database dari variabel lingkungan OS (`System.getenv`): `DB_URL`, `DB_USER`, dan `DB_PASSWORD`.

Perhatikan aturan pada [`Minggu11DaoTest`](../../core/src/test/java/id/ac/upb/asetpinjam/Minggu11DaoTest.java):
```java
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
```
Artinya: **jika `DB_URL` belum diatur di terminal Anda, seluruh tes `Minggu11DaoTest` akan di-SKIP**, bukan dijalankan! Jangan terkecoh oleh hasil hijau palsu ketika tes ter-skip.

### Cara Set di Windows PowerShell (Sesi Aktif)
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/asetpinjam"
$env:DB_USER="asetpinjam"
$env:DB_PASSWORD="rahasia-lokal-anda"
```

Atau muat otomatis seluruh isi `.env` ke PowerShell sesi aktif:
```powershell
Get-Content .env | Where-Object { $_ -and $_ -notmatch '^#' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), 'Process')
}
```

### Cara Set di Git Bash / macOS / Linux
```bash
export DB_URL=jdbc:postgresql://localhost:5432/asetpinjam
export DB_USER=asetpinjam
export DB_PASSWORD=rahasia-lokal-anda
```

### Cara Set di IntelliJ IDEA (Untuk Run/Debug Tes dari IDE)
1. Klik dropdown Run Configuration di kanan atas -> **Edit Configurations...**.
2. Pilih konfigurasi tes `Minggu11DaoTest` (atau ubah di **Edit configuration templates... -> JUnit** agar berlaku untuk semua tes baru).
3. Pada kolom **Environment variables**, klik ikon folder/daftar dan tambahkan:
   `DB_URL=jdbc:postgresql://localhost:5432/asetpinjam;DB_USER=asetpinjam;DB_PASSWORD=rahasia-lokal-anda`
4. Klik **OK**.

---

## 5. Panduan Implementasi `JdbcAsetDAO` dan `JdbcPeminjamanDAO`

**Rujukan resmi:** [docs/minggu-11.md](../minggu-11.md)

### Yang Dikerjakan
- `core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcAsetDAO.java`
- `core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcPeminjamanDAO.java`

### Aturan Pasti yang Wajib Dipenuhi
1. **Selalu gunakan `PreparedStatement`:**
   - Gunakan placeholder `?` (`ps.setString(1, ...)`), **dilarang keras** menggabungkan string input ke SQL (`"..." + kode`).
   - `Minggu11DaoTest` menguji input berbahaya `"X'; DROP TABLE aset;--"` — tabel `aset` tidak boleh terhapus dan barisnya harus tersimpan apa adanya.
2. **Gunakan `try-with-resources`:**
   - Bungkus `Connection` (dari `sumberKoneksi.get()`), `PreparedStatement`, dan `ResultSet` di dalam `try (...)` agar koneksi selalu tertutup walau terjadi error.
3. **Bungkus `SQLException` ke `DataAksesException`:**
   - Tangkap `SQLException e` di blok `catch` lalu lempar `new DataAksesException("...", e)`.
   - Pada `simpan`, kode aset ganda akan memicu `SQLException` (unique/primary key constraint violation `23505`), sehingga otomatis terbungkus menjadi `DataAksesException`.
4. **Petakan baris `aset` memakai `AsetFactory`:**
   - Saat membaca `ResultSet` di `JdbcAsetDAO`, buat objek `Ruang`/`Laptop`/`AlatLab` melalui `AsetFactory.buat(...)`, lalu pulihkan `status` dan `kondisi` dari kolom database (`StatusAset.valueOf(...)`, `Kondisi.valueOf(...)`) memakai `setStatus` dan `setKondisi`.
   - Saat `simpan` dan `perbarui`, isi kolom spesifik jenis (`kapasitas` untuk `Ruang`, `spesifikasi` & `nomor_inventaris` untuk `Laptop`, `laboratorium` & `tingkat_risiko` untuk `AlatLab`) serta gunakan `setNull(..., Types.INTEGER / Types.VARCHAR)` untuk kolom jenis lain yang tidak terpakai.
5. **Untuk `JdbcPeminjamanDAO`:**
   - `simpan(Peminjaman)`: ubah `LocalDateTime` ke `Timestamp.valueOf(...)`. Pastikan `peminjam` dan `aset` sudah ada (karena ada foreign key di `sql/schema.sql`).
   - `cariById(String id)`: muat `Aset` lewat `asetDao.cariByKode(...)`, muat `Peminjam` dari tabel `peminjam` (lewat JOIN atau query terpisah), konstruksi objek `Peminjaman`, lalu pulihkan statusnya memakai **`p.setStatusDariPenyimpanan(StatusPeminjaman.valueOf(...))`** (bukan `ubahStatus`).
   - `perbaruiStatus(String id, StatusPeminjaman status)`: jalankan `UPDATE peminjaman SET status = ? WHERE id = ?` dan kembalikan `ps.executeUpdate() > 0`.
6. **Tidak ada SQL di luar paket DAO.**

---

## 6. Verifikasi Minggu 11

Pastikan container `db` berjalan (`docker compose ps`) dan `DB_URL` sudah diset di terminal yang sama, lalu jalankan:

```powershell
mvn -pl core test -Dtest=Minggu11DaoTest
```

Periksa output Maven di bagian akhir:
```text
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
```
Pastikan **`Skipped: 0`**, bukan `Skipped: 10`! Setelah itu jalankan `.\scripts\uji.ps1 -Minggu 11` untuk memastikan seluruh tes Minggu 1–11 hijau.

---

**Navigasi:** [Sebelumnya: 04. Exception, Pattern & Unit Test](04-panduan-exception-pattern-test-minggu-09-10.md) | [Daftar Isi](README.md) | **Berikutnya:** [06. Setting Spring Boot dan REST API (Minggu 12–13)](06-setting-spring-boot-dan-rest-api-minggu-12-13.md)
