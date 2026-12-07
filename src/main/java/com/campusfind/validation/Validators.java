package com.campusfind.validation;

import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Role;
import com.campusfind.model.SesiLayanan;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Kumpulan aturan validasi domain CampusFind: identitas, laporan, klaim,
 * kata sandi, dan pos penyimpanan. Semua validator bersifat stateless dan
 * mengembalikan {@link ValidationResult}.
 */
public final class Validators {

    /** Membuat instance Validators. */
    private Validators() {
    }

    /**
     * Validator untuk nomor identitas (NIM / NIP / nama pengguna admin).
     */
    public static final class IdentitasValidator {

        public static final int NIM_LENGTH = 9;
        public static final int NIP_LENGTH = 18;

        /** Membuat instance IdentitasValidator. */
        private IdentitasValidator() {
            // utility class
        }

        /**
         * Memvalidasi nomor identitas tanpa memandang role
         * (NIM 9 digit atau NIP 18 digit).
         *
         * @param nomorIdentitas nomor identitas yang akan divalidasi
         * @return hasil validasi
         */
        public static ValidationResult validate(String nomorIdentitas) {
            if (isBlank(nomorIdentitas)) {
                return ValidationResult.fail("Nomor identitas wajib diisi.");
            }

            String trimmed = nomorIdentitas.trim();

            if (!trimmed.matches("\\d+")) {
                return ValidationResult.fail("Hanya boleh berisi angka.");
            }

            if (trimmed.length() != NIM_LENGTH && trimmed.length() != NIP_LENGTH) {
                return ValidationResult.fail("NIM harus 9 digit atau NIP harus 18 digit.");
            }

            return ValidationResult.ok();
        }

        /**
         * Memvalidasi identitas sesuai aturan role yang dipilih saat login.
         * <ul>
         *     <li>Mahasiswa: NIM tepat 9 digit</li>
         *     <li>Petugas: NIP tepat 18 digit</li>
         *     <li>Admin: nama pengguna 3–32 karakter</li>
         * </ul>
         *
         * @param nomorIdentitas nomor identitas / nama pengguna
         * @param role           role yang dipilih
         * @return hasil validasi
         */
        public static ValidationResult validate(String nomorIdentitas, Role role) {
            if (role == null) {
                return validate(nomorIdentitas);
            }

            if (isBlank(nomorIdentitas)) {
                return ValidationResult.fail(role == Role.ADMIN
                        ? "Nama pengguna admin wajib diisi."
                        : "Nomor identitas wajib diisi.");
            }

            String trimmed = nomorIdentitas.trim();

            if (role == Role.ADMIN) {
                if (!trimmed.matches("[A-Za-z0-9._-]{3,32}")) {
                    return ValidationResult.fail("Nama pengguna admin 3-32 karakter (huruf, angka, titik, garis bawah, atau strip).");
                }
                return ValidationResult.ok();
            }

            if (!trimmed.matches("\\d+")) {
                return ValidationResult.fail("Hanya boleh berisi angka.");
            }

            if (trimmed.length() != role.getPanjangIdentitas()) {
                return ValidationResult.fail(role == Role.MAHASISWA
                        ? "NIM Mahasiswa harus 9 digit."
                        : "NIP Petugas harus 18 digit.");
            }

            return ValidationResult.ok();
        }

        /** Memeriksa apakah teks kosong atau hanya berisi spasi. */
        private static boolean isBlank(String value) {
            return value == null || value.trim().isEmpty();
        }
    }

    /**
     * Validator untuk pengajuan klaim barang.
     */
    public static final class KlaimValidator {

        private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB
        private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");
        private static final int CIRI_KHUSUS_MIN = 10;
        private static final int CIRI_KHUSUS_MAX = 500;
        private static final int MAX_HARI_KE_DEPAN = 30;

        /** Membuat instance KlaimValidator. */
        private KlaimValidator() {
            // utility class
        }

        /**
         * Validasi nomor identitas, didelegasikan ke {@link IdentitasValidator}.
         */
        public static ValidationResult validateNomorIdentitas(String nomorIdentitas) {
            return IdentitasValidator.validate(nomorIdentitas);
        }

