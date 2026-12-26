package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.aset.AsetService;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Orkestrasi aturan bisnis peminjaman (FR-2 s.d. FR-6):
 * bentrok jadwal, batas durasi ruang, kuota laptop, persetujuan per jenis aset,
 * serah terima, pembatalan, dan pengembalian beserta Strategy AturanDenda.
 */
@Service
public class PeminjamanService {

    private final PeminjamanRepository peminjamanRepository;
    private final AsetRepository asetRepository;
    private final AsetService asetService;

    public PeminjamanService(
            PeminjamanRepository peminjamanRepository,
            AsetRepository asetRepository,
            AsetService asetService) {
        this.peminjamanRepository = peminjamanRepository;
        this.asetRepository = asetRepository;
        this.asetService = asetService;
    }

    public List<PeminjamanResponse> semua() {
        return peminjamanRepository.semua().stream()
                .map(PeminjamanResponse::dari)
                .toList();
    }

    public PeminjamanResponse cari(String id) {
        return PeminjamanResponse.dari(ambilPeminjaman(id));
    }

    /** Ajukan peminjaman baru (FR-2, FR-3). */
    public PeminjamanResponse ajukan(AjukanPeminjamanRequest permintaan) {
        Aset aset = ambilAset(permintaan.asetKode());
        if (!aset.bisaDipinjam()) {
            throw new AsetTidakTersediaException("Aset " + aset.getKode() + " tidak tersedia untuk dipinjam");
        }

        String id = (permintaan.id() == null || permintaan.id().isBlank())
                ? "PJ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT)
                : permintaan.id().trim();
        String peminjamId = permintaan.peminjamId().trim();
        String namaPeminjam = (permintaan.namaPeminjam() == null || permintaan.namaPeminjam().isBlank())
                ? cariNamaPeminjam(peminjamId)
                : permintaan.namaPeminjam().trim();

        Peminjaman baru = new Peminjaman(
                id,
                new Peminjam(peminjamId, namaPeminjam),
                aset,
                permintaan.mulai(),
                permintaan.selesai());

        JadwalPeminjaman jadwal = buatJadwalSaatIni();
        // Validasi bentrok, batas durasi ruang varian, dan kuota laptop dilakukan di JadwalPeminjaman
        jadwal.ajukan(baru);
        peminjamanRepository.simpan(baru);

        return PeminjamanResponse.dari(baru, 0, false, false, aturanPersetujuan(aset));
    }

    /** Setujui pengajuan (FR-4) dan cek ulang kuota laptop (asumsi A-03). */
    public PeminjamanResponse setujui(String id, String peranPenyetuju) {
        Peminjaman peminjaman = ambilPeminjaman(id);
        Aset aset = ambilAset(peminjaman.getAset().getKode());
        if (asetRusak(aset)) {
            throw new AsetTidakTersediaException("Aset " + aset.getKode() + " sedang rusak");
        }
        validasiPeranPersetujuan(aset, peranPenyetuju);

        int kuotaLaptop = Varian.aktif().kuotaLaptop;
        if (peminjaman.getStatus() == StatusPeminjaman.DIAJUKAN
                && aset.getJenis() == JenisAset.LAPTOP
                && buatJadwalSaatIni().hitungLaptopAktif(peminjaman.getPeminjam().id()) >= kuotaLaptop) {
            throw new KuotaHabisException(peminjaman.getPeminjam().id(), kuotaLaptop);
        }

        peminjaman.ubahStatus(StatusPeminjaman.DISETUJUI);
        peminjamanRepository.perbaruiStatus(id, StatusPeminjaman.DISETUJUI);

        String catatan = (peranPenyetuju == null || peranPenyetuju.isBlank())
                ? aturanPersetujuan(aset)
                : "Disetujui oleh " + peranPenyetuju.trim().toUpperCase(Locale.ROOT) + " (" + aturanPersetujuan(aset) + ")";
        return PeminjamanResponse.dari(peminjaman, 0, false, false, catatan);
    }

