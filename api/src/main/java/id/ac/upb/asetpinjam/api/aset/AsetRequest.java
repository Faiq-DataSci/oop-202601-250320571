package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.JenisAset;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Badan permintaan untuk membuat aset. Atribut yang dipakai bergantung pada jenis:
 * RUANG: kapasitas; LAPTOP: spesifikasi, nomorInventaris; ALAT_LAB: laboratorium, tingkatRisiko.
 *
 * <p>Validasi di sini hanya untuk atribut wajib semua jenis. Atribut kondisional tetap
 * diperiksa oleh AsetFactory/konstruktor model.
 */
public record AsetRequest(
        @NotNull(message = "jenis wajib diisi") JenisAset jenis,
        @NotBlank(message = "kode wajib diisi") String kode,
        @NotBlank(message = "nama wajib diisi") String nama,
        Integer kapasitas,
        String spesifikasi,
        String nomorInventaris,
        String laboratorium,
        String tingkatRisiko) {
}
