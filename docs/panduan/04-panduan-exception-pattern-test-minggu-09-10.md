# 04. Panduan Exception, Design Pattern, dan Unit Test (Minggu 9–10)

Pada Minggu 9 dan 10, Anda melengkapi modul **`core/`** dengan penanganan kesalahan domain yang aman, penerapan pola **Factory** dan **Strategy**, serta menuliskan unit test buatan sendiri sebagai bukti atas keputusan desain Anda.

---

## Minggu 9: Exception Handling dan Konsistensi State

**Rujukan resmi:** [docs/minggu-09.md](../minggu-09.md) dan [docs/aturan-bisnis.md](../aturan-bisnis.md)

### Yang Dikerjakan
1. Custom exception di `core/src/main/java/id/ac/upb/asetpinjam/exception/`:
   - `PeminjamanBentrokException.java`
   - `KuotaHabisException.java`
   - `StatusTidakSahException.java`
2. `core/src/main/java/id/ac/upb/asetpinjam/model/Peminjaman.java` -> method `ubahStatus(StatusPeminjaman baru)`
3. `core/src/main/java/id/ac/upb/asetpinjam/jadwal/JadwalPeminjaman.java` -> method `ajukan(Peminjaman baru)`

### Langkah Pengerjaan & Checklist Aturan

#### 1. Perbaiki Konstruktor Custom Exception
Pastikan **tidak ada lagi teks `"TODO"`** di kelas exception mana pun. Buat konstruktor yang menerima data konteks dan membentuk pesan kesalahan yang jelas:
- `StatusTidakSahException(StatusPeminjaman asal, StatusPeminjaman tujuan)`: pesan wajib memuat nama status asal dan tujuan.
- `PeminjamanBentrokException(String kodeAset)`: pesan wajib memuat kode aset yang bentrok.
- `KuotaHabisException(String idPeminjam, int kuota)`: pesan wajib memuat ID peminjam dan angka kuotanya.

#### 2. Validasi Perpindahan Status di `Peminjaman.ubahStatus`
Gunakan tabel perpindahan sah dari `docs/aturan-bisnis.md` (pertimbangkan memakai `Map<StatusPeminjaman, Set<StatusPeminjaman>>` atau `switch` yang rapi):

| Status Asal | Status Tujuan yang Sah |
|---|---|
| `DIAJUKAN` | `DISETUJUI`, `DITOLAK` (atau `DIBATALKAN` jika Anda putuskan boleh di `docs/asumsi.md` butir 6) |
| `DISETUJUI` | `DIPINJAM`, `DIBATALKAN` |
| `DIPINJAM` | `DIKEMBALIKAN`, `TERLAMBAT` |
| `TERLAMBAT` | `DIKEMBALIKAN` |
| `DITOLAK`, `DIBATALKAN`, `DIKEMBALIKAN` | *(tidak ada — status akhir)* |

> **Aturan atomicity:** Jika `baru == null` atau perpindahan tidak sah, lempar `StatusTidakSahException` **sebelum** mengubah field `this.status`, sehingga objek tetap berada pada status semula yang valid.
>
> Jangan ubah `setStatusDariPenyimpanan(...)` karena method tersebut dipakai DAO saat membaca data dari database.

#### 3. Validasi Pengajuan di `JadwalPeminjaman.ajukan`
Urutan pemeriksaan sebelum memasukkan peminjaman ke `daftar`:
1. Tolak jika `baru == null` (`IllegalArgumentException`).
2. Periksa bentrok dengan `bentrok(baru)`. Jika bentrok, lempar `PeminjamanBentrokException`.
   - Putuskan di `docs/asumsi.md` (butir 7): apakah peminjaman berstatus `DITOLAK` atau `DIBATALKAN` masih dihitung menempati jadwal saat `bentrok(...)` mengecek daftar?
3. Periksa kuota laptop **hanya jika asetnya adalah `Laptop`** (`baru.getAset().getJenis() == JenisAset.LAPTOP`):
   - Hitung berapa peminjaman `LAPTOP` milik `baru.getPeminjam().getId()` yang sedang aktif (`DISETUJUI` atau `DIPINJAM` — dan catat di `docs/asumsi.md` apakah `DIAJUKAN` ikut dihitung atau tidak).
   - Jika jumlah aktif sudah `>= kuotaLaptop()`, lempar `KuotaHabisException`.
