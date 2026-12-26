package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.jam;
import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tes keputusan aturan ambigu no. 2-6 dan batas durasi ruang varian (minggu 14).
 * Rujukan: docs/asumsi.md (A-09 s.d. A-14).
 */
@Tag("week14")
class AturanAmbiguMinggu14Test {

    @Test
    void terlambatParsialDibulatkanKeAtas() {
        LocalDateTime selesai = LocalDateTime.of(2026, 3, 2, 10, 0, 0);

        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.minusMinutes(10))).isZero();
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai)).isZero();
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusMinutes(1))).isEqualTo(1);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusHours(24))).isEqualTo(1);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusHours(25))).isEqualTo(2);
    }

    @Test
    void peminjamSamaBolehMeminjamAsetSamaDuaKaliDiHariYangSamaJikaTidakBentrok() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Peminjam peminjam = TestSupport.peminjam("P-SAMA");
        Ruang ruang = TestSupport.ruang("R-14A");

        Peminjaman pagi = pinjam("pj-pagi", peminjam, ruang, 8, 10);
        Peminjaman sore = pinjam("pj-sore", peminjam, ruang, 13, 15);

        assertThatCode(() -> jadwal.ajukan(pagi)).doesNotThrowAnyException();
        assertThatCode(() -> jadwal.ajukan(sore)).doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).hasSize(2);
    }

    @Test
    void kondisiKembaliLebihBurukMenandaiTanggungJawabPeminjam() {
        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.BAIK, Kondisi.RUSAK_RINGAN)).isTrue();
        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.BAIK, Kondisi.RUSAK_BERAT)).isTrue();
        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.RUSAK_RINGAN, Kondisi.RUSAK_BERAT)).isTrue();

        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.BAIK, Kondisi.BAIK)).isFalse();
        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.RUSAK_RINGAN, Kondisi.RUSAK_RINGAN)).isFalse();
        assertThat(Peminjaman.apakahKondisiMemburuk(Kondisi.RUSAK_RINGAN, Kondisi.BAIK)).isFalse();
    }

    @Test
    void pengajuanDisetujuiDibatalkanSaatAsetRusakSebelumSerahTerima() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Ruang ruang = TestSupport.ruang("R-14B");

        Peminjaman disetujui = pinjam("pj-ok", TestSupport.peminjam("P-1"), ruang, 9, 11);
        disetujui.ubahStatus(StatusPeminjaman.DISETUJUI);
        jadwal.tambah(disetujui);

        Peminjaman diajukan = pinjam("pj-draft", TestSupport.peminjam("P-2"), ruang, 13, 15);
        jadwal.tambah(diajukan);

        // Saat aset masih baik, tidak ada yang dibatalkan
        assertThat(jadwal.batalkanJikaAsetRusak(ruang)).isEmpty();

        // Aset dinyatakan rusak sebelum serah terima
        ruang.setStatus(StatusAset.RUSAK);
        List<Peminjaman> batal = jadwal.batalkanJikaAsetRusak(ruang);

        assertThat(batal).extracting(Peminjaman::getId).containsExactly("pj-ok");
        assertThat(disetujui.getStatus()).isEqualTo(StatusPeminjaman.DIBATALKAN);
        assertThat(diajukan.getStatus()).isEqualTo(StatusPeminjaman.DIAJUKAN);
    }

    @Test
    void diajukanTidakBolehLangsungDibatalkan() {
        Peminjaman pengajuan = pinjam("pj-14c", TestSupport.peminjam("P-1"), TestSupport.ruang("R-14C"), 9, 11);
        assertThatThrownBy(() -> pengajuan.ubahStatus(StatusPeminjaman.DIBATALKAN))
                .isInstanceOf(StatusTidakSahException.class);
        assertThat(pengajuan.getStatus()).isEqualTo(StatusPeminjaman.DIAJUKAN);
    }

    @Test
    void pembatalanKurangDariSatuJamDitandaiMendadakTanpaDenda() {
        Peminjaman peminjaman = pinjam("pj-14d", TestSupport.peminjam("P-1"), TestSupport.ruang("R-14D"), 10, 12);
        peminjaman.ubahStatus(StatusPeminjaman.DISETUJUI);

        assertThat(peminjaman.isPembatalanMendadak(jam(9))).isFalse();
        assertThat(peminjaman.isPembatalanMendadak(LocalDateTime.of(2026, 3, 2, 9, 1))).isTrue();
        assertThat(peminjaman.isPembatalanMendadak(LocalDateTime.of(2026, 3, 2, 9, 45))).isTrue();
    }

    @Test
    void durasiRuangMelebihiBatasVarianDitolakSedangkanTepatBatasDiterima() {
        int batasJam = Varian.aktif().batasDurasiJam;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Ruang ruang = TestSupport.ruang("R-14E");
        LocalDateTime mulai = LocalDateTime.of(2026, 3, 2, 8, 0);

        Peminjaman tepatBatas = new Peminjaman(
                "pj-pas",
                TestSupport.peminjam("P-1"),
                ruang,
                mulai,
                mulai.plusHours(batasJam));
        assertThatCode(() -> jadwal.ajukan(tepatBatas)).doesNotThrowAnyException();

        Peminjaman lewatBatas = new Peminjaman(
                "pj-lewat",
                TestSupport.peminjam("P-2"),
                ruang,
                mulai.plusDays(1),
                mulai.plusDays(1).plusHours(batasJam).plusMinutes(1));
        assertThatThrownBy(() -> jadwal.ajukan(lewatBatas))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(batasJam));
    }
}
