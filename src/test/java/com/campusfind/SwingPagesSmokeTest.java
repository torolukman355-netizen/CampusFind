package com.campusfind;

import com.campusfind.model.Admin;
import com.campusfind.model.BarangNonElektronik;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Petugas;
import com.campusfind.model.StatusItem;
import com.campusfind.repository.FileDataStore;
import com.campusfind.repository.FileItemRepository;
import com.campusfind.repository.FileKlaimRepository;
import com.campusfind.repository.FileNotificationRepository;
import com.campusfind.repository.FilePetugasAuditRepository;
import com.campusfind.repository.FilePosRepository;
import com.campusfind.repository.FileUserRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.AuthService;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.service.PosService;
import com.campusfind.service.QRCodeService;
import com.campusfind.service.TokenOverlapStrategy;
import com.campusfind.service.WeightedAttributeStrategy;
import com.campusfind.ui.pages.AdminPage;
import com.campusfind.ui.pages.BantuanPage;
import com.campusfind.ui.pages.KlaimPage;
import com.campusfind.ui.pages.LaporPage;
import com.campusfind.ui.pages.LoginPage;
import com.campusfind.ui.pages.NavigationController;
import com.campusfind.ui.pages.PetugasPage;
import com.campusfind.ui.pages.PosPage;
import com.campusfind.ui.pages.TemuanPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JComponent;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Smoke Test Seluruh Halaman Swing")
class SwingPagesSmokeTest {

    @TempDir
    Path tempDir;

    private FileDataStore dataStore;
    private ItemService itemService;
    private KlaimService klaimService;
    private FileKlaimRepository klaimRepository;
    private PosService posService;
    private NotificationService notificationService;
    private KandidatService kandidatService;
    private PetugasService petugasService;
    private QRCodeService qrCodeService;
    private FileUserRepository userRepository;
    private AppSession session;
    private NavigationController controller;

    @BeforeEach
    void setUp() {
        dataStore = new FileDataStore(tempDir);
        FileItemRepository itemRepository = new FileItemRepository(dataStore);
        FilePosRepository posRepository = new FilePosRepository(dataStore);
        FileNotificationRepository notificationRepository = new FileNotificationRepository(dataStore);
        klaimRepository = new FileKlaimRepository(dataStore);
        userRepository = new FileUserRepository();

        Clock clock = Clock.systemDefaultZone();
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
        posService = new PosService(posRepository);
        kandidatService = new KandidatService(itemRepository, new WeightedAttributeStrategy());
        petugasService = new PetugasService(
                itemRepository,
                posRepository,
                notificationService,
                new QRCodeService(),
                new FilePetugasAuditRepository(dataStore),
                klaimRepository
        );
        qrCodeService = new QRCodeService();

        session = new AppSession();
        controller = new NavigationController(
                null,
                itemService,
                klaimService,
                klaimRepository,
                posService,
                notificationService,
                kandidatService,
                petugasService,
                qrCodeService,
                userRepository,
                session
        );

        // Siapkan satu barang temuan yang bisa diklaim agar halaman klaim terisi.
        Item temuan = new BarangNonElektronik(
                "ARC-0001",
                JenisLaporan.TEMUAN,
                "Botol Minum Biru",
                KategoriBarang.NON_ELEKTRONIK,
                "Tumbler biru tertinggal di perpustakaan",
                "Perpustakaan",
                LocalDate.now(),
                "POS-0001",
                null,
                "Ada stiker nama di bagian bawah",
                StatusItem.TERSEDIA,
                LocalDateTime.now(),
                new com.campusfind.model.Mahasiswa("Dewi", "987654321"),
                "Biru",
                "Stainless"
        );
        itemRepository.save(temuan);
    }

    @Test
    @DisplayName("Semua halaman utama dapat dibangun tanpa exception")
    void semuaHalamanDapatDibangun() {
        LoginPage loginPage = new LoginPage(controller, new AuthService(session, userRepository), session);
        assertNotNull(loginPage);
        assertTrue(loginPage.getComponentCount() > 0);

        LaporPage laporPage = new LaporPage(controller, itemService, posService, session);
        assertTrue(laporPage.getComponentCount() > 0);

        TemuanPage temuanPage = new TemuanPage(controller, itemService, posService);
        assertTrue(temuanPage.getComponentCount() > 0);

        KlaimPage klaimPage = new KlaimPage(controller, "ARC-0001", itemService, klaimService, posService, session);
        assertTrue(klaimPage.getComponentCount() > 0);

        PosPage posPage = new PosPage(controller, posService);
        assertTrue(posPage.getComponentCount() > 0);

        BantuanPage bantuanPage = new BantuanPage(controller);
        assertTrue(bantuanPage.getComponentCount() > 0);
    }

    @Test
    @DisplayName("Halaman Petugas dan Admin dapat dibangun dengan sesi masing-masing")
    void halamanPetugasDanAdmin() {
        session.login(new Petugas("Rina Wulandari", "198501012010122001"));
        PetugasPage petugasPage = new PetugasPage(
                itemService,
                klaimService,
                klaimRepository,
                kandidatService,
                petugasService,
                qrCodeService,
                session
        );
        assertNotNull(petugasPage);
        assertTrue(petugasPage.getComponentCount() > 0);

        AppSession adminSession = new AppSession();
        adminSession.login(new Admin("Hendra Admin", "admin"));
        AdminPage adminPage = new AdminPage(controller, itemService, klaimRepository, adminSession);
        assertNotNull(adminPage);
        assertTrue(adminPage.getComponentCount() > 0);
    }

    @Test
    @DisplayName("NavigationController dapat berpindah halaman tanpa JFrame")
    void navigasiTanpaFrame() {
        controller.setViewSetter((JComponent view) -> assertNotNull(view));
        controller.navigateToTemuan();
        controller.navigateToLapor();
        controller.navigateToPos();
        controller.navigateToBantuan();
    }
}