        /**
         * Validasi ciri khusus barang.
         */
        public static ValidationResult validateCiriKhusus(String ciriKhusus) {
            if (ciriKhusus == null || ciriKhusus.trim().isEmpty()) {
                return ValidationResult.fail("Ciri khusus wajib diisi.");
            }

            String trimmed = ciriKhusus.trim();

            if (trimmed.length() < CIRI_KHUSUS_MIN) {
                return ValidationResult.fail("Jelaskan minimal 10 karakter.");
            }

            if (trimmed.length() > CIRI_KHUSUS_MAX) {
                return ValidationResult.fail("Maksimal 500 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi berkas bukti (wajib diunggah).
         */
        public static ValidationResult validateBukti(File bukti) {
            if (bukti == null) {
                return ValidationResult.fail("Bukti kepemilikan wajib diunggah.");
            }

            if (!bukti.exists() || !bukti.canRead()) {
                return ValidationResult.fail("Berkas tidak dapat dibaca.");
            }

            String name = bukti.getName().toLowerCase(Locale.ROOT);
            int dotIdx = name.lastIndexOf('.');
            if (dotIdx < 0 || !ALLOWED_EXTENSIONS.contains(name.substring(dotIdx + 1))) {
                return ValidationResult.fail("Format berkas harus JPG, PNG, atau PDF.");
            }

            if (bukti.length() > MAX_FILE_SIZE) {
                return ValidationResult.fail("Ukuran berkas melebihi 10MB.");
            }

            String ext = name.substring(dotIdx + 1);
            if (!isValidMagicNumber(bukti, ext)) {
                return ValidationResult.fail("Berkas tidak sesuai dengan format ekstensi.");
            }

            return ValidationResult.ok();
        }

        /** Memeriksa apakah valid magic number. */
        private static boolean isValidMagicNumber(File file, String ext) {
            try (java.io.InputStream is = java.nio.file.Files.newInputStream(file.toPath())) {
                byte[] header = new byte[8];
                int read = is.read(header);
                if (read < 3) {
                    return false;
                }
                if ("jpg".equals(ext) || "jpeg".equals(ext)) {
                    // JPEG magic bytes: FF D8 FF
                    return (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                }
                if (read < 4) {
                    return false;
                }
                if ("pdf".equals(ext)) {
                    // PDF magic bytes: %PDF (25 50 44 46)
                    return header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46;
                }
                if ("png".equals(ext)) {
                    // PNG magic bytes: 89 50 4E 47
                    return (header[0] & 0xFF) == 0x89 && (header[1] & 0xFF) == 0x50 && (header[2] & 0xFF) == 0x4E && (header[3] & 0xFF) == 0x47;
                }
                return false;
            } catch (java.io.IOException e) {
                return false;
            }
        }

        /**
         * Validasi tanggal serah-terima.
         */
        public static ValidationResult validateTanggal(LocalDate tanggal, Clock clock) {
            if (tanggal == null) {
                return ValidationResult.fail("Tanggal tidak valid.");
            }

            LocalDate today = LocalDate.now(clock);

            if (tanggal.isBefore(today)) {
                return ValidationResult.fail("Tanggal tidak boleh sebelum hari ini.");
            }

            if (tanggal.isAfter(today.plusDays(MAX_HARI_KE_DEPAN))) {
                return ValidationResult.fail("Tanggal maksimal 30 hari ke depan.");
            }

            DayOfWeek day = tanggal.getDayOfWeek();
            if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
                return ValidationResult.fail("Layanan hanya tersedia Senin\u2013Jumat.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi sesi layanan. Jika tanggal adalah hari ini dan sesi sudah dimulai, ditolak.
         */
        public static ValidationResult validateSesi(LocalDate tanggal, SesiLayanan sesi, Clock clock) {
            if (tanggal == null || sesi == null) {
                return ValidationResult.fail("Tanggal dan sesi wajib dipilih.");
            }

            LocalDate today = LocalDate.now(clock);
            if (tanggal.isEqual(today)) {
                LocalTime now = LocalTime.now(clock);
                if (!now.isBefore(sesi.getMulai())) {
                    return ValidationResult.fail("Sesi ini sudah lewat.");
                }
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi checkbox pernyataan.
         */
        public static ValidationResult validateCheckbox(boolean identitas, boolean kepemilikan) {
            List<String> errors = new ArrayList<>();

            if (!identitas) {
                errors.add("Centang pernyataan ini untuk melanjutkan.");
            }
            if (!kepemilikan) {
                errors.add("Centang pernyataan ini untuk melanjutkan.");
            }

            return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
        }

        /**
         * Menjalankan semua validasi klaim sekaligus.
         *
         * @return {@link ValidationResult} gabungan dari semua validasi
         */
        public static ValidationResult validateAll(
                String nomorIdentitas,
                String ciriKhusus,
                File bukti,
                LocalDate tanggal,
                SesiLayanan sesi,
                boolean identitasChecked,
                boolean kepemilikanChecked,
                Clock clock) {

            List<String> allErrors = new ArrayList<>();

            collectErrors(allErrors, validateNomorIdentitas(nomorIdentitas));
            collectErrors(allErrors, validateCiriKhusus(ciriKhusus));
            collectErrors(allErrors, validateBukti(bukti));
            collectErrors(allErrors, validateTanggal(tanggal, clock));
            collectErrors(allErrors, validateSesi(tanggal, sesi, clock));
            collectErrors(allErrors, validateCheckbox(identitasChecked, kepemilikanChecked));

            return allErrors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(allErrors);
        }

        /** Mengumpulkan seluruh pesan validasi untuk data yang diperiksa. */
        private static void collectErrors(List<String> target, ValidationResult result) {
            if (!result.isValid()) {
                target.addAll(result.getErrors());
            }
        }
    }

    /**
     * Validator untuk formulir pelaporan barang hilang/temuan.
     */
    public static final class LaporanValidator {

        private static final long MAX_FOTO_SIZE = 10L * 1024 * 1024; // 10 MB
        private static final Set<String> ALLOWED_FOTO_EXT = Set.of("jpg", "jpeg", "png");

        /** Membuat instance LaporanValidator. */
        private LaporanValidator() {
            // utility class
        }

        /**
         * Validasi nama barang (3–80 karakter).
         */
        public static ValidationResult validateNama(String nama) {
            if (nama == null || nama.trim().isEmpty()) {
                return ValidationResult.fail("Nama barang wajib diisi.");
            }

            String trimmed = nama.trim();

            if (trimmed.length() < 3) {
                return ValidationResult.fail("Nama barang minimal 3 karakter.");
            }

            if (trimmed.length() > 80) {
                return ValidationResult.fail("Nama barang maksimal 80 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi lokasi kejadian (3–120 karakter).
         */
        public static ValidationResult validateLokasi(String lokasi) {
            if (lokasi == null || lokasi.trim().isEmpty()) {
                return ValidationResult.fail("Lokasi wajib diisi.");
            }

            String trimmed = lokasi.trim();

            if (trimmed.length() < 3) {
                return ValidationResult.fail("Lokasi minimal 3 karakter.");
            }

            if (trimmed.length() > 120) {
                return ValidationResult.fail("Lokasi maksimal 120 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi deskripsi (maks 500 karakter).
         */
        public static ValidationResult validateDeskripsi(String deskripsi) {
            if (deskripsi == null || deskripsi.trim().isEmpty()) {
                return ValidationResult.fail("Deskripsi wajib diisi.");
            }

            String trimmed = deskripsi.trim();

            if (trimmed.length() > 500) {
                return ValidationResult.fail("Deskripsi maksimal 500 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi tanggal kejadian: tidak boleh di masa depan.
         */
        public static ValidationResult validateTanggalKejadian(LocalDate tanggal, Clock clock) {
            if (tanggal == null) {
                return ValidationResult.fail("Tanggal kejadian wajib diisi.");
            }

            LocalDate today = LocalDate.now(clock);

            if (tanggal.isAfter(today)) {
                return ValidationResult.fail("Tanggal kejadian tidak boleh di masa depan.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi tempat penitipan / pos penyimpanan: wajib untuk jenis TEMUAN.
         */
        public static ValidationResult validatePos(String posId, JenisLaporan jenis) {
            if (jenis == JenisLaporan.TEMUAN) {
                if (posId == null || posId.trim().isEmpty()) {
                    return ValidationResult.fail("Tempat penitipan barang wajib diisi untuk barang temuan.");
                }
            }
            return ValidationResult.ok();
        }

        /**
         * Validasi ciri rahasia (opsional; jika diisi minimal 5 karakter).
         */
        public static ValidationResult validateCiriRahasia(String ciriRahasia) {
            if (ciriRahasia == null || ciriRahasia.trim().isEmpty()) {
                return ValidationResult.ok();
            }

            String trimmed = ciriRahasia.trim();

            if (trimmed.length() < 5) {
                return ValidationResult.fail("Ciri rahasia minimal 5 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi foto (opsional). Format harus JPG/PNG valid, ukuran maks 10 MB,
         * dan harus dapat dibaca oleh {@link ImageIO}.
         */
        public static ValidationResult validateFoto(File foto) {
            if (foto == null) {
                return ValidationResult.ok();
            }

            if (!foto.exists() || !foto.canRead()) {
                return ValidationResult.fail("Berkas foto tidak dapat dibaca.");
            }

            String name = foto.getName().toLowerCase(Locale.ROOT);
            int dotIdx = name.lastIndexOf('.');
            if (dotIdx < 0 || !ALLOWED_FOTO_EXT.contains(name.substring(dotIdx + 1))) {
                return ValidationResult.fail("Format foto harus JPG atau PNG yang valid.");
            }

            if (foto.length() > MAX_FOTO_SIZE) {
                return ValidationResult.fail("Ukuran foto melebihi 10MB.");
            }

            try {
                BufferedImage img = ImageIO.read(foto);
                if (img == null) {
                    return ValidationResult.fail("Format foto harus JPG atau PNG yang valid.");
                }
            } catch (IOException e) {
                return ValidationResult.fail("Format foto harus JPG atau PNG yang valid.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi nomor identitas, didelegasikan ke {@link IdentitasValidator}.
         */
        public static ValidationResult validateNomorIdentitas(String nomorIdentitas) {
            return IdentitasValidator.validate(nomorIdentitas);
        }

        /**
         * Validasi nama pelapor (3–80 karakter).
         */
        public static ValidationResult validateNamaPelapor(String namaPelapor) {
            if (namaPelapor == null || namaPelapor.trim().isEmpty()) {
                return ValidationResult.fail("Nama pelapor wajib diisi.");
            }

            String trimmed = namaPelapor.trim();

            if (trimmed.length() < 3) {
                return ValidationResult.fail("Nama pelapor minimal 3 karakter.");
            }

            if (trimmed.length() > 80) {
                return ValidationResult.fail("Nama pelapor maksimal 80 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Menjalankan semua validasi laporan sekaligus.
         *
         * @return {@link ValidationResult} gabungan dari semua validasi
         */
        public static ValidationResult validateAll(
                String nama,
                String lokasi,
                String deskripsi,
                LocalDate tanggalKejadian,
                String posId,
                JenisLaporan jenis,
                String ciriRahasia,
                File foto,
                String nomorIdentitas,
                String namaPelapor,
                Clock clock) {

            List<String> allErrors = new ArrayList<>();

            collectErrors(allErrors, validateNama(nama));
            collectErrors(allErrors, validateLokasi(lokasi));
            collectErrors(allErrors, validateDeskripsi(deskripsi));
            collectErrors(allErrors, validateTanggalKejadian(tanggalKejadian, clock));
            collectErrors(allErrors, validatePos(posId, jenis));
            collectErrors(allErrors, validateCiriRahasia(ciriRahasia));
            collectErrors(allErrors, validateFoto(foto));
            collectErrors(allErrors, validateNomorIdentitas(nomorIdentitas));
            collectErrors(allErrors, validateNamaPelapor(namaPelapor));

            return allErrors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(allErrors);
        }

        /** Mengumpulkan seluruh pesan validasi untuk data yang diperiksa. */
        private static void collectErrors(List<String> target, ValidationResult result) {
            if (!result.isValid()) {
                target.addAll(result.getErrors());
            }
        }
    }

    /**
     * Kebijakan kekuatan kata sandi untuk registrasi, pembuatan akun, dan ubah kata sandi.
     */
    public static final class PasswordPolicy {

        public static final int MIN_LENGTH = 10;

        /** Membuat instance PasswordPolicy. */
        private PasswordPolicy() {
        }

        /** Memvalidasi validate. */
        public static ValidationResult validate(String password, String nomorIdentitas, String email) {
            List<String> errors = new ArrayList<>();
            if (password == null || password.length() < MIN_LENGTH) {
                errors.add("Kata sandi minimal " + MIN_LENGTH + " karakter.");
                return ValidationResult.fail(errors);
            }

            String lowerPass = password.trim().toLowerCase();
            if (nomorIdentitas != null && !nomorIdentitas.isBlank()
                    && lowerPass.equals(nomorIdentitas.trim().toLowerCase())) {
                errors.add("Kata sandi tidak boleh sama dengan NIM/NIP.");
            }
            if (email != null && !email.isBlank()) {
                String emailLower = email.trim().toLowerCase();
                if (lowerPass.equals(emailLower)) {
                    errors.add("Kata sandi tidak boleh sama dengan email.");
                }
                int at = emailLower.indexOf('@');
                if (at > 0 && lowerPass.equals(emailLower.substring(0, at))) {
                    errors.add("Kata sandi tidak boleh sama dengan nama pengguna email.");
                }
            }
            return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
        }
    }

    /**
     * Validator untuk data pos penyimpanan.
     */
    public static final class PosValidator {

        /** Membuat instance PosValidator. */
        private PosValidator() {
            // utility class
        }

        /**
         * Validasi nama pos (3–60 karakter, unik secara case-insensitive).
         */
        public static ValidationResult validateNama(String nama, Collection<String> existingNames) {
            if (nama == null || nama.trim().isEmpty()) {
                return ValidationResult.fail("Nama pos wajib diisi.");
            }

            String trimmed = nama.trim();

            if (trimmed.length() < 3) {
                return ValidationResult.fail("Nama pos minimal 3 karakter.");
            }

            if (trimmed.length() > 60) {
                return ValidationResult.fail("Nama pos maksimal 60 karakter.");
            }

            if (existingNames != null) {
                String lowerTrimmed = trimmed.toLowerCase(Locale.ROOT);
                for (String existing : existingNames) {
                    if (existing != null && existing.trim().toLowerCase(Locale.ROOT).equals(lowerTrimmed)) {
                        return ValidationResult.fail("Nama pos sudah digunakan.");
                    }
                }
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi lokasi pos (5–120 karakter).
         */
        public static ValidationResult validateLokasi(String lokasi) {
            if (lokasi == null || lokasi.trim().isEmpty()) {
                return ValidationResult.fail("Lokasi pos wajib diisi.");
            }

            String trimmed = lokasi.trim();

            if (trimmed.length() < 5) {
                return ValidationResult.fail("Lokasi pos minimal 5 karakter.");
            }

            if (trimmed.length() > 120) {
                return ValidationResult.fail("Lokasi pos maksimal 120 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Validasi label pendek pos (2–16 karakter).
         */
        public static ValidationResult validateLabel(String label) {
            if (label == null || label.trim().isEmpty()) {
                return ValidationResult.fail("Label pos wajib diisi.");
            }

            String trimmed = label.trim();

            if (trimmed.length() < 2) {
                return ValidationResult.fail("Label pos minimal 2 karakter.");
            }

            if (trimmed.length() > 16) {
                return ValidationResult.fail("Label pos maksimal 16 karakter.");
            }

            return ValidationResult.ok();
        }

        /**
         * Menjalankan semua validasi pos sekaligus.
         *
         * @return {@link ValidationResult} gabungan dari semua validasi
         */
        public static ValidationResult validateAll(
                String nama,
                Collection<String> existingNames,
                String lokasi,
                String label) {

            List<String> allErrors = new ArrayList<>();

            collectErrors(allErrors, validateNama(nama, existingNames));
            collectErrors(allErrors, validateLokasi(lokasi));
            collectErrors(allErrors, validateLabel(label));

            return allErrors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(allErrors);
        }

        /** Mengumpulkan seluruh pesan validasi untuk data yang diperiksa. */
        private static void collectErrors(List<String> target, ValidationResult result) {
            if (!result.isValid()) {
                target.addAll(result.getErrors());
            }
        }
    }
}
