package com.campusfind.ui.pages;

import com.campusfind.model.HakAkses;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Klaim;
import com.campusfind.model.Role;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.model.User;
import com.campusfind.repository.KlaimRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.service.StatistikService;
import com.campusfind.ui.components.FooterBar;
import com.campusfind.ui.components.ItemDetailDialog;
import com.campusfind.ui.components.PageHeader;
import com.campusfind.ui.components.ResponsivePage;
import com.campusfind.ui.components.RoundedPanel;
import com.campusfind.ui.components.VectorIcon;
import com.campusfind.ui.pages.admin.AdminAnalyticsPanel;
import com.campusfind.ui.pages.admin.AdminBarChartPanel;
import com.campusfind.ui.pages.admin.AdminUsersPanel;
import com.campusfind.ui.theme.Fonts;
import com.campusfind.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import java.time.LocalDate;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Dashboard khusus role Admin: statistik layanan + grafik batang Graphics2D (US-031),
 * manajemen pengguna lengkap (US-030), ringkasan klaim, dan hak akses role Admin.
 */
public class AdminPage extends JPanel {

    private final NavigationController controller;
    private final ItemService itemService;
    private final KlaimRepository klaimRepository;
    private final AppSession appSession;
    private final StatistikService statistikService = new StatistikService();
    private final JPanel statRow;
    private final JPanel chartRow;
    private final RoundedPanel kartuPengguna;
    private final RoundedPanel kartuStatus;
    private final RoundedPanel kartuKlaim;
    private final RoundedPanel kartuLaporan;
    private final RoundedPanel kartuHakAkses;

    private CardLayout contentCardLayout;
    private JPanel contentCardContainer;
    private String activeSection = "STATISTIK";
    private final Map<String, JButton> sidebarButtons = new LinkedHashMap<>();

    public AdminPage(NavigationController controller,
                     ItemService itemService,
                     KlaimRepository klaimRepository,
                     AppSession appSession) {
        this(controller, itemService, klaimRepository, appSession, "STATISTIK");
    }

