package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.denda.DendaFlat;
import id.ac.upb.asetpinjam.denda.DendaProgresif;
import id.ac.upb.asetpinjam.kontrak.AturanDenda;

/** Pilihan strategi AturanDenda saat pengembalian aset (FR-6). */
public enum JenisDenda {
    FLAT,
    PROGRESIF;

    public AturanDenda buatAturan() {
        return switch (this) {
            case FLAT -> new DendaFlat();
            case PROGRESIF -> new DendaProgresif();
        };
    }
}
