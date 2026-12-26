package id.ac.upb.asetpinjam.api.peminjaman;

/** Dilempar saat peminjaman dengan ID tertentu tidak ditemukan. */
public class PeminjamanTidakDitemukanException extends RuntimeException {

    public PeminjamanTidakDitemukanException(String id) {
        super("Peminjaman tidak ditemukan: " + id);
    }
}
