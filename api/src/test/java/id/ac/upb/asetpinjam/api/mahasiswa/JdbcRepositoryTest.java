package id.ac.upb.asetpinjam.api.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;

import id.ac.upb.asetpinjam.api.aset.JdbcAsetRepository;
import id.ac.upb.asetpinjam.api.peminjaman.JdbcPeminjamanRepository;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Tes repository JDBC terhadap PostgreSQL nyata (aktif jika DB_URL diatur). */
@Tag("week14")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class JdbcRepositoryTest {

    private JdbcAsetRepository asetRepo;
    private JdbcPeminjamanRepository peminjamanRepo;

    @BeforeEach
    void siapkan() throws SQLException {
        bersihkan();
        asetRepo = new JdbcAsetRepository();
        peminjamanRepo = new JdbcPeminjamanRepository();
    }

    @AfterEach
    void rapikan() throws SQLException {
        bersihkan();
    }

    private void bersihkan() throws SQLException {
        try (Connection c = Koneksi.baru(); Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM peminjaman");
            s.executeUpdate("DELETE FROM aset");
            s.executeUpdate("DELETE FROM peminjam WHERE id <> 'P-01'");
        }
    }

    @Test
    void crudDanPerbaruiAsetViaJdbcRepository() {
        Ruang ruang = new Ruang("R-JDBC", "Aula JDBC", 100);
        asetRepo.simpan(ruang);

        ruang.setNama("Aula Baru");
        ruang.setStatus(StatusAset.RUSAK);
        ruang.setKondisi(Kondisi.RUSAK_RINGAN);
        asetRepo.perbarui(ruang);

        var hasil = asetRepo.cariByKode("R-JDBC").orElseThrow();
        assertThat(hasil.getNama()).isEqualTo("Aula Baru");
        assertThat(hasil.getStatus()).isEqualTo(StatusAset.RUSAK);
        assertThat(hasil.getKondisi()).isEqualTo(Kondisi.RUSAK_RINGAN);
    }

    @Test
    void simpanPengembalianDanFilterPeriodeViaJdbcRepository() {
        Ruang ruang = new Ruang("R-P", "Ruang Periode", 30);
        asetRepo.simpan(ruang);

        LocalDateTime maret = LocalDateTime.of(2026, 3, 10, 9, 0);
        LocalDateTime april = LocalDateTime.of(2026, 4, 10, 9, 0);
        Peminjaman p1 = new Peminjaman("PJ-M", new Peminjam("P-01", "Peminjam Contoh"), ruang, maret, maret.plusHours(2));
        Peminjaman p2 = new Peminjaman("PJ-A", new Peminjam("P-01", "Peminjam Contoh"), ruang, april, april.plusHours(2));
        peminjamanRepo.simpan(p1);
        peminjamanRepo.simpan(p2);

        LocalDateTime kembali = maret.plusDays(1).plusHours(2);
        assertThat(peminjamanRepo.simpanPengembalian("PJ-M", StatusPeminjaman.DIKEMBALIKAN, kembali, Kondisi.BAIK, 7500L))
                .isTrue();

        var laporanMaret = peminjamanRepo.cariByPeriode(
                LocalDateTime.of(2026, 3, 1, 0, 0),
                LocalDateTime.of(2026, 3, 31, 23, 59));
        assertThat(laporanMaret).hasSize(1);
        assertThat(laporanMaret.get(0).getId()).isEqualTo("PJ-M");
        assertThat(laporanMaret.get(0).getStatus()).isEqualTo(StatusPeminjaman.DIKEMBALIKAN);
        assertThat(laporanMaret.get(0).getTanggalKembali()).isEqualTo(kembali);
        assertThat(laporanMaret.get(0).getKondisiKembali()).isEqualTo(Kondisi.BAIK);
        assertThat(laporanMaret.get(0).getDenda()).isEqualTo(7500L);
        assertThat(peminjamanRepo.semua()).hasSize(2);
    }
}
