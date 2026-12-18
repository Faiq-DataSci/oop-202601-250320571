# 06. Setting Spring Boot dan REST API (Minggu 12–13)

Pada Minggu 12 dan 13, Anda membuka sistem **Aset-Pinjam** ke dunia luar melalui **REST API** menggunakan **Spring Boot `3.5.16`** pada modul **`api/`**.

---

## 1. Memahami Arsitektur Multi-Modul & Spring Boot di Repo Ini

Berkas `pom.xml` di root mengatur dua modul sekaligus:
1. **`core/` (`asetpinjam-core`)**: berisi model OOP, aturan denda, jadwal, factory, exception, dan DAO.
2. **`api/` (`asetpinjam-api`)**: bergantung pada `asetpinjam-core` serta membawa:
   - `spring-boot-starter-web` (REST controller + server Tomcat tertanam di port `8080`)
   - `spring-boot-starter-validation` (validasi input Jakarta `@NotBlank`, `@NotNull`, dll.)
   - `springdoc-openapi-starter-webmvc-ui` versi `2.8.9` (Swagger UI & `/v3/api-docs`)

### Lapisan dan Dependency Injection
Spring Boot membuat dan menyuntikkan objek (bean) secara otomatis lewat konstruktor:
- `@RestController` (`AsetController`, `LaporanController`) -> hanya mengurus HTTP request/response dan memanggil service/repository.
- `@Service` (`AsetService`) -> berisi logika aplikasi dan memanggil `AsetFactory` serta `AsetRepository`.
- `@Repository` (`InMemoryAsetRepository` pada Minggu 12–13) -> menyimpan dan mengambil data.
- `@RestControllerAdvice` (`GlobalExceptionHandler`) -> menerjemahkan exception Java menjadi JSON `KesalahanApi` dengan kode HTTP yang tepat.

---

## 2. Setting dan Menjalankan Aplikasi Spring Boot

### Pengaturan Port (`application.properties`)
Berkas `api/src/main/resources/application.properties` berisi:
```properties
spring.application.name=asetpinjam-api
server.port=8080
```
Biarkan `8080` sebagai default agar sesuai dengan `README` dan konfigurasi Docker nanti. Jika di komputer Anda port `8080` sedang terpakai sementara, Anda dapat menimpanya saat menjalankan dari terminal tanpa mengubah berkas:
```powershell
mvn -pl api spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

### Cara Menjalankan dari Terminal
> **Penting untuk multi-modul Maven:** Jika Anda baru saja mengubah kode di modul `core/` (misalnya `AsetFactory` atau model), jalankan `mvn -pl core install -DskipTests` terlebih dahulu (atau jalankan `mvn test-compile` dari root), baru jalankan modul `api`:

```powershell
# 1. Pastikan modul core terbaru terpasang ke local repository Maven (~/.m2)
mvn -pl core install -DskipTests

# 2. Jalankan Spring Boot API
mvn -pl api spring-boot:run
```

Jika sukses, terminal akan menampilkan log berisi `Started AsetPinjamApplication in ... seconds` pada port `8080`. Tekan `Ctrl+C` di terminal untuk menghentikan server.

### Cara Menjalankan dari IntelliJ IDEA / VS Code
- **IntelliJ IDEA:** Buka `api/src/main/java/id/ac/upb/asetpinjam/api/AsetPinjamApplication.java`, lalu klik tombol segitiga hijau **Run** di samping metode `main`. IntelliJ otomatis memakai kode `core/` terbaru di workspace.
- **VS Code:** Buka `AsetPinjamApplication.java` dan klik **Run** di atas metode `main` (atau gunakan panel **Spring Boot Dashboard**).

---

## 3. Cara Menguji Endpoint API

### A. Lewat Swagger UI (Browser)
Setelah aplikasi berjalan, buka:
- **Swagger UI (interaktif):** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Di Swagger UI, klik sebuah endpoint (misalnya `POST /api/aset`) -> klik **Try it out** -> isi JSON contoh -> klik **Execute** -> amati *Response code* dan *Response body*.

### B. Lewat Terminal (`Invoke-RestMethod` di PowerShell / `curl` di Git Bash/Linux/macOS)

**Windows PowerShell:**
```powershell
# Tambah ruang baru
$body = '{"jenis":"RUANG","kode":"R-101","nama":"Lab OOP","kapasitas":40}'
Invoke-RestMethod -Uri http://localhost:8080/api/aset -Method Post -ContentType "application/json" -Body $body

# Lihat semua aset
Invoke-RestMethod -Uri http://localhost:8080/api/aset -Method Get
```

**Git Bash / macOS / Linux:**
```bash
# Tambah ruang baru
curl -i -X POST http://localhost:8080/api/aset \
  -H "Content-Type: application/json" \
  -d '{"jenis":"RUANG","kode":"R-101","nama":"Lab OOP","kapasitas":40}'

