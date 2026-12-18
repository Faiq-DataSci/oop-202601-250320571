# 01. Setup Environment: JDK 21, Maven, Git, dan IDE

Bab ini memandu Anda menyiapkan seluruh alat dasar pengembangan Java sebelum menyentuh kode proyek **Aset-Pinjam**. Pastikan seluruh langkah verifikasi di bagian akhir berhasil sebelum melangkah ke Bab 02.

---

## Daftar Alat yang Dibutuhkan

| Alat | Versi Target | Kegunaan |
|---|---|---|
| **JDK (Eclipse Temurin)** | **21 (LTS)** | Mengompilasi dan menjalankan kode Java (`core` dan `api`) |
| **Apache Maven** | **3.9.x+** | Mengelola dependensi, build multi-modul, dan menjalankan JUnit 5 |
| **Git** | Terbaru | Mengelola versi kode, sinkronisasi `upstream`, dan push ke GitHub |
| **IDE** | IntelliJ IDEA CE atau VS Code | Menulis kode, debugging, dan menjalankan tes dengan nyaman |
| **Docker Desktop** | Terbaru | Menjalankan PostgreSQL 16 (mulai Minggu 11) & sistem penuh (Minggu 14) — dibahas rinci di [Bab 05](05-setting-postgresql-docker-dan-jdbc-minggu-11.md) |

> **Catatan versi Java:** Berkas `pom.xml` proyek ini mengunci `<java.version>21</java.version>` dan GitHub Actions CI juga memakai **Temurin 21**. Jangan memakai JDK 8, 11, atau 17 karena beberapa fitur Java 21 (seperti `record`, `switch` modern, atau konfigurasi Spring Boot 3.5.x) tidak akan berjalan atau gagal kompilasi.

---

## 1. Download dan Install JDK 21 (Eclipse Temurin)

### Windows (Direkomendasikan)

