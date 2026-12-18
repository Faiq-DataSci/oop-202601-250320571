package id.ac.upb.asetpinjam.api.mahasiswa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import id.ac.upb.asetpinjam.api.umum.Halaman;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week13")
class HalamanTest {

    @Test
    void memotongHalamanPertamaDariDaftarTeks() {
        Halaman<String> halaman = Halaman.dari(List.of("a", "b", "c", "d", "e"), 0, 2);
        assertEquals(List.of("a", "b"), halaman.isi());
        assertEquals(0, halaman.halaman());
        assertEquals(2, halaman.ukuran());
        assertEquals(5, halaman.total());
    }

    @Test
    void halamanTerakhirBerisiSisaDanHalamanLewatBatasKosong() {
        Halaman<Integer> terakhir = Halaman.dari(List.of(1, 2, 3, 4, 5), 2, 2);
        assertEquals(List.of(5), terakhir.isi());
        assertEquals(5, terakhir.total());

        Halaman<Integer> kosong = Halaman.dari(List.of(1, 2, 3), 5, 2);
        assertEquals(List.of(), kosong.isi());
        assertEquals(3, kosong.total());
    }

    @Test
    void parameterHalamanTidakSahDitolak() {
        assertThrows(IllegalArgumentException.class,
                () -> Halaman.dari(List.of("a"), -1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> Halaman.dari(List.of("a"), 0, 0));
    }
}
