package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/** Implementasi JDBC {@link PeminjamanRepository} untuk profil {@code jdbc}. */
@Repository
@Profile("jdbc")
@Primary
public class JdbcPeminjamanRepository implements PeminjamanRepository {

    private final JdbcPeminjamanDAO dao;

    public JdbcPeminjamanRepository() {
        this(new JdbcPeminjamanDAO(Koneksi::baru, new JdbcAsetDAO(Koneksi::baru)));
    }

    public JdbcPeminjamanRepository(JdbcPeminjamanDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("dao tidak boleh null");
        }
        this.dao = dao;
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        dao.simpan(peminjaman);
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        return dao.cariById(id);
    }

    @Override
    public List<Peminjaman> semua() {
        return dao.semua();
    }

    @Override
    public List<Peminjaman> cariByPeriode(LocalDateTime dari, LocalDateTime sampai) {
        return dao.cariByPeriode(dari, sampai);
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        return dao.perbaruiStatus(id, status);
    }

    @Override
    public boolean simpanPengembalian(
            String id,
            StatusPeminjaman status,
            LocalDateTime tanggalKembali,
            Kondisi kondisiKembali,
            long denda) {
        return dao.simpanPengembalian(id, status, tanggalKembali, kondisiKembali, denda);
    }
}
