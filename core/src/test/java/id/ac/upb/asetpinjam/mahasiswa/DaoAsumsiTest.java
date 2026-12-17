package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.dao.PeminjamanDAO;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@Tag("week11")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class DaoAsumsiTest {

    private AsetDAO asetDao;
    private PeminjamanDAO peminjamanDao;

    @BeforeEach
    void siapkan() throws SQLException {
        bersihkanTabel();
        asetDao = new JdbcAsetDAO(Koneksi::baru);
        peminjamanDao = new JdbcPeminjamanDAO(Koneksi::baru, asetDao);
    }

    @AfterEach
    void rapikan() throws SQLException {
        bersihkanTabel();
    }

    private void bersihkanTabel() throws SQLException {
        try (Connection c = Koneksi.baru(); Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM peminjaman");
            s.executeUpdate("DELETE FROM aset");
            s.executeUpdate("DELETE FROM peminjam WHERE id <> 'P-01'");
        }
    }

    @Test
    void simpanDanBacaAlatLabDalamSatuTabel() {
        AlatLab mikroskop = new AlatLab("A-11", "Mikroskop Stereo", "Lab Biologi", TingkatRisiko.TINGGI);
        mikroskop.setStatus(StatusAset.RUSAK);
        mikroskop.setKondisi(Kondisi.RUSAK_RINGAN);

        asetDao.simpan(mikroskop);
        Aset hasil = asetDao.cariByKode("A-11").orElseThrow();

        assertThat(hasil).isInstanceOf(AlatLab.class);
        AlatLab alat = (AlatLab) hasil;
        assertThat(alat.getNama()).isEqualTo("Mikroskop Stereo");
        assertThat(alat.getLaboratorium()).isEqualTo("Lab Biologi");
        assertThat(alat.getTingkatRisiko()).isEqualTo(TingkatRisiko.TINGGI);
        assertThat(alat.getStatus()).isEqualTo(StatusAset.RUSAK);
        assertThat(alat.getKondisi()).isEqualTo(Kondisi.RUSAK_RINGAN);
    }

    @Test
    void simpanPeminjamanDenganPeminjamBaruOtomatisTersimpan() {
        Ruang ruang = new Ruang("R-11", "Ruang Seminar", 60);
        asetDao.simpan(ruang);

        Peminjam peminjamBaru = new Peminjam("P-02", "Budi Santoso");
        Peminjaman pinjam = TestSupport.pinjam("PJ-11", peminjamBaru, ruang, 10, 12);
        pinjam.ubahStatus(StatusPeminjaman.DISETUJUI);
        peminjamanDao.simpan(pinjam);

        Peminjaman hasil = peminjamanDao.cariById("PJ-11").orElseThrow();
        assertThat(hasil.getPeminjam().id()).isEqualTo("P-02");
        assertThat(hasil.getPeminjam().nama()).isEqualTo("Budi Santoso");
        assertThat(hasil.getAset().getKode()).isEqualTo("R-11");
        assertThat(hasil.getStatus()).isEqualTo(StatusPeminjaman.DISETUJUI);
    }

    @Test
    void simpanPeminjamanDenganAsetBelumAdaMelemparDataAksesException() {
        Ruang belumDisimpan = new Ruang("R-404", "Ruang Gaib", 10);
        Peminjaman pinjam = TestSupport.pinjam("PJ-404", new Peminjam("P-01", "Peminjam Contoh"), belumDisimpan, 9, 11);

        assertThatThrownBy(() -> peminjamanDao.simpan(pinjam))
                .isInstanceOf(DataAksesException.class);
    }
}
