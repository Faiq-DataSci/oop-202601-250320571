# 03. Panduan OOP Dasar (Minggu 1–7) dan Persiapan UTS (Minggu 8)

Seluruh pekerjaan pada Minggu 1–7 berada di modul **`core/`**. Pada tahap ini Anda membangun fondasi domain **Aset-Pinjam** sebelum masuk ke exception, design pattern, database, dan REST API.

> **Prinsip pengerjaan:** Kerjakan urut per minggu. Pastikan tes minggu sebelumnya tetap hijau saat Anda melangkah ke minggu berikutnya.

---

## Minggu 1: Paradigma Pemrograman dan Setup

**Rujukan resmi:** [docs/minggu-01.md](../minggu-01.md)

### Yang Dikerjakan
1. Isi `core/src/main/resources/mahasiswa.properties` (`nim=` dan `nama=`).
2. Lengkapi `TODO` di:
   - `core/src/main/java/id/ac/upb/asetpinjam/minggu01/HelloProsedural.java`
   - `core/src/main/java/id/ac/upb/asetpinjam/minggu01/HelloOOP.java`
   - `core/src/main/java/id/ac/upb/asetpinjam/minggu01/HelloFungsional.java`

### Langkah Pengerjaan & Checklist Aturan
- **Gaya Prosedural:** tulis fungsi `static` yang mengembalikan teks sapaan.
- **Gaya OOP:** simpan data (`nama`, `nim`) pada field `private` dalam class dan akses/bentuk teks lewat method objek.
- **Gaya Fungsional:** kembalikan sebuah lambda (`Supplier<String>` atau fungsi sejenis sesuai kerangka file) yang menghasilkan teks sapaan.
- Pastikan ketiga output sama-sama memuat kata `"Aset-Pinjam"`, nama Anda, dan NIM Anda.
- Isi `catatan/minggu-01.md` beserta perbandingan kelebihan dan keterbatasan ketiga paradigma.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 1
```

---

## Minggu 2: Class, Object, dan Encapsulation

**Rujukan resmi:** [docs/minggu-02.md](../minggu-02.md)

### Yang Dikerjakan
- `core/src/main/java/id/ac/upb/asetpinjam/model/Aset.java`

### Langkah Pengerjaan & Checklist Aturan
1. Deklarasikan seluruh field sebagai `private`: `kode`, `nama`, `status`, `kondisi`.
2. Pada konstruktor `Aset(String kode, String nama)`:
   - Tolak jika `kode` atau `nama` `null` atau kosong/spasi saja (`isBlank()`), lempar `IllegalArgumentException`.
   - Jika Anda memilih menormalisasi kode (misalnya `trim()` atau huruf besar), catat keputusannya di `docs/asumsi.md`.
   - Set nilai awal `status = StatusAset.TERSEDIA` dan `kondisi = Kondisi.BAIK`.
3. Sediakan getter untuk keempat field. **Jangan** membuat `setKode(...)` karena kode aset bersifat tetap.
4. Pada `setNama`, `setStatus`, dan `setKondisi`, validasi input tidak boleh `null` (dan `nama` tidak boleh blank) dengan melempar `IllegalArgumentException`.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 2
```

---

## Minggu 3: Inheritance

**Rujukan resmi:** [docs/minggu-03.md](../minggu-03.md)

### Yang Dikerjakan
- `core/src/main/java/id/ac/upb/asetpinjam/model/Ruang.java`
- `core/src/main/java/id/ac/upb/asetpinjam/model/Laptop.java`
- `core/src/main/java/id/ac/upb/asetpinjam/model/AlatLab.java`

### Langkah Pengerjaan & Checklist Aturan
1. Pastikan ketiga kelas mewarisi `Aset` (`extends Aset`) dan memanggil `super(kode, nama)` di baris pertama konstruktor agar validasi induk tetap berjalan.
2. Tambahkan field `private` khas dan getter-nya masing-masing:
   - `Ruang`: `kapasitas` (`int`) — wajib `> 0`, jika `<= 0` lempar `IllegalArgumentException`.
   - `Laptop`: `spesifikasi` (`String`) dan `nomorInventaris` (`String`) — keduanya tidak boleh `null`/blank.
   - `AlatLab`: `laboratorium` (`String`) tidak boleh `null`/blank, dan `tingkatRisiko` (`TingkatRisiko`) tidak boleh `null`.
