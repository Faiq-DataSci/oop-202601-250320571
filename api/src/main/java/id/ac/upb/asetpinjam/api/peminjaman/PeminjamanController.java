package id.ac.upb.asetpinjam.api.peminjaman;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint REST alur hidup peminjaman (FR-2 s.d. FR-6).
 * Seluruh validasi bisnis dan SQL didelegasikan ke PeminjamanService -> Repository/DAO.
 */
@RestController
@RequestMapping("/api/peminjaman")
public class PeminjamanController {

    private final PeminjamanService service;

    public PeminjamanController(PeminjamanService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PeminjamanResponse> ajukan(@Valid @RequestBody AjukanPeminjamanRequest permintaan) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajukan(permintaan));
    }

    @GetMapping
    public List<PeminjamanResponse> semua() {
        return service.semua();
    }

    @GetMapping("/{id}")
    public PeminjamanResponse cari(@PathVariable String id) {
        return service.cari(id);
    }

    @PostMapping("/{id}/setujui")
    public PeminjamanResponse setujui(
            @PathVariable String id,
            @RequestParam(required = false) String peran) {
        return service.setujui(id, peran);
    }

    @PostMapping("/{id}/tolak")
    public PeminjamanResponse tolak(@PathVariable String id) {
        return service.tolak(id);
    }

    @PostMapping("/{id}/batalkan")
    public PeminjamanResponse batalkan(
            @PathVariable String id,
            @RequestBody(required = false) BatalkanRequest permintaan) {
        return service.batalkan(id, permintaan);
    }

    @PostMapping("/{id}/pinjam")
    public PeminjamanResponse pinjam(@PathVariable String id) {
        return service.pinjam(id);
    }

    @PostMapping("/{id}/kembalikan")
    public PeminjamanResponse kembalikan(
            @PathVariable String id,
            @Valid @RequestBody KembalikanRequest permintaan) {
        return service.kembalikan(id, permintaan);
    }
}
