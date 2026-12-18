# Catatan Minggu 12: REST API Dasar dengan Spring Boot

## Yang saya kerjakan

Minggu ini saya mengisi `AsetController` dan `AsetService` untuk endpoint `/api/aset`: membuat aset (`POST`), menampilkan daftar (`GET`), mencari berdasarkan kode (`GET /{kode}`), dan menghapus (`DELETE /{kode}`). Controller saya biarkan tipis dan hanya memanggil `AsetService`, sedangkan pembuatan objek aset tetap lewat `AsetFactory.buat` dari modul `core`. Saya juga menambahkan handler `AsetTidakDitemukanException` di `GlobalExceptionHandler` agar responsnya 404, mencatat keputusan pemetaan di `docs/asumsi.md` (`A-07`), lalu menaikkan `minggu-aktif.txt` ke `12`.

## Keputusan desain

Untuk memetakan `AsetRequest` ke parameter `String... atribut` milik `AsetFactory`, saya buat method bantu `atribut(AsetRequest)` di `AsetService` yang memilih atribut sesuai `jenis` lewat `switch` (tercatat di `A-07` pada `docs/asumsi.md`). `RUANG` hanya meneruskan `kapasitas` yang diubah ke `String`, `LAPTOP` meneruskan `spesifikasi` dan `nomorInventaris`, sedangkan `ALAT_LAB` meneruskan `laboratorium` dan `tingkatRisiko`. Atribut yang tidak dipakai jenis lain saya abaikan begitu saja.

Untuk atribut yang `null`, saya sengaja tidak menambah validasi baru di service karena `AsetFactory` dan konstruktor model sudah menolak `kapasitas` null, angka tidak valid, atau enum risiko yang salah dengan `IllegalArgumentException`. Satu hal yang perlu diperhatikan: `kapasitas` bertipe `Integer`, jadi kalau langsung di-`String.valueOf` saat null hasilnya teks `"null"`, bukan null. Karena itu saya cek dulu dengan ternary. Kalau `jenis` sendiri null, `atribut` mengembalikan array kosong dan `AsetFactory.buat` langsung menolaknya di pengecekan pertama.

Di controller, `POST` mengembalikan `ResponseEntity.status(HttpStatus.CREATED).body(...)`, `DELETE` mengembalikan `204 No Content`, dan sisanya mengembalikan langsung hasil service. Logika 404 saya taruh di service dan dipetakan lewat `GlobalExceptionHandler` supaya controller tidak perlu tahu urusan status error.

## Kendala

Awalnya saya sempat bingung karena `AsetTidakDitemukanException` yang dilempar dari service kalau tidak ditangani akan jadi respons 500, padahal tes meminta 404. Setelah melihat `GlobalExceptionHandler` dan `KesalahanApi` yang sudah disediakan, saya tambahkan satu method `@ExceptionHandler` untuk exception itu. Bagian pemetaan atribut juga sempat kepikiran bikin kelas mapper terpisah, tapi akhirnya tidak jadi karena satu `switch` kecil di service sudah cukup.

Saat menjalankan `.\scripts\uji.ps1`, seluruh tes inti minggu 1 sampai 11 tetap hijau (13 tes DAO tetap di-skip karena database lokal belum aktif seperti minggu lalu) dan 6 tes `Minggu12AsetApiTest` lulus semua. Tes minggu 13 tidak ikut jalan karena tag-nya `week13` dan `minggu-aktif.txt` baru sampai 12.

## Penggunaan AI

- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: implementasi `AsetController`, `AsetService`, handler 404 di `GlobalExceptionHandler`, serta penyusunan catatan `A-07` dan berkas catatan ini
- Prompt utama: Membantu Mengimplementasikan AsetController dan AsetService berdasarkan spesifikasi di `docs/minggu-12.md`
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Saya tidak mengambil saran penambahan fitur seperti pengecekan kode ganda (status 409), anotasi validasi lanjutan, ataupun LaporanController.
- Satu hal yang saya pahami lebih baik sekarang: alur controller, service, dan repository jadi lebih jelas saat controller benar-benar hanya meneruskan permintaan; penentuan status 201/204 cukup lewat `ResponseEntity`, sedangkan error domain seperti aset tidak ditemukan lebih rapi kalau dipetakan terpusat di `@RestControllerAdvice`.
