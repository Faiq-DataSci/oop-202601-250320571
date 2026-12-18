# Catatan Minggu 13: REST API Lanjutan dan Modern OOP

## Yang saya kerjakan

Minggu ini saya melengkapi validasi input pada `AsetRequest` dengan anotasi Jakarta (`@NotNull` untuk `jenis`, `@NotBlank` untuk `kode` dan `nama`) lalu menambahkan `@Valid` di `AsetController.buat`. Saya juga memperluas `GlobalExceptionHandler` agar `MethodArgumentNotValidException` menjadi 400 dengan pesan per field, `IllegalArgumentException` dari `AsetFactory`/model menjadi 400 dengan `pesan`, dan `AsetSudahAdaException` menjadi 409, semuanya dalam bentuk `KesalahanApi`. Di `AsetService.buat` saya menambahkan pengecekan kode ganda lewat `repository.cariByKode` sebelum aset dibuat, sedangkan `LaporanController.asetPerJenis` sekarang menghitung jumlah aset per jenis dengan stream (`Collectors.groupingBy` dan `Collectors.counting`). Saya menambahkan record generik `Halaman<T>` beserta tesnya, mencatat keputusan validasi di `docs/asumsi.md` (`A-08`), dan menaikkan `minggu-aktif.txt` ke `13`.

## Keputusan desain

Untuk validasi, saya hanya memberi anotasi pada atribut yang wajib untuk semua jenis aset (dicatat di `A-08` pada `docs/asumsi.md`). `kapasitas` hanya dipakai `RUANG`, `spesifikasi`/`nomorInventaris` hanya untuk `LAPTOP`, dan `laboratorium`/`tingkatRisiko` hanya untuk `ALAT_LAB`, jadi memberi `@NotNull` di level field justru akan menolak request jenis lain. Pemeriksaan atribut kondisional tetap diserahkan ke `AsetFactory` dan konstruktor model, lalu `IllegalArgumentException` yang dilempar dipetakan menjadi 400 oleh `GlobalExceptionHandler`. Dengan begitu aturan domain tidak diduplikasi dan tetap ada di modul `core`.

Untuk error, semua exception diterjemahkan ke record `KesalahanApi` di satu tempat. Handler `MethodArgumentNotValidException` mengubah setiap `FieldError` menjadi pasangan `field -> defaultMessage` di map `kesalahan` (memakai `putIfAbsent` agar satu field tidak menimpa pesan lain), sedangkan error non-validasi memakai `Map.of()` dan pesannya di kolom `pesan`. Kode ganda sengaja dicek di `AsetService.buat` sebelum `AsetFactory.buat`, karena `InMemoryAsetRepository.simpan` memakai `Map.put` yang akan menimpa data lama kalau tidak dijaga.

Untuk Generics, saya membuat record `Halaman<T>(List<T> isi, int halaman, int ukuran, long total)` di paket `api.umum` dengan metode statis `dari(List<T>, int, int)`. Tipe parameter `T` membuat isi halaman tetap aman tipe — misalnya `Halaman<AsetResponse>` atau `Halaman<String>` — tanpa perlu cast dan tanpa membuat kelas terpisah untuk tiap jenis data. Logika pemotongan halaman ditulis sekali dan bisa dipakai ulang untuk semua tipe daftar; itu sebabnya saya menanggapnya bermakna, bukan sekadar latihan sintaks.

## Kendala

Awalnya saya mengira semua atribut di `AsetRequest` bisa langsung diberi `@NotNull`, tetapi saat dibaca ulang, request `LAPTOP` tidak mengirim `kapasitas` sehingga akan ikut ditolak. Saya akhirnya membatasi anotasi ke tiga field wajib umum dan menyerahkan sisanya ke `AsetFactory`. Karena `@Valid` juga belum terpasang di controller, anotasi di record sempat tidak berpengaruh; setelah `@Valid` ditambahkan, barulah Spring memicu `MethodArgumentNotValidException`.

Saat menjalankan `.\scripts\uji.ps1`, container PostgreSQL dari Docker sudah aktif dan variabel `DB_URL`, `DB_USER`, `DB_PASSWORD` dimuat dari `.env`, sehingga seluruh tes minggu 1 sampai 13 berjalan tanpa skip: 90 tes di modul `core` (termasuk 10 tes `Minggu11DaoTest` dan 3 tes `DaoAsumsiTest`) dan 16 tes di modul `api` (6 tes `Minggu12AsetApiTest`, 7 tes `Minggu13LanjutanApiTest`, dan 3 tes `HalamanTest`) semuanya lulus.

## Penggunaan AI

- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: implementasi validasi `AsetRequest` dan `@Valid` di `AsetController`, handler di `GlobalExceptionHandler`, pengecekan kode ganda di `AsetService`, `LaporanController.asetPerJenis`, kelas generik `Halaman<T>` beserta `HalamanTest`, serta penyusunan `A-08` dan berkas catatan ini
- Prompt utama: Jelaskan minggu 13 beserta tujuan implementasinya berkas pendukung minggu 13 (`minggu-aktif.txt`)
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Saya menolak memasang `@NotNull` pada `kapasitas` dan atribut kondisional lain karena akan menolak jenis aset lain, sehingga validasi kondisional tetap diserahkan ke `AsetFactory`. Saya juga memilih `Halaman<T>` sebagai pembungkus generik yang berdiri sendiri dengan tes buatan sendiri, daripada mengubah respons `GET /api/aset` yang sudah diuji pada Minggu 12.
- Satu hal yang saya pahami lebih baik sekarang: validasi input di lapisan API dan aturan domain di modul `core` sebaiknya tidak saling menduplikasi; DTO cukup memvalidasi hal umum, `AsetFactory` tetap menjadi penjaga aturan per jenis, dan `@RestControllerAdvice` yang menyeragamkan semua kegagalan menjadi `KesalahanApi`.
