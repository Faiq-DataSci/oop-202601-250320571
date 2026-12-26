package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanRepository;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanResponse;
import id.ac.upb.asetpinjam.model.Peminjaman;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Minggu 13-14: laporan memakai stream (FR-7). */
@RestController
@RequestMapping("/api/laporan")
public class LaporanController {

    private final AsetRepository repository;
    private final PeminjamanRepository peminjamanRepository;

    public LaporanController(AsetRepository repository, PeminjamanRepository peminjamanRepository) {
        this.repository = repository;
        this.peminjamanRepository = peminjamanRepository;
    }

    /** Jumlah aset per jenis, mis. {"RUANG":2,"LAPTOP":1}. */
    @GetMapping("/aset-per-jenis")
    public Map<String, Long> asetPerJenis() {
        return repository.semua().stream()
                .collect(Collectors.groupingBy(a -> a.getJenis().name(), Collectors.counting()));
    }

    /** Laporan peminjaman per periode [mulai, selesai] inklusif berdasarkan waktu mulai (FR-7). */
    @GetMapping("/peminjaman")
    public LaporanPeminjamanResponse peminjamanPerPeriode(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime mulai,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime selesai) {
        List<Peminjaman> hasil = peminjamanRepository.cariByPeriode(mulai, selesai);
        long totalDenda = hasil.stream().mapToLong(Peminjaman::getDenda).sum();
        Map<String, Long> perJenis = hasil.stream()
                .collect(Collectors.groupingBy(p -> p.getAset().getJenis().name(), Collectors.counting()));
        Map<String, Long> perStatus = hasil.stream()
                .collect(Collectors.groupingBy(p -> p.getStatus().name(), Collectors.counting()));
        List<PeminjamanResponse> daftar = hasil.stream().map(PeminjamanResponse::dari).toList();
        return new LaporanPeminjamanResponse(mulai, selesai, hasil.size(), totalDenda, perJenis, perStatus, daftar);
    }
}
