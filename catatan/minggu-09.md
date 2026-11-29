# Catatan Minggu 09: Exception Handling

## Yang saya kerjakan

Minggu ini saya mengimplementasikan penanganan error berbasis domain exception pada proyek Aset-Pinjam. Saya melengkapi tiga kelas exception yaitu `PeminjamanBentrokException`, `KuotaHabisException`, dan `StatusTidakSahException` dengan konstruktor yang membawa pesan informatif tanpa teks "TODO". Pada kelas `Peminjaman`, saya membuat validasi transisi status di method `ubahStatus()` agar hanya memperbolehkan alur yang sah sesuai aturan bisnis, serta memastikan status tidak berubah saat transisi ditolak. Selain itu, saya melengkapi method `ajukan()` di `JadwalPeminjaman` untuk mendeteksi bentrok jadwal dan kuota laptop aktif, serta menulis asumsi dan tes pembuktiannya di folder `mahasiswa/`.

## Keputusan desain

Untuk status peminjaman pada jadwal, saya memutuskan bahwa pengajuan yang berstatus `DITOLAK` atau `DIBATALKAN` tidak lagi menempati jadwal atau dianggap bentrok (lihat `A-04` di `docs/asumsi.md`). Alasannya adalah agar slot waktu aset yang batal dipinjam bisa langsung dimanfaatkan oleh mahasiswa atau peminjam lain.

Terkait kuota laptop, saya memutuskan bahwa status `DIAJUKAN` tidak dihitung ke dalam kuota aktif peminjam (lihat `A-03` di `docs/asumsi.md`). Kuota hanya membatasi peminjaman yang sudah berstatus `DISETUJUI` atau `DIPINJAM` karena pada status `DIAJUKAN` peminjam belum tentu mendapatkan laptop tersebut sebelum diverifikasi petugas.

Untuk ketiga exception, saya menyediakan konstruktor yang langsung menerima argumen data domain (seperti kode aset, ID peminjam, kuota, atau status asal dan tujuan). Dengan begitu, pesan error dapat langsung dibentuk secara terstandar tanpa mengandalkan string manual dari luar.

## Kendala

Tantangan minggu ini adalah menjaga konsistensi status objek saat terjadi kesalahan. Di `ubahStatus()`, saya harus memastikan state objek tidak berubah jika perpindahan status tidak valid. Saya mengatasinya dengan mengecek keabsahan transisi terlebih dahulu lewat helper method `isPerpindahanSah()`, dan baru mengubah nilai field setelah validasi lolos.

Kendala lainnya adalah memastikan filter kuota laptop di `ajukan()` hanya menghitung aset bertipe laptop milik peminjam yang bersangkutan dengan status `DISETUJUI` atau `DIPINJAM`, tanpa memblokir peminjaman aset jenis lain seperti ruang atau alat laboratorium.

## Penggunaan AI

- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: Pengecekan logika transisi status pada `ubahStatus()`, penyusunan pesan informatif pada kelas exception, dan pembuatan kelas tes `StatusDanKuotaTest`
- Prompt utama: bantu implementasikan ubahStatus di Peminjaman dan ajukan di JadwalPeminjaman sesuai aturan bisnis minggu 9, lalu buatkan unit test di folder mahasiswa untuk membuktikan asumsi status DITOLAK/DIBATALKAN dan kuota laptop
- Yang saya ubah atau tolak dari saran AI, dan alasannya: AI sempat menyarankan untuk langsung menghapus objek dari `daftar` di `JadwalPeminjaman` ketika statusnya berubah jadi `DIBATALKAN`. Saya tolak karena data riwayat peminjaman tetap perlu disimpan untuk pencatatan dan log, jadi cukup mengecualikan status tersebut saat pengecekan `bentrok()` tanpa menghapus objeknya dari daftar.
- Satu hal yang saya pahami lebih baik sekarang: Exception domain sangat membantu membedakan berbagai jenis kegagalan bisnis (seperti kuota habis vs jadwal bentrok) dibandingkan sekadar memakai generic exception. Selain itu, menjaga keadaan objek tetap konsisten (state rollback/immutability saat gagal) adalah prinsip penting dalam OOP agar sistem tidak berada dalam kondisi corrupt saat exception dilempar.
