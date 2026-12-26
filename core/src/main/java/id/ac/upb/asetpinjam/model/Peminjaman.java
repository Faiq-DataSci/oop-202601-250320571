package id.ac.upb.asetpinjam.model;

import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Satu pengajuan peminjaman aset oleh seorang peminjam pada rentang waktu tertentu.
 * Konstruktor dan getter DISEDIAKAN dosen. Anda mengerjakan ubahStatus (minggu 9).
 */
public class Peminjaman {

    private final String id;
    private final Peminjam peminjam;
    private final Aset aset;
    private final LocalDateTime mulai;
    private final LocalDateTime selesai;
    private StatusPeminjaman status = StatusPeminjaman.DIAJUKAN;
    private LocalDateTime tanggalKembali;
    private Kondisi kondisiKembali;
    private long denda;

    public Peminjaman(String id, Peminjam peminjam, Aset aset, LocalDateTime mulai, LocalDateTime selesai) {
        if (id == null || id.isBlank() || peminjam == null || aset == null || mulai == null || selesai == null) {
            throw new IllegalArgumentException("semua data peminjaman wajib diisi");
        }
        if (!selesai.isAfter(mulai)) {
            throw new IllegalArgumentException("waktu selesai harus setelah waktu mulai");
        }
        this.id = id;
        this.peminjam = peminjam;
        this.aset = aset;
        this.mulai = mulai;
        this.selesai = selesai;
    }

    public String getId() {
        return id;
    }

    public Peminjam getPeminjam() {
        return peminjam;
    }

    public Aset getAset() {
        return aset;
    }

    public LocalDateTime getMulai() {
        return mulai;
    }

    public LocalDateTime getSelesai() {
        return selesai;
    }

    public StatusPeminjaman getStatus() {
        return status;
    }

    public LocalDateTime getTanggalKembali() {
        return tanggalKembali;
    }

    public Kondisi getKondisiKembali() {
        return kondisiKembali;
    }

    public long getDenda() {
        return denda;
    }

    /** Dipakai DAO saat memuat data dari database. Tidak memvalidasi perpindahan. */
    public void setStatusDariPenyimpanan(StatusPeminjaman status) {
        this.status = status;
    }

    /** Dipakai DAO/repository saat memuat metadata pengembalian dari penyimpanan. */
    public void setPengembalianDariPenyimpanan(LocalDateTime tanggalKembali, Kondisi kondisiKembali, long denda) {
        this.tanggalKembali = tanggalKembali;
        this.kondisiKembali = kondisiKembali;
        this.denda = denda;
    }

    /**
     * Evaluasi apakah kondisi aset saat kembali lebih buruk daripada kondisi awal (asumsi A-11).
     */
    public static boolean apakahKondisiMemburuk(Kondisi awal, Kondisi kembali) {
        if (awal == null || kembali == null) {
            throw new IllegalArgumentException("kondisi awal dan kembali tidak boleh null");
        }
        return tingkatKondisi(kembali) > tingkatKondisi(awal);
    }

    private static int tingkatKondisi(Kondisi kondisi) {
        return switch (kondisi) {
            case BAIK -> 0;
            case RUSAK_RINGAN -> 1;
            case RUSAK_BERAT -> 2;
        };
    }

    /**
     * true jika pembatalan dilakukan kurang dari 1 jam sebelum waktu mulai (asumsi A-13).
     * Tidak mengenakan denda uang, hanya penanda riwayat pembatalan mendadak.
     */
    public boolean isPembatalanMendadak(LocalDateTime waktuBatal) {
        if (waktuBatal == null) {
            throw new IllegalArgumentException("waktuBatal tidak boleh null");
        }
        return Duration.between(waktuBatal, mulai).compareTo(Duration.ofHours(1)) < 0;
    }

    /**
     * Pindahkan ke status baru hanya jika perpindahan sah menurut docs/aturan-bisnis.md.
     * Jika tidak sah, lempar StatusTidakSahException dan status tidak berubah.
     */
    public void ubahStatus(StatusPeminjaman baru) {
        if (!isPerpindahanSah(this.status, baru)) {
            throw new StatusTidakSahException(this.status, baru);
        }
        this.status = baru;
    }

    private boolean isPerpindahanSah(StatusPeminjaman asal, StatusPeminjaman tujuan) {
        if (tujuan == null) {
            return false;
        }
        return switch (asal) {
            case DIAJUKAN -> tujuan == StatusPeminjaman.DISETUJUI || tujuan == StatusPeminjaman.DITOLAK;
            case DISETUJUI -> tujuan == StatusPeminjaman.DIPINJAM || tujuan == StatusPeminjaman.DIBATALKAN;
            case DIPINJAM -> tujuan == StatusPeminjaman.DIKEMBALIKAN || tujuan == StatusPeminjaman.TERLAMBAT;
            case TERLAMBAT -> tujuan == StatusPeminjaman.DIKEMBALIKAN;
            default -> false;
        };
    }
}
