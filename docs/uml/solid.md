# Prinsip SOLID yang Terlihat di Kode

## 1. Open/Closed Principle (OCP)

Kelas `Aset` dibuat abstrak dan hanya menyimpan data dasar serta perilaku umum. Perbedaan jenis aset
ditaruh di subclass `Ruang`, `Laptop`, dan `AlatLab` melalui override `getJenis()` dan
`hitungDenda(int)`. `KatalogAset` hanya bekerja dengan tipe `Aset`, jadi ketika nanti ada jenis aset
baru, cukup menambah subclass baru tanpa mengubah `Aset` atau `KatalogAset`.

Prinsip yang sama terlihat pada `AturanDenda`. `DendaFlat` dan `DendaProgresif` adalah dua
implementasi Strategy yang bisa dipakai bergantian tanpa mengubah `LayananDenda`. Di lapisan API,
pemilihan strategi lewat `JenisDenda.buatAturan()` saat pengembalian (`PeminjamanService.kembalikan`)
membuat aturan denda dapat diganti tanpa mengubah alur layanan.

## 2. Dependency Inversion Principle (DIP)

Modul tingkat tinggi tidak bergantung pada kelas JDBC konkret:
- Di modul `core`, `JdbcPeminjamanDAO` menerima interface `AsetDAO` lewat konstruktor, bukan
  membuat `JdbcAsetDAO` sendiri.
- Di modul `api`, `AsetService`, `PeminjamanService`, dan `LaporanController` bergantung pada
  interface `AsetRepository` dan `PeminjamanRepository`. Implementasi `InMemoryAsetRepository` /
  `InMemoryPeminjamanRepository` dipakai saat tes otomatis tanpa database, sedangkan
  `JdbcAsetRepository` / `JdbcPeminjamanRepository` aktif melalui anotasi `@Profile("jdbc")` dan
  `@Primary` saat dijalankan dengan PostgreSQL (misalnya lewat Docker Compose).

## 3. Single Responsibility Principle (SRP)

Tanggung jawab tiap lapisan terpisah jelas: `AsetController`, `PeminjamanController`, dan
`LaporanController` hanya menangani HTTP dan validasi format request; `AsetService` dan
`PeminjamanService` mengorkestrasi aturan bisnis serta pemanggilan domain (`AsetFactory`,
`KatalogAset`, `JadwalPeminjaman`, `LayananDenda`); sedangkan `JdbcAsetDAO` dan
`JdbcPeminjamanDAO` adalah satu-satunya tempat kueri SQL dengan `PreparedStatement`.

## Catatan Konsistensi

Diagram kelas (`class-diagram.mmd`) dan diagram urutan (`sequence-peminjaman.mmd`) telah
diperbarui agar selaras dengan kode akhir Minggu 14 pada modul `core` maupun modul `api`.
