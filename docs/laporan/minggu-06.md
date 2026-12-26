# Laporan Singkat Minggu 06: UML dan SOLID

Nama / NIM: Faiq Atha Rulloh / `250320571`

## 1. Tujuan dan ruang lingkup
Di minggu 6 saya memodelkan sistem Aset-Pinjam pakai Class Diagram dan Sequence Diagram, lalu menjelaskan minimal dua prinsip SOLID yang memang sudah kelihatan di kode. File yang dikerjakan pada minggu ini antara lain `docs/uml/class-diagram.mmd`, `docs/uml/sequence-peminjaman.mmd`, `docs/uml/solid.md`, perapian kecil pada `LayananDenda.java`, `catatan/minggu-06.md`, dan pembaruan `minggu-aktif.txt` ke `6`.

## 2. Desain
Semua diagram saya tulis pakai format Mermaid supaya sumbernya berupa teks biasa, gampang di-commit, dan tidak perlu aplikasi gambar tambahan.

Pada Class Diagram (`docs/uml/class-diagram.mmd`), isinya mengikuti kelas yang ada di `core`: model (`Aset`, `Ruang`, `Laptop`, `AlatLab`, `Peminjam`, `Peminjaman`, dan enum terkait), interface (`DapatDipinjam`, `AturanDenda`, `AsetDAO`, `PeminjamanDAO`), kelas koleksi dan layanan (`KatalogAset`, `JadwalPeminjaman`, `LayananDenda`, `DendaFlat`, `DendaProgresif`, `AsetFactory`), serta kelas DAO (`JdbcAsetDAO`, `JdbcPeminjamanDAO`), lengkap dengan atribut, method, visibility, relasi, multiplicity, dan paket. Relasi `KatalogAset` dan `JadwalPeminjaman` terhadap isinya saya gambar sebagai *aggregation* karena keduanya cuma menyimpan daftar objek, bukan memiliki siklus hidup objek tersebut.

Pada Sequence Diagram (`docs/uml/sequence-peminjaman.mmd`), alur pengajuan peminjaman memakai kelas yang memang tersedia (`JadwalPeminjaman`, `Peminjaman`, dan `Aset`) dengan fragmen `alt` untuk skenario sukses, bentrok, dan kuota laptop habis. Untuk SOLID di `docs/uml/solid.md`, saya memilih dua prinsip yang paling jelas kelihatan tanpa menambah kelas baru. Pertama, Open/Closed Principle (OCP) pada hierarki `Aset` dan implementasi `AturanDenda` (`DendaFlat` dan `DendaProgresif`), jadi kalau ada jenis aset atau aturan denda baru tidak perlu membongkar kelas lama. Kedua, Dependency Inversion Principle (DIP) pada `LayananDenda` yang menerima `AturanDenda` lewat konstruktor dan `JdbcPeminjamanDAO` yang menerima `AsetDAO` lewat konstruktor, sehingga implementasinya gampang diganti saat dites.

## 3. Hasil
- Keberadaan berkas UML dan `docs/uml/solid.md` sudah terverifikasi oleh `Minggu06DokumenTest` (3 tes lulus pada `.\scripts\uji.ps1`; seluruh tes minggu 1 sampai 6 berjumlah 35 tes lulus).
- Tautan commit: [8930ef8fc85d26357416ae89199067c76dea487e](https://github.com/Faiq-DataSci/oop-202601-250320571/commit/8930ef8fc85d26357416ae89199067c76dea487e) (`Minggu-06: UML dan SOLID`, 4 November 2026).

## 4. Keputusan dan asumsi
Pada minggu 6 tidak ada tambahan entri baru di `docs/asumsi.md` karena fokusnya memang dokumentasi arsitektur yang sudah ada. Supaya diagram tetap sesuai kode (tidak jadi sketsa ideal), saya menolak menambah kelas service fiktif ke sequence diagram dan tidak membuat kelas tambahan cuma untuk memamerkan SOLID.

## 5. Kendala dan solusi
1. Method `ajukan` dan `bentrok` masih berupa TODO saat minggu 6 dikerjakan. Supaya sequence diagram tetap masuk akal dan konsisten, alurnya saya susun dari signature method yang tersedia dan aturan bisnis di `docs/aturan-bisnis.md`.
2. Sintaks `namespace` dan tipe generic di Mermaid lumayan rawan gagal render. Penulisan seperti `List~Aset~` dan `Map~String,List~Peminjaman~~` saya cek satu per satu biar diagramnya tetap kebaca rapi.
3. Menentukan relasi antara `KatalogAset`/`JadwalPeminjaman` dan koleksinya. Setelah dicocokkan dengan siklus hidup objeknya, saya pakai *aggregation* (`o--`) karena menghapus katalog atau jadwal tidak menghapus objek aset aslinya.

## 6. Refleksi
Kalau mengulang dari awal, saya bakal langsung mengekspor gambar SVG atau PNG dari file `.mmd` sejak minggu 6 dan menyimpannya di `docs/uml/`, jadi diagramnya lebih gampang dilihat langsung tanpa perlu buka pratinjau Mermaid di editor.
