# Panduan Lengkap Pengerjaan Tugas OOP: Aset-Pinjam

> **PENTING: PROYEK INI DIKERJAKAN INDIVIDU (BUKAN KELOMPOK)**
>
> Meskipun di beberapa informasi lama atau persepsi mahasiswa proyek akhir ini terdengar seperti proyek kelompok, seluruh tugas **Aset-Pinjam** dari **Minggu 1 sampai Minggu 16 dikerjakan sendiri-sendiri (individu)** pada repositori masing-masing (`oop-202601-<nim>`).
>
> Setiap mahasiswa memiliki parameter **Varian NIM** yang berbeda (`dendaPerHari`, `batasDurasiJam`, `kuotaLaptop`), sehingga menyalin kode dari teman akan menyebabkan tes gagal atau tertangkap pemeriksaan kemiripan kode. Satu-satunya aktivitas yang melibatkan mahasiswa lain adalah **Minggu 15 (Ulasan Kode Sejawat / Pull Request Review)**, di mana Anda mengulas PR dua rekan, namun kode dan repositori akhir tetap milik dan tanggung jawab Anda pribadi.

Panduan ini disusun berurutan dari nol: mulai dari mengunduh dan memasang Java, Maven, Git, IDE, mengenal struktur repositori, mengerjakan tiap lapisan OOP, menyiapkan database PostgreSQL dengan Docker dan JDBC, menjalankan REST API Spring Boot, hingga integrasi penuh, review kode, dan persiapan UAS.

---

## Peta Besar Proyek Aset-Pinjam

Studi kasus **Aset-Pinjam** dibangun bertahap di atas satu repositori multi-modul Maven (`asetpinjam-parent`):

| Direktori | Peran | Minggu |
|---|---|---|
| `core/` | Modul Java murni: model domain (`Aset`, `Ruang`, `Laptop`, `AlatLab`, `Peminjaman`), jadwal, aturan denda, exception, factory, dan DAO/JDBC | Minggu 1–11 |
| `api/` | Modul Spring Boot `3.5.16`: REST controller, service, repository, validasi Jakarta, error handler global, laporan stream, OpenAPI | Minggu 12–15 |
| `sql/` | Skema PostgreSQL 16 (`schema.sql`) dan data awal (`seed.sql`) | Minggu 11 & 14 |
| `docs/` | Panduan mingguan (`minggu-01.md` s.d. `minggu-16.md`), aturan bisnis, `asumsi.md`, `varian.md`, UML, template laporan/ulasan, dan folder `panduan/` ini | Minggu 1–16 |
| `catatan/` | Catatan progres mingguan dan pengungkapan pemakaian AI (`catatan/minggu-NN.md`) | Minggu 1–16 |
| `scripts/` | Skrip pengujian otomatis (`uji.ps1` untuk Windows PowerShell, `uji.sh` untuk Git Bash/Linux/macOS) | Minggu 1–16 |

---

## Daftar Isi Panduan

Ikuti bab-bab di bawah ini secara berurutan:

| Bab | Judul | Cakupan Utama | Minggu |
|---|---|---|---|
| 01 | [Setup Environment: JDK 21, Maven, Git, dan IDE](01-setup-environment-java-maven-git.md) | Download, instalasi, setting `JAVA_HOME`/`PATH`, setup IntelliJ IDEA / VS Code | Pra-Minggu 1 |
| 02 | [Setup Repo GitHub, Varian NIM, Tes, dan Alur Kerja](02-setup-repo-github-dan-alur-kerja.md) | Fork, clone, remote `upstream`, `mahasiswa.properties`, `uji.ps1`/`uji.sh`, GitHub Actions CI | Minggu 1–16 |
| 03 | [Panduan OOP Dasar & Persiapan UTS](03-panduan-oop-dasar-minggu-01-07.md) | Paradigma, encapsulation, inheritance, polymorphism, abstraction, UML & SOLID, koleksi, strategi UTS | Minggu 1–8 |
| 04 | [Panduan Exception, Design Pattern, dan Unit Test](04-panduan-exception-pattern-test-minggu-09-10.md) | Custom exception, transisi status, Factory, Strategy, menulis minimal 8 tes di folder `mahasiswa/` | Minggu 9–10 |
| 05 | [Setting PostgreSQL, Docker, dan JDBC/DAO](05-setting-postgresql-docker-dan-jdbc-minggu-11.md) | Install Docker Desktop, `.env`, `postgres:16`, cek tabel `psql`/DBeaver, variabel `DB_URL`, `JdbcAsetDAO` & `JdbcPeminjamanDAO` | Minggu 11 |
| 06 | [Setting Spring Boot dan REST API](06-setting-spring-boot-dan-rest-api-minggu-12-13.md) | Multi-modul Maven, `mvn -pl api spring-boot:run`, Swagger UI, `curl`/`Invoke-RestMethod`, validasi, error global, stream, generics | Minggu 12–13 |
| 07 | [Integrasi Akhir dan Docker Compose](07-integrasi-akhir-dan-docker-compose-minggu-14.md) | Implementasi JDBC `AsetRepository` tanpa merusak tes lama, endpoint peminjaman, `Dockerfile`, `docker-compose.yml`, `asumsi.md`, UML akhir, laporan | Minggu 14 |
| 08 | [Ulasan Kode Sejawat, Dokumentasi, dan UAS](08-ulasan-kode-dokumentasi-dan-uas-minggu-15-16.md) | Pull request, mengulas 2 PR rekan, README/JavaDoc/OpenAPI, video demo 5 menit, change request lab tanpa AI, verifikasi lisan | Minggu 15–16 |
| 09 | [Troubleshooting dan Checklist Akhir](09-troubleshooting-dan-checklist.md) | Kamus error Java/Maven/PowerShell/Docker/Spring/CI dan daftar periksa akhir FR-1 sampai FR-7 | Semua Minggu |
| 10 | [Panduan Persiapan dan Skenario Demo](10-panduan-persiapan-dan-skenario-demo.md) | Checklist H-1, payload JSON & smoke test siap pakai, naskah demo 5 menit, dan navigasi verifikasi lisan | Minggu 14 & 16 |

---

## Cara Menggunakan Panduan Ini

1. **Jangan melompati bab setup awal.** Pastikan Bab 01 dan Bab 02 selesai dengan verifikasi terminal dan tes `Minggu01Test` sebelum mulai menulis kode lanjutan.
2. **Panduan ini tidak memberikan kode jawaban jadi (`TODO`).** Setiap bab menjelaskan langkah konfigurasi lingkungan secara rinci, lalu memetakan aturan pasti, batas keputusan desain, dan cara mengujinya. Hal ini penting agar Anda benar-benar memahami kode Anda sendiri saat **UTS**, **Change Request UAS (tanpa AI)**, dan **Verifikasi Lisan**.
3. **Selalu sinkronkan tugas per minggu.** Baca kembali `docs/minggu-NN.md` dan `docs/aturan-bisnis.md` pada setiap pertemuan karena keduanya adalah kontrak resmi pengujian otomatis.

---

**Berikutnya:** [01. Setup Environment: JDK 21, Maven, Git, dan IDE](01-setup-environment-java-maven-git.md)
