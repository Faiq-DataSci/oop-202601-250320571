package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.StatusAset;
import jakarta.validation.constraints.NotBlank;

/** Permintaan pembaruan nama, status, dan kondisi aset (FR-1). Status/kondisi opsional. */
public record AsetUpdateRequest(
        @NotBlank(message = "nama wajib diisi") String nama,
        StatusAset status,
        Kondisi kondisi) {
}