3. Override `getJenis()` pada tiap subclass agar mengembalikan `JenisAset.RUANG`, `JenisAset.LAPTOP`, dan `JenisAset.ALAT_LAB`.
4. Pada `catatan/minggu-03.md`, tuliskan satu contoh kasus di sistem ini di mana *composition* lebih cocok dibanding *inheritance* (misalnya hubungan jadwal/aturan denda dengan aset, atau peran peminjam).

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 3
```

---

## Minggu 4: Polymorphism (Overriding dan Overloading)

**Rujukan resmi:** [docs/minggu-04.md](../minggu-04.md)

### Yang Dikerjakan
- `Aset.java`, `Ruang.java`, `Laptop.java`, `AlatLab.java` (method `hitungDenda(int hariTerlambat)`)
- `core/src/main/java/id/ac/upb/asetpinjam/katalog/KatalogAset.java` (dua method `cari(...)`)

### Langkah Pengerjaan & Checklist Aturan
1. **Overriding `hitungDenda(int hariTerlambat)`:**
   - Jika `hariTerlambat < 0`, lempar `IllegalArgumentException`.
   - Jika `hariTerlambat == 0`, kembalikan `0`.
   - Ambil tarif dasar varian Anda melalui `Varian.aktif().dendaPerHari` (jangan menulis angka tarif manual agar cocok dengan NIM Anda).
   - Hitung: `(long) hariTerlambat * multiplier * Varian.aktif().dendaPerHari` dengan multiplier: `Ruang = 1`, `Laptop = 2`, `AlatLab = 4`.
   - Tip desain bersih: buat helper `protected long hitungDendaDenganMultiplier(int hariTerlambat, int multiplier)` di `Aset` (atau gunakan `long` sebelum perkalian agar tidak overflow) sehingga validasi hari tidak diduplikasi di ketiga subclass.
2. **Overloading `KatalogAset.cari(...)`:**
   - `cari(String kata)`: kembalikan daftar aset yang namanya mengandung `kata` secara *case-insensitive* (perhatikan jika `kata` kosong/`null` atau daftar kosong).
   - `cari(String kata, JenisAset jenis)`: lakukan pencocokan nama yang sama, tetapi disaring hanya untuk `aset.getJenis() == jenis`. Anda dapat memanggil `cari(kata)` lalu menyaring hasilnya agar tidak menduplikasi logika pencarian.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 4
```

---

## Minggu 5: Abstraction (Abstract Class dan Interface)

**Rujukan resmi:** [docs/minggu-05.md](../minggu-05.md)

### Yang Dikerjakan
- `Aset.java`: implementasi `bisaDipinjam()`, ubah class menjadi `abstract`, ubah `hitungDenda(int)` menjadi `abstract`.
- `core/src/main/java/id/ac/upb/asetpinjam/denda/DendaFlat.java`
- `core/src/main/java/id/ac/upb/asetpinjam/denda/DendaProgresif.java`

### Langkah Pengerjaan & Checklist Aturan
1. Pada `Aset.java`:
   - Isi `bisaDipinjam()`: kembalikan `true` hanya jika `status == StatusAset.TERSEDIA` **dan** `kondisi != Kondisi.RUSAK_BERAT`.
   - Ubah deklarasi class menjadi `public abstract class Aset implements DapatDipinjam`.
   - Ubah `getJenis()` dan `hitungDenda(int hariTerlambat)` menjadi `abstract` (hapus body-nya di `Aset` jika sudah dioverride lengkap di seluruh subclass).
   - Periksa kembali: tes minggu 2 (`Minggu02AsetTest`) tetap jalan karena `TestSupport.aset(...)` otomatis membuat instance `Ruang`.
2. Pada `DendaFlat`:
   - Delegasikan ke `aset.hitungDenda(hariTerlambat)` (tolak jika `aset == null`).
3. Pada `DendaProgresif`:
   - Rancang rumus progresif Anda sendiri (yang memenuhi syarat pasti: `0 hari = 0`, hari negatif ditolak, tidak pernah lebih murah dari `DendaFlat`, tidak pernah turun saat hari bertambah, dan pada hari ke-30 **harus lebih mahal** dari `DendaFlat`). Contoh konsep: tarif bertingkat (misal hari 1–7 pakai 1x flat, hari 8+ pakai 1.5x atau 2x flat).
   - **Catat rumus pilihan Anda** di [docs/asumsi.md](../asumsi.md).

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 5
```

---

## Minggu 6: Pemodelan UML dan Prinsip SOLID

**Rujukan resmi:** [docs/minggu-06.md](../minggu-06.md) dan [docs/uml/README.md](../uml/README.md)

### Yang Dikerjakan
Letakkan berkas di folder `docs/uml/`:
1. `docs/uml/class.*` (sumber + gambar jika ada, mis. `class-diagram.drawio` & `class-diagram.png`, atau `class-diagram.mmd` / `.puml`).
2. `docs/uml/sequence.*` (mis. `sequence-peminjaman.drawio` & `.png`, atau `.mmd` / `.puml`).
3. `docs/uml/solid.md` (minimal **300 karakter**).

### Langkah Pengerjaan
1. **Pilih alat diagram** yang Anda kuasai:
   - [draw.io / diagrams.net](https://app.diagrams.net/) (ekspor `.drawio` dan `.png`),
   - [Mermaid Live Editor](https://mermaid.live/) (simpan `.mmd` dan `.png`/`.svg`), atau
   - PlantUML (simpan `.puml` dan `.png`).
2. **Class Diagram (`class*`):**
   - Gambarkan langsung dari kode yang **benar-benar ada** (paket, nama class/interface/enum, visibility `+`/`-`/`#`, tipe atribut & return method, serta relasi inheritance, realization, association/aggregation/composition, dan multiplicity).
