package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Kondisi;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Permintaan pengembalian aset (FR-5, FR-6). */
public record KembalikanRequest(
        @NotNull(message = "kondisiKembali wajib diisi") Kondisi kondisiKembali,
        LocalDateTime tanggalKembali,
        JenisDenda strategiDenda) {
}
