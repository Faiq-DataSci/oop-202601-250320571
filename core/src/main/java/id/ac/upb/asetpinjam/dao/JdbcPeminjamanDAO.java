package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11. Aturan sama dengan JdbcAsetDAO. Aset dimuat lewat AsetDAO yang diberikan,
 * peminjam dari tabel peminjam (join atau query terpisah, keputusan Anda).
 */
public class JdbcPeminjamanDAO implements PeminjamanDAO {

    private final Supplier<Connection> sumberKoneksi;
    private final AsetDAO asetDao;

    public JdbcPeminjamanDAO(Supplier<Connection> sumberKoneksi, AsetDAO asetDao) {
        this.sumberKoneksi = sumberKoneksi;
        this.asetDao = asetDao;
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        if (peminjaman == null) {
            throw new IllegalArgumentException("peminjaman tidak boleh null");
        }

        String kodeAset = peminjaman.getAset().getKode();
        if (asetDao.cariByKode(kodeAset).isEmpty()) {
            throw new DataAksesException("Aset belum tersimpan di database: " + kodeAset, null);
        }

        // Belum ada PeminjamDAO, jadi sisipkan peminjam sekali jika belum terdaftar (asumsi A-06)
        String sqlPeminjam = "INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING";
        String sqlPeminjaman =
                "INSERT INTO peminjaman (id, peminjam_id, aset_kode, mulai, selesai, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = sumberKoneksi.get()) {
            try (PreparedStatement psPeminjam = conn.prepareStatement(sqlPeminjam)) {
                psPeminjam.setString(1, peminjaman.getPeminjam().id());
                psPeminjam.setString(2, peminjaman.getPeminjam().nama());
                psPeminjam.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlPeminjaman)) {
                ps.setString(1, peminjaman.getId());
                ps.setString(2, peminjaman.getPeminjam().id());
                ps.setString(3, kodeAset);
                ps.setTimestamp(4, Timestamp.valueOf(peminjaman.getMulai()));
                ps.setTimestamp(5, Timestamp.valueOf(peminjaman.getSelesai()));
                ps.setString(6, peminjaman.getStatus().name());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjaman " + peminjaman.getId(), e);
        }
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        if (id == null) {
            return Optional.empty();
        }

        String sql = "SELECT p.id, p.peminjam_id, pm.nama AS peminjam_nama, "
                + "p.aset_kode, p.mulai, p.selesai, p.status "
                + "FROM peminjaman p "
                + "JOIN peminjam pm ON pm.id = p.peminjam_id "
                + "WHERE p.id = ?";

        String idPeminjaman;
        String peminjamId;
        String peminjamNama;
        String asetKode;
        LocalDateTime mulai;
        LocalDateTime selesai;
        StatusPeminjaman status;

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                idPeminjaman = rs.getString("id");
                peminjamId = rs.getString("peminjam_id");
                peminjamNama = rs.getString("peminjam_nama");
                asetKode = rs.getString("aset_kode");
                mulai = rs.getTimestamp("mulai").toLocalDateTime();
                selesai = rs.getTimestamp("selesai").toLocalDateTime();
                status = StatusPeminjaman.valueOf(rs.getString("status"));
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjaman " + id, e);
        }

        Optional<Aset> asetOpt = asetDao.cariByKode(asetKode);
        if (asetOpt.isEmpty()) {
            throw new DataAksesException("Aset tidak ditemukan untuk kode " + asetKode, null);
        }

        Peminjam peminjam = new Peminjam(peminjamId, peminjamNama);
        Peminjaman hasil = new Peminjaman(idPeminjaman, peminjam, asetOpt.get(), mulai, selesai);
        hasil.setStatusDariPenyimpanan(status);
        return Optional.of(hasil);
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        if (status == null) {
            throw new IllegalArgumentException("status tidak boleh null");
        }
        if (id == null) {
            return false;
        }

        String sql = "UPDATE peminjaman SET status = ? WHERE id = ?";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memperbarui status peminjaman " + id, e);
        }
    }
}