    /** Tolak pengajuan berstatus DIAJUKAN. */
    public PeminjamanResponse tolak(String id) {
        Peminjaman peminjaman = ambilPeminjaman(id);
        peminjaman.ubahStatus(StatusPeminjaman.DITOLAK);
        peminjamanRepository.perbaruiStatus(id, StatusPeminjaman.DITOLAK);
        return PeminjamanResponse.dari(peminjaman, 0, false, false, "Pengajuan ditolak");
    }

    /** Batalkan peminjaman berstatus DISETUJUI (asumsi A-13). */
    public PeminjamanResponse batalkan(String id, BatalkanRequest permintaan) {
        Peminjaman peminjaman = ambilPeminjaman(id);
        LocalDateTime waktuBatal = (permintaan == null || permintaan.waktuBatal() == null)
                ? LocalDateTime.now()
                : permintaan.waktuBatal();
        peminjaman.ubahStatus(StatusPeminjaman.DIBATALKAN);
        boolean mendadak = peminjaman.isPembatalanMendadak(waktuBatal);
        peminjamanRepository.perbaruiStatus(id, StatusPeminjaman.DIBATALKAN);

        String catatan = mendadak
                ? "Pembatalan mendadak (< 1 jam sebelum mulai), tanpa denda uang"
                : "Peminjaman dibatalkan";
        return PeminjamanResponse.dari(peminjaman, 0, mendadak, false, catatan);
    }

    /** Serah terima aset (FR-5); batalkan otomatis jika aset rusak sebelum serah terima (asumsi A-12). */
    public PeminjamanResponse pinjam(String id) {
        Peminjaman peminjaman = ambilPeminjaman(id);
        Aset aset = ambilAset(peminjaman.getAset().getKode());

        if (asetRusak(aset) && peminjaman.getStatus() == StatusPeminjaman.DISETUJUI) {
            peminjaman.ubahStatus(StatusPeminjaman.DIBATALKAN);
            peminjamanRepository.perbaruiStatus(id, StatusPeminjaman.DIBATALKAN);
            throw new AsetTidakTersediaException(
                    "Peminjaman " + id + " dibatalkan otomatis karena aset " + aset.getKode() + " rusak");
        }
        if (!aset.bisaDipinjam()) {
            throw new AsetTidakTersediaException("Aset " + aset.getKode() + " sedang tidak tersedia untuk serah terima");
        }

        peminjaman.ubahStatus(StatusPeminjaman.DIPINJAM);
        peminjamanRepository.perbaruiStatus(id, StatusPeminjaman.DIPINJAM);
        aset.setStatus(StatusAset.DIPINJAM);
        asetService.simpanPerubahan(aset);

        return PeminjamanResponse.dari(peminjaman, 0, false, false, "Serah terima selesai");
    }

