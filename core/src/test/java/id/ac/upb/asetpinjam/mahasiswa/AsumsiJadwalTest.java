package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week10")
class AsumsiJadwalTest {

    @Test
    void batasWaktuBersambungTidakBentrokTetapiOverlapBentrok() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Ruang ruangA = TestSupport.ruang("R-30");
        Ruang ruangB = TestSupport.ruang("R-31");
        jadwal.tambah(pinjam("p1", TestSupport.peminjam("P1"), ruangA, 9, 11));

        // Sesuai asumsi A-01: 09:00-11:00 dan 11:00-13:00 pada aset sama tidak bentrok
        Peminjaman bersambung = pinjam("p2", TestSupport.peminjam("P2"), ruangA, 11, 13);
        assertThat(jadwal.bentrok(bersambung)).isFalse();

        // Overlap sebagian atau mencakup seluruh rentang dianggap bentrok
        Peminjaman overlapAkhir = pinjam("p3", TestSupport.peminjam("P3"), ruangA, 10, 12);
        Peminjaman overlapAwal = pinjam("p4", TestSupport.peminjam("P4"), ruangA, 8, 10);
        Peminjaman mencakupPenuh = pinjam("p5", TestSupport.peminjam("P5"), ruangA, 8, 12);
        assertThat(jadwal.bentrok(overlapAkhir)).isTrue();
        assertThat(jadwal.bentrok(overlapAwal)).isTrue();
        assertThat(jadwal.bentrok(mencakupPenuh)).isTrue();

        // Jam sama tetapi aset berbeda tidak bentrok
        Peminjaman asetLain = pinjam("p6", TestSupport.peminjam("P6"), ruangB, 10, 12);
        assertThat(jadwal.bentrok(asetLain)).isFalse();
    }

    @Test
    void kuotaLaptopHanyaHitungDisetujuiDanDipinjam() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-KUOTA");

        // Asumsi A-03: status DIAJUKAN belum masuk hitungan kuota
        jadwal.tambah(pinjam("draft", peminjam, TestSupport.laptop("L-DRAFT"), 8, 10));

        for (int i = 1; i <= kuota; i++) {
            Peminjaman p = pinjam("aktif-" + i, peminjam, TestSupport.laptop("L-AKTIF-" + i), 10, 12);
            assertThatCode(() -> jadwal.ajukan(p)).doesNotThrowAnyException();
            p.ubahStatus(StatusPeminjaman.DISETUJUI);
            if (i == 1) {
                p.ubahStatus(StatusPeminjaman.DIPINJAM);
            }
        }

        Peminjaman melebihiKuota = pinjam("lebih", peminjam, TestSupport.laptop("L-LEBIH"), 13, 15);
        assertThatThrownBy(() -> jadwal.ajukan(melebihiKuota))
                .isInstanceOf(KuotaHabisException.class);

        // Kuota hanya berlaku untuk laptop, pengajuan ruang tetap diterima
        Peminjaman pinjamRuang = pinjam("ruang-1", peminjam, TestSupport.ruang("R-32"), 13, 15);
        assertThatCode(() -> jadwal.ajukan(pinjamRuang)).doesNotThrowAnyException();
    }

    @Test
    void slotDitolakAtauDibatalkanBisaDipinjamLagi() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Ruang ruang = TestSupport.ruang("R-33");

        // Asumsi A-04: DITOLAK dan DIBATALKAN tidak lagi menempati jadwal
        Peminjaman ditolak = pinjam("p-tolak", TestSupport.peminjam("P1"), ruang, 9, 11);
        ditolak.ubahStatus(StatusPeminjaman.DITOLAK);
        jadwal.tambah(ditolak);

        Peminjaman dibatalkan = pinjam("p-batal", TestSupport.peminjam("P2"), ruang, 11, 13);
        dibatalkan.ubahStatus(StatusPeminjaman.DISETUJUI);
        dibatalkan.ubahStatus(StatusPeminjaman.DIBATALKAN);
        jadwal.tambah(dibatalkan);

        Peminjaman pengganti1 = pinjam("p-baru-1", TestSupport.peminjam("P3"), ruang, 9, 11);
        Peminjaman pengganti2 = pinjam("p-baru-2", TestSupport.peminjam("P4"), ruang, 11, 13);

        assertThat(jadwal.bentrok(pengganti1)).isFalse();
        assertThat(jadwal.bentrok(pengganti2)).isFalse();
        assertThatCode(() -> jadwal.ajukan(pengganti1)).doesNotThrowAnyException();
        assertThatCode(() -> jadwal.ajukan(pengganti2)).doesNotThrowAnyException();
    }
}
