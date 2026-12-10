package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.denda.DendaFlat;
import id.ac.upb.asetpinjam.denda.DendaProgresif;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import id.ac.upb.asetpinjam.model.Aset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week10")
class LayananDendaTest {

    @Test
    void tolakAturanNull() {
        assertThatThrownBy(() -> new LayananDenda(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hasilDendaFlatBedaDenganProgresifSetelahTujuhHari() {
        Aset laptop = TestSupport.laptop("L-20");
        LayananDenda layananFlat = new LayananDenda(new DendaFlat());
        LayananDenda layananProgresif = new LayananDenda(new DendaProgresif());

        // Sesuai asumsi A-02, hari 1-7 masih sama dengan denda flat
        assertThat(layananProgresif.hitung(laptop, 5)).isEqualTo(layananFlat.hitung(laptop, 5));

        // Lewat 7 hari, denda progresif bertambah 10% per blok minggu
        long flat15Hari = layananFlat.hitung(laptop, 15);
        long progresif15Hari = layananProgresif.hitung(laptop, 15);
        assertThat(flat15Hari).isEqualTo(laptop.hitungDenda(15));
        assertThat(progresif15Hari).isGreaterThan(flat15Hari);
        assertThat(progresif15Hari).isEqualTo(flat15Hari + (flat15Hari * 2 / 10));
    }

    @Test
    void strategiYangDisuntikBenarBenarDipakai() {
        Aset ruang = TestSupport.ruang("R-20");
        AturanDenda aturanTetap = (aset, hari) -> hari * 1000L;
        LayananDenda layanan = new LayananDenda(aturanTetap);

        assertThat(layanan.hitung(ruang, 4)).isEqualTo(4000L);
    }
}
