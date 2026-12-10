package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Laptop;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week10")
class AsetFactoryTest {

    @Test
    void buatRuangDenganAtributBenar() {
        Aset aset = AsetFactory.buat(JenisAset.RUANG, "R-10", "Ruang Rapat", "40");

        assertThat(aset).isInstanceOf(Ruang.class);
        Ruang ruang = (Ruang) aset;
        assertThat(ruang.getKode()).isEqualTo("R-10");
        assertThat(ruang.getNama()).isEqualTo("Ruang Rapat");
        assertThat(ruang.getJenis()).isEqualTo(JenisAset.RUANG);
        assertThat(ruang.getKapasitas()).isEqualTo(40);
    }

    @Test
    void buatLaptopDenganAtributBenar() {
        Aset aset = AsetFactory.buat(JenisAset.LAPTOP, "L-10", "ThinkPad", "i5/16GB", "INV-2026-10");

        assertThat(aset).isInstanceOf(Laptop.class);
        Laptop laptop = (Laptop) aset;
        assertThat(laptop.getKode()).isEqualTo("L-10");
        assertThat(laptop.getNama()).isEqualTo("ThinkPad");
        assertThat(laptop.getJenis()).isEqualTo(JenisAset.LAPTOP);
        assertThat(laptop.getSpesifikasi()).isEqualTo("i5/16GB");
        assertThat(laptop.getNomorInventaris()).isEqualTo("INV-2026-10");
    }

    @Test
    void buatAlatLabDenganAtributBenar() {
        Aset aset = AsetFactory.buat(JenisAset.ALAT_LAB, "A-10", "Osiloskop", "Lab Elektro", "SEDANG");

        assertThat(aset).isInstanceOf(AlatLab.class);
        AlatLab alat = (AlatLab) aset;
        assertThat(alat.getKode()).isEqualTo("A-10");
        assertThat(alat.getNama()).isEqualTo("Osiloskop");
        assertThat(alat.getJenis()).isEqualTo(JenisAset.ALAT_LAB);
        assertThat(alat.getLaboratorium()).isEqualTo("Lab Elektro");
        assertThat(alat.getTingkatRisiko()).isEqualTo(TingkatRisiko.SEDANG);
    }

    @Test
    void tolakJenisNull() {
        assertThatThrownBy(() -> AsetFactory.buat(null, "R-1", "Aula", "20"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tolakJumlahAtributSalahPerJenis() {
        // RUANG butuh tepat 1 atribut
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "20", "ekstra"))
                .isInstanceOf(IllegalArgumentException.class);

        // LAPTOP butuh tepat 2 atribut
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.LAPTOP, "L-1", "Laptop", "i5/8GB"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.LAPTOP, "L-1", "Laptop", "i5/8GB", "INV-1", "ekstra"))
                .isInstanceOf(IllegalArgumentException.class);

        // ALAT_LAB butuh tepat 2 atribut
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Mikroskop", "Lab Biologi"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Mikroskop", "Lab Biologi", "RENDAH", "ekstra"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tolakKapasitasRuangTidakValid() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "0"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "-5"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "banyak"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", (String) null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tolakTingkatRisikoTidakDikenalAtauNull() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Alat", "Lab Kimia", "EKSTREM"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Alat", "Lab Kimia", ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Alat", "Lab Kimia", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
