package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Minggu 12: logika aplikasi di antara controller dan repository.
 * Gunakan AsetFactory dari modul core untuk membuat objek aset (jangan membuat sendiri per jenis di sini).
 */
@Service
public class AsetService {

    private final AsetRepository repository;

    public AsetService(AsetRepository repository) {
        this.repository = repository;
    }

    /**
     * Buat aset dari permintaan lalu simpan.
     * Minggu 13: kode yang sudah ada melempar AsetSudahAdaException.
     */
    public AsetResponse buat(AsetRequest permintaan) {
        if (repository.cariByKode(permintaan.kode()).isPresent()) {
            throw new AsetSudahAdaException(permintaan.kode());
        }
        Aset aset = AsetFactory.buat(
                permintaan.jenis(),
                permintaan.kode(),
                permintaan.nama(),
                atribut(permintaan));
        repository.simpan(aset);
        return AsetResponse.dari(aset);
    }

    /** Ambil satu aset; tidak ketemu melempar AsetTidakDitemukanException. */
    public AsetResponse cari(String kode) {
        return repository.cariByKode(kode)
                .map(AsetResponse::dari)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
    }

    public List<AsetResponse> semua() {
        return repository.semua().stream()
                .map(AsetResponse::dari)
                .toList();
    }

    /** Hapus aset; tidak ketemu melempar AsetTidakDitemukanException. */
    public void hapus(String kode) {
        if (!repository.hapus(kode)) {
            throw new AsetTidakDitemukanException(kode);
        }
    }

    /** Petakan atribut khusus sesuai jenis. Atribut yang tidak dipakai jenis lain diabaikan. */
    private String[] atribut(AsetRequest permintaan) {
        if (permintaan.jenis() == null) {
            return new String[0];
        }
        return switch (permintaan.jenis()) {
            case RUANG -> new String[] {
                    permintaan.kapasitas() == null ? null : String.valueOf(permintaan.kapasitas())
            };
            case LAPTOP -> new String[] {
                    permintaan.spesifikasi(), permintaan.nomorInventaris()
            };
            case ALAT_LAB -> new String[] {
                    permintaan.laboratorium(), permintaan.tingkatRisiko()
            };
        };
    }
}