# Lihat semua aset
curl -i http://localhost:8080/api/aset
```

---

## 4. Panduan Minggu 12: REST API Dasar

**Rujukan resmi:** [docs/minggu-12.md](../minggu-12.md)

### Yang Dikerjakan
- `api/src/main/java/id/ac/upb/asetpinjam/api/aset/AsetController.java`
- `api/src/main/java/id/ac/upb/asetpinjam/api/aset/AsetService.java`
- `api/src/main/java/id/ac/upb/asetpinjam/api/error/GlobalExceptionHandler.java` (minimal mapping `AsetTidakDitemukanException` -> HTTP `404` agar `GET` dan `DELETE` aset yang tidak ada mengembalikan `404`!)

### Checklist Aturan Pasti
1. **Jangan ubah `InMemoryAsetRepository`** pada minggu ini (penggantian ke JDBC dilakukan di Minggu 14).
2. **Controller bebas logika bisnis:** `AsetController` hanya menerima input HTTP dan memanggil `AsetService`:
   - `POST /api/aset` -> kembalikan `ResponseEntity.status(HttpStatus.CREATED).body(service.buat(permintaan))` (`201`).
   - `GET /api/aset` -> `200` + `List<AsetResponse>`.
   - `GET /api/aset/{kode}` -> `200` + `AsetResponse` (atau `404` lewat `GlobalExceptionHandler` jika service melempar `AsetTidakDitemukanException`).
   - `DELETE /api/aset/{kode}` -> `ResponseEntity.noContent().build()` (`204`, atau `404` jika tidak ditemukan).
3. **Di `AsetService`:**
   - Petakan `AsetRequest` ke argumen `AsetFactory.buat(permintaan.jenis(), permintaan.kode(), permintaan.nama(), ...)` sesuai jenisnya (`RUANG`, `LAPTOP`, `ALAT_LAB`). Tangani nilai `null` dengan rapi (misalnya bila `kapasitas == null` untuk `RUANG`, jangan sampai melempar `NullPointerException` tak terkendali — validasi atau kirim string yang memicu `IllegalArgumentException`).
   - Kembalikan `AsetResponse.dari(aset)`.
   - Siapkan pengecekan kode ganda (`repository.cariByKode(...)`) agar pada Minggu 13 langsung melempar `AsetSudahAdaException`.

### Verifikasi Minggu 12
```powershell
.\scripts\uji.ps1 -Minggu 12
```

---

## 5. Panduan Minggu 13: Validasi, Error Global, Stream, dan Generics

**Rujukan resmi:** [docs/minggu-13.md](../minggu-13.md)

### Yang Dikerjakan
1. `api/src/main/java/id/ac/upb/asetpinjam/api/aset/AsetRequest.java` -> anotasi validasi Jakarta.
2. `api/src/main/java/id/ac/upb/asetpinjam/api/aset/AsetController.java` -> tambahkan `@Valid` di depan `@RequestBody AsetRequest permintaan`.
3. `api/src/main/java/id/ac/upb/asetpinjam/api/error/GlobalExceptionHandler.java` -> petakan semua exception ke bentuk seragam [`KesalahanApi`](../../api/src/main/java/id/ac/upb/asetpinjam/api/error/KesalahanApi.java).
4. `api/src/main/java/id/ac/upb/asetpinjam/api/laporan/LaporanController.java` -> `asetPerJenis()` memakai Java Stream.
5. Satu class atau method **Generics** yang bermakna + penjelasan di `catatan/minggu-13.md`.

### Checklist Aturan Pasti
1. **Validasi `AsetRequest`:**
   - Tandai `jenis` dengan `@NotNull`, serta `kode` dan `nama` dengan `@NotBlank`.
   - Untuk atribut opsional yang bergantung pada jenis (`kapasitas`, `spesifikasi`, `nomorInventaris`, `laboratorium`, `tingkatRisiko`), jangan memblokir jenis lain dengan `@NotNull` di level field — biarkan pemeriksaan per jenis ditangani oleh `AsetFactory.buat(...)` (atau validasi khusus) dan catat keputusan Anda di `docs/asumsi.md`.
2. **Pemetaan di `GlobalExceptionHandler` (semua mengembalikan `KesalahanApi`):**
   - `MethodArgumentNotValidException` -> HTTP `400`, isi map `kesalahan` dengan pasangan `fieldError.getField() -> fieldError.getDefaultMessage()`.
   - `IllegalArgumentException` (misalnya kapasitas negatif atau atribut `AsetFactory` tidak valid) -> HTTP `400` dengan `pesan` yang jelas.
   - `AsetTidakDitemukanException` -> HTTP `404` dengan `pesan`.
   - `AsetSudahAdaException` -> HTTP `409` dengan `pesan`.
   - Untuk error non-validasi, `kesalahan` dapat berupa `Map.of()`.
3. **Laporan dengan Stream (`LaporanController.asetPerJenis`):**
   - Ambil daftar dari `repository.semua()`, lalu gunakan `.stream()` dengan `Collectors.groupingBy(a -> a.getJenis().name(), Collectors.counting())`.
4. **Generics bermakna:**
   - Contoh: buat record/kelas pembungkus generik seperti `Halaman<T>(List<T> isi, int halaman, int ukuran, long total)` atau `ResponsData<T>(T data, String pesan)` dan jelaskan alasan *type-safety* serta pemakaian ulangnya di `catatan/minggu-13.md`.
5. **Verifikasi OpenAPI:**
   - Pastikan `/v3/api-docs` mengembalikan JSON dokumentasi yang memuat path `/api/aset`.

### Verifikasi Minggu 13
```powershell
.\scripts\uji.ps1 -Minggu 13
```

---

**Navigasi:** [Sebelumnya: 05. PostgreSQL, Docker & JDBC](05-setting-postgresql-docker-dan-jdbc-minggu-11.md) | [Daftar Isi](README.md) | **Berikutnya:** [07. Integrasi Akhir dan Docker Compose (Minggu 14)](07-integrasi-akhir-dan-docker-compose-minggu-14.md)
