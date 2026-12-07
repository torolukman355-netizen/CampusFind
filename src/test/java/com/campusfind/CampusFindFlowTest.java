package com.campusfind;

import com.campusfind.exception.CampusFindException.AksesDitolakException;
import com.campusfind.exception.CampusFindException.ValidationException;
import com.campusfind.model.Admin;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KandidatCocokItem;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Klaim;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Notification;
import com.campusfind.model.NotificationType;
import com.campusfind.model.Petugas;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.Role;
import com.campusfind.model.SesiLayanan;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.repository.InMemoryRepositories.InMemoryItemRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryKlaimRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryNotificationRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryPetugasAuditRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryPosRepository;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.repository.Repositories.NotificationRepository;
import com.campusfind.repository.Repositories.PosRepository;
import com.campusfind.repository.Repositories.UserRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.AuthService;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatNotifier;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.Matching.TokenOverlapStrategy;
import com.campusfind.service.Matching.WeightedAttributeStrategy;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.service.StatistikService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada CampusFindFlow. */
@DisplayName("Pengujian Alur End-to-End CampusFind")
class CampusFindFlowTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    @TempDir
    Path tempDir;

    private Clock clock;
    private ItemRepository itemRepository;
    private KlaimRepository klaimRepository;
    private PosRepository posRepository;
    private NotificationRepository notificationRepository;
    private UserRepository userRepository;

    private ItemService itemService;
    private KlaimService klaimService;
    private NotificationService notificationService;
    private PetugasService petugasService;
    private KandidatService kandidatService;
    private StatistikService statistikService;

    private Mahasiswa budi;
    private Mahasiswa dewi;
    private Mahasiswa fajar;
    private Petugas rina;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(
                LocalDate.of(2026, 11, 20).atTime(10, 0).atZone(ZONE).toInstant(),
                ZONE);

        itemRepository = new InMemoryItemRepository();
        klaimRepository = new InMemoryKlaimRepository();
        posRepository = new InMemoryPosRepository();
        posRepository.save(new PosPenyimpanan("POS-0001", "Pos Satpam Perpustakaan",
                "Perpustakaan Lt. 1", "POS PERPUS"));
        notificationRepository = new InMemoryNotificationRepository();
        userRepository = new InMemoryUserRepository();

        budi = new Mahasiswa("Budi Santoso", "123456789", "budi@student.kampus.ac", "password123", true);
        dewi = new Mahasiswa("Dewi Lestari", "987654321", "dewi@student.kampus.ac", "password123", true);
        fajar = new Mahasiswa("Fajar Nugroho", "112233445", "fajar@student.kampus.ac", "password123", true);
        rina = new Petugas("Rina Wulandari", "198501012010122001", "rina@kampus.ac", "password123", true);
        userRepository.save(budi);
        userRepository.save(dewi);
        userRepository.save(fajar);
        userRepository.save(rina);
        userRepository.save(new Admin("Hendra Admin", "admin", "hendra@kampus.ac", "admin123", true));

        itemService = new ItemService(itemRepository, posRepository, clock);
        notificationService = new NotificationService(notificationRepository, clock);
        klaimService = new KlaimService(
                klaimRepository,
                itemRepository,
                posRepository,
                notificationRepository,
                new TokenOverlapStrategy(),
                clock
        );
        klaimService.setUserRepository(userRepository);
        petugasService = new PetugasService(
                itemRepository,
                posRepository,
                notificationService,
                new InMemoryPetugasAuditRepository(),
                klaimRepository
        );
        kandidatService = new KandidatService(itemRepository, new WeightedAttributeStrategy());
        statistikService = new StatistikService();

        KandidatNotifier notifier = new KandidatNotifier(
                itemRepository,
                new WeightedAttributeStrategy(),
                notificationService,
                notificationRepository
        );
        itemService.addItemCreatedListener(notifier);
        petugasService.addItemVerifiedListener(notifier::onItemVerified);
    }

    @Test
    @DisplayName("Alur lengkap: lapor -> verifikasi -> matching -> klaim -> setujui -> serah terima -> statistik")
    void alurLengkapBarangHilangDanTemuan() throws IOException {
        // 1. Mahasiswa melaporkan barang hilang. Status awal wajib DILAPORKAN.
        Item hilang = itemService.laporkan(
                JenisLaporan.HILANG,
                "Laptop Asus ROG Zephyrus",
                KategoriBarang.ELEKTRONIK,
                "Laptop hitam dengan stiker bintang di sisi kiri",
                "Perpustakaan Lt. 2",
                LocalDate.of(2026, 11, 19),
                null,
                null,
                "Stiker bintang di tutup laptop",
                budi.getNama(),
                budi.getNomorIdentitas(),
                "Asus",
                "SN-ROG-001"
        );
        assertEquals(StatusItem.DILAPORKAN, hilang.getStatus());

        // 2. Mahasiswa lain melaporkan barang temuan yang sama.
        Item temuan = itemService.laporkan(
                JenisLaporan.TEMUAN,
                "Laptop Asus ROG Zephyrus",
                KategoriBarang.ELEKTRONIK,
                "Laptop hitam dengan stiker bintang di sisi kiri",
                "Perpustakaan Lt. 2",
                LocalDate.of(2026, 11, 20),
                "POS-0001",
                null,
                "Stiker bintang di tutup laptop",
                dewi.getNama(),
                dewi.getNomorIdentitas(),
                "Asus",
                "SN-ROG-001"
        );
        assertEquals(StatusItem.DILAPORKAN, temuan.getStatus());

        // 3. Sebelum verifikasi, laporan belum boleh masuk katalog/matching.
        assertTrue(kandidatService.cariKandidat(hilang.getId(), budi.getNomorIdentitas()).isEmpty());
        assertTrue(notificationService.findByPenerima(budi.getNomorIdentitas()).isEmpty());

        // 4. Petugas memverifikasi laporan hilang.
        petugasService.verifikasiLaporan(hilang.getId(), true, null, rina);
        assertEquals(StatusItem.DICARI, itemRepository.findById(hilang.getId()).orElseThrow().getStatus());
        assertFalse(notificationService.findByPenerima(budi.getNomorIdentitas()).stream()
                        .anyMatch(n -> n.getTipe() == NotificationType.KANDIDAT_COCOK),
                "Belum ada kandidat karena barang temuan belum diverifikasi");

        // 5. Petugas memverifikasi laporan temuan -> pencocokan otomatis berjalan.
        petugasService.verifikasiLaporan(temuan.getId(), true, null, rina);
        assertEquals(StatusItem.TERSEDIA, itemRepository.findById(temuan.getId()).orElseThrow().getStatus());

        List<Notification> notifikasiBudi = notificationService.findByPenerima(budi.getNomorIdentitas());
        assertTrue(notifikasiBudi.stream().anyMatch(n -> n.getTipe() == NotificationType.KANDIDAT_COCOK),
                "Pelapor hilang harus menerima notifikasi kandidat cocok");

        List<KandidatCocokItem> kandidat = kandidatService.cariKandidat(hilang.getId(), budi.getNomorIdentitas());
        assertEquals(1, kandidat.size());
        assertTrue(kandidat.get(0).getSkor() >= 70);

        // 6. Mahasiswa lain mengajukan klaim dengan bukti kepemilikan.
        File bukti = buatBukti("bukti-fajar.jpg");
        Klaim klaim = klaimService.ajukan(
                temuan.getId(),
                fajar.getNomorIdentitas(),
                fajar.getNama(),
                "Stiker bintang di tutup laptop dan nama pemilik di bagian bawah",
                bukti,
                LocalDate.of(2026, 11, 22),
                SesiLayanan.PAGI,
                true,
                true
        );
        assertEquals(StatusKlaim.DIAJUKAN, klaim.getStatus());
        assertEquals(StatusItem.DALAM_PROSES_KLAIM, itemRepository.findById(temuan.getId()).orElseThrow().getStatus());
        assertTrue(notificationService.findByPenerima(fajar.getNomorIdentitas()).stream()
                .anyMatch(n -> n.getTipe() == NotificationType.KLAIM_DITERIMA));

        // 7. Petugas menyetujui klaim -> status item DIKLAIM.
        klaimService.setujui(klaim.getId(), rina);
        assertEquals(StatusKlaim.DISETUJUI, klaimRepository.findById(klaim.getId()).orElseThrow().getStatus());
        assertEquals(StatusItem.DIKLAIM, itemRepository.findById(temuan.getId()).orElseThrow().getStatus());
        assertTrue(notificationService.findByPenerima(fajar.getNomorIdentitas()).stream()
                .anyMatch(n -> n.getTipe() == NotificationType.KLAIM_DISETUJUI));

        // 8. Serah terima hanya boleh untuk barang DIKLAIM dan mengunci data.
        petugasService.prosesSerahTerima(temuan.getId(), fajar.getNama(), LocalDate.of(2026, 11, 23), rina);
        Item setelahSerahTerima = itemRepository.findById(temuan.getId()).orElseThrow();
        assertEquals(StatusItem.DIKEMBALIKAN, setelahSerahTerima.getStatus());
        assertTrue(setelahSerahTerima.isTerkunci());
        assertTrue(notificationService.findByPenerima(fajar.getNomorIdentitas()).stream()
                .anyMatch(n -> n.getTipe() == NotificationType.BARANG_DIKEMBALIKAN),
                "Penerima barang harus mendapat notifikasi pengembalian");
        assertThrows(ValidationException.class, () ->
                petugasService.prosesSerahTerima(temuan.getId(), fajar.getNama(), LocalDate.of(2026, 11, 24), rina));

        // 10. Statistik menghitung data yang sudah terjadi.
        List<Item> semuaItem = itemService.findAll();
        assertEquals(1L, statistikService.hitungPerJenis(semuaItem, JenisLaporan.HILANG));
        assertEquals(1L, statistikService.hitungPerJenis(semuaItem, JenisLaporan.TEMUAN));
        assertEquals(100.0, statistikService.hitungTingkatPengembalianPersen(semuaItem), 0.01);
        assertTrue(statistikService.hitungRataRataWaktuPengembalianJam(semuaItem, klaimRepository.findAll()) > 0.0);
    }

    @Test
    @DisplayName("Login email, pembatasan notifikasi, dan manajemen pengguna oleh Admin")
    void alurLoginNotifikasiDanAdmin() {
        AppSession session = new AppSession();
        AuthService authService = new AuthService(session, userRepository);

        // Login berhasil dengan kata sandi benar.
        assertEquals(Role.MAHASISWA,
                authService.loginWithEmail("budi@student.kampus.ac", "password123").getRole());

        // Kata sandi salah ditolak.
        AppSession sessionSalah = new AppSession();
        AuthService authSalah = new AuthService(sessionSalah, userRepository);
        assertThrows(AksesDitolakException.class, () ->
                authSalah.loginWithEmail("budi@student.kampus.ac", "salah"));
        assertFalse(sessionSalah.isLoggedIn());

        // Notifikasi hanya dapat ditandai dibaca oleh pemiliknya.
        Notification notif = notificationService.kirim(
                budi.getNomorIdentitas(),
                NotificationType.LAPORAN_DIVERIFIKASI,
                "Laporan Diverifikasi",
                "Laporan Anda telah diverifikasi.",
                "ARC-TEST"
        );
        assertThrows(SecurityException.class, () ->
                notificationService.markAsRead(notif.getId(), dewi.getNomorIdentitas()));
        notificationService.markAsRead(notif.getId(), budi.getNomorIdentitas());
        assertTrue(notificationRepository.findById(notif.getId()).orElseThrow().isDibaca());

        // Admin dapat menambah, menonaktifkan, dan mengubah role pengguna.
        AppSession adminSession = new AppSession();
        AuthService adminAuth = new AuthService(adminSession, userRepository);
        userRepository.save(new com.campusfind.model.Admin("Hendra", "admin", "hendra@kampus.ac", "adminSecret123", true));
        adminAuth.loginWithEmail("hendra@kampus.ac", "adminSecret123");

        Petugas petugasBaru = adminAuth.tambahPetugasOlehAdmin(
                "Slamet Riyadi",
                "198701012015031003",
                "slamet@kampus.ac",
                "petugas123"
        );
        assertNotNull(userRepository.findById(petugasBaru.getNomorIdentitas()).orElse(null));

        adminAuth.ubahStatusAktifUser(petugasBaru.getNomorIdentitas(), false);
        assertFalse(userRepository.findById(petugasBaru.getNomorIdentitas()).orElseThrow().isAktif());
        assertThrows(AksesDitolakException.class, () ->
                new AuthService(new AppSession(), userRepository)
                        .loginWithEmail("slamet@kampus.ac", "petugas123"));

        adminAuth.ubahStatusAktifUser(petugasBaru.getNomorIdentitas(), true);
        assertTrue(userRepository.findById(petugasBaru.getNomorIdentitas()).orElseThrow().isAktif());

        adminAuth.ubahRoleUser(fajar.getNomorIdentitas(), Role.PETUGAS);
        assertEquals(Role.PETUGAS, userRepository.findById(fajar.getNomorIdentitas()).orElseThrow().getRole());
    }

    private File buatBukti(String nama) throws IOException {
        File file = tempDir.resolve(nama).toFile();
        Files.write(file.toPath(), new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01});
        return file;
    }
}