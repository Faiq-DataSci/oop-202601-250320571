package id.ac.upb.asetpinjam.jadwal;

import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Jadwal peminjaman di memori.
 *
 * <p>Minggu 7: bentrok, semuaUrutMulai, perAset, hapus. Minggu 9: ajukan (melempar exception).
 * tambah() DISEDIAKAN dan sengaja TIDAK memeriksa apa pun.
 */
public class JadwalPeminjaman {

    private final List<Peminjaman> daftar = new ArrayList<>();
    private final int kuotaLaptop;

    public JadwalPeminjaman(int kuotaLaptop) {
        this.kuotaLaptop = kuotaLaptop;
    }

    protected int kuotaLaptop() {
        return kuotaLaptop;
    }

    protected List<Peminjaman> daftarMutable() {
        return daftar;
    }

    /** Menambah apa adanya tanpa pemeriksaan. */
    public void tambah(Peminjaman p) {
        daftar.add(p);
    }

    /**
     * true jika {@code baru} bentrok dengan peminjaman yang sudah ada untuk ASET YANG SAMA.
     * Peminjaman dengan status DITOLAK atau DIBATALKAN tidak menempati jadwal.
     */
    public boolean bentrok(Peminjaman baru) {
        if (baru == null) {
            return false;
        }
        String kodeAset = baru.getAset().getKode();
        for (Peminjaman p : daftar) {
            if (p.getStatus() == StatusPeminjaman.DITOLAK || p.getStatus() == StatusPeminjaman.DIBATALKAN) {
                continue;
            }
            if (p.getAset().getKode().equals(kodeAset)
                    && baru.getMulai().isBefore(p.getSelesai())
                    && baru.getSelesai().isAfter(p.getMulai())) {
                return true;
            }
        }
        return false;
    }

    /** semua peminjaman, diurutkan menurut waktu mulai. */
    public List<Peminjaman> semuaUrutMulai() {
        List<Peminjaman> hasil = new ArrayList<>(daftar);
        hasil.sort(Comparator.comparing(Peminjaman::getMulai));
        return hasil;
    }

    /** peminjaman dikelompokkan menurut kode aset. */
    public Map<String, List<Peminjaman>> perAset() {
        Map<String, List<Peminjaman>> hasil = new HashMap<>();
        for (Peminjaman p : daftar) {
            String kode = p.getAset().getKode();
            hasil.computeIfAbsent(kode, k -> new ArrayList<>()).add(p);
        }
        return hasil;
    }

    /** hapus peminjaman berdasarkan id. True jika ada yang terhapus. */
    public boolean hapus(String id) {
        return daftar.removeIf(p -> p.getId().equals(id));
    }

    /**
     * Hitung jumlah peminjaman laptop aktif (DISETUJUI atau DIPINJAM) milik peminjam.
     */
    public long hitungLaptopAktif(String peminjamId) {
        return daftar.stream()
                .filter(p -> p.getPeminjam().id().equals(peminjamId))
                .filter(p -> p.getAset().getJenis() == JenisAset.LAPTOP)
                .filter(p -> p.getStatus() == StatusPeminjaman.DISETUJUI || p.getStatus() == StatusPeminjaman.DIPINJAM)
                .count();
    }

    /**
     * Batalkan semua peminjaman berstatus DISETUJUI untuk aset yang tidak lagi bisa dipinjam (asumsi A-12).
     */
    public List<Peminjaman> batalkanJikaAsetRusak(Aset aset) {
        if (aset == null) {
            throw new IllegalArgumentException("aset tidak boleh null");
        }
        if (aset.bisaDipinjam()) {
            return List.of();
        }
        List<Peminjaman> dibatalkan = new ArrayList<>();
        for (Peminjaman p : daftar) {
            if (p.getAset().getKode().equals(aset.getKode())
                    && p.getStatus() == StatusPeminjaman.DISETUJUI) {
                p.ubahStatus(StatusPeminjaman.DIBATALKAN);
                dibatalkan.add(p);
            }
        }
        return dibatalkan;
    }

    /**
     * Periksa lalu tambahkan pengajuan peminjaman baru.
     * Bentrok: melempar PeminjamanBentrokException dan jadwal tidak berubah.
     * Durasi ruang melebihi batas varian: melempar IllegalArgumentException.
     * Kuota laptop habis: melempar KuotaHabisException dan jadwal tidak berubah.
     */
    public void ajukan(Peminjaman baru) {
        if (baru == null) {
            throw new IllegalArgumentException("peminjaman tidak boleh null");
        }
        if (baru.getAset().getJenis() == JenisAset.RUANG) {
            int batasJam = Varian.aktif().batasDurasiJam;
            if (Duration.between(baru.getMulai(), baru.getSelesai()).compareTo(Duration.ofHours(batasJam)) > 0) {
                throw new IllegalArgumentException("Durasi peminjaman ruang maksimal " + batasJam + " jam");
            }
        }
        if (bentrok(baru)) {
            throw new PeminjamanBentrokException(baru.getAset().getKode());
        }
        if (baru.getAset().getJenis() == JenisAset.LAPTOP
                && hitungLaptopAktif(baru.getPeminjam().id()) >= kuotaLaptop) {
            throw new KuotaHabisException(baru.getPeminjam().id(), kuotaLaptop);
        }
        tambah(baru);
    }
}
