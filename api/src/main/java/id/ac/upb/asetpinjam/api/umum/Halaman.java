package id.ac.upb.asetpinjam.api.umum;

import java.util.List;

/**
 * Pembungkus generik untuk hasil berhalaman. Tipe T membuat isi halaman tetap aman tipe
 * (mis. Halaman<AsetResponse>) dan bisa dipakai ulang untuk data lain tanpa cast.
 */
public record Halaman<T>(List<T> isi, int halaman, int ukuran, long total) {

    /** Potong daftar lengkap menjadi satu halaman (indeks halaman mulai dari 0). */
    public static <T> Halaman<T> dari(List<T> semua, int halaman, int ukuran) {
        if (halaman < 0 || ukuran <= 0) {
            throw new IllegalArgumentException("halaman harus >= 0 dan ukuran harus > 0");
        }
        int awal = Math.min(halaman * ukuran, semua.size());
        int akhir = Math.min(awal + ukuran, semua.size());
        return new Halaman<>(List.copyOf(semua.subList(awal, akhir)), halaman, ukuran, semua.size());
    }
}
