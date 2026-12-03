package com.campusfind.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kelas dasar (induk) untuk seluruh exception kustom di CampusFind.
 * <p>
 * Seluruh exception turunan dideklarasikan sebagai kelas bersarang di sini
 * agar kontrak error aplikasi mudah ditemukan dalam satu berkas.
 */
public class CampusFindException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CampusFindException(String message) {
        super(message);
    }

    public CampusFindException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Dilempar ketika pengguna tidak memiliki hak akses yang dibutuhkan
     * untuk menjalankan sebuah operasi.
     */
    public static class AksesDitolakException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        public AksesDitolakException(String message) {
            super(message);
        }

        public AksesDitolakException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dilempar ketika data barang, pengguna, atau klaim tidak ditemukan.
     */
    public static class NotFoundException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        public NotFoundException(String message) {
            super(message);
        }

        public NotFoundException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dilempar ketika terjadi kegagalan pada lapisan penyimpanan (database).
     */
    public static class StorageException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        public StorageException(String message) {
            super(message);
        }

        public StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dilempar ketika input pengguna atau aturan transisi data tidak valid.
     */
    public static class ValidationException extends CampusFindException {

        private static final long serialVersionUID = 1L;
        private final Map<String, String> fieldErrors = new LinkedHashMap<>();

        public ValidationException(String message) {
            super(message);
        }

        public ValidationException(String message, Throwable cause) {
            super(message, cause);
        }

        public ValidationException(String field, String message) {
            super(message);
            if (field != null && !field.isBlank()) {
                this.fieldErrors.put(field, message);
            }
        }

        public ValidationException(Map<String, String> errors) {
            super(errors != null && !errors.isEmpty()
                    ? errors.values().iterator().next()
                    : "Data input tidak valid.");
            if (errors != null) {
                this.fieldErrors.putAll(errors);
            }
        }

        public Map<String, String> getFieldErrors() {
            return Collections.unmodifiableMap(fieldErrors);
        }
    }

    /**
     * Dilempar ketika barang yang akan diklaim tidak ditemukan atau tidak berstatus TERSEDIA.
     */
    public static class BarangTidakTersediaException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        public BarangTidakTersediaException(String message) {
            super(message);
        }
    }

    /**
     * Dilempar ketika barang sudah memiliki klaim aktif lain.
     */
    public static class KlaimGandaException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        public KlaimGandaException(String message) {
            super(message);
        }
    }
}
