package com.campusfind.integration;

import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Petugas;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.service.KlaimService;

import java.util.Objects;
import java.util.logging.Logger;

/**
 * Adapter integrasi dengan modul Petugas: pemetaan status, format status
 * gabungan, dan simulator aksi petugas untuk demo/pengujian end-to-end.
 */
public final class Integration {

    /** Membuat instance Integration. */
    private Integration() {
    }

    /**
     * Adapter pemetaan dua arah antara status laporan model teman (String)
     * dengan status enum sistem CampusFind ({@link StatusItem}).
     */
    public static final class StatusMapper {

        /** Membuat instance StatusMapper. */
        private StatusMapper() {
            // utility class
        }

        /** Mengubah status database menjadi status barang di aplikasi. */
        public static StatusItem toStatusItem(String statusTeman, JenisLaporan jenis) {
            if (statusTeman == null || statusTeman.isBlank()) {
                return (jenis == JenisLaporan.TEMUAN) ? StatusItem.TERSEDIA : StatusItem.DICARI;
            }

            String normalized = statusTeman.trim().toUpperCase();

            if (normalized.startsWith("DITOLAK")) {
                return StatusItem.DITOLAK;
            } else if (normalized.startsWith("DIKLAIM")) {
                return StatusItem.DALAM_PROSES_KLAIM;
            } else if (normalized.startsWith("DIKEMBALIKAN")) {
                return StatusItem.DISERAHKAN;
            } else if (normalized.startsWith("DIVERIFIKASI") || normalized.startsWith("COCOK") || normalized.startsWith("DILAPORKAN")) {
                return (jenis == JenisLaporan.TEMUAN) ? StatusItem.TERSEDIA : StatusItem.DICARI;
            }

            return (jenis == JenisLaporan.TEMUAN) ? StatusItem.TERSEDIA : StatusItem.DICARI;
        }

        /** Mengubah status database menjadi status klaim di aplikasi. */
        public static String toStatusTeman(StatusItem status) {
            if (status == null) {
                return "DIVERIFIKASI";
            }
            return switch (status) {
                case DILAPORKAN -> "DILAPORKAN";
                case DIVERIFIKASI, TERSEDIA, DICARI -> "DIVERIFIKASI";
                case DITOLAK -> "DITOLAK";
                case COCOK -> "COCOK";
                case DALAM_PROSES_KLAIM, DIKLAIM -> "DIKLAIM";
                case DISERAHKAN, DIKEMBALIKAN -> "DIKEMBALIKAN";
            };
        }
    }

    /**
     * Formatter status klaim untuk menjembatani format status string modul Petugas teman
     * yang menggabungkan status dan alasan penolakan dalam satu teks ("DITOLAK (alasan)").
     */
    public static final class KlaimStatusFormatter {

        /** Membuat instance KlaimStatusFormatter. */
        private KlaimStatusFormatter() {
            // utility class
        }

        /**
         * Memformat status klaim dan alasan menjadi format string modul Petugas:
         * {@code "DITOLAK (alasan)"} atau status reguler.
         *
         * @param status status klaim
         * @param alasan alasan penolakan (opsional jika bukan ditolak)
         * @return representasi string gabungan
         */
        public static String format(StatusKlaim status, String alasan) {
            Objects.requireNonNull(status, "Status klaim tidak boleh null");
            if (status == StatusKlaim.DITOLAK) {
                String sanitizedAlasan = (alasan != null && !alasan.isBlank()) ? alasan.trim() : "Tidak memenuhi syarat kepemilikan";
                return "DITOLAK (" + sanitizedAlasan + ")";
            }
            return status.name();
        }

        /**
         * Mengekstrak alasan dari status gabungan string teman misal "DITOLAK (Alasan)".
         *
         * @param statusString string dari model teman
         * @return alasan penolakan, atau null jika bukan berstatus ditolak
         */
        public static String extractAlasan(String statusString) {
            if (statusString == null || !statusString.toUpperCase().startsWith("DITOLAK")) {
                return null;
            }
            int start = statusString.indexOf('(');
            int end = statusString.lastIndexOf(')');
            if (start != -1 && end != -1 && end > start + 1) {
                return statusString.substring(start + 1, end).trim();
            }
            return null;
        }

        /**
         * Memetakan string status teman menjadi {@link StatusKlaim}.
         *
         * @param statusString teks status teman
         * @return status klaim yang sesuai
         */
        public static StatusKlaim parseStatus(String statusString) {
            if (statusString == null || statusString.isBlank()) {
                return StatusKlaim.DIAJUKAN;
            }
            String upper = statusString.trim().toUpperCase();
            if (upper.startsWith("DITOLAK")) {
                return StatusKlaim.DITOLAK;
            } else if (upper.startsWith("DISETUJUI")) {
                return StatusKlaim.DISETUJUI;
            } else if (upper.startsWith("DIBATALKAN")) {
                return StatusKlaim.DIBATALKAN;
            } else if (upper.startsWith("SELESAI")) {
                return StatusKlaim.SELESAI;
            }
            return StatusKlaim.DIAJUKAN;
        }
    }

    /**
     * Simulator aksi petugas untuk pengujian dan demo end-to-end tanpa memerlukan UI petugas teman (US-019, US-027).
     * Aktif dan digunakan saat properti sistem {@code -Dcampusfind.dev=true} disetel,
     * atau melalui pengujian dan simulasi skenario manual.
     */
    public static class DevPetugasSimulator {

        private static final Logger LOG = Logger.getLogger(DevPetugasSimulator.class.getName());

        private final KlaimService klaimService;
        private final Petugas defaultPetugas;

        /** Membuat instance DevPetugasSimulator. */
        public DevPetugasSimulator(KlaimService klaimService, Petugas defaultPetugas) {
            this.klaimService = Objects.requireNonNull(klaimService, "klaimService tidak boleh null");
            this.defaultPetugas = (defaultPetugas != null)
                    ? defaultPetugas
                    : new Petugas("Pak Budi (Simulator Satpam)", "198001012005011001");
        }

        /** Membuat instance DevPetugasSimulator. */
        public DevPetugasSimulator(KlaimService klaimService) {
            this(klaimService, null);
        }

        /** Memeriksa apakah dev mode. */
        public static boolean isDevMode() {
            return Boolean.getBoolean("campusfind.dev");
        }

        /**
         * Menyimulasikan persetujuan klaim oleh petugas.
         */
        public void simulasikanSetujui(String klaimId) {
            LOG.info(() -> "[DevSimulator] Menyetujui klaim: " + klaimId);
            klaimService.setujui(klaimId, defaultPetugas);
        }

        /**
         * Menyimulasikan penolakan klaim oleh petugas disertai alasan.
         */
        public void simulasikanTolak(String klaimId, String alasan) {
            LOG.info(() -> "[DevSimulator] Menolak klaim: " + klaimId + " dengan alasan: " + alasan);
            klaimService.tolak(klaimId, alasan, defaultPetugas);
        }

        /** Mengambil default petugas. */
        public Petugas getDefaultPetugas() {
            return defaultPetugas;
        }
    }
}
