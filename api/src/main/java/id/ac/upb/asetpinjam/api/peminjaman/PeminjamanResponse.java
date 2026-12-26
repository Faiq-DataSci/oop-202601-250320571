package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;

/** Representasi JSON transaksi peminjaman. */
public record PeminjamanResponse(
        String id,
        String peminjamId,
        String peminjamNama,
        String asetKode,
        String asetNama,
        JenisAset jenisAset,
        LocalDateTime mulai,
        LocalDateTime selesai,
        StatusPeminjaman status,
        LocalDateTime tanggalKembali,
        Kondisi kondisiKembali,
        long denda,
        int hariTerlambat,
        boolean pembatalanMendadak,
        boolean peminjamMenanggungBiaya,
        String keterangan) {

    public static PeminjamanResponse dari(Peminjaman p) {
        return dari(p, 0, false, false, null);
    }

    public static PeminjamanResponse dari(
            Peminjaman p,
            int hariTerlambat,
            boolean pembatalanMendadak,
            boolean peminjamMenanggungBiaya,
            String keterangan) {
        return new PeminjamanResponse(
                p.getId(),
                p.getPeminjam().id(),
                p.getPeminjam().nama(),
                p.getAset().getKode(),
                p.getAset().getNama(),
                p.getAset().getJenis(),
                p.getMulai(),
                p.getSelesai(),
                p.getStatus(),
                p.getTanggalKembali(),
                p.getKondisiKembali(),
                p.getDenda(),
                hariTerlambat,
                pembatalanMendadak,
                peminjamMenanggungBiaya,
                keterangan);
    }
}