    public AdminPage(NavigationController controller,
                     ItemService itemService,
                     KlaimRepository klaimRepository,
                     AppSession appSession,
                     String initialSection) {
        super(new BorderLayout());
        this.controller = controller;
        this.itemService = itemService;
        this.klaimRepository = klaimRepository;
        this.appSession = appSession;
        setBackground(new Color(0xFBF8F2));

        List<Item> items = itemService.findAll();
        List<Klaim> daftarKlaim = klaimRepository == null ? List.of() : klaimRepository.findAll();

        // 1. Sidebar Kiri (Warm Cream)
        add(buildSidebar(appSession), BorderLayout.WEST);

        // 2. Main Workspace (Top Bar + CardLayout)
        JPanel mainWorkspace = new JPanel(new BorderLayout(0, 0));
        mainWorkspace.setBackground(new Color(0xFBF8F2));
        mainWorkspace.add(buildTopBar(appSession, items, daftarKlaim), BorderLayout.NORTH);
        long totalHilang = statistikService.hitungPerJenis(items, JenisLaporan.HILANG);
        long totalTemuan = statistikService.hitungPerJenis(items, JenisLaporan.TEMUAN);
        int persenKembali = (int) Math.round(statistikService.hitungTingkatPengembalianPersen(items));
        String rataWaktu = statistikService.formatRataRataWaktuPengembalian(items, daftarKlaim);

        statRow = new JPanel(new GridLayout(1, 5, 14, 0));
        statRow.setOpaque(false);
        statRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        statRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        statRow.add(statCard("Total Laporan", String.valueOf(items.size()), "seluruh laporan masuk"));
        statRow.add(statCard("Barang Hilang", String.valueOf(totalHilang), "laporan kehilangan"));
        statRow.add(statCard("Barang Temuan", String.valueOf(totalTemuan), "barang dititipkan"));
        statRow.add(statCard("Pengembalian", persenKembali + "%", "tingkat kembali"));
        statRow.add(statCard("Rata-rata Waktu", rataWaktu, "laporan ke kembali"));

        chartRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartRow.setOpaque(false);
        chartRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        chartRow.add(buatKartuGrafik(
                "Grafik Laporan per Kategori",
                "Distribusi barang hilang & temuan berdasarkan kategori",
                konversiDataKategori(statistikService.hitungPerKategori(items)),
                new Color(0x5C, 0x4B, 0x3C)
        ));
        chartRow.add(buatKartuGrafik(
                "Grafik Laporan per Periode (Bulan)",
                "Tren jumlah laporan yang masuk setiap bulan",
                statistikService.hitungPerBulan(items),
                new Color(0x2D, 0x6A, 0x4F)
        ));

        kartuPengguna = new AdminUsersPanel(controller);
        kartuPengguna.setAlignmentX(Component.LEFT_ALIGNMENT);

        kartuStatus = buatTabel("Distribusi Status Barang",
                "Jumlah barang pada setiap status alur layanan",
                new String[]{"Status", "Jumlah"},
                dataStatus(items));
        kartuStatus.setAlignmentX(Component.LEFT_ALIGNMENT);

        kartuKlaim = buatTabel("Ringkasan Klaim",
                "Rekapitulasi klaim berdasarkan status keputusan",
                new String[]{"Status Klaim", "Jumlah"},
                dataKlaim(daftarKlaim));
        kartuKlaim.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<Item> sortedItems = items.stream()
                .sorted(Comparator.comparing(Item::getDibuatPada).reversed())
                .toList();

        List<Item> daftarDilaporkan = sortedItems.stream()
                .filter(i -> i.getStatus() == StatusItem.DILAPORKAN)
                .toList();
        List<Item> daftarHilang = sortedItems.stream()
                .filter(i -> i.getJenis() == JenisLaporan.HILANG)
                .toList();
        List<Item> daftarDitemukan = sortedItems.stream()
                .filter(i -> i.getJenis() == JenisLaporan.TEMUAN)
                .toList();
        List<Item> daftarSelesai = sortedItems.stream()
                .filter(i -> i.getStatus() == StatusItem.DIKEMBALIKAN || i.getStatus() == StatusItem.DISERAHKAN)
                .toList();

        kartuLaporan = buatTabelBarang("Semua Laporan",
                "Daftar seluruh laporan — klik salah satu baris untuk melihat detail & foto",
                sortedItems);

        JPanel laporanSectionPanel = new JPanel(new BorderLayout(0, 16));
        laporanSectionPanel.setOpaque(false);
        laporanSectionPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        CardLayout laporanTabLayout = new CardLayout();
        JPanel laporanTabContent = new JPanel(laporanTabLayout);
        laporanTabContent.setOpaque(false);

        laporanTabContent.add(buatTabelBarang("Barang Dilaporkan",
                "Laporan baru yang masih menunggu verifikasi petugas — klik baris untuk detail & foto",
                daftarDilaporkan), "DILAPORKAN");
        laporanTabContent.add(buatTabelBarang("Daftar Barang Hilang",
                "Seluruh laporan kehilangan barang oleh mahasiswa — klik baris untuk detail & foto",
                daftarHilang), "HILANG");
        laporanTabContent.add(buatTabelBarang("Daftar Barang Ditemukan",
                "Seluruh laporan barang temuan di kampus — klik baris untuk detail & foto",
                daftarDitemukan), "DITEMUKAN");
        laporanTabContent.add(buatTabelBarang("Barang Sudah Dikembalikan",
                "Barang yang telah selesai diserahterimakan kepada pemiliknya",
                daftarSelesai), "SELESAI");
        laporanTabContent.add(kartuStatus, "STATUS");

        JPanel tabBar = buildLaporanTabBar(laporanTabLayout, laporanTabContent,
                daftarDilaporkan.size(), daftarHilang.size(), daftarDitemukan.size(), daftarSelesai.size());

        laporanSectionPanel.add(tabBar, BorderLayout.NORTH);
        laporanSectionPanel.add(laporanTabContent, BorderLayout.CENTER);

        kartuHakAkses = buatKartuHakAkses(appSession);
        kartuHakAkses.setAlignmentX(Component.LEFT_ALIGNMENT);

        contentCardLayout = new CardLayout();
        contentCardContainer = new JPanel(contentCardLayout);
        contentCardContainer.setOpaque(false);

        AdminAnalyticsPanel analyticsPanel = new AdminAnalyticsPanel(
                items,
                daftarKlaim,
                totalHilang,
                totalTemuan,
                persenKembali,
                rataWaktu,
                () -> aksiEksporCsv(items, daftarKlaim),
                item -> ItemDetailDialog.show(AdminPage.this, item)
        );

        contentCardContainer.add(analyticsPanel, "STATISTIK");
        contentCardContainer.add(wrapSection("Manajemen Pengguna",
                "Kelola akun Mahasiswa & Petugas, tambah petugas baru, dan atur status aktif.",
                kartuPengguna), "PENGGUNA");
        contentCardContainer.add(wrapSection("Laporan & Status Barang",
                "Data barang dipisahkan berdasarkan kategori Dilaporkan, Hilang, Ditemukan, dan Selesai.",
                laporanSectionPanel), "LAPORAN");
        contentCardContainer.add(wrapSection("Ringkasan Klaim",
                "Rekapitulasi status pengajuan dan verifikasi klaim mahasiswa.",
                kartuKlaim), "KLAIM");

        mainWorkspace.add(contentCardContainer, BorderLayout.CENTER);
        add(mainWorkspace, BorderLayout.CENTER);
        switchSection(initialSection != null && sidebarButtons.containsKey(initialSection)
                ? initialSection : "STATISTIK");
    }

