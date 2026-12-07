package com.campusfind.service;

import com.campusfind.exception.CampusFindException.AksesDitolakException;
import com.campusfind.exception.CampusFindException.NotFoundException;
import com.campusfind.exception.CampusFindException.ValidationException;
import com.campusfind.model.Admin;
import com.campusfind.model.HakAkses;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Petugas;
import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.repository.Repositories.AuditLogRepository;
import com.campusfind.repository.Repositories.UserRepository;
import com.campusfind.validation.ValidationResult;
import com.campusfind.validation.Validators.IdentitasValidator;
import com.campusfind.validation.Validators.PasswordPolicy;

import java.util.Objects;
import java.util.Optional;

/**
 * Layanan autentikasi dan manajemen pengguna berbasis nomor identitas, email, dan role.
 */
public class AuthService {

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MILLIS = 5 * 60 * 1000L;

    private final AppSession session;
    private final UserRepository userRepository;
    private AuditLogRepository auditLogRepository;

    /** Membuat instance AuthService. */
    public AuthService(AppSession session, UserRepository userRepository) {
        this.session = Objects.requireNonNull(session, "session tidak boleh null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository tidak boleh null");
    }

    /** Mengatur audit log repository. */
    public void setAuditLogRepository(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /** Memvalidasi kredensial email dan membuka sesi pengguna jika login berhasil. */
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

        userRepository.clearLoginFailures(key);

        // Migrasi transparan bila hash memakai iterasi di bawah standar saat ini.
        if (com.campusfind.util.PasswordUtil.needsRehash(user.getPasswordHash())) {
            user.setPasswordHash(password);
            userRepository.save(user);
        }

        session.login(user);
        return user;
    }

    /** Memeriksa cek rate limit login. */
    private void cekRateLimitLogin(String emailKey) {
        if (userRepository.isLoginLocked(emailKey)) {
            throw new AksesDitolakException("Terlalu banyak percobaan login gagal. Coba lagi dalam beberapa menit.");
        }
    }

    /** Mencatat percobaan login gagal untuk menerapkan batas percobaan masuk. */
    private void catatGagalLogin(String emailKey) {
        userRepository.recordLoginFailure(emailKey, MAX_LOGIN_ATTEMPTS, LOCK_DURATION_MILLIS);
    }

    /** Mengakhiri sesi pengguna yang sedang aktif. */
    public void logout() {
        session.clear();
    }

    /** Memeriksa apakah pengguna sudah masuk ke aplikasi. */
    public boolean isLoggedIn() {
        return session.isLoggedIn();
    }

    /** Memvalidasi data lalu mendaftarkan akun mahasiswa baru. */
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

        if (userRepository.existsByNomorIdentitas(nimClean) || userRepository.findById(nimClean).isPresent()) {
            throw new AksesDitolakException("NIM " + nimClean + " sudah terdaftar.");
        }
        if (userRepository.existsByEmail(emailClean) || userRepository.findByEmail(emailClean).isPresent()) {
            throw new AksesDitolakException("Email " + emailClean + " sudah terdaftar.");
        }

