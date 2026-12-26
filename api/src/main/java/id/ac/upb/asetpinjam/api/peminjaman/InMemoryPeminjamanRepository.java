package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Penyimpanan peminjaman di memori agar tes API tanpa database tetap berjalan cepat. */
@Repository
public class InMemoryPeminjamanRepository implements PeminjamanRepository {

    private final Map<String, Peminjaman> data = new ConcurrentHashMap<>();

    @Override
    public void simpan(Peminjaman peminjaman) {
        data.put(peminjaman.getId(), peminjaman);
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<Peminjaman> semua() {
        return data.values().stream()
                .sorted(Comparator.comparing(Peminjaman::getMulai).thenComparing(Peminjaman::getId))
                .toList();
    }

    @Override
    public List<Peminjaman> cariByPeriode(LocalDateTime dari, LocalDateTime sampai) {
        if (dari == null || sampai == null) {
            throw new IllegalArgumentException("batas periode tidak boleh null");
        }
        if (sampai.isBefore(dari)) {
            throw new IllegalArgumentException("batas akhir periode tidak boleh sebelum awal periode");
        }
        return data.values().stream()
                .filter(p -> !p.getMulai().isBefore(dari) && !p.getMulai().isAfter(sampai))
                .sorted(Comparator.comparing(Peminjaman::getMulai).thenComparing(Peminjaman::getId))
                .toList();
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        Peminjaman ada = data.get(id);
        if (ada == null) {
            return false;
        }
        ada.setStatusDariPenyimpanan(status);
        return true;
    }

    @Override
    public boolean simpanPengembalian(
            String id,
            StatusPeminjaman status,
            LocalDateTime tanggalKembali,
            Kondisi kondisiKembali,
            long denda) {
        Peminjaman ada = data.get(id);
        if (ada == null) {
            return false;
        }
        ada.setStatusDariPenyimpanan(status);
        ada.setPengembalianDariPenyimpanan(tanggalKembali, kondisiKembali, denda);
        return true;
    }
}
