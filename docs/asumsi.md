# Asumsi dan Keputusan Desain

Isi bagian ini sendiri. Satu entri per keputusan. Dinilai dari kejelasan alasan dan konsistensi dengan kode dan tes Anda,
bukan dari jawaban "benar".

Format tiap entri:

```
## A-NN: judul singkat
- Pertanyaan: ...
- Keputusan: ...
- Alasan: ...
- Dampak ke kode: ... (kelas/metode)
- Tes yang membuktikan: ... (nama tes di folder mahasiswa/)
```

## Aturan ambigu dari docs/aturan-bisnis.md

Salin setiap pertanyaan ambigu (nomor 1 sampai 7) ke sini dan jawab. Contoh:

## A-01: batas waktu bentrok

- Pertanyaan: 09:00-11:00 dan 11:00-13:00 pada aset yang sama bentrok atau tidak?
- Keputusan: Tidak bentrok.
- Alasan: Jam selesai dianggap sebagai batas akhir pemakaian, jadi tepat pukul 11:00 aset sudah selesai dipakai dan langsung bisa digunakan peminjam berikutnya seperti jadwal kelas di kampus.
- Dampak ke kode: `JadwalPeminjaman.bentrok(Peminjaman)` memakai perbandingan `baru.getMulai().isBefore(p.getSelesai()) && baru.getSelesai().isAfter(p.getMulai())`.
- Tes yang membuktikan: `BatasBentrokTest.selesaiSamaDenganMulai`.

## A-03: status DIAJUKAN dalam kuota laptop

- Pertanyaan: Apakah peminjaman berstatus DIAJUKAN dihitung dalam kuota laptop?
- Keputusan: Tidak dihitung dalam kuota.
- Alasan: Status DIAJUKAN baru sebatas permohonan yang belum disetujui petugas/admin. Kuota laptop bertujuan membatasi jumlah fisik aset aktif yang sedang dipegang atau dijatahkan untuk peminjam, yaitu peminjaman berstatus DISETUJUI atau DIPINJAM.
- Dampak ke kode: `JadwalPeminjaman.ajukan(Peminjaman)` hanya menghitung peminjaman laptop peminjam yang berstatus `DISETUJUI` atau `DIPINJAM`.
- Tes yang membuktikan: `StatusDanKuotaTest.diajukanTidakDihitungDalamKuotaLaptop`.

## A-04: status DITOLAK dan DIBATALKAN pada jadwal

- Pertanyaan: Apakah peminjaman berstatus DITOLAK atau DIBATALKAN masih menempati jadwal?
- Keputusan: Tidak menempati jadwal (tidak dianggap bentrok).
- Alasan: Peminjaman yang ditolak atau dibatalkan berarti aset tidak jadi digunakan oleh peminjam pada slot waktu tersebut, sehingga jadwal harus dibebaskan agar aset dapat dipinjam oleh pihak lain.
- Dampak ke kode: `JadwalPeminjaman.bentrok(Peminjaman)` mengabaikan data peminjaman yang berstatus `DITOLAK` atau `DIBATALKAN`.
- Tes yang membuktikan: `StatusDanKuotaTest.peminjamanDitolakAtauDibatalkanTidakBentrok`.

## Asumsi lain

Tambahkan di sini keputusan lain yang Anda ambil: rumus denda progresif, perubahan skema database, format error API, dan seterusnya.

## A-02: rumus denda progresif

- Pertanyaan: bagaimana denda naik setelah batas tertentu?
- Keputusan: hari 1-7 sama dengan denda flat; setiap kelipatan minggu setelahnya menambah 10% dari denda flat pada hari itu (`dendaFlat * blokMinggu / 10`, dengan `blokMinggu = (hari - 1) / 7`).
- Alasan: tetap sederhana, tidak pernah lebih murah dari flat, dan pada hari ke-30 sudah 40% lebih mahal sehingga keterlambatan panjang terasa lebih berat.
- Dampak ke kode: `DendaProgresif.hitung(Aset, int)`.
- Tes yang membuktikan: `Minggu05AbstraksiTest.dendaProgresifMemenuhiSyaratMinimal`.

## A-05: pemetaan hierarki aset ke satu tabel

- Pertanyaan: bagaimana cara memetakan hierarki `Aset` (`Ruang`, `Laptop`, `AlatLab`) ke tabel relasional di PostgreSQL?
- Keputusan: tetap memakai satu tabel `aset` sesuai `sql/schema.sql` bawaan (single-table inheritance) tanpa mengubah skema. Kolom `jenis` dipakai sebagai penanda jenis subclass, sedangkan kolom khusus milik jenis lain diisi `NULL`.
- Alasan: jumlah jenis aset hanya tiga dan atribut khususnya sedikit, jadi satu tabel jauh lebih sederhana, tidak perlu `JOIN` saat membaca daftar aset, dan langsung cocok dengan `sql/schema.sql` serta pembersihan tabel di tes dosen.
- Dampak ke kode: `JdbcAsetDAO.simpan(Aset)` mengisi kolom sesuai `instanceof` dan `setNull` untuk kolom jenis lain; `JdbcAsetDAO.petakanBaris(ResultSet)` membaca kolom sesuai `JenisAset` lalu membuat objek lewat `AsetFactory.buat(...)` diikuti `setStatus` dan `setKondisi`.
- Tes yang membuktikan: `DaoAsumsiTest.simpanDanBacaAlatLabDalamSatuTabel`, `Minggu11DaoTest.simpanLaluCariRuang`, `Minggu11DaoTest.simpanLaluCariLaptop`.