    /** Pengembalian aset, evaluasi kondisi (A-11), dan perhitungan denda Strategy (FR-5, FR-6, A-09). */
    public PeminjamanResponse kembalikan(String id, KembalikanRequest permintaan) {
        Peminjaman peminjaman = ambilPeminjaman(id);
        if (peminjaman.getStatus() != StatusPeminjaman.DIPINJAM
                && peminjaman.getStatus() != StatusPeminjaman.TERLAMBAT) {
            peminjaman.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        }

        Aset aset = ambilAset(peminjaman.getAset().getKode());
        LocalDateTime tanggalKembali = permintaan.tanggalKembali() == null
                ? LocalDateTime.now()
                : permintaan.tanggalKembali();
        JenisDenda strategi = permintaan.strategiDenda() == null
                ? JenisDenda.FLAT
                : permintaan.strategiDenda();

        int hariTerlambat = LayananDenda.hitungHariTerlambat(peminjaman.getSelesai(), tanggalKembali);
        if (hariTerlambat > 0 && peminjaman.getStatus() == StatusPeminjaman.DIPINJAM) {
            peminjaman.ubahStatus(StatusPeminjaman.TERLAMBAT);
        }

        long denda = new LayananDenda(strategi.buatAturan()).hitung(aset, hariTerlambat);
        boolean memburuk = Peminjaman.apakahKondisiMemburuk(aset.getKondisi(), permintaan.kondisiKembali());

        aset.setKondisi(permintaan.kondisiKembali());
        aset.setStatus(permintaan.kondisiKembali() == Kondisi.RUSAK_BERAT
                ? StatusAset.RUSAK
                : StatusAset.TERSEDIA);
        asetService.simpanPerubahan(aset);

        peminjaman.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        peminjaman.setPengembalianDariPenyimpanan(tanggalKembali, permintaan.kondisiKembali(), denda);
        peminjamanRepository.simpanPengembalian(
                id,
                StatusPeminjaman.DIKEMBALIKAN,
                tanggalKembali,
                permintaan.kondisiKembali(),
                denda);

        String catatan = "Strategi denda: " + strategi.name()
                + (memburuk ? "; kondisi memburuk, biaya ditanggung peminjam" : "");
        return PeminjamanResponse.dari(peminjaman, hariTerlambat, false, memburuk, catatan);
    }

    private JadwalPeminjaman buatJadwalSaatIni() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        peminjamanRepository.semua().forEach(jadwal::tambah);
        return jadwal;
    }

    private Peminjaman ambilPeminjaman(String id) {
        return peminjamanRepository.cariById(id)
                .orElseThrow(() -> new PeminjamanTidakDitemukanException(id));
    }

    private Aset ambilAset(String kode) {
        return asetRepository.cariByKode(kode)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
    }

    private boolean asetRusak(Aset aset) {
        return aset.getStatus() == StatusAset.RUSAK || aset.getKondisi() == Kondisi.RUSAK_BERAT;
    }

    private String cariNamaPeminjam(String peminjamId) {
        return peminjamanRepository.semua().stream()
                .map(Peminjaman::getPeminjam)
                .filter(p -> p.id().equals(peminjamId))
                .map(Peminjam::nama)
                .findFirst()
                .orElse("P-01".equals(peminjamId) ? "Peminjam Contoh" : peminjamId);
    }

    private String aturanPersetujuan(Aset aset) {
        return switch (aset.getJenis()) {
            case RUANG -> "Persetujuan: ADMIN/PETUGAS";
            case LAPTOP -> "Persetujuan: PETUGAS/ADMIN";
            case ALAT_LAB -> (aset instanceof AlatLab alat && alat.getTingkatRisiko() == TingkatRisiko.TINGGI)
                    ? "Persetujuan: KEPALA_LAB/ADMIN (risiko TINGGI)"
                    : "Persetujuan: KEPALA_LAB/ADMIN/PETUGAS";
        };
    }

    private void validasiPeranPersetujuan(Aset aset, String peranPenyetuju) {
        if (peranPenyetuju == null || peranPenyetuju.isBlank()) {
            return;
        }
        String peran = peranPenyetuju.trim().toUpperCase(Locale.ROOT);
        boolean sah = switch (aset.getJenis()) {
            case RUANG, LAPTOP -> "ADMIN".equals(peran) || "PETUGAS".equals(peran);
            case ALAT_LAB -> {
                if (aset instanceof AlatLab alat && alat.getTingkatRisiko() == TingkatRisiko.TINGGI) {
                    yield "ADMIN".equals(peran) || "KEPALA_LAB".equals(peran);
                }
                yield "ADMIN".equals(peran) || "KEPALA_LAB".equals(peran) || "PETUGAS".equals(peran);
            }
        };
        if (!sah) {
            throw new IllegalArgumentException(
                    "Peran " + peran + " tidak berwenang menyetujui " + aset.getJenis()
                            + ". " + aturanPersetujuan(aset));
        }
    }
}