    private JPanel buildTopBar(AppSession appSession, List<Item> items, List<Klaim> daftarKlaim) {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(new Color(0xFFFDF9));
        topBar.setPreferredSize(new Dimension(0, 58));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(0xE8E1D5)),
                new EmptyBorder(10, 24, 10, 24)
        ));

        JPanel searchWrap = new JPanel(new BorderLayout(8, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xFBF8F2));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
                g2.setColor(new Color(0xE8E1D5));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 18, 18));
                g2.dispose();
            }
        };
        searchWrap.setOpaque(false);
        searchWrap.setPreferredSize(new Dimension(280, 36));
        searchWrap.setBorder(new EmptyBorder(0, 12, 0, 12));
        searchWrap.add(new JLabel(new VectorIcon(VectorIcon.Kind.SEARCH, 14, new Color(0x6B6158))), BorderLayout.WEST);

        JLabel searchHint = new JLabel("Ringkasan layanan & administrasi kampus");
        searchHint.setFont(Fonts.sans(12f, Font.PLAIN));
        searchHint.setForeground(new Color(0x6B6158));
        searchWrap.add(searchHint, BorderLayout.CENTER);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(searchWrap);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);

        JButton btnExportTop = new JButton("Ekspor CSV") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xEFEAE1));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setFont(getFont());
                g2.setColor(new Color(0x2A2420));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        btnExportTop.setFont(Fonts.sans(12f, Font.BOLD));
        btnExportTop.setContentAreaFilled(false);
        btnExportTop.setBorderPainted(false);
        btnExportTop.setFocusPainted(false);
        btnExportTop.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnExportTop.setPreferredSize(new Dimension(108, 34));
        btnExportTop.addActionListener(e -> aksiEksporCsv(items, daftarKlaim));

        String namaAdmin = (appSession != null && appSession.getNama() != null) ? appSession.getNama() : "Admin";
        JLabel adminName = new JLabel(namaAdmin);
        adminName.setFont(Fonts.sans(12.5f, Font.BOLD));
        adminName.setForeground(new Color(0x2A2420));

        right.add(btnExportTop);
        right.add(adminName);

        topBar.add(left, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildSidebar(AppSession appSession) {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBackground(new Color(0xFFFDF9));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(0xE8E1D5)),
                new EmptyBorder(18, 14, 18, 14)
        ));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.add(new JLabel(new VectorIcon(VectorIcon.Kind.BADGE_CHECK, 22, new Color(0x2A2420))));
        JLabel brand = new JLabel("CampusFind");
        brand.setFont(Fonts.sans(17f, Font.BOLD));
        brand.setForeground(new Color(0x2A2420));
        brandRow.add(brand);
        top.add(brandRow);

        top.add(Box.createVerticalStrut(18));

        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);

        addSidebarNav(menuPanel, "STATISTIK", "Dashboard", VectorIcon.Kind.PACKAGE_CHECK);
        menuPanel.add(Box.createVerticalStrut(4));
        addSidebarNav(menuPanel, "PENGGUNA", "Manajemen Pengguna", VectorIcon.Kind.BADGE_CHECK);
        menuPanel.add(Box.createVerticalStrut(4));
        addSidebarNav(menuPanel, "LAPORAN", "Laporan & Status", VectorIcon.Kind.FILE_TEXT);
        menuPanel.add(Box.createVerticalStrut(4));
        addSidebarNav(menuPanel, "KLAIM", "Ringkasan Klaim", VectorIcon.Kind.CHECK_CIRCLE);

        menuPanel.add(Box.createVerticalStrut(14));
        JPanel sep = new JPanel();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setPreferredSize(new Dimension(200, 1));
        sep.setBackground(new Color(0xE8E1D5));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuPanel.add(sep);
        menuPanel.add(Box.createVerticalStrut(12));

        JButton btnGaleri = createSidebarActionButton("Galeri Publik", VectorIcon.Kind.SEARCH, new Color(0x5C4B3C));
        btnGaleri.addActionListener(e -> {
            if (controller != null) controller.navigateToTemuan();
        });
        menuPanel.add(btnGaleri);

        JPanel topAndMenu = new JPanel(new BorderLayout());
        topAndMenu.setOpaque(false);
        topAndMenu.add(top, BorderLayout.NORTH);
        topAndMenu.add(menuPanel, BorderLayout.CENTER);
        sidebar.add(topAndMenu, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setOpaque(false);

        JButton btnLogout = createSidebarActionButton("Logout", VectorIcon.Kind.ALERT_TRIANGLE, new Color(0xB3402F));
        btnLogout.addActionListener(e -> {
            if (controller != null) controller.logout();
        });
        bottom.add(btnLogout);

        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addSidebarNav(JPanel container, String key, String label, VectorIcon.Kind iconKind) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                boolean active = key.equals(activeSection);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                Color espresso = new Color(0x2A2420);
                if (active) {
                    g2.setColor(espresso);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(0xF4EFE6));
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
                }

                VectorIcon icon = new VectorIcon(iconKind, 15, active ? new Color(0xFBF8F2) : new Color(0x6B6158));
                icon.paintIcon(this, g2, 12, (getHeight() - 15) / 2);

                g2.setFont(getFont());
                g2.setColor(active ? new Color(0xFBF8F2) : espresso);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), 36, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Fonts.sans(12.5f, Font.BOLD));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(204, 40));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchSection(key));

        sidebarButtons.put(key, btn);
        container.add(btn);
    }

    private JButton createSidebarActionButton(String label, VectorIcon.Kind iconKind, Color textColor) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (getModel().isRollover()) {
                    g2.setColor(new Color(0xF4EFE6));
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
                }
                VectorIcon icon = new VectorIcon(iconKind, 15, textColor);
                icon.paintIcon(this, g2, 12, (getHeight() - 15) / 2);
                g2.setFont(getFont());
                g2.setColor(textColor);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), 36, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Fonts.sans(12.5f, Font.BOLD));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(204, 38));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    private void switchSection(String key) {
        activeSection = key;
        if (contentCardLayout != null && contentCardContainer != null) {
            contentCardLayout.show(contentCardContainer, key);
        }
        for (JButton b : sidebarButtons.values()) {
            b.repaint();
        }
    }

    private JScrollPane wrapSection(String title, String subtitle, Component... components) {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(new Color(0xFBF8F2));
        body.setBorder(BorderFactory.createEmptyBorder(28, 34, 32, 34));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Fonts.sans(24f, Font.BOLD));
        lblTitle.setForeground(Theme.TEXT_PRIMARY);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblTitle);

        body.add(Box.createVerticalStrut(4));

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(Fonts.sans(13f, Font.PLAIN));
        lblSub.setForeground(Theme.TEXT_MUTED);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblSub);

        body.add(Box.createVerticalStrut(22));

        for (int i = 0; i < components.length; i++) {
            body.add(components[i]);
            if (i < components.length - 1) {
                body.add(Box.createVerticalStrut(18));
            }
        }

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.PAGE_BACKGROUND);
        return scroll;
    }

    private JPanel buildLaporanTabBar(CardLayout tabLayout,
                                      JPanel tabContent,
                                      int cDilaporkan,
                                      int cHilang,
                                      int cDitemukan,
                                      int cSelesai) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);

        final String[] activeKey = {"DILAPORKAN"};
        Map<String, JButton> tabBtns = new LinkedHashMap<>();

        String[][] tabs = {
                {"DILAPORKAN", "Dilaporkan (" + cDilaporkan + ")"},
                {"HILANG", "Barang Hilang (" + cHilang + ")"},
                {"DITEMUKAN", "Barang Ditemukan (" + cDitemukan + ")"},
                {"SELESAI", "Selesai (" + cSelesai + ")"},
                {"STATUS", "Distribusi Status"}
        };

        for (String[] t : tabs) {
            String key = t[0];
            String title = t[1];
            JButton btn = new JButton(title) {
                @Override
                protected void paintComponent(Graphics g) {
                    boolean active = key.equals(activeKey[0]);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (active) {
                        g2.setColor(Theme.BUTTON_DARK_BG);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    } else {
                        g2.setColor(getModel().isRollover() ? new Color(0xEB, 0xE5, 0xDA) : Theme.CARD_BACKGROUND);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        g2.setColor(Theme.CARD_BORDER);
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                    }
                    g2.dispose();
                    setForeground(active ? Color.WHITE : Theme.TEXT_PRIMARY);
                    super.paintComponent(g);
                }
            };
            btn.setFont(Fonts.sans(13.5f, Font.BOLD));
            btn.setFocusPainted(false);
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setOpaque(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setBorder(BorderFactory.createEmptyBorder(11, 20, 11, 20));
            btn.addActionListener(e -> {
                activeKey[0] = key;
                tabLayout.show(tabContent, key);
                for (JButton b : tabBtns.values()) {
                    b.repaint();
                }
            });
            tabBtns.put(key, btn);
            bar.add(btn);
        }

        return bar;
    }

    private RoundedPanel buatTabelBarang(String judul, String keterangan, List<Item> daftarBarang) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel(judul + " (" + daftarBarang.size() + ")");
        lblJudul.setFont(Fonts.sans(14.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(keterangan);
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        headerPanel.add(lblJudul);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblKet);

        String[] kolom = {"ID", "Jenis", "Nama Barang", "Status", "Pelapor", "Role"};
        Object[][] data = dataLaporanTerbaru(daftarBarang);

        JTable tabel = new JTable(new DefaultTableModel(data, kolom) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        tabel.setFont(Fonts.sans(12f, Font.PLAIN));
        tabel.setRowHeight(34);
        tabel.setForeground(Theme.TEXT_PRIMARY);
        tabel.setBackground(Theme.INPUT_BACKGROUND);
        tabel.setGridColor(Theme.CARD_DIVIDER);
        tabel.setSelectionBackground(new Color(0xED, 0xE6, 0xDA));
        tabel.setSelectionForeground(Theme.TEXT_PRIMARY);
        tabel.setShowVerticalLines(false);
        tabel.setFillsViewportHeight(true);
        tabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                if (row >= 0) {
                    tabel.setRowSelectionInterval(row, row);
                    if (e.getClickCount() == 2 && row < daftarBarang.size()) {
                        ItemDetailDialog.show(AdminPage.this, daftarBarang.get(row));
                    }
                }
            }
        });

        JTableHeader header = tabel.getTableHeader();
        header.setFont(Fonts.sans(11.5f, Font.BOLD));
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBackground(Theme.CARD_BACKGROUND);

        JLabel lblSelectedInfo = new JLabel("Pilih baris pada tabel");
        lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.ITALIC));
        lblSelectedInfo.setForeground(Theme.TEXT_MUTED);
        lblSelectedInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int r = tabel.getSelectedRow();
                if (r >= 0 && r < daftarBarang.size()) {
                    Item sel = daftarBarang.get(r);
                    lblSelectedInfo.setText(sel.kode() + " · " + sel.getNama());
                    lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.BOLD));
                    lblSelectedInfo.setForeground(Theme.TEXT_PRIMARY);
                } else {
                    lblSelectedInfo.setText("Pilih baris pada tabel");
                    lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.ITALIC));
                    lblSelectedInfo.setForeground(Theme.TEXT_MUTED);
                }
            }
        });

        JButton btnDetail = buatTombolSekunder("Lihat Detail");
        btnDetail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnDetail.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnDetail.addActionListener(e -> {
            int row = tabel.getSelectedRow();
            if (row < 0 || row >= daftarBarang.size()) {
                JOptionPane.showMessageDialog(this, "Pilih salah satu barang pada tabel terlebih dahulu.",
                        "Pilih Barang", JOptionPane.WARNING_MESSAGE);
                return;
            }
            ItemDetailDialog.show(this, daftarBarang.get(row));
        });

        JButton btnEdit = buatTombolSekunder("Edit Barang");
        btnEdit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnEdit.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnEdit.addActionListener(e -> {
            int row = tabel.getSelectedRow();
            if (row < 0 || row >= daftarBarang.size()) {
                JOptionPane.showMessageDialog(this, "Pilih salah satu barang pada tabel terlebih dahulu.",
                        "Pilih Barang", JOptionPane.WARNING_MESSAGE);
                return;
            }
            bukaDialogEditBarang(daftarBarang.get(row));
        });

        JButton btnHapus = buatTombolSekunder("Hapus");
        btnHapus.setForeground(new Color(0x99, 0x1B, 0x1B));
        btnHapus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnHapus.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnHapus.addActionListener(e -> {
            int row = tabel.getSelectedRow();
            if (row < 0 || row >= daftarBarang.size()) {
                JOptionPane.showMessageDialog(this, "Pilih salah satu barang pada tabel terlebih dahulu.",
                        "Pilih Barang", JOptionPane.WARNING_MESSAGE);
                return;
            }
            aksiHapusBarang(daftarBarang.get(row));
        });

        JButton btnTambah = buatTombolUtama("+ Tambah Barang");
        btnTambah.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnTambah.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnTambah.addActionListener(e -> bukaDialogTambahBarang());

        JPanel rightCrudPanel = new JPanel();
        rightCrudPanel.setLayout(new BoxLayout(rightCrudPanel, BoxLayout.Y_AXIS));
        rightCrudPanel.setOpaque(false);
        rightCrudPanel.setPreferredSize(new Dimension(190, 0));
        rightCrudPanel.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 1, 0, 0, new Color(0xE8E1D5)),
                new EmptyBorder(4, 16, 4, 0)
        ));

        JLabel crudHeader = new JLabel("AKSI BARANG");
        crudHeader.setFont(Fonts.sans(11f, Font.BOLD));
        crudHeader.setForeground(Theme.TEXT_SECONDARY);
        crudHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        rightCrudPanel.add(crudHeader);
        rightCrudPanel.add(Box.createVerticalStrut(4));
        rightCrudPanel.add(lblSelectedInfo);
        rightCrudPanel.add(Box.createVerticalStrut(12));
        rightCrudPanel.add(btnTambah);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnDetail);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnEdit);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnHapus);
        rightCrudPanel.add(Box.createVerticalGlue());

        topRow.add(headerPanel, BorderLayout.WEST);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setPreferredSize(new Dimension(100, Math.max(220, Math.min(360, 42 + (data.length * 34)))));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.INPUT_BACKGROUND);

        JPanel bodySplit = new JPanel(new BorderLayout(16, 0));
        bodySplit.setOpaque(false);
        bodySplit.add(scroll, BorderLayout.CENTER);
        bodySplit.add(rightCrudPanel, BorderLayout.EAST);

        card.add(topRow, BorderLayout.NORTH);
        card.add(bodySplit, BorderLayout.CENTER);
        return card;
    }

    private JButton buatTombolUtama(String teks) {
        JButton btn = new JButton(teks) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.TEXT_PRIMARY : Theme.BUTTON_DARK_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Fonts.sans(11.5f, Font.BOLD));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private void muatUlangLaporanAdmin() {
        if (controller != null) {
            controller.navigateToAdmin("LAPORAN");
        }
    }

    private void bukaDialogTambahBarang() {
        if (itemService == null) {
            return;
        }
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Tambah Laporan Barang Baru", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(480, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Tambah Laporan Barang");
        title.setFont(Fonts.sans(16f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        JComboBox<JenisLaporan> cbJenis = new JComboBox<>(JenisLaporan.values());
        cbJenis.setFont(Fonts.sans(12.5f, Font.PLAIN));
        cbJenis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cbJenis.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtNama = new JTextField();
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<KategoriBarang> cbKategori = new JComboBox<>(KategoriBarang.values());
        cbKategori.setFont(Fonts.sans(12.5f, Font.PLAIN));
        cbKategori.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cbKategori.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtLokasi = new JTextField();
        txtLokasi.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtLokasi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtLokasi.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtPos = new JTextField("Pos Keamanan Utama");
        txtPos.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtPos.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtPos.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea txtDeskripsi = new JTextArea(3, 20);
        txtDeskripsi.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);
        JScrollPane scrollDesk = new JScrollPane(txtDeskripsi);
        scrollDesk.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        scrollDesk.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtCiri = new JTextField();
        txtCiri.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtCiri.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtCiri.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldDialog(content, "Jenis Laporan", cbJenis);
        tambahFieldDialog(content, "Nama Barang", txtNama);
        tambahFieldDialog(content, "Kategori", cbKategori);
        tambahFieldDialog(content, "Lokasi Kejadian", txtLokasi);
        tambahFieldDialog(content, "Pos Penyimpanan (untuk Temuan)", txtPos);
        tambahFieldDialog(content, "Deskripsi", scrollDesk);
        tambahFieldDialog(content, "Ciri Khusus / Rahasia", txtCiri);

        content.add(Box.createVerticalStrut(12));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = buatTombolSekunder("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = buatTombolUtama("Simpan Barang");
        btnSimpan.addActionListener(e -> {
            try {
                JenisLaporan jenis = (JenisLaporan) cbJenis.getSelectedItem();
                KategoriBarang kategori = (KategoriBarang) cbKategori.getSelectedItem();
                String nama = txtNama.getText().trim();
                String lokasi = txtLokasi.getText().trim();
                String pos = txtPos.getText().trim();
                String deskripsi = txtDeskripsi.getText().trim();
                String ciri = txtCiri.getText().trim().isEmpty() ? "-" : txtCiri.getText().trim();
                String namaPelapor = (appSession != null && appSession.getNama() != null)
                        ? appSession.getNama() : "Administrator";
                String nomorId = (appSession != null && appSession.isLoggedIn())
                        ? appSession.getUser().getNomorIdentitas() : "ADMIN001";

                itemService.laporkan(
                        jenis, nama, kategori, deskripsi, lokasi, LocalDate.now(),
                        jenis == JenisLaporan.TEMUAN ? pos : null,
                        null, ciri, namaPelapor, nomorId, "", ""
                );
                dialog.dispose();
                muatUlangLaporanAdmin();
                JOptionPane.showMessageDialog(this,
                        "Barang \"" + nama + "\" berhasil ditambahkan.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Gagal Menambah Barang", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(new JScrollPane(content), BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void bukaDialogEditBarang(Item item) {
        if (itemService == null || item == null) {
            return;
        }
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Edit Data Barang", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(420, 340);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Edit Barang: " + item.getNama());
        title.setFont(Fonts.sans(15.5f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        String jenisLabel = item.getJenis() == JenisLaporan.TEMUAN ? "Temuan" : "Hilang";
        JLabel sub = new JLabel("ID: " + item.getId() + "  •  " + jenisLabel);
        sub.setFont(Fonts.sans(11.5f, Font.PLAIN));
        sub.setForeground(Theme.TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);
        content.add(Box.createVerticalStrut(16));

        JComboBox<StatusItem> cbStatus = new JComboBox<>(StatusItem.values());
        cbStatus.setSelectedItem(item.getStatus());
        cbStatus.setFont(Fonts.sans(12.5f, Font.PLAIN));
        cbStatus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cbStatus.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtPenitipan = new JTextField(
                item.getTempatPenitipan() != null ? item.getTempatPenitipan() : "");
        txtPenitipan.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtPenitipan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtPenitipan.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldDialog(content, "Status Barang", cbStatus);
        tambahFieldDialog(content, "Tempat Penitipan / Pos", txtPenitipan);

        content.add(Box.createVerticalStrut(14));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = buatTombolSekunder("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = buatTombolUtama("Simpan Perubahan");
        btnSimpan.addActionListener(e -> {
            try {
                StatusItem statusBaru = (StatusItem) cbStatus.getSelectedItem();
                if (statusBaru != null) {
                    item.setStatus(statusBaru);
                }
                String penitipan = txtPenitipan.getText().trim();
                item.setTempatPenitipan(penitipan.isEmpty() ? null : penitipan);
                itemService.simpanPerubahan(item);
                dialog.dispose();
                muatUlangLaporanAdmin();
                JOptionPane.showMessageDialog(this,
                        "Data barang \"" + item.getNama() + "\" berhasil diperbarui.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Gagal Memperbarui Barang", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void aksiHapusBarang(Item item) {
        if (itemService == null || item == null) {
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus barang \"" + item.getNama() + "\" (" + item.getId() + ")?\n"
                        + "Tindakan ini tidak dapat dibatalkan.",
                "Konfirmasi Hapus Barang",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            itemService.hapusBarang(item.getId());
            muatUlangLaporanAdmin();
            JOptionPane.showMessageDialog(this,
                    "Barang \"" + item.getNama() + "\" berhasil dihapus.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Menghapus Barang", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tambahFieldDialog(JPanel container, String label, Component field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Fonts.sans(11.5f, Font.BOLD));
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(lbl);
        container.add(Box.createVerticalStrut(4));
        container.add(field);
        container.add(Box.createVerticalStrut(10));
    }

    private void aksiEksporCsv(List<Item> items, List<Klaim> daftarKlaim) {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Statistik CSV");
        chooser.setSelectedFile(new java.io.File("laporan-statistik-campusfind.csv"));
        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.nio.file.Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".csv")) {
            target = target.resolveSibling(target.getFileName() + ".csv");
        }
        try {
            statistikService.eksporStatistikCsv(items, daftarKlaim, target);
            JOptionPane.showMessageDialog(this,
                    "Laporan CSV berhasil diekspor ke:\n" + target.toAbsolutePath(),
                    "Ekspor Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Mengekspor CSV", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Map<String, Long> konversiDataKategori(Map<KategoriBarang, Long> perKategori) {
        Map<String, Long> hasil = new LinkedHashMap<>();
        for (Map.Entry<KategoriBarang, Long> entry : perKategori.entrySet()) {
            hasil.put(entry.getKey().getLabel(), entry.getValue());
        }
        return hasil;
    }

    private RoundedPanel buatKartuGrafik(String judul, String keterangan, Map<String, Long> data, Color barColor) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(Fonts.sans(14f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(keterangan);
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        headerPanel.add(lblJudul);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblKet);

        AdminBarChartPanel chartPanel = new AdminBarChartPanel(data, barColor);
        chartPanel.setPreferredSize(new Dimension(360, 185));

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }

    private Object[][] dataStatus(List<Item> items) {
        Map<StatusItem, Integer> jumlah = new EnumMap<>(StatusItem.class);
        for (StatusItem status : StatusItem.values()) {
            jumlah.put(status, 0);
        }
        for (Item item : items) {
            jumlah.merge(item.getStatus(), 1, Integer::sum);
        }

        Object[][] data = new Object[jumlah.size()][2];
        int baris = 0;
        for (Map.Entry<StatusItem, Integer> entry : jumlah.entrySet()) {
            data[baris][0] = entry.getKey().getLabel();
            data[baris][1] = entry.getValue();
            baris++;
        }
        return data;
    }

    private Object[][] dataKlaim(List<Klaim> daftarKlaim) {
        Map<StatusKlaim, Integer> jumlah = new EnumMap<>(StatusKlaim.class);
        for (StatusKlaim status : StatusKlaim.values()) {
            jumlah.put(status, 0);
        }
        for (Klaim klaim : daftarKlaim) {
            jumlah.merge(klaim.getStatus(), 1, Integer::sum);
        }

        Object[][] data = new Object[jumlah.size()][2];
        int baris = 0;
        for (Map.Entry<StatusKlaim, Integer> entry : jumlah.entrySet()) {
            data[baris][0] = entry.getKey().getLabel();
            data[baris][1] = entry.getValue();
            baris++;
        }
        return data;
    }

    private Object[][] dataLaporanTerbaru(List<Item> terbaru) {
        Object[][] data = new Object[terbaru.size()][6];
        for (int i = 0; i < terbaru.size(); i++) {
            Item item = terbaru.get(i);
            data[i][0] = item.getId();
            data[i][1] = item.getJenis() == JenisLaporan.HILANG ? "Hilang" : "Temuan";
            data[i][2] = item.getNama();
            data[i][3] = item.getStatus().getLabel();
            data[i][4] = item.getPelapor() == null ? "-" : item.getPelapor().getNama();
            data[i][5] = item.getPelapor() == null ? "-" : item.getPelapor().getLabelRole();
        }
        return data;
    }

    private RoundedPanel statCard(String judul, String nilai, String keterangan) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 4),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel lblJudul = new JLabel(judul.toUpperCase(Locale.ROOT));
        lblJudul.setFont(Fonts.sans(10.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_MUTED);

        JLabel lblNilai = new JLabel(nilai);
        lblNilai.setFont(Fonts.sans(26f, Font.BOLD));
        lblNilai.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(keterangan);
        lblKet.setFont(Fonts.sans(11f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_SECONDARY);

        card.add(lblJudul, BorderLayout.NORTH);
        card.add(lblNilai, BorderLayout.CENTER);
        card.add(lblKet, BorderLayout.SOUTH);
        return card;
    }

    private RoundedPanel buatTabel(String judul, String keterangan, String[] kolom, Object[][] data) {
        return buatTabel(judul, keterangan, kolom, data, null);
    }

    private RoundedPanel buatTabel(String judul, String keterangan, String[] kolom, Object[][] data,
                                   IntConsumer onRowActivated) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(Fonts.sans(14.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(keterangan);
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        headerPanel.add(lblJudul);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblKet);

        JTable tabel = new JTable(new DefaultTableModel(data, kolom) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        tabel.setFont(Fonts.sans(12f, Font.PLAIN));
        tabel.setRowHeight(34);
        tabel.setForeground(Theme.TEXT_PRIMARY);
        tabel.setBackground(Theme.INPUT_BACKGROUND);
        tabel.setGridColor(Theme.CARD_DIVIDER);
        tabel.setSelectionBackground(new Color(0xED, 0xE6, 0xDA));
        tabel.setSelectionForeground(Theme.TEXT_PRIMARY);
        tabel.setShowVerticalLines(false);
        tabel.setFillsViewportHeight(true);

        if (onRowActivated != null) {
            tabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tabel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int row = tabel.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        tabel.setRowSelectionInterval(row, row);
                        onRowActivated.accept(row);
                    }
                }
            });
        }

        JTableHeader header = tabel.getTableHeader();
        header.setFont(Fonts.sans(11.5f, Font.BOLD));
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBackground(Theme.CARD_BACKGROUND);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setPreferredSize(new Dimension(100, Math.max(90, Math.min(260, 42 + (data.length * 26)))));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.INPUT_BACKGROUND);

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel buatKartuHakAkses(AppSession appSession) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        String namaAdmin = appSession.isLoggedIn() ? appSession.getNama() : "Admin";
        JLabel lblJudul = new JLabel("Hak Akses Role Admin");
        lblJudul.setFont(Fonts.sans(14.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        StringBuilder isi = new StringBuilder("<html><body style='font-family:sans-serif;font-size:12px;color:#4A433C;'>");
        isi.append("Sesi aktif: <b>").append(escapeHtml(namaAdmin)).append("</b><br><br>");
        for (HakAkses hak : Role.ADMIN.getHakAkses()) {
            isi.append("&bull; ").append(escapeHtml(hak.getLabel())).append("<br>");
        }
        isi.append("</body></html>");

        JLabel lblIsi = new JLabel(isi.toString());

        JPanel panelJudul = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panelJudul.setOpaque(false);
        panelJudul.add(lblJudul);

        card.add(panelJudul, BorderLayout.NORTH);
        card.add(lblIsi, BorderLayout.CENTER);
        return card;
    }

    private String escapeHtml(String teks) {
        return teks.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JButton buatTombolSekunder(String teks) {
        JButton btn = new JButton(teks);
        btn.setFont(Fonts.sans(11.5f, Font.BOLD));
        btn.setForeground(Theme.TEXT_PRIMARY);
        btn.setBackground(Theme.INPUT_BACKGROUND);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
        return btn;
    }
}