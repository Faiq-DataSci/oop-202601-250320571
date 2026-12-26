package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Kontrak penyimpanan peminjaman untuk lapisan API (profil in-memory dan jdbc). */
public interface PeminjamanRepository {

    void simpan(Peminjaman peminjaman);

    Optional<Peminjaman> cariById(String id);

    List<Peminjaman> semua();

    List<Peminjaman> cariByPeriode(LocalDateTime dari, LocalDateTime sampai);

    boolean perbaruiStatus(String id, StatusPeminjaman status);

    boolean simpanPengembalian(
            String id,
            StatusPeminjaman status,
            LocalDateTime tanggalKembali,
            Kondisi kondisiKembali,
            long denda);
}
