package com.campusfind;

import com.campusfind.exception.StorageException;
import com.campusfind.repository.AuditLogRepository;
import com.campusfind.repository.DatabaseManager;
import com.campusfind.repository.DatabaseSchema;
import com.campusfind.repository.DatabaseSeeder;
import com.campusfind.repository.ItemRepository;
import com.campusfind.repository.JdbcAuditLogRepository;
import com.campusfind.repository.JdbcItemRepository;
import com.campusfind.repository.JdbcKlaimRepository;
import com.campusfind.repository.JdbcNotificationRepository;
import com.campusfind.repository.JdbcPetugasAuditRepository;
import com.campusfind.repository.JdbcPosRepository;
import com.campusfind.repository.JdbcUserRepository;
import com.campusfind.repository.KlaimRepository;
import com.campusfind.repository.NotificationRepository;
import com.campusfind.repository.PetugasAuditRepository;
import com.campusfind.repository.PosRepository;
import com.campusfind.repository.UserRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.CandidateMatchingStrategy;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatNotifier;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.MatchingStrategy;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.service.PosService;
import com.campusfind.service.QRCodeService;
import com.campusfind.service.TokenOverlapStrategy;
import com.campusfind.service.WeightedAttributeStrategy;
import com.campusfind.ui.pages.AppFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.GraphicsEnvironment;
import java.time.Clock;
import java.util.logging.Level;
import java.util.logging.Logger;

public class App {

    private static final Logger LOG = Logger.getLogger(App.class.getName());

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            LOG.log(Level.SEVERE, "Terjadi kesalahan tidak terduga pada thread " + thread.getName(), throwable);
            if (!GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null,
                        "Terjadi kesalahan sistem yang tidak terduga:\n" + throwable.getMessage(),
                        "Kesalahan Sistem",
                        JOptionPane.ERROR_MESSAGE
                ));
            }
        });

        try {
            com.formdev.flatlaf.FlatLightLaf.setup();
            UIManager.put("defaultFont", com.campusfind.ui.theme.Fonts.sans(13f, java.awt.Font.PLAIN));
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Tidak dapat mengatur FlatLightLaf, mencoba System Look & Feel", e);
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }

        boolean demoSeedEnabled = "true".equalsIgnoreCase(System.getenv("CAMPUSFIND_SEED_DEMO"))
                || hasFlag(args, "--demo");

        ItemRepository itemRepository;
        KlaimRepository klaimRepository;
        PosRepository posRepository;
        NotificationRepository notificationRepository;
        UserRepository userRepository;
        PetugasAuditRepository petugasAuditRepository;
        AuditLogRepository auditLogRepository;

        try {
            DatabaseManager databaseManager = new DatabaseManager();
            DatabaseSchema.ensureSchema(databaseManager);
            itemRepository = new JdbcItemRepository(databaseManager);
            klaimRepository = new JdbcKlaimRepository(databaseManager);
            posRepository = new JdbcPosRepository(databaseManager);
            notificationRepository = new JdbcNotificationRepository(databaseManager);
            userRepository = new JdbcUserRepository(databaseManager);
            petugasAuditRepository = new JdbcPetugasAuditRepository(databaseManager);
            auditLogRepository = new JdbcAuditLogRepository(databaseManager);
            if (demoSeedEnabled) {
                DatabaseSeeder.seedIfEmpty(posRepository, itemRepository, klaimRepository, notificationRepository, userRepository);
            }
            LOG.info("Penyimpanan data: PostgreSQL " + databaseManager.safeUrl());
        } catch (StorageException e) {
            LOG.log(Level.SEVERE, "Database tidak dapat dihubungi: " + e.getMessage(), e);
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Database tidak dapat dihubungi.\n\n"
                                + e.getMessage()
                                + "\n\nPastikan PostgreSQL berjalan (mis. `docker compose up -d`) "
                                + "dan `database.properties` sudah dikonfigurasi.",
                        "Koneksi Database Gagal",
                        JOptionPane.ERROR_MESSAGE
                );
            }
            System.exit(1);
            return;
        }

        final KlaimRepository klaimRepositoryFinal = klaimRepository;
        final UserRepository userRepositoryFinal = userRepository;
        final AuditLogRepository auditLogRepositoryFinal = auditLogRepository;

        Clock clock = Clock.systemDefaultZone();
        try {
            new com.campusfind.service.DataRetentionService(clock).bersihkanBuktiKedaluwarsa(klaimRepository, 30);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Gagal menjalankan retensi data saat startup: " + ex.getMessage(), ex);
        }
        MatchingStrategy matchingStrategy = new TokenOverlapStrategy();

        ItemService itemService = new ItemService(itemRepository, posRepository, clock);
        KlaimService klaimService = new KlaimService(
                klaimRepository,
                itemRepository,
                posRepository,
                notificationRepository,
                matchingStrategy,
                clock
        );
        klaimService.setUserRepository(userRepository);
        klaimService.setAuditLogRepository(auditLogRepository);
        PosService posService = new PosService(posRepository);
        NotificationService notificationService = new NotificationService(notificationRepository);
        QRCodeService qrCodeService = new QRCodeService();
        PetugasService petugasService = new PetugasService(
                itemRepository,
                posRepository,
                notificationService,
                qrCodeService,
                petugasAuditRepository,
                klaimRepository
        );
        petugasService.setAuditLogRepository(auditLogRepository);

        CandidateMatchingStrategy candidateMatchingStrategy = new WeightedAttributeStrategy();
        KandidatService kandidatService = new KandidatService(itemRepository, candidateMatchingStrategy);
        KandidatNotifier kandidatNotifier = new KandidatNotifier(
                itemRepository,
                candidateMatchingStrategy,
                notificationService,
                notificationRepository
        );
        itemService.addItemCreatedListener(kandidatNotifier);
        petugasService.addItemVerifiedListener(kandidatNotifier::onItemVerified);
        AppSession appSession = new AppSession();

        SwingUtilities.invokeLater(() -> {
            AppFrame frame = new AppFrame(
                    itemService,
                    klaimService,
                    klaimRepositoryFinal,
                    posService,
                    notificationService,
                    kandidatService,
                    petugasService,
                    qrCodeService,
                    userRepositoryFinal,
                    auditLogRepositoryFinal,
                    appSession
            );
            frame.setVisible(true);
            LOG.info("Aplikasi CampusFind berhasil dijalankan.");
        });
    }

    private static boolean hasFlag(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (flag.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }
}