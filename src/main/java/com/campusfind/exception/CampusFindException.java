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

    /** Membuat instance CampusFindException. */
    public CampusFindException(String message) {
        super(message);
    }

    /** Membuat instance CampusFindException. */
    public CampusFindException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Dilempar ketika pengguna tidak memiliki hak akses yang dibutuhkan
     * untuk menjalankan sebuah operasi.
     */
    public static class AksesDitolakException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        /** Membuat instance AksesDitolakException. */
        public AksesDitolakException(String message) {
            super(message);
        }

        /** Membuat instance AksesDitolakException. */
        public AksesDitolakException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dilempar ketika data barang, pengguna, atau klaim tidak ditemukan.
     */
    public static class NotFoundException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        /** Membuat instance NotFoundException. */
        public NotFoundException(String message) {
            super(message);
        }

        /** Membuat instance NotFoundException. */
        public NotFoundException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Dilempar ketika terjadi kegagalan pada lapisan penyimpanan (database).
     */
    public static class StorageException extends CampusFindException {

        private static final long serialVersionUID = 1L;

        /** Membuat instance StorageException. */
        public StorageException(String message) {
            super(message);
        }

        /** Membuat instance StorageException. */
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

        /** Membuat instance ValidationException. */
        public ValidationException(String message) {
            super(message);
        }

        /** Membuat instance ValidationException. */
        public ValidationException(String message, Throwable cause) {
            super(message, cause);
        }

        /** Membuat instance ValidationException. */
        public ValidationException(String field, String message) {
            super(message);
            if (field != null && !field.isBlank()) {
                this.fieldErrors.put(field, message);
            }
        }

        /** Membuat instance ValidationException. */
        public ValidationException(Map<String, String> errors) {
            super(errors != null && !errors.isEmpty()
                    ? errors.values().iterator().next()
                    : "Data input tidak valid.");
            if (errors != null) {
                this.fieldErrors.putAll(errors);
            }
        }

        /** Mengambil field errors. */
        public Map<String, String> getFieldErrors() {
            return Collections.unmodifiableMap(fieldErrors);
        }
    }

    /**
     * Dilempar ketika barang yang akan diklaim tidak ditemukan atau tidak berstatus TERSEDIA.
     */
    public static class BarangTidakTersediaException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        /** Membuat instance BarangTidakTersediaException. */
        public BarangTidakTersediaException(String message) {
            super(message);
        }
    }

    /**
     * Dilempar ketika barang sudah memiliki klaim aktif lain.
     */
    public static class KlaimGandaException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        /** Membuat instance KlaimGandaException. */
        public KlaimGandaException(String message) {
            super(message);
        }
    }
}
