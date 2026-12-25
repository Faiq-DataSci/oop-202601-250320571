# Laporan Singkat Minggu 06: UML dan SOLID

**Nama / NIM:** Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Minggu 6 bertujuan memodelkan sistem Aset-Pinjam menggunakan Class Diagram dan Sequence Diagram serta menjelaskan minimal dua prinsip SOLID yang sudah terlihat di kode. Berkas yang dibuat atau diubah pada minggu ini meliputi `docs/uml/class-diagram.mmd`, `docs/uml/sequence-peminjaman.mmd`, `docs/uml/solid.md`, perapian kecil `LayananDenda.java`, `catatan/minggu-06.md`, dan pembaruan `minggu-aktif.txt` ke `6`.

## 2. Desain
Diagram dibuat dalam format Mermaid agar sumbernya berupa teks, mudah di-commit, dan tidak butuh aplikasi gambar tambahan.
- **Class Diagram (`docs/uml/class-diagram.mmd`):** memuat kelas model (`Aset`, `Ruang`, `Laptop`, `AlatLab`, `Peminjam`, `Peminjaman`, dan enum terkait), interface (`DapatDipinjam`, `AturanDenda`, `AsetDAO`, `PeminjamanDAO`), kelas koleksi dan layanan (`KatalogAset`, `JadwalPeminjaman`, `LayananDenda`, `DendaFlat`, `DendaProgresif`, `AsetFactory`), serta DAO JDBC (`JdbcAsetDAO`, `JdbcPeminjamanDAO`) lengkap dengan atribut, method, visibility, relasi, multiplicity, dan paket. Relasi `KatalogAset` dan `JadwalPeminjaman` terhadap koleksinya digambar sebagai *aggregation* karena keduanya hanya menyimpan daftar objek, bukan memiliki siklus hidup objek tersebut.
- **Sequence Diagram (`docs/uml/sequence-peminjaman.mmd`):** menggambarkan alur pengajuan peminjaman memakai kelas yang memang ada di kode (`JadwalPeminjaman`, `Peminjaman`, dan `Aset`), lengkap dengan fragmen `alt` untuk skenario sukses, bentrok, dan kuota laptop habis.
- **SOLID (`docs/uml/solid.md`):**
  - **Open/Closed Principle (OCP):** terlihat pada kelas abstrak `Aset` beserta subclass `Ruang`, `Laptop`, dan `AlatLab`, serta pada interface `AturanDenda` dengan implementasi `DendaFlat` dan `DendaProgresif`. Jenis aset atau aturan denda baru bisa ditambah tanpa mengubah kelas induk atau `KatalogAset`/`LayananDenda`.
  - **Dependency Inversion Principle (DIP):** terlihat pada `LayananDenda` yang menerima `AturanDenda` lewat konstruktor dan `JdbcPeminjamanDAO` yang menerima `AsetDAO` lewat konstruktor, bukan membuat implementasi konkretnya sendiri.

## 3. Hasil
- Berkas UML dan dokumentasi SOLID sudah terverifikasi keberadaannya oleh `Minggu06DokumenTest` (3 tes lulus pada `.\scripts\uji.ps1`; seluruh tes minggu 1 sampai 6 berjumlah 35 tes).
- Tautan commit: [8930ef8fc85d26357416ae89199067c76dea487e](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/8930ef8fc85d26357416ae89199067c76dea487e) (`Minggu-06: UML dan SOLID`, 4 November 2026).
- Tangkapan layar tes / CI hijau di GitHub: **[TEMPEL SCREENSHOT HASIL TES / CI COMMIT `8930ef8`]**.

## 4. Keputusan dan asumsi
Pada minggu ini tidak ada entri asumsi baru yang ditambahkan ke `docs/asumsi.md` karena fokusnya pada dokumentasi arsitektur yang sudah ada. Untuk menjaga konsistensi dengan kode (sesuai aturan `docs/minggu-06.md`), saya tidak menambahkan kelas service fiktif ke dalam sequence diagram maupun kelas tambahan khusus untuk memamerkan SOLID, dan diagram mengikuti signature yang ada di `core/src/main/java`.

## 5. Kendala dan solusi
1. **Method `ajukan` dan `bentrok` masih TODO saat minggu 6 dikerjakan.** Supaya sequence diagram tetap akurat, alurnya disusun dari signature method yang tersedia dan aturan bisnis resmi di `docs/aturan-bisnis.md`, tanpa mengarang kelas baru.
2. **Sintaks namespace dan tipe generic di Mermaid rawan gagal render.** Penulisan generic seperti `List~Aset~` dan `Map~String,List~Peminjaman~~` serta deklarasi `namespace` dicek satu per satu supaya diagram tetap terbaca rapi.
3. **Menentukan jenis relasi antara koleksi (`KatalogAset`/`JadwalPeminjaman`) dan isinya.** Setelah dicocokkan dengan siklus hidup objeknya, dipilih *aggregation* (`o--`) karena menghapus katalog atau jadwal tidak menghapus definisi aset/objek secara konseptual.

## 6. Refleksi
Kalau mengulang, saya akan langsung mengekspor gambar SVG/PNG dari file `.mmd` sejak minggu 6 dan menyertakannya di folder `docs/uml/`, sehingga lebih mudah diperiksa langsung tanpa harus membuka pratinjau Mermaid di editor.
