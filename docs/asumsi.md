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

## A-09: pembulatan keterlambatan parsial (aturan ambigu no. 2)

- Pertanyaan: Bagaimana denda dihitung bila terlambat 1 menit atau 25 jam? (Sistem hanya mengenal hari bulat pada `hitungDenda`.)
- Keputusan: Dibulatkan ke atas (*ceiling*) per blok 24 jam penuh (`((detik - 1) / 86_400) + 1`). Terlambat 1 menit = 1 hari, tepat 24 jam = 1 hari, 25 jam = 2 hari; tepat waktu atau lebih awal = 0 hari.
- Alasan: Menjaga kepastian agar keterlambatan sekecil apa pun tetap tercatat dan mendorong kedisiplinan pengembalian. Rumus murni bilangan bulat menghindari kesalahan pembulatan floating-point.
- Dampak ke kode: `LayananDenda.hitungHariTerlambat(LocalDateTime, LocalDateTime)` yang dipanggil oleh `PeminjamanService.kembalikan(...)`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.terlambatParsialDibulatkanKeAtas`.

## A-10: peminjaman berulang aset sama di hari yang sama (aturan ambigu no. 3)

- Pertanyaan: Bolehkah satu peminjam meminjam aset yang sama dua kali pada hari yang sama?
- Keputusan: Boleh, selama rentang waktunya tidak bentrok dan tetap mematuhi batas durasi ruang serta kuota laptop.
- Alasan: Penggunaan kampus wajar terjadi dalam dua sesi terpisah pada hari yang sama (mis. kuliah pagi 08:00-10:00 dan rapat sore 13:00-15:00). Pembatasan cukup berdasar bentrok waktu, bukan tanggal kalender.
- Dampak ke kode: `JadwalPeminjaman.ajukan(Peminjaman)` hanya memeriksa bentrok rentang waktu, batas durasi ruang, dan kuota laptop tanpa membatasi kombinasi `(peminjam, aset, tanggal)`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.peminjamSamaBolehMeminjamAsetSamaDuaKaliDiHariYangSamaJikaTidakBentrok`.

## A-11: tanggung jawab kerusakan tanpa saksi (aturan ambigu no. 4)

- Pertanyaan: Siapa menanggung biaya bila kondisi aset saat kembali lebih buruk dan tidak ada saksi?
- Keputusan: Peminjam terakhir yang tercatat pada transaksi serah terima menanggung biaya kerusakan. Jika kondisi kembali `RUSAK_BERAT`, status aset diubah menjadi `RUSAK`; selain itu status kembali `TERSEDIA` dengan kondisi terbaru tercatat.
- Alasan: Kondisi awal tercatat saat serah terima menjadi acuan yang paling adil dan dapat diaudit saat tidak ada saksi.
- Dampak ke kode: `Peminjaman.apakahKondisiMemburuk(Kondisi, Kondisi)` (urutan tingkat keparahan eksplisit `BAIK < RUSAK_RINGAN < RUSAK_BERAT`), `PeminjamanService.kembalikan(...)`, dan field `peminjamMenanggungBiaya` pada `PeminjamanResponse`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.kondisiKembaliLebihBurukMenandaiTanggungJawabPeminjam`, `PeminjamanApiTest.fr5Fr6Fr7PengembalianDendaProgresifDanLaporanPeriode`.

## A-12: pengajuan DISETUJUI saat aset rusak sebelum serah terima (aturan ambigu no. 5)

- Pertanyaan: Apa yang terjadi pada pengajuan yang sudah disetujui bila aset dinyatakan rusak sebelum serah terima?
- Keputusan: Serah terima ditolak (HTTP 409) dan peminjaman berstatus `DISETUJUI` dibatalkan otomatis menjadi `DIBATALKAN`.
- Alasan: Aturan pasti melarang peminjaman aset berstatus `RUSAK` atau berkondisi `RUSAK_BERAT`. Membatalkan otomatis mencegah jadwal terkunci dan membebaskan kuota laptop peminjam.
- Dampak ke kode: `JadwalPeminjaman.batalkanJikaAsetRusak(Aset)` dan pengecekan `asetRusak` di `PeminjamanService.pinjam(String)`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.pengajuanDisetujuiDibatalkanSaatAsetRusakSebelumSerahTerima`, `PeminjamanApiTest.fr5A12AsetRusakSebelumSerahTerimaMembatalkanOtomatis`.

## A-13: pembatalan mendadak dan transisi DIAJUKAN ke DIBATALKAN (aturan ambigu no. 6)

