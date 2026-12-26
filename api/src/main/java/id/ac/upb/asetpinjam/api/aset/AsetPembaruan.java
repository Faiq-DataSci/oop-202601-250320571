package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.Aset;

/**
 * Kontrak tambahan untuk memperbarui aset yang sudah tersimpan tanpa mengubah
 * interface {@link AsetRepository} yang disediakan dosen.
 */
public interface AsetPembaruan {

    void perbarui(Aset aset);
}
