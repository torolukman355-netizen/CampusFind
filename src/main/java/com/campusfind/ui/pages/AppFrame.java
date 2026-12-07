package com.campusfind.ui.pages;

import com.campusfind.repository.Repositories.AuditLogRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.repository.Repositories.UserRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.service.PosService;
import com.campusfind.ui.components.FooterBar;
import com.campusfind.ui.components.NavBar;
import com.campusfind.ui.theme.Theme;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;

import java.awt.BorderLayout;

/** Jendela utama yang menampung halaman dan navigasi aplikasi. */
public class AppFrame extends JFrame {

    private final NavigationController controller;
    private final NavBar navBar;
    private final FooterBar footerBar;
    private final JPanel contentHolder;

    /** Membuat instance AppFrame. */
    public AppFrame(ItemService itemService,
                    KlaimService klaimService,
                    KlaimRepository klaimRepository,
                    PosService posService,
                    NotificationService notificationService,
                    KandidatService kandidatService,
                    PetugasService petugasService,
                    UserRepository userRepository,
                    AuditLogRepository auditLogRepository,
                    AppSession appSession) {
        super("CampusFind — Layanan Rekonsiliasi & Kehilangan Kampus");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(Theme.WINDOW_DEFAULT);
        setMinimumSize(Theme.WINDOW_MINIMUM);
        setLocationRelativeTo(null);

        this.controller = new NavigationController(
                this,
                itemService,
                klaimService,
                klaimRepository,
                posService,
                notificationService,
                kandidatService,
                petugasService,
                userRepository,
                auditLogRepository,
                appSession
        );

        this.navBar = new NavBar(controller);
        this.footerBar = new FooterBar(controller);
        this.contentHolder = new JPanel(new BorderLayout());
        this.contentHolder.setBackground(Theme.PAGE_BACKGROUND);

        controller.setViewSetter(this::setView);
        controller.setNotificationCountUpdater(navBar::setUnreadNotificationsCount);
        controller.setSessionChangeListener(navBar::refreshMenu);
        controller.setNavBarVisibilityHandler(this::setNavBarVisible);

        setLayout(new BorderLayout());
        add(navBar, BorderLayout.NORTH);
        add(contentHolder, BorderLayout.CENTER);
        add(footerBar, BorderLayout.SOUTH);

        // Langsung buka halaman beranda (Galeri Barang) tanpa memaksa login di awal.
        // Login akan diminta otomatis saat pengguna mencoba melapor atau mengklaim barang.
        controller.navigateToTemuan();
        pasangPemantauSesi(appSession);
    }

    /** Memasang pemantau untuk memeriksa masa aktif sesi pengguna. */
    private void pasangPemantauSesi(AppSession appSession) {
        if (appSession == null) {
            return;
        }
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(
                event -> appSession.touch(),
                java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.KEY_EVENT_MASK
        );
        javax.swing.Timer idleTimer = new javax.swing.Timer(60_000, e -> {
            if (appSession.isPrivilegedSessionExpired()) {
                controller.logout();
                javax.swing.JOptionPane.showMessageDialog(
                        this,
                        "Sesi Anda berakhir otomatis karena tidak ada aktivitas selama 15 menit.",
                        "Sesi Berakhir",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE
                );
            }
        });
        idleTimer.setRepeats(true);
        idleTimer.start();
    }

    /** Membuat instance AppFrame. */
    public AppFrame(ItemService itemService,
                    KlaimService klaimService,
                    KlaimRepository klaimRepository,
                    PosService posService,
                    NotificationService notificationService,
                    KandidatService kandidatService,
                    PetugasService petugasService,
                    AppSession appSession) {
        this(itemService, klaimService, klaimRepository, posService, notificationService,
                kandidatService, petugasService, null, null, appSession);
    }

    /** Mengatur nav bar visible. */
    public void setNavBarVisible(boolean visible) {
        navBar.setVisible(visible);
        if (footerBar != null) {
            footerBar.setVisible(visible);
        }
        revalidate();
        repaint();
    }

    /** Membuat instance AppFrame. */
    public AppFrame(ItemService itemService,
                    KlaimService klaimService,
                    PosService posService,
                    NotificationService notificationService,
                    KandidatService kandidatService,
                    AppSession appSession) {
        this(itemService, klaimService, null, posService, notificationService, kandidatService, null, appSession);
    }

    /** Membuat instance AppFrame. */
    public AppFrame(ItemService itemService,
                    KlaimService klaimService,
                    PosService posService,
                    NotificationService notificationService,
                    AppSession appSession) {
        this(itemService, klaimService, null, posService, notificationService, null, null, appSession);
    }

    /** Mengatur view. */
    private void setView(JComponent component) {
        contentHolder.removeAll();
        contentHolder.add(component, BorderLayout.CENTER);
        contentHolder.revalidate();
        contentHolder.repaint();
    }
}