- Pertanyaan: Apakah pembatalan mendadak (kurang dari 1 jam sebelum mulai) dikenai sanksi? Bolehkah `DIAJUKAN` langsung `DIBATALKAN`?
- Keputusan: Pembatalan kurang dari 1 jam sebelum waktu mulai tidak dikenai denda uang, tetapi ditandai `pembatalanMendadak = true` sebagai catatan riwayat (tepat 1 jam sebelum mulai belum dianggap mendadak). Status `DIAJUKAN` tidak boleh langsung `DIBATALKAN`; untuk membatalkannya petugas harus memakai `DITOLAK`.
- Alasan: Konsisten dengan tabel perpindahan status aturan pasti (`DIAJUKAN -> DISETUJUI, DITOLAK`; `DISETUJUI -> DIPINJAM, DIBATALKAN`) dan menjaga kesederhanaan aturan denda agar hanya berlaku pada keterlambatan pengembalian.
- Dampak ke kode: `Peminjaman.ubahStatus(StatusPeminjaman)` tetap menolak `DIAJUKAN -> DIBATALKAN`; `Peminjaman.isPembatalanMendadak(LocalDateTime)` dan `PeminjamanService.batalkan(String, BatalkanRequest)`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.diajukanTidakBolehLangsungDibatalkan`, `AturanAmbiguMinggu14Test.pembatalanKurangDariSatuJamDitandaiMendadakTanpaDenda`, `PeminjamanApiTest.a13AturanPembatalanApi`.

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

## A-14: batas durasi peminjaman ruang sesuai varian NIM

- Pertanyaan: di mana batas durasi peminjaman ruang (`Varian.aktif().batasDurasiJam`, yaitu 6 jam untuk NIM `250320571`) diperiksa?
- Keputusan: diperiksa langsung di `JadwalPeminjaman.ajukan(Peminjaman)` hanya untuk `JenisAset.RUANG`. Durasi tepat sama dengan batas (6 jam) diperbolehkan; lebih dari batas ditolak dengan `IllegalArgumentException` (HTTP 400 di API).
- Alasan: menempatkan aturan di `core` membuat baik pemanggil modul `core` maupun `PeminjamanService` di `api` mematuhi batas yang sama tanpa duplikasi logika.
- Dampak ke kode: `JadwalPeminjaman.ajukan(Peminjaman)`.
- Tes yang membuktikan: `AturanAmbiguMinggu14Test.durasiRuangMelebihiBatasVarianDitolakSedangkanTepatBatasDiterima`, `PeminjamanApiTest.fr2Fr3BentrokDanBatasDurasiRuangDitolak`.

## A-15: integrasi profil `jdbc`, perubahan skema SQL, dan pemetaan error API minggu 14

- Pertanyaan: bagaimana menyambungkan API ke PostgreSQL tanpa merusak tes Minggu 12-13, dan bagaimana menyimpan hasil pengembalian?
- Keputusan:
  - `JdbcAsetRepository` (membungkus `JdbcAsetDAO`) dan `JdbcPeminjamanRepository` (membungkus `JdbcPeminjamanDAO`) memakai `@Profile("jdbc")` dan `@Primary`, sehingga profil default (tes otomatis Minggu 12-13 dan `PeminjamanApiTest`) tetap memakai repositori in-memory sedangkan Docker Compose memakai `SPRING_PROFILES_ACTIVE=jdbc`.
  - Interface `AsetRepository` dan `InMemoryAsetRepository` bawaan dosen tidak diubah; pembaruan aset ditangani lewat interface terpisah `AsetPembaruan`.
  - `sql/schema.sql` ditambah 3 kolom kompatibel mundur pada tabel `peminjaman`: `tanggal_kembali TIMESTAMP`, `kondisi_kembali VARCHAR(20)`, dan `denda BIGINT NOT NULL DEFAULT 0`. Untuk volume Docker lama yang sudah pernah diinisialisasi sebelum perubahan ini, jalankan `docker compose down -v` lalu `docker compose up --build`.
  - Laporan per periode (`GET /api/laporan/peminjaman`) memfilter berdasarkan kolom `mulai` dalam rentang `[mulai, selesai]` inklusif.
  - `GlobalExceptionHandler` memetakan `PeminjamanTidakDitemukanException` -> `404`, konflik aturan bisnis (`PeminjamanBentrokException`, `KuotaHabisException`, `StatusTidakSahException`, `AsetTidakTersediaException`) -> `409`, dan `DataAksesException` -> `409` untuk SQLState `23505` atau `500` untuk error DB lainnya.
  - Persetujuan `FR-4`: bila query param `peran` dikirim pada `POST /api/peminjaman/{id}/setujui`, `RUANG`/`LAPTOP` menerima `ADMIN`/`PETUGAS`, `ALAT_LAB` risiko `TINGGI` wajib `KEPALA_LAB`/`ADMIN`, dan risiko lain menerima `KEPALA_LAB`/`ADMIN`/`PETUGAS`.
- Alasan: seluruh kontrak dosen tetap utuh, tes lama tetap hijau, dan seluruh alur FR-1 sampai FR-7 berjalan konsisten baik secara in-memory maupun dengan PostgreSQL.
- Dampak ke kode: `JdbcAsetRepository`, `AsetPembaruan`, `JdbcPeminjamanRepository`, `PeminjamanService`, `PeminjamanController`, `LaporanController`, `GlobalExceptionHandler`, `JdbcPeminjamanDAO`, `sql/schema.sql`, `Dockerfile`, `docker-compose.yml`.
- Tes yang membuktikan: `JdbcRepositoryTest`, `PeminjamanApiTest`, `Minggu11DaoTest`, `Minggu12AsetApiTest`, `Minggu13LanjutanApiTest`.
