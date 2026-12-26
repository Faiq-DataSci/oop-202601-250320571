package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.katalog.KatalogAset;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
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

    /** Cari aset berdasarkan kata kunci nama dan/atau jenis memakai KatalogAset dari modul core (FR-1). */
    public List<AsetResponse> cari(String kata, JenisAset jenis) {
        KatalogAset katalog = new KatalogAset();
        repository.semua().forEach(katalog::tambah);
        List<Aset> hasil = jenis == null ? katalog.cari(kata) : katalog.cari(kata, jenis);
        return hasil.stream()
                .map(AsetResponse::dari)
                .toList();
    }

    /** Perbarui nama, status, dan kondisi aset yang sudah ada (FR-1). */
    public AsetResponse perbarui(String kode, AsetUpdateRequest permintaan) {
        Aset aset = repository.cariByKode(kode)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
        aset.setNama(permintaan.nama());
        if (permintaan.status() != null) {
            aset.setStatus(permintaan.status());
        }
        if (permintaan.kondisi() != null) {
            aset.setKondisi(permintaan.kondisi());
        }
        simpanPerubahan(aset);
        return AsetResponse.dari(aset);
    }

    /** Simpan perubahan status/kondisi/nama aset tanpa melanggar kontrak insert-only di JdbcAsetDAO. */
    public void simpanPerubahan(Aset aset) {
        if (repository instanceof AsetPembaruan pembaruan) {
            pembaruan.perbarui(aset);
        } else {
            repository.simpan(aset);
        }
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
