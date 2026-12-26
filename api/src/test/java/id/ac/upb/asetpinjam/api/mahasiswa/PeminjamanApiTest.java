package id.ac.upb.asetpinjam.api.mahasiswa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import id.ac.upb.asetpinjam.config.Varian;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Tes integrasi REST API Minggu 14 (profil default in-memory, tanpa butuh database). */
@Tag("week14")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PeminjamanApiTest {

    @Autowired
    private MockMvc mvc;

    private void buatAset(String json) throws Exception {
        mvc.perform(post("/api/aset").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    private void buatRuang(String kode, String nama) throws Exception {
        buatAset("""
                {"jenis":"RUANG","kode":"%s","nama":"%s","kapasitas":40}
                """.formatted(kode, nama));
    }

    private void buatLaptop(String kode, String nama) throws Exception {
        buatAset("""
                {"jenis":"LAPTOP","kode":"%s","nama":"%s","spesifikasi":"i7/16GB","nomorInventaris":"INV-%s"}
                """.formatted(kode, nama, kode));
    }

    @Test
    void fr1UbahDanCariAsetBerfungsi() throws Exception {
        buatRuang("R-1", "Aula Utama");
        buatLaptop("L-1", "Laptop Utama");

        mvc.perform(put("/api/aset/R-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nama":"Aula Baru","kondisi":"RUSAK_RINGAN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nama").value("Aula Baru"))
                .andExpect(jsonPath("$.status").value("TERSEDIA"))
                .andExpect(jsonPath("$.kondisi").value("RUSAK_RINGAN"));

        mvc.perform(get("/api/aset").param("q", "utama").param("jenis", "LAPTOP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kode").value("L-1"));
    }

    @Test
    void fr2Fr3BentrokDanBatasDurasiRuangDitolak() throws Exception {
        buatRuang("R-2", "Ruang Rapat");
        int batasJam = Varian.aktif().batasDurasiJam;

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-1","peminjamId":"P-01","asetKode":"R-2",
                                 "mulai":"2026-04-01T09:00:00","selesai":"2026-04-01T11:00:00"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DIAJUKAN"));

        // Bentrok waktu -> 409
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-2","peminjamId":"P-02","asetKode":"R-2",
                                 "mulai":"2026-04-01T10:00:00","selesai":"2026-04-01T12:00:00"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Melebihi batas durasi ruang varian (6 jam untuk NIM berakhiran 1) -> 400
        String selesaiLebih = "2026-04-02T%02d:00:00".formatted(8 + batasJam + 1);
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-3","peminjamId":"P-01","asetKode":"R-2",
                                 "mulai":"2026-04-02T08:00:00","selesai":"%s"}
                                """.formatted(selesaiLebih)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void fr3KuotaLaptopDitegakkanSaatSetujui() throws Exception {
        int kuota = Varian.aktif().kuotaLaptop;
        for (int i = 1; i <= kuota + 1; i++) {
            buatLaptop("L-" + i, "Laptop " + i);
            mvc.perform(post("/api/peminjaman")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":"PJ-L-%d","peminjamId":"P-01","asetKode":"L-%d",
                                     "mulai":"2026-04-03T08:00:00","selesai":"2026-04-03T10:00:00"}
                                    """.formatted(i, i)))
                    .andExpect(status().isCreated());
        }

        // Pengajuan DIAJUKAN tidak dihitung kuota (A-03), sehingga batas ditegakkan saat setujui
        for (int i = 1; i <= kuota; i++) {
            mvc.perform(post("/api/peminjaman/PJ-L-" + i + "/setujui").param("peran", "PETUGAS"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("DISETUJUI"));
        }

        mvc.perform(post("/api/peminjaman/PJ-L-" + (kuota + 1) + "/setujui").param("peran", "PETUGAS"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void fr4PersetujuanAlatLabRisikoTinggiWajibKepalaLabAtauAdmin() throws Exception {
        buatAset("""
                {"jenis":"ALAT_LAB","kode":"A-1","nama":"Spektrometer",
                 "laboratorium":"Lab Kimia","tingkatRisiko":"TINGGI"}
                """);
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-A1","peminjamId":"P-01","asetKode":"A-1",
                                 "mulai":"2026-04-04T09:00:00","selesai":"2026-04-04T11:00:00"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/peminjaman/PJ-A1/setujui").param("peran", "PETUGAS"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/peminjaman/PJ-A1/setujui").param("peran", "KEPALA_LAB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISETUJUI"));
    }

    @Test
    void fr5A12AsetRusakSebelumSerahTerimaMembatalkanOtomatis() throws Exception {
        buatRuang("R-5", "Ruang Kelas");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-R5","peminjamId":"P-01","asetKode":"R-5",
                                 "mulai":"2026-04-05T09:00:00","selesai":"2026-04-05T11:00:00"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/PJ-R5/setujui")).andExpect(status().isOk());

        // Aset berubah rusak sebelum serah terima
        mvc.perform(put("/api/aset/R-5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nama":"Ruang Kelas","status":"RUSAK","kondisi":"RUSAK_BERAT"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(post("/api/peminjaman/PJ-R5/pinjam"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/peminjaman/PJ-R5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIBATALKAN"));
    }

    @Test
    void fr5Fr6Fr7PengembalianDendaProgresifDanLaporanPeriode() throws Exception {
        buatLaptop("L-9", "Laptop Presentasi");
        long tarifLaptop = Varian.aktif().dendaPerHari * 2L;
        long flat15 = tarifLaptop * 15L;
        long progresif15 = flat15 + (flat15 * 2L / 10L);

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-D1","peminjamId":"P-01","asetKode":"L-9",
                                 "mulai":"2026-04-01T08:00:00","selesai":"2026-04-01T10:00:00"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/PJ-D1/setujui")).andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/PJ-D1/pinjam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIPINJAM"));

        // Kembali 15 hari terlambat, kondisi memburuk -> tanggung jawab peminjam & status aset RUSAK
        mvc.perform(post("/api/peminjaman/PJ-D1/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kondisiKembali":"RUSAK_BERAT",
                                 "tanggalKembali":"2026-04-16T10:00:00",
                                 "strategiDenda":"PROGRESIF"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIKEMBALIKAN"))
                .andExpect(jsonPath("$.hariTerlambat").value(15))
                .andExpect(jsonPath("$.denda").value(progresif15))
                .andExpect(jsonPath("$.peminjamMenanggungBiaya").value(true));

        mvc.perform(get("/api/aset/L-9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUSAK"))
                .andExpect(jsonPath("$.kondisi").value("RUSAK_BERAT"));

        mvc.perform(get("/api/laporan/peminjaman")
                        .param("mulai", "2026-04-01T00:00:00")
                        .param("selesai", "2026-04-30T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.totalDenda").value(progresif15))
                .andExpect(jsonPath("$.perJenis.LAPTOP").value(1))
                .andExpect(jsonPath("$.perStatus.DIKEMBALIKAN").value(1));
    }

    @Test
    void a13AturanPembatalanApi() throws Exception {
        buatRuang("R-13", "Ruang Seminar");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-B1","peminjamId":"P-01","asetKode":"R-13",
                                 "mulai":"2026-04-10T10:00:00","selesai":"2026-04-10T12:00:00"}
                                """))
                .andExpect(status().isCreated());

        // DIAJUKAN -> DIBATALKAN ditolak (409)
        mvc.perform(post("/api/peminjaman/PJ-B1/batalkan"))
                .andExpect(status().isConflict());

        // DISETUJUI -> DIBATALKAN < 1 jam sebelum mulai ditandai mendadak tanpa denda
        mvc.perform(post("/api/peminjaman/PJ-B1/setujui")).andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/PJ-B1/batalkan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"waktuBatal":"2026-04-10T09:30:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIBATALKAN"))
                .andExpect(jsonPath("$.pembatalanMendadak").value(true))
                .andExpect(jsonPath("$.denda").value(0));
    }
}
