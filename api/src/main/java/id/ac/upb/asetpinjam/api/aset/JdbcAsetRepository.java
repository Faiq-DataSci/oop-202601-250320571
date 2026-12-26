package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Implementasi JDBC {@link AsetRepository} untuk profil {@code jdbc}.
 * Diprioritaskan di atas {@link InMemoryAsetRepository} tanpa mengubah kelas dosen.
 */
@Repository
@Profile("jdbc")
@Primary
public class JdbcAsetRepository implements AsetRepository, AsetPembaruan {

    private final AsetDAO dao;

    public JdbcAsetRepository() {
        this(new JdbcAsetDAO(Koneksi::baru));
    }

    public JdbcAsetRepository(AsetDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("dao tidak boleh null");
        }
        this.dao = dao;
    }

    @Override
    public void simpan(Aset aset) {
        dao.simpan(aset);
    }

    @Override
    public void perbarui(Aset aset) {
        dao.perbarui(aset);
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        return dao.cariByKode(kode);
    }

    @Override
    public List<Aset> semua() {
        return dao.semua();
    }

    @Override
    public boolean hapus(String kode) {
        return dao.hapus(kode);
    }
}