3. **Sequence Diagram (`sequence*`):**
   - Gambarkan alur pengajuan peminjaman dengan fragmen **`alt`** yang menampilkan dua cabang: **skenario sukses** dan **skenario bentrok**.
4. **Penjelasan SOLID (`docs/uml/solid.md`):**
   - Pilih minimal **2 prinsip SOLID** (mis. **OCP** pada `AturanDenda` / hierarki `Aset`, **SRP** pada pemisahan `KatalogAset` vs `JadwalPeminjaman`, **LSP** pada substitusi `Ruang`/`Laptop`/`AlatLab` sebagai `Aset`).
   - Sebutkan nama kelas/interface nyatanya di kode Anda dan alasan desainnya.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 6
```

---

## Minggu 7: Koleksi dan Struktur Data (`JadwalPeminjaman`)

**Rujukan resmi:** [docs/minggu-07.md](../minggu-07.md)

### Yang Dikerjakan
- `core/src/main/java/id/ac/upb/asetpinjam/jadwal/JadwalPeminjaman.java`
- `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/BatasBentrokTest.java`
- `docs/asumsi.md` (butir `A-01`)

### Langkah Pengerjaan & Checklist Aturan
1. **Putuskan dulu aturan batas waktu (`A-01`):**
   - Pertanyaan: Jika peminjaman A pukul `09:00–11:00` dan peminjaman B pukul `11:00–13:00` pada aset yang sama, apakah dihitung bentrok atau tidak?
   - Catat keputusan dan alasannya di `docs/asumsi.md` sebagai entri `A-01`.
   - Buka `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/BatasBentrokTest.java`, hapus anotasi `@Disabled`, lalu tulis tes JUnit 5 dengan `assertThat(...)` yang membuktikan keputusan Anda.
2. **Implementasikan metode di `JadwalPeminjaman`:**
   - `bentrok(Peminjaman baru)`: cek hanya peminjaman pada **kode aset yang sama**; sesuaikan operator `<` vs `<=` dengan keputusan `A-01` Anda.
   - `semuaUrutMulai()`: kembalikan daftar baru terurut menaik berdasarkan waktu mulai (`Comparator.comparing(Peminjaman::getMulai)`), jangan memutasi daftar internal jika tidak perlu.
   - `perAset()`: kelompokkan peminjaman ke `Map<String, List<Peminjaman>>` berdasarkan kode aset.
   - `hapus(String id)`: hapus peminjaman dengan `id` tersebut dan kembalikan `true` jika ada yang terhapus.
3. Jelaskan struktur data yang Anda pilih di `catatan/minggu-07.md`.

### Verifikasi
```powershell
.\scripts\uji.ps1 -Minggu 7
```

---

## Minggu 8: Persiapan Ujian Tengah Semester (UTS)

**Rujukan resmi:** [docs/minggu-08.md](../minggu-08.md)

UTS dikerjakan **tanpa AI** dan terbagi menjadi dua bagian (masing-masing 7%):

1. **Bagian A — Tertulis (Moodle + Safe Exam Browser):**
   - Latih kemampuan membaca potongan kode Java dan memprediksi outputnya (terutama *constructor chaining* `super(...)`, *dynamic binding* saat memanggil method override lewat referensi superclass/interface, dan hasil pengurutan koleksi).
   - Pahami perbedaan aggregation vs composition, alasan OCP & DIP (lihat catatan di `docs/minggu-06.md`), serta cara membaca Class & Sequence Diagram.
2. **Bagian B — Coding di Lab (Change Request pada repo kecil Aset-Pinjam):**
   - Latihan terbaik: buat branch latihan sementara atau clone salinan baru, lalu coba kerjakan ulang bagian penting Minggu 2–7 (misalnya menambah jenis aset baru, memperbaiki logika cek bentrok, atau menambah filter pencarian) **tanpa melihat kode lama dan tanpa AI**.
   - Biasakan langsung menulis/menjalankan `mvn test` setelah setiap perubahan kecil.

---

**Navigasi:** [Sebelumnya: 02. Setup Repo & Alur Kerja](02-setup-repo-github-dan-alur-kerja.md) | [Daftar Isi](README.md) | **Berikutnya:** [04. Exception, Design Pattern, dan Unit Test (Minggu 9–10)](04-panduan-exception-pattern-test-minggu-09-10.md)
