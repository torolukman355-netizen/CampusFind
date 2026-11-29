package com.campusfind.service;

import com.campusfind.exception.AksesDitolakException;
import com.campusfind.exception.NotFoundException;
import com.campusfind.exception.ValidationException;
import com.campusfind.model.Admin;
import com.campusfind.model.HakAkses;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Petugas;
import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.repository.AuditLogRepository;
import com.campusfind.repository.UserRepository;
import com.campusfind.validation.IdentitasValidator;
import com.campusfind.validation.PasswordPolicy;
import com.campusfind.validation.ValidationResult;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Layanan autentikasi dan manajemen pengguna berbasis nomor identitas, email, dan role.
 */
public class AuthService {

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MILLIS = 5 * 60 * 1000L;

    private final AppSession session;
    private final UserRepository userRepository;
    private final Map<String, LoginAttemptState> loginAttempts = new ConcurrentHashMap<>();
    private AuditLogRepository auditLogRepository;

    public AuthService(AppSession session, UserRepository userRepository) {
        this.session = Objects.requireNonNull(session, "session tidak boleh null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository tidak boleh null");
    }

    public void setAuditLogRepository(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public User loginWithEmail(String email, String password) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new AksesDitolakException("Format email tidak valid.");
        }

        String trimmed = email.trim();
        String key = trimmed.toLowerCase();
        cekRateLimitLogin(key);

        // Jangan membocorkan apakah email atau kata sandi yang salah.
        Optional<User> userOpt = userRepository.findByEmail(trimmed);
        if (userOpt.isEmpty()) {
            catatGagalLogin(key);
            throw new AksesDitolakException("Email atau kata sandi salah.");
        }

        User user = userOpt.get();
        if (!user.isAktif()) {
            throw new AksesDitolakException("Akun Anda telah dinonaktifkan. Silakan hubungi admin.");
        }

        if (password == null || !user.cekPassword(password)) {
            catatGagalLogin(key);
            throw new AksesDitolakException("Email atau kata sandi salah.");
        }

        loginAttempts.remove(key);

        // Migrasi transparan data lama yang masih menyimpan kata sandi sebagai teks biasa atau iterasi rendah.
        if (com.campusfind.util.PasswordUtil.needsRehash(user.getPasswordHash())) {
            user.setPasswordHash(password);
            userRepository.save(user);
        }