4. Tambahkan ke `daftar` **hanya setelah semua pemeriksaan lolos**.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 9
```

---

## Minggu 10: Design Pattern (Factory & Strategy) dan Unit Test Sendiri

**Rujukan resmi:** [docs/minggu-10.md](../minggu-10.md)

### Yang Dikerjakan
1. `core/src/main/java/id/ac/upb/asetpinjam/factory/AsetFactory.java` -> method `buat(...)`
2. `core/src/main/java/id/ac/upb/asetpinjam/denda/LayananDenda.java` -> konstruktor & `hitung(...)`
3. Folder tes mandiri: `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/` -> tulis **minimal 8 tes buatan sendiri** (tidak termasuk contoh bawaan `BatasBentrokTest`).
4. Laporan singkat di `docs/laporan-minggu-10.md` (atau sesuai arahan pengumpulan kelas) memakai template [docs/templates/laporan.md](../templates/laporan.md).

### Langkah 1 — Pola Factory (`AsetFactory.buat`)
`AsetFactory` menjadi satu pintu pembuatan objek `Aset` (juga akan dipakai ulang di DAO Minggu 11 dan Service Minggu 12):
- Validasi awal: `jenis` tidak boleh `null`, `atribut` tidak boleh `null` -> jika melanggar, lempar `IllegalArgumentException`.
- Cocokkan jenis dan jumlah elemen `atribut`:
  - `RUANG` (butuh 1 atribut): `atribut[0]` diparsing dengan `Integer.parseInt(...)` menjadi `kapasitas`. Bungkus `NumberFormatException` menjadi `IllegalArgumentException` agar pesan error seragam.
  - `LAPTOP` (butuh 2 atribut): `[spesifikasi, nomorInventaris]`.
  - `ALAT_LAB` (butuh 2 atribut): `[laboratorium, tingkatRisiko]`. Parsing `tingkatRisiko` memakai `TingkatRisiko.valueOf(...)` (pertimbangkan `.trim().toUpperCase()`), dan bungkus kesalahan enum menjadi `IllegalArgumentException`.
- Jika panjang `atribut` tidak cocok untuk jenis tersebut, lempar `IllegalArgumentException`.

### Langkah 2 — Pola Strategy (`LayananDenda`)
`LayananDenda` memisahkan **siapa yang meminta perhitungan** dari **algoritma perhitungannya** (`AturanDenda`):
- Simpan `AturanDenda` dalam field `private final`.
- Konstruktor `LayananDenda(AturanDenda aturan)` wajib menolak `null` dengan `IllegalArgumentException`.
- Method `hitung(Aset aset, int hariTerlambat)` mendelegasikan perhitungan ke `aturan.hitung(aset, hariTerlambat)`.

### Langkah 3 — Menulis Minimal 8 Unit Test Sendiri
Letakkan berkas tes baru di paket `id.ac.upb.asetpinjam.mahasiswa`, misalnya `AsumsiBisnisTest.java` atau `AturanMahasiswaTest.java`.

Gunakan struktur **AAA (Arrange – Act – Assert)** dengan JUnit 5 (`@Test`) dan AssertJ (`assertThat`, `assertThatThrownBy`):

```java
package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AturanMahasiswaTest {

    @Test
    void contohTesKeputusanAsumsi() {
        // Arrange: siapkan aset, peminjam, jadwal, atau layanan denda
        // Act: jalankan method yang diuji
        // Assert: verifikasi hasil atau exception yang diharapkan
    }
}
```

#### Ide 8+ Tes yang Bernilai Tinggi (Mencakup `docs/asumsi.md`)
Pastikan setiap keputusan di [docs/asumsi.md](../asumsi.md) punya minimal satu tes pembuktian:
1. **A-01 (Batas bentrok):** `09:00–11:00` dan `11:00–13:00` pada aset yang sama (sesuai `BatasBentrokTest`).
2. **A-02 (Pembulatan denda / keterlambatan menit/jam):** aturan pembulatan yang Anda putuskan saat terlambat sebagian hari.
3. **A-03 (Pinjam aset sama di hari yang sama):** dua slot waktu terpisah pada hari yang sama oleh peminjam yang sama.
4. **A-04 / A-05 (Kondisi rusak / penolakan saat tidak tersedia):** misalnya `bisaDipinjam()` mengembalikan `false` bila `RUSAK_BERAT` atau `StatusAset.RUSAK`.
5. **A-06 (Pembatalan mendadak / pembatalan `DIAJUKAN`):** bukti perpindahan status atau penolakan pembatalan sesuai keputusan Anda.
6. **A-07 (Status `DITOLAK`/`DIBATALKAN` di jadwal & `DIAJUKAN` di kuota):** bukti apakah slot `DIBATALKAN` bisa dipakai pengajuan baru dan bagaimana kuota laptop dihitung.
7. **Denda progresif & Strategy:** buktikan `DendaProgresif` pada hari ke-30 lebih besar daripada `DendaFlat` dan `LayananDenda` menukar strategi dengan mulus.
8. **Varian NIM & Factory:** buktikan `AsetFactory` menolak atribut salah jumlah/angka rusak dan `hitungDenda` cocok dengan tarif `Varian.aktif().dendaPerHari`.

### Langkah 4 — Menulis Laporan Singkat
Salin struktur dari [docs/templates/laporan.md](../templates/laporan.md) dan jelaskan secara ringkas mengapa tes-tes yang Anda pilih paling penting untuk mengawal aturan bisnis sistem Anda.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 10
```
Pastikan seluruh tes dosen (`Minggu01Test` s.d. `Minggu10PatternTest`) **dan** minimal 8 tes di folder `mahasiswa/` lulus semua.

---

**Navigasi:** [Sebelumnya: 03. OOP Dasar (Minggu 1–7) & UTS](03-panduan-oop-dasar-minggu-01-07.md) | [Daftar Isi](README.md) | **Berikutnya:** [05. Setting PostgreSQL, Docker, dan JDBC/DAO (Minggu 11)](05-setting-postgresql-docker-dan-jdbc-minggu-11.md)