        Mahasiswa mhs = new Mahasiswa(namaClean, nimClean, emailClean, password, true);
        userRepository.save(mhs);
        session.login(mhs);
        return mhs;
    }

    /** Membuat akun petugas baru setelah memastikan pemanggil adalah admin. */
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

        if (userRepository.existsByNomorIdentitas(nipClean) || userRepository.findById(nipClean).isPresent()) {
            throw new AksesDitolakException("NIP " + nipClean + " sudah terdaftar.");
        }
        if (userRepository.existsByEmail(emailClean) || userRepository.findByEmail(emailClean).isPresent()) {
            throw new AksesDitolakException("Email " + emailClean + " sudah terdaftar.");
        }

        Petugas petugas = new Petugas(namaClean, nipClean, emailClean, password, true);
        userRepository.save(petugas);
        return petugas;
    }

    /**
     * Mengaktifkan atau menonaktifkan akun pengguna (US-022 & US-030).
     * Admin tidak diizinkan menonaktifkan akunnya sendiri.
     */
    public User ubahStatusAktifUser(String nomorIdentitasTarget, boolean aktif) {
        pastikanAksesAdmin();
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

        // Role disimpan sebagai kolom; identitas pengguna tetap sama sehingga
        // laporan dan klaim lama tidak kehilangan keterkaitan.
        userRepository.updateRole(targetId, roleBaru);
        User diperbarui = userRepository.findById(targetId).orElseThrow(() ->
                new NotFoundException("Pengguna dengan identitas '" + targetId + "' tidak ditemukan."));
        catatAudit("UBAH_ROLE_USER", "USER", targetId,
                "Role diubah dari " + lama.getRole().name() + " menjadi " + roleBaru.name());
        if (session.isLoggedIn()
                && targetId.equalsIgnoreCase(session.getUser().getNomorIdentitas())) {
            session.login(diperbarui);
        }
        return diperbarui;
    }

    /**
     * Memperbarui nama dan email pengguna yang terdaftar (CRUD Update oleh Admin).
     */
    public User ubahDataUser(String nomorIdentitasTarget, String namaBaru, String emailBaru) {
        pastikanAksesAdmin();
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

    /** Menyimpan catatan perubahan akun ke audit log jika repositori tersedia. */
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
        Optional<User> pemilikEmail = userRepository.findByEmail(emailBersih);
        if (pemilikEmail.isPresent()
                && !pemilikEmail.get().getNomorIdentitas().equalsIgnoreCase(aktif.getNomorIdentitas())) {
            throw new ValidationException("Email tersebut sudah digunakan oleh akun lain.");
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
        userRepository.save(pengganti);
        session.login(pengganti);
        return pengganti;
    }

    /**
     * Mengganti kata sandi saat login pertama (flag {@code harusGantiPassword}).
     * Kata sandi lama wajib benar dan kata sandi baru mengikuti kebijakan.
     */
    public User gantiPasswordWajib(String passwordLama, String passwordBaru) {
        if (!session.isLoggedIn()) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        User aktif = session.getUser();
        if (!aktif.cekPassword(passwordLama)) {
            throw new AksesDitolakException("Kata sandi lama tidak sesuai.");
        }
        ValidationResult hasil = PasswordPolicy.validate(
                passwordBaru, aktif.getNomorIdentitas(), aktif.getEmail());
        if (!hasil.isValid()) {
            throw new ValidationException(hasil.getFirstError());
        }
        aktif.setPasswordHash(passwordBaru);
        aktif.setHarusGantiPassword(false);
        userRepository.save(aktif);
        catatAudit("GANTI_PASSWORD_WAJIB", "USER", aktif.getNomorIdentitas(),
                "Kata sandi awal diganti pada login pertama");
        session.login(aktif);
        return aktif;
    }

    /** Menolak operasi jika pengguna yang aktif bukan admin. */
    private void pastikanAksesAdmin() {
        if (session.isLoggedIn() && !session.getUser().punyaHak(HakAkses.MANAJEMEN_PENGGUNA)) {
            throw new AksesDitolakException("Hanya Administrator yang berwenang mengelola pengguna.");
        }
    }

    /** Mengembalikan pengguna aktif, atau kosong jika belum login. */
    public Optional<User> penggunaAktif() {
        return Optional.ofNullable(session.getUser());
    }

    /** Mengembalikan repositori akun yang dipakai layanan ini. */
    public UserRepository getUserRepository() {
        return userRepository;
    }

    /** Membuat objek pengguna sesuai role dengan identitas dan nilai bawaan. */
    private User buatUser(Role role, String nama, String nomor) {
        return switch (role) {
            case MAHASISWA -> new Mahasiswa(nama, nomor);
            case PETUGAS -> new Petugas(nama, nomor);
            case ADMIN -> new Admin(nama, nomor);
        };
    }

    /** Membuat objek Admin, Petugas, atau Mahasiswa sesuai role dan data akun. */
    private User buatUser(Role role, String nama, String nomor, String email, String password, boolean aktif) {
        return switch (role) {
            case MAHASISWA -> new Mahasiswa(nama, nomor, email, password, aktif);
            case PETUGAS -> new Petugas(nama, nomor, email, password, aktif);
            case ADMIN -> new Admin(nama, nomor, email, password, aktif);
        };
    }
}