        session.login(user);
        return user;
    }

    private void cekRateLimitLogin(String emailKey) {
        LoginAttemptState state = loginAttempts.get(emailKey);
        if (state == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (state.lockedUntilMillis > now) {
            throw new AksesDitolakException("Terlalu banyak percobaan login gagal. Coba lagi dalam beberapa menit.");
        }
        if (state.lockedUntilMillis > 0 && state.lockedUntilMillis <= now) {
            loginAttempts.remove(emailKey);
        }
    }

    private void catatGagalLogin(String emailKey) {
        loginAttempts.compute(emailKey, (k, existing) -> {
            long now = System.currentTimeMillis();
            if (existing == null || (existing.lockedUntilMillis > 0 && existing.lockedUntilMillis <= now)) {
                return new LoginAttemptState(1, 0L);
            }
            int count = existing.failedCount + 1;
            long lockUntil = count >= MAX_LOGIN_ATTEMPTS ? now + LOCK_DURATION_MILLIS : 0L;
            return new LoginAttemptState(count, lockUntil);
        });
    }

    private static final class LoginAttemptState {
        final int failedCount;
        final long lockedUntilMillis;

        LoginAttemptState(int failedCount, long lockedUntilMillis) {
            this.failedCount = failedCount;
            this.lockedUntilMillis = lockedUntilMillis;
        }
    }

    public void logout() {
        session.clear();
    }

    public boolean isLoggedIn() {
        return session.isLoggedIn();
    }

    public Mahasiswa daftarMahasiswa(String nama, String nim, String email, String password) {
        if (nama == null || nama.trim().isBlank()) {
            throw new AksesDitolakException("Nama lengkap wajib diisi.");
        }
        if (nim == null || nim.trim().isBlank()) {
            throw new AksesDitolakException("NIM wajib diisi.");
        }
        ValidationResult hasilNim = IdentitasValidator.validate(nim, Role.MAHASISWA);
        if (!hasilNim.isValid()) {
            throw new AksesDitolakException(hasilNim.getFirstError());
        }

        if (email == null || email.trim().isBlank() || !email.contains("@") || !email.contains(".")) {
            throw new AksesDitolakException("Format email tidak valid.");
        }

        ValidationResult hasilPass = PasswordPolicy.validate(password, nim, email);
        if (!hasilPass.isValid()) {
            throw new AksesDitolakException(hasilPass.getFirstError());
        }

        String nimClean = nim.trim();
        String emailClean = email.trim().toLowerCase();
        String namaClean = nama.trim();

        if (userRepository != null) {
            if (userRepository.existsByNomorIdentitas(nimClean) || userRepository.findById(nimClean).isPresent()) {
                throw new AksesDitolakException("NIM " + nimClean + " sudah terdaftar.");
            }
            if (userRepository.existsByEmail(emailClean) || userRepository.findByEmail(emailClean).isPresent()) {
                throw new AksesDitolakException("Email " + emailClean + " sudah terdaftar.");
            }
        }

        Mahasiswa mhs = new Mahasiswa(namaClean, nimClean, emailClean, password, true);
        if (userRepository != null) {
            userRepository.save(mhs);
        }
        session.login(mhs);
        return mhs;
    }

    public Petugas tambahPetugasOlehAdmin(String nama, String nip, String email, String password) {
        pastikanAksesAdmin();
        if (nama == null || nama.trim().isBlank()) {
            throw new AksesDitolakException("Nama petugas wajib diisi.");
        }
        if (nip == null || nip.trim().isBlank()) {
            throw new AksesDitolakException("NIP petugas wajib diisi.");
        }
        ValidationResult hasilNip = IdentitasValidator.validate(nip, Role.PETUGAS);
        if (!hasilNip.isValid()) {
            throw new AksesDitolakException(hasilNip.getFirstError());
        }
        if (email == null || email.trim().isBlank() || !email.contains("@") || !email.contains(".")) {
            throw new AksesDitolakException("Format email tidak valid.");
        }
        ValidationResult hasilPass = PasswordPolicy.validate(password, nip, email);
        if (!hasilPass.isValid()) {
            throw new AksesDitolakException(hasilPass.getFirstError());
        }

        String nipClean = nip.trim();
        String emailClean = email.trim().toLowerCase();
        String namaClean = nama.trim();

        if (userRepository != null) {
            if (userRepository.existsByNomorIdentitas(nipClean) || userRepository.findById(nipClean).isPresent()) {
                throw new AksesDitolakException("NIP " + nipClean + " sudah terdaftar.");
            }
            if (userRepository.existsByEmail(emailClean) || userRepository.findByEmail(emailClean).isPresent()) {
                throw new AksesDitolakException("Email " + emailClean + " sudah terdaftar.");
            }
        }

        Petugas petugas = new Petugas(namaClean, nipClean, emailClean, password, true);
        if (userRepository != null) {
            userRepository.save(petugas);
        }
        return petugas;
    }

    /**
     * Mengaktifkan atau menonaktifkan akun pengguna (US-022 & US-030).
     * Admin tidak diizinkan menonaktifkan akunnya sendiri.
     */
    public User ubahStatusAktifUser(String nomorIdentitasTarget, boolean aktif) {
        pastikanAksesAdmin();
        if (userRepository == null) {
            throw new ValidationException("Repositori pengguna tidak tersedia.");
        }
        if (nomorIdentitasTarget == null || nomorIdentitasTarget.isBlank()) {
            throw new ValidationException("Nomor identitas pengguna wajib dipilih.");
        }

        String targetId = nomorIdentitasTarget.trim();
        if (!aktif && session.isLoggedIn()
                && targetId.equalsIgnoreCase(session.getUser().getNomorIdentitas())) {
            throw new ValidationException("Admin tidak dapat menonaktifkan akunnya sendiri.");
        }

        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new NotFoundException("Pengguna dengan identitas '" + targetId + "' tidak ditemukan."));

        target.setAktif(aktif);
        userRepository.save(target);
        catatAudit(aktif ? "AKTIFKAN_USER" : "NONAKTIFKAN_USER", "USER", targetId,
                "Status akun diubah menjadi " + (aktif ? "AKTIF" : "NONAKTIF"));
        return target;
    }

    /**
     * Mengubah role pengguna yang terdaftar (US-022 & US-030).
     */
    public User ubahRoleUser(String nomorIdentitasTarget, Role roleBaru) {
        pastikanAksesAdmin();
        if (userRepository == null) {
            throw new ValidationException("Repositori pengguna tidak tersedia.");
        }
        if (nomorIdentitasTarget == null || nomorIdentitasTarget.isBlank()) {
            throw new ValidationException("Nomor identitas pengguna wajib dipilih.");
        }
        if (roleBaru == null) {
            throw new ValidationException("Role baru wajib dipilih.");
        }

        String targetId = nomorIdentitasTarget.trim();
        if (session.isLoggedIn()
                && targetId.equalsIgnoreCase(session.getUser().getNomorIdentitas())
                && roleBaru != Role.ADMIN) {
            throw new ValidationException("Admin tidak dapat menurunkan role akunnya sendiri.");
        }

        User lama = userRepository.findById(targetId)
                .orElseThrow(() -> new NotFoundException("Pengguna dengan identitas '" + targetId + "' tidak ditemukan."));

        if (lama.getRole() == roleBaru) {
            return lama;
        }

        User pengganti = buatUser(
                roleBaru,
                lama.getNama(),
                lama.getNomorIdentitas(),
                lama.getEmail(),
                lama.getPasswordHash(),
                lama.isAktif()
        );
        userRepository.save(pengganti);
        catatAudit("UBAH_ROLE_USER", "USER", targetId,
                "Role diubah dari " + lama.getRole().name() + " menjadi " + roleBaru.name());
        return pengganti;
    }

    /**
     * Memperbarui nama dan email pengguna yang terdaftar (CRUD Update oleh Admin).
     */
    public User ubahDataUser(String nomorIdentitasTarget, String namaBaru, String emailBaru) {
        pastikanAksesAdmin();
        if (userRepository == null) {
            throw new ValidationException("Repositori pengguna tidak tersedia.");
        }
        if (nomorIdentitasTarget == null || nomorIdentitasTarget.isBlank()) {
            throw new ValidationException("Nomor identitas pengguna wajib dipilih.");
        }
        String namaBersih = namaBaru == null ? "" : namaBaru.trim();
        String emailBersih = emailBaru == null ? "" : emailBaru.trim();
        if (namaBersih.isEmpty()) {
            throw new ValidationException("Nama pengguna tidak boleh kosong.");
        }
        if (emailBersih.isEmpty() || !emailBersih.contains("@")) {
            throw new ValidationException("Format email tidak valid.");
        }

        String targetId = nomorIdentitasTarget.trim();
        User lama = userRepository.findById(targetId)
                .orElseThrow(() -> new NotFoundException("Pengguna dengan identitas '" + targetId + "' tidak ditemukan."));

        User pengganti = buatUser(
                lama.getRole(),
                namaBersih,
                lama.getNomorIdentitas(),
                emailBersih,
                lama.getPasswordHash(),
                lama.isAktif()
        );
        userRepository.save(pengganti);
        catatAudit("UBAH_DATA_USER", "USER", targetId,
                "Data pengguna diperbarui: " + namaBersih + " (" + emailBersih + ")");
        return pengganti;
    }

    private void catatAudit(String aksi, String targetType, String targetId, String detail) {
        if (auditLogRepository == null) {
            return;
        }
        String aktorId = session.isLoggedIn() ? session.getUser().getNomorIdentitas() : "SYSTEM";
        auditLogRepository.record(aktorId, aksi, targetType, targetId, detail);
    }

    /**
     * Menghapus akun pengguna berdasarkan nomor identitas (CRUD Delete oleh Admin).
     * Admin tidak diizinkan menghapus akunnya sendiri.
     */
    public boolean hapusUser(String nomorIdentitasTarget) {
        pastikanAksesAdmin();
        if (userRepository == null) {
            throw new ValidationException("Repositori pengguna tidak tersedia.");
        }
        if (nomorIdentitasTarget == null || nomorIdentitasTarget.isBlank()) {
            throw new ValidationException("Nomor identitas pengguna wajib dipilih.");
        }

        String targetId = nomorIdentitasTarget.trim();
        if (session.isLoggedIn()
                && targetId.equalsIgnoreCase(session.getUser().getNomorIdentitas())) {
            throw new ValidationException("Admin tidak dapat menghapus akunnya sendiri.");
        }

        userRepository.findById(targetId)
                .orElseThrow(() -> new NotFoundException("Pengguna dengan identitas '" + targetId + "' tidak ditemukan."));

        return userRepository.deleteById(targetId);
    }

    /**
     * Memperbarui profil pengguna yang sedang login (nama, email, dan kata sandi opsional).
     */
    public User updateProfilSendiri(String namaBaru, String emailBaru, String passwordBaruOpsional) {
        if (!session.isLoggedIn()) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu untuk memperbarui profil.");
        }
        String namaBersih = namaBaru == null ? "" : namaBaru.trim();
        String emailBersih = emailBaru == null ? "" : emailBaru.trim();
        if (namaBersih.isEmpty()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong.");
        }
        if (emailBersih.isEmpty() || !emailBersih.contains("@")) {
            throw new ValidationException("Format email tidak valid.");
        }
        String passBaru = passwordBaruOpsional == null ? "" : passwordBaruOpsional;
        User aktif = session.getUser();
        if (!passBaru.isBlank()) {
            ValidationResult hasilPass = PasswordPolicy.validate(passBaru, aktif.getNomorIdentitas(), emailBersih);
            if (!hasilPass.isValid()) {
                throw new ValidationException(hasilPass.getFirstError());
            }
        }
        if (userRepository != null) {
            Optional<User> pemilikEmail = userRepository.findByEmail(emailBersih);
            if (pemilikEmail.isPresent()
                    && !pemilikEmail.get().getNomorIdentitas().equalsIgnoreCase(aktif.getNomorIdentitas())) {
                throw new ValidationException("Email tersebut sudah digunakan oleh akun lain.");
            }
        }

        String passwordFinal = passBaru.isBlank() ? aktif.getPasswordHash() : passBaru;
        User pengganti = buatUser(
                aktif.getRole(),
                namaBersih,
                aktif.getNomorIdentitas(),
                emailBersih,
                passwordFinal,
                aktif.isAktif()
        );
        if (userRepository != null) {
            userRepository.save(pengganti);
        }
        session.login(pengganti);
        return pengganti;
    }

    private void pastikanAksesAdmin() {
        if (session.isLoggedIn() && !session.getUser().punyaHak(HakAkses.MANAJEMEN_PENGGUNA)) {
            throw new AksesDitolakException("Hanya Administrator yang berwenang mengelola pengguna.");
        }
    }

    public Optional<User> penggunaAktif() {
        return Optional.ofNullable(session.getUser());
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    private User buatUser(Role role, String nama, String nomor) {
        return switch (role) {
            case MAHASISWA -> new Mahasiswa(nama, nomor);
            case PETUGAS -> new Petugas(nama, nomor);
            case ADMIN -> new Admin(nama, nomor);
        };
    }

    private User buatUser(Role role, String nama, String nomor, String email, String password, boolean aktif) {
        return switch (role) {
            case MAHASISWA -> new Mahasiswa(nama, nomor, email, password, aktif);
            case PETUGAS -> new Petugas(nama, nomor, email, password, aktif);
            case ADMIN -> new Admin(nama, nomor, email, password, aktif);
        };
    }
}