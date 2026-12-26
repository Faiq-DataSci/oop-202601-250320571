package id.ac.upb.asetpinjam.denda;

import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import id.ac.upb.asetpinjam.model.Aset;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Minggu 10: konteks pola Strategy. Aturan denda DISUNTIKKAN lewat konstruktor
 * (bukan dibuat di dalam kelas ini), sehingga bisa diganti tanpa mengubah kelas ini.
 */
public class LayananDenda {

    private final AturanDenda aturan;

    /** Aturan tidak boleh null (IllegalArgumentException). */
    public LayananDenda(AturanDenda aturan) {
        if (aturan == null) {
            throw new IllegalArgumentException("aturan tidak boleh null");
        }
        this.aturan = aturan;
    }

    public long hitung(Aset aset, int hariTerlambat) {
        return aturan.hitung(aset, hariTerlambat);
    }

    /**
     * Hitung hari keterlambatan dari jadwal selesai dan waktu kembali aktual (asumsi A-09).
     * Terlambat parsial dibulatkan ke atas per blok 24 jam penuh; tepat waktu/lebih awal = 0.
     */
    public static int hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali) {
        if (selesai == null || waktuKembali == null) {
            throw new IllegalArgumentException("selesai dan waktuKembali tidak boleh null");
        }
        if (!waktuKembali.isAfter(selesai)) {
            return 0;
        }
        long detikTerlambat = Duration.between(selesai, waktuKembali).getSeconds();
        if (detikTerlambat <= 0) {
            return 1;
        }
        return (int) (((detikTerlambat - 1) / 86_400L) + 1);
    }
}