## A-06: penanganan peminjam di JdbcPeminjamanDAO

- Pertanyaan: bagaimana `JdbcPeminjamanDAO.simpan` menangani data `Peminjam` yang belum ada di tabel `peminjam`, dan bagaimana `cariById` memuat data peminjam?
- Keputusan: saat `simpan(Peminjaman)`, DAO mengecek keberadaan aset dulu lewat `asetDao.cariByKode(...)` (tolak dengan `DataAksesException` bila aset belum ada), lalu menyisipkan peminjam dengan `INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING` sebelum `INSERT` ke `peminjaman`. Saat `cariById`, data peminjam diambil lewat `JOIN` dengan tabel `peminjam`, sedangkan aset dimuat lewat `asetDao.cariByKode(...)`.
- Alasan: di modul `core` belum ada `PeminjamDAO` khusus, sementara `seed.sql` hanya mengisi `P-01`. Dengan `ON CONFLICT DO NOTHING`, peminjam baru tetap bisa disimpan tanpa menimpa data peminjam yang sudah ada, tetapi aset tetap wajib tersimpan lebih dulu lewat `AsetDAO`. Memakai `JOIN` di `cariById` juga menghemat satu query terpisah ke tabel `peminjam`.
- Dampak ke kode: `JdbcPeminjamanDAO.simpan(Peminjaman)` dan `JdbcPeminjamanDAO.cariById(String)`.
- Tes yang membuktikan: `DaoAsumsiTest.simpanPeminjamanDenganPeminjamBaruOtomatisTersimpan`, `DaoAsumsiTest.simpanPeminjamanDenganAsetBelumAdaMelemparDataAksesException`.

## A-07: pemetaan AsetRequest ke atribut AsetFactory

- Pertanyaan: bagaimana `AsetRequest` dipetakan ke parameter `String... atribut` milik `AsetFactory.buat`, termasuk saat ada atribut yang bernilai `null`?
- Keputusan: `AsetService.atribut(AsetRequest)` memilih atribut berdasarkan `jenis` lewat `switch`. Untuk `RUANG`, `kapasitas` diubah ke `String` dengan `String.valueOf`; jika `null`, nilai `null` diteruskan apa adanya. Untuk `LAPTOP`, diambil `spesifikasi` dan `nomorInventaris`. Untuk `ALAT_LAB`, diambil `laboratorium` dan `tingkatRisiko`. Atribut milik jenis lain diabaikan. Jika `jenis` bernilai `null`, `atribut` mengembalikan array kosong dan `AsetFactory.buat` yang menolaknya.
- Alasan: validasi `null`, angka, dan nama enum sudah menjadi tugas `AsetFactory` dan konstruktor model, jadi service tidak perlu mengulang pengecekan yang sama. Array kosong saat `jenis` null aman karena `AsetFactory` memeriksa `jenis` lebih dulu sebelum jumlah atribut. Untuk `kapasitas` null, `String.valueOf` tidak boleh dipanggil langsung karena akan menghasilkan teks `"null"`; karena itu dicek dulu.
- Dampak ke kode: `AsetService.buat(AsetRequest)` dan `AsetService.atribut(AsetRequest)`.
- Tes yang membuktikan: `Minggu12AsetApiTest.membuatAsetMengembalikan201DanIsiAset`, `Minggu12AsetApiTest.mengambilAsetYangAda`.

## A-08: batas validasi anotasi dan validasi kondisional

- Pertanyaan: anotasi validasi Jakarta mana yang dipakai untuk atribut `AsetRequest` yang bergantung pada jenis aset?
- Keputusan: hanya atribut yang wajib untuk semua jenis yang diberi anotasi, yaitu `jenis` dengan `@NotNull` serta `kode` dan `nama` dengan `@NotBlank`. Atribut kondisional (`kapasitas`, `spesifikasi`, `nomorInventaris`, `laboratorium`, `tingkatRisiko`) tidak diberi anotasi dan validasinya tetap diserahkan ke `AsetFactory`/konstruktor model; pelanggarannya dipetakan ke HTTP 400 oleh `GlobalExceptionHandler`.
- Alasan: `kapasitas` hanya bermakna untuk `RUANG`, sedangkan `spesifikasi`/`nomorInventaris` untuk `LAPTOP` dan `laboratorium`/`tingkatRisiko` untuk `ALAT_LAB`. Jika atribut kondisional diberi `@NotNull` di level field, request jenis lain akan ikut ditolak. Validasi kondisional lewat anotasi kustom akan menduplikasi aturan yang sudah ada di modul `core`.
- Dampak ke kode: `AsetRequest`, `AsetController.buat` (memakai `@Valid`), dan `GlobalExceptionHandler` (handler `MethodArgumentNotValidException` dan `IllegalArgumentException`).
- Tes yang membuktikan: `Minggu13LanjutanApiTest.kodeKosongDitolakDenganPesanPerField`, `Minggu13LanjutanApiTest.jenisKosongDitolakDenganPesanPerField`, `Minggu13LanjutanApiTest.aturanDomainYangDilanggarMenjadi400`.
