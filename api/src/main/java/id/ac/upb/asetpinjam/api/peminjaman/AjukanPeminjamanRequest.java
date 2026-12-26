package id.ac.upb.asetpinjam.api.peminjaman;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Permintaan pengajuan peminjaman baru (FR-2, FR-3). */
public record AjukanPeminjamanRequest(
        String id,
        @NotBlank(message = "peminjamId wajib diisi") String peminjamId,
        String namaPeminjam,
        @NotBlank(message = "asetKode wajib diisi") String asetKode,
        @NotNull(message = "mulai wajib diisi") LocalDateTime mulai,
        @NotNull(message = "selesai wajib diisi") LocalDateTime selesai) {
}
