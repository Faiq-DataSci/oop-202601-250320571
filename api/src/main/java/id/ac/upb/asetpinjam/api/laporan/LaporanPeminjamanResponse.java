package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Ringkasan laporan peminjaman per periode (FR-7). */
public record LaporanPeminjamanResponse(
        LocalDateTime mulai,
        LocalDateTime selesai,
        int total,
        long totalDenda,
        Map<String, Long> perJenis,
        Map<String, Long> perStatus,
        List<PeminjamanResponse> daftar) {
}
