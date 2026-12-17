package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Laptop;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11: implementasi JDBC. WAJIB PreparedStatement (tidak boleh menggabung string SQL dengan input),
 * try-with-resources, dan SQLException dibungkus DataAksesException.
 * Pembuatan objek dari baris database gunakan AsetFactory (minggu 10).
 */
public class JdbcAsetDAO implements AsetDAO {

    private static final String KOLOM_ASET =
            "kode, nama, jenis, status, kondisi, kapasitas, spesifikasi, nomor_inventaris, laboratorium, tingkat_risiko";

    private final Supplier<Connection> sumberKoneksi;

    public JdbcAsetDAO(Supplier<Connection> sumberKoneksi) {
        this.sumberKoneksi = sumberKoneksi;
    }

    @Override
    public void simpan(Aset aset) {
        if (aset == null) {
            throw new IllegalArgumentException("aset tidak boleh null");
        }

        String sql = "INSERT INTO aset (" + KOLOM_ASET + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, aset.getKode());
            ps.setString(2, aset.getNama());
            ps.setString(3, aset.getJenis().name());
            ps.setString(4, aset.getStatus().name());
            ps.setString(5, aset.getKondisi().name());

            // Kolom milik jenis lain dibiarkan NULL sesuai satu tabel aset
            ps.setNull(6, Types.INTEGER);
            ps.setNull(7, Types.VARCHAR);
            ps.setNull(8, Types.VARCHAR);
            ps.setNull(9, Types.VARCHAR);
            ps.setNull(10, Types.VARCHAR);

            if (aset instanceof Ruang ruang) {
                ps.setInt(6, ruang.getKapasitas());
            } else if (aset instanceof Laptop laptop) {
                ps.setString(7, laptop.getSpesifikasi());
                ps.setString(8, laptop.getNomorInventaris());
            } else if (aset instanceof AlatLab alat) {
                ps.setString(9, alat.getLaboratorium());
                ps.setString(10, alat.getTingkatRisiko().name());
            } else {
                throw new IllegalArgumentException("Jenis aset tidak dikenali: " + aset.getJenis());
            }

            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new DataAksesException("Kode aset sudah ada: " + aset.getKode(), e);
            }
            throw new DataAksesException("Gagal menyimpan aset " + aset.getKode(), e);
        }
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        if (kode == null) {
            return Optional.empty();
        }

        String sql = "SELECT " + KOLOM_ASET + " FROM aset WHERE kode = ?";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(petakanBaris(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari aset " + kode, e);
        }
    }

    @Override
    public List<Aset> semua() {
        String sql = "SELECT " + KOLOM_ASET + " FROM aset ORDER BY kode";
        List<Aset> hasil = new ArrayList<>();

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(petakanBaris(rs));
            }
            return hasil;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil daftar aset", e);
        }
    }

    @Override
    public void perbarui(Aset aset) {
        if (aset == null) {
            throw new IllegalArgumentException("aset tidak boleh null");
        }

        String sql = "UPDATE aset SET nama = ?, status = ?, kondisi = ? WHERE kode = ?";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, aset.getNama());
            ps.setString(2, aset.getStatus().name());
            ps.setString(3, aset.getKondisi().name());
            ps.setString(4, aset.getKode());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memperbarui aset " + aset.getKode(), e);
        }
    }

    @Override
    public boolean hapus(String kode) {
        if (kode == null) {
            return false;
        }

        String sql = "DELETE FROM aset WHERE kode = ?";

        try (Connection conn = sumberKoneksi.get();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menghapus aset " + kode, e);
        }
    }

    private Aset petakanBaris(ResultSet rs) throws SQLException {
        String kode = rs.getString("kode");
        String nama = rs.getString("nama");
        JenisAset jenis = JenisAset.valueOf(rs.getString("jenis"));
        StatusAset status = StatusAset.valueOf(rs.getString("status"));
        Kondisi kondisi = Kondisi.valueOf(rs.getString("kondisi"));

        Aset aset;
        if (jenis == JenisAset.RUANG) {
            int kapasitas = rs.getInt("kapasitas");
            if (rs.wasNull()) {
                throw new DataAksesException("Kapasitas ruang kosong di database untuk kode " + kode, null);
            }
            aset = AsetFactory.buat(jenis, kode, nama, String.valueOf(kapasitas));
        } else if (jenis == JenisAset.LAPTOP) {
            aset = AsetFactory.buat(
                    jenis,
                    kode,
                    nama,
                    rs.getString("spesifikasi"),
                    rs.getString("nomor_inventaris"));
        } else if (jenis == JenisAset.ALAT_LAB) {
            aset = AsetFactory.buat(
                    jenis,
                    kode,
                    nama,
                    rs.getString("laboratorium"),
                    rs.getString("tingkat_risiko"));
        } else {
            throw new DataAksesException("Jenis aset tidak dikenali: " + jenis, null);
        }

        aset.setStatus(status);
        aset.setKondisi(kondisi);
        return aset;
    }
}
