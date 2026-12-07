package com.campusfind;

import com.campusfind.exception.CampusFindException.AksesDitolakException;
import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.service.AppSession;
import com.campusfind.service.AuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada AuthService. */
@DisplayName("Pengujian Autentikasi Berbasis Role")
class AuthServiceTest {

    private AppSession session;
    private InMemoryUserRepository userRepo;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        session = new AppSession();
        userRepo = new InMemoryUserRepository();
        authService = new AuthService(session, userRepo);
    }

    @Test
    @DisplayName("Konstruktor AuthService menolak userRepository null")
    void konstruktorMenolakRepoNull() {
        assertThrows(NullPointerException.class, () -> new AuthService(session, null));
    }

    @Test
    @DisplayName("Login Mahasiswa dengan email dan kata sandi valid berhasil")
    void loginMahasiswa() {
        userRepo.save(new com.campusfind.model.Mahasiswa("Nadia", "123456789",
                "nadia@student.kampus.ac", "passwordKuat123", true));
        User user = authService.loginWithEmail("nadia@student.kampus.ac", "passwordKuat123");

        assertEquals(Role.MAHASISWA, user.getRole());
        assertEquals("Nadia", user.getNama());
        assertEquals("123456789", user.getNomorIdentitas());
        assertTrue(session.isLoggedIn());
        assertEquals(Role.MAHASISWA, session.getRole());
    }

    @Test
    @DisplayName("Login Petugas dengan email dan kata sandi valid berhasil")
    void loginPetugas() {
        userRepo.save(new com.campusfind.model.Petugas("Pak Budi", "123456789012345678",
                "pakbudi@kampus.ac", "passwordKuat123", true));
        User user = authService.loginWithEmail("pakbudi@kampus.ac", "passwordKuat123");

        assertEquals(Role.PETUGAS, user.getRole());
        assertEquals(Role.PETUGAS, session.getRole());
    }

    @Test
    @DisplayName("Login Admin dengan email dan kata sandi valid berhasil")
    void loginAdmin() {
        userRepo.save(new com.campusfind.model.Admin("Lukman", "admin01",
                "lukman@kampus.ac", "adminKuat123", true));
        User user = authService.loginWithEmail("lukman@kampus.ac", "adminKuat123");

        assertEquals(Role.ADMIN, user.getRole());
        assertEquals("admin01", user.getNomorIdentitas());
        assertTrue(session.punyaHak(com.campusfind.model.HakAkses.LIHAT_STATISTIK));
    }

    @Test
    @DisplayName("Logout mengosongkan sesi")
    void logout() {
        userRepo.save(new com.campusfind.model.Mahasiswa("Nadia", "123456789",
                "nadia@student.kampus.ac", "passwordKuat123", true));
        authService.loginWithEmail("nadia@student.kampus.ac", "passwordKuat123");
        authService.logout();

        assertFalse(authService.isLoggedIn());
        assertFalse(session.isLoggedIn());
        assertNull(session.getRole());
        assertNull(session.getNomorIdentitas());
        assertTrue(authService.penggunaAktif().isEmpty());
    }

    @Test
    @DisplayName("Pendaftaran akun Mahasiswa berhasil dengan data valid")
    void daftarMahasiswaBerhasil() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        com.campusfind.model.Mahasiswa mhs = serviceWithRepo.daftarMahasiswa(
                "Ahmad Dahlan",
                "230192837",
                "ahmad@student.kampus.ac",
                "secret12345"
        );

        assertEquals("Ahmad Dahlan", mhs.getNama());
        assertEquals("230192837", mhs.getNomorIdentitas());
        assertEquals("ahmad@student.kampus.ac", mhs.getEmail());
        assertEquals(Role.MAHASISWA, mhs.getRole());
        assertTrue(session.isLoggedIn());
        assertEquals(Role.MAHASISWA, session.getRole());

        // Verifikasi tersimpan di repositori
        assertTrue(userRepo.findById("230192837").isPresent());
    }

    @Test
    @DisplayName("Pendaftaran Mahasiswa gagal jika NIM bukan 9 digit angka")
    void daftarMahasiswaNimTidakValid() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        // Kurang dari 9 digit
        AksesDitolakException ex1 = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.daftarMahasiswa("Siti", "12345", "siti@student.kampus.ac", "password123"));
        assertEquals("NIM Mahasiswa harus 9 digit.", ex1.getMessage());

        // Mengandung huruf
        AksesDitolakException ex2 = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.daftarMahasiswa("Siti", "12345678A", "siti@student.kampus.ac", "password123"));
        assertEquals("Hanya boleh berisi angka.", ex2.getMessage());
    }

    @Test
    @DisplayName("Pendaftaran Mahasiswa gagal jika NIM atau Email sudah terdaftar")
    void daftarMahasiswaDuplikatDitolak() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        serviceWithRepo.daftarMahasiswa("Mahasiswa 1", "111222333", "user1@student.kampus.ac", "rahasia1234");

        // Duplikat NIM
        AksesDitolakException exNim = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.daftarMahasiswa("Mahasiswa 2", "111222333", "user2@student.kampus.ac", "rahasia2345"));
        assertTrue(exNim.getMessage().contains("sudah terdaftar"));

        // Duplikat Email
        AksesDitolakException exEmail = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.daftarMahasiswa("Mahasiswa 3", "999888777", "user1@student.kampus.ac", "rahasia3456"));
        assertTrue(exEmail.getMessage().contains("sudah terdaftar"));
    }

    @Test
    @DisplayName("Admin dapat memberikan akses akun Petugas baru dengan NIP 18 digit")
    void tambahPetugasOlehAdminBerhasil() {
        InMemoryUserRepository repo = new InMemoryUserRepository();
        repo.save(new com.campusfind.model.Admin("Pak Admin", "admin01", "admin@kampus.ac", "adminSecret123", true));
        AuthService serviceWithRepo = new AuthService(session, repo);

        // Login sebagai Admin
        serviceWithRepo.loginWithEmail("admin@kampus.ac", "adminSecret123");

        com.campusfind.model.Petugas petugas = serviceWithRepo.tambahPetugasOlehAdmin(
                "Slamet Riyadi",
                "198701012015031003",
                "slamet@kampus.ac",
                "petugas123"
        );

        assertEquals("Slamet Riyadi", petugas.getNama());
        assertEquals("198701012015031003", petugas.getNomorIdentitas());
        assertEquals("slamet@kampus.ac", petugas.getEmail());
        assertEquals(Role.PETUGAS, petugas.getRole());

        // Verifikasi tersimpan di repositori
        assertTrue(repo.findById("198701012015031003").isPresent());
    }

    @Test
    @DisplayName("Bukan Admin ditolak saat mencoba menambah akun Petugas")
    void tambahPetugasOlehBukanAdminDitolak() {
        InMemoryUserRepository repo = new InMemoryUserRepository();
        repo.save(new com.campusfind.model.Mahasiswa("Budi", "123456789", "budi@student.kampus.ac", "budiSecret123", true));
        AuthService serviceWithRepo = new AuthService(session, repo);

        // Login sebagai Mahasiswa
        serviceWithRepo.loginWithEmail("budi@student.kampus.ac", "budiSecret123");

        AksesDitolakException ex = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.tambahPetugasOlehAdmin(
                        "Petugas Palsu",
                        "199001012020121001",
                        "palsu@kampus.ac",
                        "pass123"
                ));
        assertTrue(ex.getMessage().contains("Hanya Administrator"));
    }

    @Test
    @DisplayName("Login email berhasil dengan kata sandi benar dan hash tidak disimpan sebagai teks biasa")
    void loginWithEmailBerhasil() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        com.campusfind.model.Mahasiswa budi =
                new com.campusfind.model.Mahasiswa("Budi Santoso", "123456789",
                        "budi@student.kampus.ac", "password123", true);
        userRepo.save(budi);

        assertNotEquals("password123", budi.getPasswordHash(), "Kata sandi tidak boleh tersimpan sebagai teks biasa");
        assertTrue(budi.cekPassword("password123"));

        AuthService serviceWithRepo = new AuthService(session, userRepo);
        User login = serviceWithRepo.loginWithEmail("budi@student.kampus.ac", "password123");

        assertEquals(Role.MAHASISWA, login.getRole());
        assertEquals("123456789", login.getNomorIdentitas());
        assertTrue(session.isLoggedIn());
    }

    @Test
    @DisplayName("Login email dengan kata sandi salah ditolak tanpa membocorkan penyebabnya")
    void loginWithEmailSalahPasswordDitolak() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        userRepo.save(new com.campusfind.model.Mahasiswa("Budi Santoso", "123456789",
                "budi@student.kampus.ac", "password123", true));
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        AksesDitolakException ex = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.loginWithEmail("budi@student.kampus.ac", "salah-password"));

        assertTrue(ex.getMessage().toLowerCase().contains("email atau kata sandi"));
        assertFalse(session.isLoggedIn());
    }

    @Test
    @DisplayName("Login email tidak dikenal ditolak dan tidak membuat akun otomatis")
    void loginWithEmailTidakDikenalDitolak() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.loginWithEmail("tidak.ada@student.kampus.ac", "password123"));

        assertFalse(session.isLoggedIn());
        assertTrue(userRepo.findAll().isEmpty(), "Email tidak dikenal tidak boleh otomatis membuat akun");
    }

    @Test
    @DisplayName("Akun nonaktif tidak dapat login meski kata sandi benar")
    void loginWithEmailAkunNonaktifDitolak() {
        com.campusfind.repository.FileRepositories.FileUserRepository userRepo = new com.campusfind.repository.FileRepositories.FileUserRepository();
        userRepo.save(new com.campusfind.model.Petugas("Andi Pratama", "198703152012111002",
                "andi@kampus.ac", "password123", false));
        AuthService serviceWithRepo = new AuthService(session, userRepo);

        AksesDitolakException ex = assertThrows(AksesDitolakException.class, () ->
                serviceWithRepo.loginWithEmail("andi@kampus.ac", "password123"));

        assertTrue(ex.getMessage().toLowerCase().contains("dinonaktifkan"));
        assertFalse(session.isLoggedIn());
    }

    @Test
    @DisplayName("Kata sandi baru di-hash dan dapat diverifikasi ulang")
    void setPasswordHashMenghasilkanHash() {
        com.campusfind.model.Mahasiswa mhs =
                new com.campusfind.model.Mahasiswa("Nadia", "123123123",
                        "nadia@student.kampus.ac", "awal123", true);
        String hashAwal = mhs.getPasswordHash();
        assertNotEquals("awal123", hashAwal);
        assertTrue(mhs.cekPassword("awal123"));

        mhs.setPasswordHash("baru456");
        assertNotEquals(hashAwal, mhs.getPasswordHash());
        assertTrue(mhs.cekPassword("baru456"));
        assertFalse(mhs.cekPassword("awal123"));
    }

    @Test
    @DisplayName("Kata sandi lemah (<10 karakter atau sama dengan NIM) ditolak saat registrasi")
    void kataSandiLemahDitolak() {
        assertThrows(AksesDitolakException.class, () ->
                authService.daftarMahasiswa("Siti", "230192838", "siti@student.kampus.ac", "pendek"));
        assertThrows(AksesDitolakException.class, () ->
                authService.daftarMahasiswa("Siti", "230192838", "siti@student.kampus.ac", "230192838"));
    }

    @Test
    @DisplayName("Akun terkunci sementara setelah 5 kali percobaan login gagal")
    void rateLimitSetelahLimaKaliGagal() {
        userRepo.save(new com.campusfind.model.Mahasiswa("Budi Santoso", "123456789",
                "budi.lock@student.kampus.ac", "passwordKuat123", true));

        for (int i = 0; i < 5; i++) {
            assertThrows(AksesDitolakException.class, () ->
                    authService.loginWithEmail("budi.lock@student.kampus.ac", "salah-terus"));
        }

        AksesDitolakException locked = assertThrows(AksesDitolakException.class, () ->
                authService.loginWithEmail("budi.lock@student.kampus.ac", "passwordKuat123"));
        assertTrue(locked.getMessage().toLowerCase().contains("terlalu banyak"));
    }
}
