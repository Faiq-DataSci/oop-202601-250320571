package id.ac.upb.asetpinjam.api.peminjaman;

/** Dilempar saat aset sedang tidak tersedia atau rusak ketika diajukan/diserahkan. */
public class AsetTidakTersediaException extends RuntimeException {

    public AsetTidakTersediaException(String pesan) {
        super(pesan);
    }
}
