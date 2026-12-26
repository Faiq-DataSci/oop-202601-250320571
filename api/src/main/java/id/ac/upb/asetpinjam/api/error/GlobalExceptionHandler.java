package id.ac.upb.asetpinjam.api.error;

import id.ac.upb.asetpinjam.api.aset.AsetSudahAdaException;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.api.peminjaman.AsetTidakTersediaException;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanTidakDitemukanException;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Minggu 12-13: satu tempat memetakan exception ke respons HTTP berbentuk KesalahanApi.
 *
 * <p>Pemetaan yang diuji:
 * AsetTidakDitemukanException -> 404; AsetSudahAdaException -> 409;
 * MethodArgumentNotValidException (validasi @Valid) -> 400 dengan "kesalahan" berisi pesan per field;
 * IllegalArgumentException (mis. dari AsetFactory) -> 400.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AsetTidakDitemukanException.class)
    public ResponseEntity<KesalahanApi> asetTidakDitemukan(AsetTidakDitemukanException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new KesalahanApi(HttpStatus.NOT_FOUND.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(AsetSudahAdaException.class)
    public ResponseEntity<KesalahanApi> asetSudahAda(AsetSudahAdaException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<KesalahanApi> validasiGagal(MethodArgumentNotValidException e) {
        Map<String, String> kesalahan = new HashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            kesalahan.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(), "Validasi gagal", kesalahan));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<KesalahanApi> argumenTidakSah(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(PeminjamanTidakDitemukanException.class)
    public ResponseEntity<KesalahanApi> peminjamanTidakDitemukan(PeminjamanTidakDitemukanException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new KesalahanApi(HttpStatus.NOT_FOUND.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler({
            PeminjamanBentrokException.class,
            KuotaHabisException.class,
            StatusTidakSahException.class,
            AsetTidakTersediaException.class
    })
    public ResponseEntity<KesalahanApi> konflikAturanBisnis(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(DataAksesException.class)
    public ResponseEntity<KesalahanApi> gagalAksesData(DataAksesException e) {
        boolean duplikat = e.getCause() instanceof SQLException sqlEx
                && "23505".equals(sqlEx.getSQLState());
        HttpStatus status = duplikat ? HttpStatus.CONFLICT : HttpStatus.INTERNAL_SERVER_ERROR;
        String pesan = duplikat ? e.getMessage() : "Kesalahan akses database";
        return ResponseEntity.status(status)
                .body(new KesalahanApi(status.value(), pesan, Map.of()));
    }
}
