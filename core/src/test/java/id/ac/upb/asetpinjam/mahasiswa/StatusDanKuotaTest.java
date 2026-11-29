package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tes keputusan desain mahasiswa untuk minggu 9:
 * 1. Peminjaman berstatus DIAJUKAN tidak dihitung dalam kuota laptop.
 * 2. Peminjaman berstatus DITOLAK atau DIBATALKAN tidak lagi menempati jadwal (tidak bentrok).
 * 3. Status terminal (DITOLAK, DIBATALKAN, DIKEMBALIKAN) tidak dapat berpindah lagi.
 */
@Tag("week9")
class StatusDanKuotaTest {

    @Test
    void diajukanTidakDihitungDalamKuotaLaptop() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-MAHASISWA");

        // Peminjaman status DIAJUKAN belum menghabiskan kuota
        Peminjaman pengajuanAwal = pinjam("draft-1", peminjam, TestSupport.laptop("L-DRAFT"), 8, 10);
        jadwal.tambah(pengajuanAwal);

        // Mengajukan laptop baru hingga batas kuota tetap sah karena draft-1 masih DIAJUKAN
        for (int i = 1; i <= kuota; i++) {
            Peminjaman p = pinjam("laptop-" + i, peminjam, TestSupport.laptop("L-RESMI-" + i), 10, 12);
            assertThatCode(() -> jadwal.ajukan(p)).doesNotThrowAnyException();
            p.ubahStatus(StatusPeminjaman.DISETUJUI);
        }
    }

    @Test
    void peminjamanDitolakAtauDibatalkanTidakBentrok() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        var ruang = TestSupport.ruang("R-101");

        // Pengajuan pertama dibatalkan
        Peminjaman pertama = pinjam("p1", TestSupport.peminjam("P1"), ruang, 9, 11);
        pertama.ubahStatus(StatusPeminjaman.DISETUJUI);
        pertama.ubahStatus(StatusPeminjaman.DIBATALKAN);
        jadwal.tambah(pertama);

        // Pengajuan kedua ditolak
        Peminjaman kedua = pinjam("p2", TestSupport.peminjam("P2"), ruang, 13, 15);
        kedua.ubahStatus(StatusPeminjaman.DITOLAK);
        jadwal.tambah(kedua);

        // Jadwal baru pada jam yang sama tidak boleh bentrok dengan yang batal/ditolak
        Peminjaman baruSesi1 = pinjam("p3", TestSupport.peminjam("P3"), ruang, 9, 11);
        Peminjaman baruSesi2 = pinjam("p4", TestSupport.peminjam("P4"), ruang, 13, 15);

        assertThat(jadwal.bentrok(baruSesi1)).isFalse();
        assertThat(jadwal.bentrok(baruSesi2)).isFalse();
        assertThatCode(() -> jadwal.ajukan(baruSesi1)).doesNotThrowAnyException();
        assertThatCode(() -> jadwal.ajukan(baruSesi2)).doesNotThrowAnyException();
    }

    @Test
    void peminjamanDiajukanTetapMenempatiJadwal() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        var ruang = TestSupport.ruang("R-102");

        Peminjaman diajukan = pinjam("p-pending", TestSupport.peminjam("P1"), ruang, 8, 10);
        jadwal.tambah(diajukan);

        Peminjaman bentrok = pinjam("p-bentrok", TestSupport.peminjam("P2"), ruang, 9, 11);
        assertThat(jadwal.bentrok(bentrok)).isTrue();
        assertThatThrownBy(() -> jadwal.ajukan(bentrok)).isInstanceOf(PeminjamanBentrokException.class);
    }

    @Test
    void statusTerminalTidakBisaBerpindahLagi() {
        Peminjaman ditolak = pinjam("t1", TestSupport.peminjam("P1"), TestSupport.ruang("R-1"), 8, 9);
        ditolak.ubahStatus(StatusPeminjaman.DITOLAK);
        assertThatThrownBy(() -> ditolak.ubahStatus(StatusPeminjaman.DISETUJUI))
                .isInstanceOf(StatusTidakSahException.class);

        Peminjaman dibatalkan = pinjam("t2", TestSupport.peminjam("P1"), TestSupport.ruang("R-1"), 8, 9);
        dibatalkan.ubahStatus(StatusPeminjaman.DISETUJUI);
        dibatalkan.ubahStatus(StatusPeminjaman.DIBATALKAN);
        assertThatThrownBy(() -> dibatalkan.ubahStatus(StatusPeminjaman.DIPINJAM))
                .isInstanceOf(StatusTidakSahException.class);
    }
}