1. Buka [https://adoptium.net/](https://adoptium.net/).
2. Pilih:
   - **Operating System:** Windows
   - **Architecture:** x64 (atau aarch64 jika memakai Windows ARM)
   - **Package Type:** **JDK**
   - **Version:** **21 - LTS**
3. Unduh installer berekstensi **`.msi`** lalu jalankan.
4. Pada layar **Custom Setup**, klik ikon di samping fitur berikut dan pilih **Will be installed on local hard drive**:
   - **Add to PATH**
   - **Set JAVA_HOME variable**
5. Selesaikan instalasi, lalu **tutup semua terminal yang sedang terbuka** dan buka terminal PowerShell baru.

#### Cara Cek / Setting `JAVA_HOME` dan `PATH` Manual di Windows (Jika Terlewat)

Jika `java -version` masih gagal atau mengarah ke versi Java lain:

1. Tekan tombol `Windows`, ketik **Edit the system environment variables**, lalu tekan `Enter`.
2. Klik **Environment Variables...**.
3. Di bagian **User variables** (atau **System variables**), klik **New...**:
   - **Variable name:** `JAVA_HOME`
   - **Variable value:** arahkan ke folder JDK 21, misalnya `C:\Program Files\Eclipse Adoptium\jdk-21.0.x.x-hotspot`
4. Pilih variabel `Path` -> klik **Edit...** -> klik **New** -> tambahkan:
   ```text
   %JAVA_HOME%\bin
   ```
5. Jika ada entri Java versi lama di `Path`, pindahkan `%JAVA_HOME%\bin` ke posisi paling atas atau hapus entri versi lama yang tidak dipakai.
6. Klik **OK** pada semua jendela, lalu buka PowerShell baru.

### macOS dan Linux

- **macOS (Homebrew):**
  ```bash
  brew install --cask temurin@21
  ```
- **Ubuntu/Debian:**
  ```bash
  sudo apt update
  sudo apt install -y temurin-21-jdk
  ```
  (Atau gunakan [SDKMAN](https://sdkman.io/): `sdk install java 21.0.x-tem`.)

---

## 2. Download dan Install Apache Maven

### Windows

**Opsi A — Memakai `winget` (Paling Cepat):**

Buka PowerShell sebagai user biasa (atau Administrator jika diminta), lalu jalankan:

```powershell
winget install Apache.Maven
```

Tutup dan buka kembali PowerShell setelah selesai.

**Opsi B — Unduh Manual dari Situs Resmi:**

1. Buka [https://maven.apache.org/download.cgi](https://maven.apache.org/download.cgi).
2. Unduh berkas **Binary zip archive** (misalnya `apache-maven-3.9.9-bin.zip`).
3. Ekstrak ke folder permanen tanpa spasi, misalnya:
   ```text
   C:\tools\apache-maven-3.9.9
   ```
   Pastikan di dalam folder tersebut langsung terlihat folder `bin`, `boot`, `conf`, dan `lib`.
4. Buka **Edit the system environment variables** -> **Environment Variables...**:
   - Tambahkan variabel baru `MAVEN_HOME` = `C:\tools\apache-maven-3.9.9`
   - Edit variabel `Path` -> tambahkan entri baru:
     ```text
     %MAVEN_HOME%\bin
     ```
5. Klik **OK** dan buka jendela PowerShell baru.

### macOS dan Linux

- **macOS (Homebrew):**
  ```bash
  brew install maven
  ```
- **Ubuntu/Debian:**
  ```bash
  sudo apt update
  sudo apt install -y maven
  ```

---

## 3. Download dan Install Git

1. Buka [https://git-scm.com/downloads](https://git-scm.com/downloads) dan unduh installer sesuai sistem operasi Anda.
2. **Untuk pengguna Windows:**
   - Saat instalasi, biarkan opsi **Git Bash** dan **Git from the command line and also from 3rd-party software** tetap aktif.
   - Pada bagian **Choosing the default editor**, pilih VS Code atau editor yang Anda kenal.
   - Pada bagian **Configuring the line ending conversions**, biarkan default (**Checkout Windows-style, commit Unix-style line endings**). Proyek ini juga memiliki `.gitattributes` untuk menjaga konsistensi berkas.
3. Setelah terpasang, atur identitas Git Anda (dipakai untuk setiap commit dan penilaian):

   ```powershell
   git config --global user.name "Nama Lengkap Anda"
   git config --global user.email "email.github.anda@contoh.com"
   ```

   > Gunakan email yang sama dengan akun GitHub Anda agar setiap commit tercatat ke profil GitHub Anda.

---

## 4. Memilih dan Menyiapkan IDE

Anda bebas memilih IDE, tetapi dua pilihan berikut paling cocok untuk proyek Maven multi-modul (`core` + `api`) dengan Spring Boot:

### Pilihan A: IntelliJ IDEA Community Edition (Direkomendasikan)

IntelliJ IDEA Community Edition gratis dan memiliki dukungan bawaan paling matang untuk Java, Maven, dan JUnit 5.

1. Unduh di [https://www.jetbrains.com/idea/download/](https://www.jetbrains.com/idea/download/) (gulir ke bawah ke bagian **IntelliJ IDEA Community Edition** jika Anda tidak memakai lisensi mahasiswa JetBrains).
2. Pasang dan buka aplikasi.
3. Saat nanti membuka proyek `oop-202601-<nim>`:
   - Pilih **Open** -> arahkan ke folder root repositori (yang berisi berkas `pom.xml` utama).
   - Pilih **Open as Project** (atau **Trust Project**).
   - Tunggu proses **Indexing** dan **Maven Sync** di kanan bawah hingga selesai.
4. Pastikan SDK proyek sudah memakai JDK 21:
   - Buka **File -> Project Structure -> Project**.
   - Pada **SDK**, pilih **21 (Eclipse Temurin)**.
   - Pada **Language level**, pilih **21**.
5. Jika suatu saat dependensi baru tidak terbaca, klik ikon **Reload All Maven Projects** (ikon dua panah melingkar di panel kanan **Maven**).

### Pilihan B: Visual Studio Code (VS Code)

Jika perangkat Anda memiliki RAM terbatas, VS Code adalah alternatif yang ringan.

1. Unduh VS Code di [https://code.visualstudio.com/](https://code.visualstudio.com/).
2. Buka menu **Extensions** (`Ctrl+Shift+X`) lalu pasang:
   - **Extension Pack for Java** (oleh Microsoft)
   - **Spring Boot Extension Pack** (oleh VMware — berguna mulai Minggu 12)
3. Buka **Command Palette** (`Ctrl+Shift+P`) -> ketik `Java: Configure Java Runtime` -> pastikan proyek diarahkan ke JDK 21.
4. Saat membuka folder proyek nanti, tunggu ikon jempol/loading Java di bilah status bawah selesai mengimpor modul `core` dan `api`.

---

## 5. Verifikasi Instalasi di Terminal

Buka terminal **baru** (PowerShell di Windows, atau Terminal di macOS/Linux) dan jalankan empat perintah berikut satu per satu:

```powershell
java -version
javac -version
mvn -v
git --version
```

Contoh keluaran yang benar:

```text
openjdk version "21.0.x" ...
javac 21.0.x
Apache Maven 3.9.x ...
Java version: 21.0.x, vendor: Eclipse Adoptium, ...
git version 2.4x.x
```

Periksa tiga hal ini dengan teliti:
1. `java -version` dan `javac -version` sama-sama menunjukkan **21**.
2. Pada keluaran `mvn -v`, baris `Java version:` juga menunjukkan **21** (bukan Java 8/17).
3. Tidak ada pesan `'...' is not recognized as an internal or external command` (atau `command not found`).

Jika ada yang bermasalah, lihat bagian **Java & Maven** di [09. Troubleshooting dan Checklist Akhir](09-troubleshooting-dan-checklist.md).

---

**Navigasi:** [Daftar Isi](README.md) | **Berikutnya:** [02. Setup Repo GitHub, Varian NIM, Tes, dan Alur Kerja](02-setup-repo-github-dan-alur-kerja.md)
