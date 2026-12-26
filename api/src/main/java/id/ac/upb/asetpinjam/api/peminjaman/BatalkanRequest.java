package id.ac.upb.asetpinjam.api.peminjaman;

import java.time.LocalDateTime;

/** Permintaan pembatalan peminjaman berstatus DISETUJUI (asumsi A-13). */
public record BatalkanRequest(LocalDateTime waktuBatal) {
}
