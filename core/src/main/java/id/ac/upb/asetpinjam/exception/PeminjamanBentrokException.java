package id.ac.upb.asetpinjam.exception;

/**
 * Minggu 9: jadwal peminjaman bentrok. Pesan harus menyebut aset yang bentrok.
 */
public class PeminjamanBentrokException extends AsetPinjamException {

    private final String kodeAset;

    public PeminjamanBentrokException(String kodeAset) {
        super("Peminjaman bentrok pada aset: " + kodeAset);
        this.kodeAset = kodeAset;
    }

    public PeminjamanBentrokException(String kodeAset, String pesan) {
        super(pesan);
        this.kodeAset = kodeAset;
    }

    public String getKodeAset() {
        return kodeAset;
    }
}
