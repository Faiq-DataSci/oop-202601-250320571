package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11. Aturan sama dengan JdbcAsetDAO. Aset dimuat lewat AsetDAO yang diberikan,
 * peminjam dari tabel peminjam (join atau query terpisah, keputusan Anda).
 */
public class JdbcPeminjamanDAO implements PeminjamanDAO {

    private static final String SELECT_PEMINJAMAN =
            "SELECT p.id, p.peminjam_id, pm.nama AS peminjam_nama, "
                    + "p.aset_kode, p.mulai, p.selesai, p.status, "
                    + "p.tanggal_kembali, p.kondisi_kembali, p.denda "
                    + "FROM peminjaman p "
                    + "JOIN peminjam pm ON pm.id = p.peminjam_id ";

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
            if ("23505".equals(e.getSQLState())) {
                throw new DataAksesException("ID peminjaman sudah ada: " + peminjaman.getId(), e);
            }
            throw new DataAksesException("Gagal menyimpan peminjaman " + peminjaman.getId(), e);
        }
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        if (id == null) {
            return Optional.empty();
        }

        String sql = SELECT_PEMINJAMAN + "WHERE p.id = ?";
        BarisPeminjaman baris;

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                baris = bacaBaris(rs);
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjaman " + id, e);
        }

        return Optional.of(bangunPeminjaman(baris, new HashMap<>()));
    }

    /** Ambil semua peminjaman terurut waktu mulai (dipakai integrasi jadwal dan laporan minggu 14). */
    public List<Peminjaman> semua() {
        String sql = SELECT_PEMINJAMAN + "ORDER BY p.mulai, p.id";
        List<BarisPeminjaman> daftarBaris = new ArrayList<>();

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftarBaris.add(bacaBaris(rs));
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil daftar peminjaman", e);
        }

        return bangunDaftar(daftarBaris);
    }

    /** Ambil peminjaman dengan waktu mulai berada dalam rentang [dari, sampai] inklusif. */
    public List<Peminjaman> cariByPeriode(LocalDateTime dari, LocalDateTime sampai) {
        if (dari == null || sampai == null) {
            throw new IllegalArgumentException("batas periode tidak boleh null");
        }
        if (sampai.isBefore(dari)) {
            throw new IllegalArgumentException("batas akhir periode tidak boleh sebelum awal periode");
        }

        String sql = SELECT_PEMINJAMAN + "WHERE p.mulai >= ? AND p.mulai <= ? ORDER BY p.mulai, p.id";
        List<BarisPeminjaman> daftarBaris = new ArrayList<>();

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(dari));
            ps.setTimestamp(2, Timestamp.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftarBaris.add(bacaBaris(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil laporan peminjaman per periode", e);
        }

        return bangunDaftar(daftarBaris);
    }

    /** Simpan hasil pengembalian beserta tanggal kembali, kondisi kembali, dan denda. */
    public boolean simpanPengembalian(
            String id,
            StatusPeminjaman status,
            LocalDateTime tanggalKembali,
            Kondisi kondisiKembali,
            long denda) {
        if (id == null) {
            return false;
        }
        if (status == null || tanggalKembali == null || kondisiKembali == null) {
            throw new IllegalArgumentException("status, tanggalKembali, dan kondisiKembali tidak boleh null");
        }
        if (denda < 0) {
            throw new IllegalArgumentException("denda tidak boleh negatif");
        }

        String sql = "UPDATE peminjaman SET status = ?, tanggal_kembali = ?, kondisi_kembali = ?, denda = ? "
                + "WHERE id = ?";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setTimestamp(2, Timestamp.valueOf(tanggalKembali));
            ps.setString(3, kondisiKembali.name());
            ps.setLong(4, denda);
            ps.setString(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan pengembalian " + id, e);
        }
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

    private BarisPeminjaman bacaBaris(ResultSet rs) throws SQLException {
        Timestamp kembaliTs = rs.getTimestamp("tanggal_kembali");
        String kondisiStr = rs.getString("kondisi_kembali");
        return new BarisPeminjaman(
                rs.getString("id"),
                rs.getString("peminjam_id"),
                rs.getString("peminjam_nama"),
                rs.getString("aset_kode"),
                rs.getTimestamp("mulai").toLocalDateTime(),
                rs.getTimestamp("selesai").toLocalDateTime(),
                StatusPeminjaman.valueOf(rs.getString("status")),
                kembaliTs == null ? null : kembaliTs.toLocalDateTime(),
                kondisiStr == null ? null : Kondisi.valueOf(kondisiStr),
                rs.getLong("denda"));
    }

    private List<Peminjaman> bangunDaftar(List<BarisPeminjaman> daftarBaris) {
        Map<String, Aset> cacheAset = new HashMap<>();
        List<Peminjaman> hasil = new ArrayList<>(daftarBaris.size());
        for (BarisPeminjaman baris : daftarBaris) {
            hasil.add(bangunPeminjaman(baris, cacheAset));
        }
        return hasil;
    }

    private Peminjaman bangunPeminjaman(BarisPeminjaman baris, Map<String, Aset> cacheAset) {
        Aset aset = cacheAset.computeIfAbsent(baris.asetKode(), kode -> asetDao.cariByKode(kode)
                .orElseThrow(() -> new DataAksesException("Aset tidak ditemukan untuk kode " + kode, null)));
        Peminjam peminjam = new Peminjam(baris.peminjamId(), baris.peminjamNama());
        Peminjaman hasil = new Peminjaman(baris.id(), peminjam, aset, baris.mulai(), baris.selesai());
        hasil.setStatusDariPenyimpanan(baris.status());
        hasil.setPengembalianDariPenyimpanan(baris.tanggalKembali(), baris.kondisiKembali(), baris.denda());
        return hasil;
    }

    private record BarisPeminjaman(
            String id,
            String peminjamId,
            String peminjamNama,
            String asetKode,
            LocalDateTime mulai,
            LocalDateTime selesai,
            StatusPeminjaman status,
            LocalDateTime tanggalKembali,
            Kondisi kondisiKembali,
            long denda) {
    }
}
