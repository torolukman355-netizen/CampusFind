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
    private DefaultTableModel userTableModel;
    private JTable tabelPengguna;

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
        setBackground(Theme.PAGE_BACKGROUND);

        List<Item> items = itemService.findAll();
        List<Klaim> daftarKlaim = klaimRepository == null ? List.of() : klaimRepository.findAll();

        // 1. Sidebar Kiri
        add(buildSidebar(appSession), BorderLayout.WEST);

        // 2. Konten Utama (CardLayout)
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

        kartuPengguna = buatKartuPengguna();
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

        JPanel exportBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        exportBar.setOpaque(false);
        exportBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton btnEksporCsv = buatTombolUtama("Ekspor Statistik CSV");
        btnEksporCsv.addActionListener(e -> aksiEksporCsv(items, daftarKlaim));
        exportBar.add(btnEksporCsv);

        contentCardContainer.add(wrapSection("Statistik & Grafik Layanan",
                "Ringkasan metrik pelaporan, grafik tren, dan hak akses role Admin.",
                exportBar, statRow, chartRow, kartuHakAkses), "STATISTIK");
        contentCardContainer.add(wrapSection("Manajemen Pengguna",
                "Kelola akun Mahasiswa & Petugas, tambah petugas baru, dan atur status aktif.",
                kartuPengguna), "PENGGUNA");
        contentCardContainer.add(wrapSection("Laporan & Status Barang",
                "Data barang dipisahkan berdasarkan kategori Dilaporkan, Hilang, Ditemukan, dan Selesai.",
                laporanSectionPanel), "LAPORAN");
        contentCardContainer.add(wrapSection("Ringkasan Klaim",
                "Rekapitulasi status pengajuan dan verifikasi klaim mahasiswa.",
                kartuKlaim), "KLAIM");

        add(contentCardContainer, BorderLayout.CENTER);
        switchSection(initialSection != null && sidebarButtons.containsKey(initialSection)
                ? initialSection : "STATISTIK");
    }

    private JPanel buildSidebar(AppSession appSession) {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(Theme.TEXT_PRIMARY); // Deep Espresso #2A2420
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 20, 16));

        // Top: Brand + Admin Identity
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel brand = new JLabel("CampusFind.");
        brand.setFont(Fonts.sans(20f, Font.BOLD));
        brand.setForeground(Theme.PAGE_BACKGROUND);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(brand);

        top.add(Box.createVerticalStrut(4));
        JLabel badge = new JLabel("PANEL ADMINISTRATOR");
        badge.setFont(Fonts.trackedSans(10f, Font.BOLD, 0.10));
        badge.setForeground(new Color(0xC9, 0xBF, 0xB3));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(badge);

        String namaAdmin = (appSession != null && appSession.getNama() != null) ? appSession.getNama() : "Admin";
        top.add(Box.createVerticalStrut(14));
        JLabel adminLbl = new JLabel("👤  " + namaAdmin);
        adminLbl.setFont(Fonts.sans(12.5f, Font.BOLD));
        adminLbl.setForeground(new Color(0xF4, 0xEF, 0xE6));
        adminLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(adminLbl);

        top.add(Box.createVerticalStrut(18));

        // Menu Navigasi Samping
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);

        addSidebarNav(menuPanel, "STATISTIK", "📊  Statistik & Grafik");
        menuPanel.add(Box.createVerticalStrut(6));
        addSidebarNav(menuPanel, "PENGGUNA", "👥  Manajemen Pengguna");
        menuPanel.add(Box.createVerticalStrut(6));
        addSidebarNav(menuPanel, "LAPORAN", "📋  Laporan & Status");
        menuPanel.add(Box.createVerticalStrut(6));
        addSidebarNav(menuPanel, "KLAIM", "📦  Ringkasan Klaim");

        menuPanel.add(Box.createVerticalStrut(18));
        JPanel sep = new JPanel();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setPreferredSize(new Dimension(200, 1));
        sep.setBackground(new Color(0x4A, 0x43, 0x3C));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuPanel.add(sep);
        menuPanel.add(Box.createVerticalStrut(14));

        JButton btnGaleri = createSidebarActionButton("🌐  Galeri Publik", new Color(0xE9, 0xE7, 0xE4));
        btnGaleri.addActionListener(e -> {
            if (controller != null) controller.navigateToTemuan();
        });
        menuPanel.add(btnGaleri);

        JPanel topAndMenu = new JPanel(new BorderLayout());
        topAndMenu.setOpaque(false);
        topAndMenu.add(top, BorderLayout.NORTH);
        topAndMenu.add(menuPanel, BorderLayout.CENTER);
        sidebar.add(topAndMenu, BorderLayout.NORTH);

        // Bottom: Logout
        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setOpaque(false);

        JButton btnLogout = createSidebarActionButton("🚪  Keluar / Logout", new Color(0xFC, 0xA5, 0xA5));
        btnLogout.addActionListener(e -> {
            if (controller != null) controller.logout();
        });
        bottom.add(btnLogout);

        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addSidebarNav(JPanel container, String key, String label) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                boolean active = key.equals(activeSection);
                if (active || getModel().isRollover()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(active ? Theme.NUMBER_CIRCLE_BG : new Color(0x3E, 0x37, 0x31));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Fonts.sans(13f, Font.BOLD));
        btn.setForeground(Theme.PAGE_BACKGROUND);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchSection(key));

        sidebarButtons.put(key, btn);
        container.add(btn);
    }

    private JButton createSidebarActionButton(String label, Color textColor) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                if (getModel().isRollover()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0x3E, 0x37, 0x31));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Fonts.sans(12.5f, Font.BOLD));
        btn.setForeground(textColor);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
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
        body.setBackground(Theme.PAGE_BACKGROUND);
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

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionGroup.setOpaque(false);

        JButton btnDetail = buatTombolSekunder("Lihat Detail");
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
        btnTambah.addActionListener(e -> bukaDialogTambahBarang());

        actionGroup.add(btnDetail);
        actionGroup.add(btnEdit);
        actionGroup.add(btnHapus);
        actionGroup.add(btnTambah);

        topRow.add(headerPanel, BorderLayout.WEST);
        topRow.add(actionGroup, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setPreferredSize(new Dimension(100, Math.max(120, Math.min(320, 42 + (data.length * 34)))));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.INPUT_BACKGROUND);

        card.add(topRow, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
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

        BarChartPanel chartPanel = new BarChartPanel(data, barColor);
        chartPanel.setPreferredSize(new Dimension(360, 185));

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }

    /**
     * Komponen grafik batang kustom menggunakan Java Graphics2D (US-031).
     * Otomatis menyesuaikan lebar/tinggi saat jendela diubah ukurannya dan menampilkan
     * pesan kosong bila belum ada data.
     */
    private static class BarChartPanel extends JPanel {
        private final Map<String, Long> data;
        private final Color barColor;

        BarChartPanel(Map<String, Long> data, Color barColor) {
            this.data = data == null ? Map.of() : data;
            this.barColor = barColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            long maxVal = data.values().stream().mapToLong(Long::longValue).max().orElse(0L);
            if (data.isEmpty() || maxVal == 0L) {
                g2.setColor(Theme.TEXT_MUTED);
                g2.setFont(Fonts.sans(12f, Font.ITALIC));
                String emptyMsg = "Belum ada data laporan untuk ditampilkan";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(emptyMsg, (w - fm.stringWidth(emptyMsg)) / 2, h / 2);
                g2.dispose();
                return;
            }

            int padLeft = 34;
            int padRight = 14;
            int padTop = 22;
            int padBottom = 34;

            int plotW = Math.max(40, w - padLeft - padRight);
            int plotH = Math.max(40, h - padTop - padBottom);
            int baseLineY = padTop + plotH;

            // Garis bantu horizontal (grid)
            g2.setColor(Theme.CARD_DIVIDER);
            g2.drawLine(padLeft, baseLineY, padLeft + plotW, baseLineY);
            g2.drawLine(padLeft, padTop + plotH / 2, padLeft + plotW, padTop + plotH / 2);

            g2.setFont(Fonts.sans(10f, Font.PLAIN));
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString("0", 10, baseLineY + 3);
            g2.drawString(String.valueOf(maxVal), 10, padTop + 4);

            int count = data.size();
            int slotW = plotW / count;
            int barW = Math.max(16, Math.min(48, (int) (slotW * 0.52)));

            int idx = 0;
            for (Map.Entry<String, Long> entry : data.entrySet()) {
                long val = entry.getValue();
                int barH = (int) Math.round((val * 1.0 / maxVal) * (plotH - 6));
                int centerX = padLeft + (idx * slotW) + (slotW / 2);
                int barX = centerX - (barW / 2);
                int barY = baseLineY - barH;

                g2.setColor(barColor);
                g2.fillRoundRect(barX, barY, barW, Math.max(2, barH), 8, 8);

                // Nilai di atas batang
                String valStr = String.valueOf(val);
                g2.setFont(Fonts.sans(11f, Font.BOLD));
                g2.setColor(Theme.TEXT_PRIMARY);
                FontMetrics fmVal = g2.getFontMetrics();
                g2.drawString(valStr, centerX - (fmVal.stringWidth(valStr) / 2), barY - 5);

                // Label sumbu X
                String label = entry.getKey();
                g2.setFont(Fonts.sans(10.5f, Font.PLAIN));
                g2.setColor(Theme.TEXT_SECONDARY);
                FontMetrics fmLbl = g2.getFontMetrics();
                int maxLabelW = Math.max(24, slotW - 6);
                while (fmLbl.stringWidth(label) > maxLabelW && label.length() > 3) {
                    label = label.substring(0, label.length() - 2) + ".";
                }
                g2.drawString(label, centerX - (fmLbl.stringWidth(label) / 2), baseLineY + 17);

                idx++;
            }

            g2.dispose();
        }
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
            if ("MENUNGGU_VERIFIKASI".equals(status.name())) {
                continue;
            }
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

    private RoundedPanel buatKartuPengguna() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel("Kelola Pengguna & Akses Petugas");
        lblJudul.setFont(Fonts.sans(14.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel("Tambah petugas baru, ubah role, atau aktifkan/nonaktifkan akun pengguna (US-030)");
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        headerPanel.add(lblJudul);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblKet);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionGroup.setOpaque(false);

        JButton btnEditData = buatTombolSekunder("Edit Data");
        btnEditData.addActionListener(e -> aksiEditPengguna());

        JButton btnUbahRole = buatTombolSekunder("Ubah Role");
        btnUbahRole.addActionListener(e -> aksiUbahRolePengguna());

        JButton btnToggleAktif = buatTombolSekunder("Aktifkan / Nonaktifkan");
        btnToggleAktif.addActionListener(e -> aksiToggleAktifPengguna());

        JButton btnHapusAkun = buatTombolSekunder("Hapus Akun");
        btnHapusAkun.setForeground(new Color(0x99, 0x1B, 0x1B));
        btnHapusAkun.addActionListener(e -> aksiHapusPengguna());

        JButton btnTambahPetugas = new JButton("+ Beri Akses Petugas") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.BUTTON_DARK_HOVER : Theme.BUTTON_DARK_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnTambahPetugas.setFont(Fonts.sans(12f, Font.BOLD));
        btnTambahPetugas.setForeground(Color.WHITE);
        btnTambahPetugas.setOpaque(false);
        btnTambahPetugas.setContentAreaFilled(false);
        btnTambahPetugas.setBorderPainted(false);
        btnTambahPetugas.setFocusPainted(false);
        btnTambahPetugas.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTambahPetugas.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnTambahPetugas.addActionListener(e -> bukaDialogTambahPetugas());

        actionGroup.add(btnEditData);
        actionGroup.add(btnUbahRole);
        actionGroup.add(btnToggleAktif);
        actionGroup.add(btnHapusAkun);
        actionGroup.add(btnTambahPetugas);

        topRow.add(headerPanel, BorderLayout.CENTER);
        topRow.add(actionGroup, BorderLayout.EAST);

        String[] kolom = {"Identitas (NIM/NIP)", "Nama", "Email", "Role", "Status"};
        userTableModel = new DefaultTableModel(dataPengguna(), kolom) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        tabelPengguna = new JTable(userTableModel);
        tabelPengguna.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelPengguna.setFont(Fonts.sans(12f, Font.PLAIN));
        tabelPengguna.setRowHeight(34);
        tabelPengguna.setForeground(Theme.TEXT_PRIMARY);
        tabelPengguna.setBackground(Theme.INPUT_BACKGROUND);
        tabelPengguna.setGridColor(Theme.CARD_DIVIDER);
        tabelPengguna.setSelectionBackground(new Color(0xED, 0xE6, 0xDA));
        tabelPengguna.setSelectionForeground(Theme.TEXT_PRIMARY);
        tabelPengguna.setShowVerticalLines(false);
        tabelPengguna.setFillsViewportHeight(true);

        JTableHeader th = tabelPengguna.getTableHeader();
        th.setFont(Fonts.sans(11.5f, Font.BOLD));
        th.setForeground(Theme.TEXT_SECONDARY);
        th.setBackground(Theme.CARD_BACKGROUND);

        JScrollPane scroll = new JScrollPane(tabelPengguna);
        scroll.setPreferredSize(new Dimension(100, Math.max(90, Math.min(220, 42 + (userTableModel.getRowCount() * 26)))));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.INPUT_BACKGROUND);

        card.add(topRow, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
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

    private void refreshTabelPengguna() {
        userTableModel.setDataVector(dataPengguna(), new String[]{"Identitas (NIM/NIP)", "Nama", "Email", "Role", "Status"});
    }

    private void aksiToggleAktifPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));
        String statusSaatIni = String.valueOf(userTableModel.getValueAt(row, 4));
        boolean targetAktif = !"Aktif".equalsIgnoreCase(statusSaatIni);
        String aksiLabel = targetAktif ? "mengaktifkan" : "menonaktifkan";

        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin " + aksiLabel + " akun " + nama + " (" + id + ")?",
                "Konfirmasi Status Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().ubahStatusAktifUser(id, targetAktif);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Status akun " + nama + " berhasil diperbarui menjadi " + (targetAktif ? "Aktif" : "Nonaktif") + ".",
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Mengubah Status Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiUbahRolePengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));

        Role[] pilihan = Role.values();
        Role roleDipilih = (Role) JOptionPane.showInputDialog(
                this,
                "Pilih role baru untuk " + nama + " (" + id + "):",
                "Ubah Role Pengguna",
                JOptionPane.QUESTION_MESSAGE,
                null,
                pilihan,
                pilihan[0]
        );
        if (roleDipilih == null) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().ubahRoleUser(id, roleDipilih);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Role " + nama + " berhasil diubah menjadi " + roleDipilih.getLabel() + ".",
                    "Role Diperbarui",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Mengubah Role", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiEditPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String namaLama = String.valueOf(userTableModel.getValueAt(row, 1));
        String emailLama = String.valueOf(userTableModel.getValueAt(row, 2));

        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Edit Data Pengguna", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(400, 290);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Edit Pengguna (" + id + ")");
        title.setFont(Fonts.sans(15.5f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        JTextField txtNama = new JTextField(namaLama);
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtEmail = new JTextField(emailLama);
        txtEmail.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldDialog(content, "Nama Lengkap", txtNama);
        tambahFieldDialog(content, "Email", txtEmail);

        content.add(Box.createVerticalStrut(10));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = buatTombolSekunder("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = buatTombolUtama("Simpan Perubahan");
        btnSimpan.addActionListener(e -> {
            try {
                if (controller != null && controller.getAuthService() != null) {
                    controller.getAuthService().ubahDataUser(id, txtNama.getText().trim(), txtEmail.getText().trim());
                }
                refreshTabelPengguna();
                dialog.dispose();
                JOptionPane.showMessageDialog(this,
                        "Data pengguna " + id + " berhasil diperbarui.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Gagal Memperbarui Data", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void aksiHapusPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));

        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus akun " + nama + " (" + id + ")?\n"
                        + "Tindakan ini tidak dapat dibatalkan.",
                "Konfirmasi Hapus Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().hapusUser(id);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Akun " + nama + " (" + id + ") berhasil dihapus.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Menghapus Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Object[][] dataPengguna() {
        if (controller == null || controller.getUserRepository() == null) {
            return new Object[0][5];
        }
        List<User> users = controller.getUserRepository().findAll();
        Object[][] data = new Object[users.size()][5];
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            data[i][0] = u.getNomorIdentitas();
            data[i][1] = u.getNama();
            data[i][2] = u.getEmail();
            data[i][3] = u.getLabelRole();
            data[i][4] = u.isAktif() ? "Aktif" : "Nonaktif";
        }
        return data;
    }

    private void bukaDialogTambahPetugas() {
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Beri Akses Akun Petugas Baru", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(440, 460);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel title = new JLabel("Beri Akses Akun Petugas Baru");
        title.setFont(Fonts.sans(16f, Font.BOLD));
        title.setForeground(new Color(0x0F, 0x17, 0x2A));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("<html><body style='width: 340px; color: #64748B; font-size: 11px;'>"
                + "Petugas pos keamanan/satpam yang berwenang memverifikasi barang temuan dan serah terima. "
                + "Petugas mendapatkan akses resmi dari Admin.</body></html>");
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);

        content.add(Box.createVerticalStrut(16));

        JLabel lblNama = new JLabel("Nama Lengkap Petugas");
        lblNama.setFont(Fonts.sans(11.5f, Font.BOLD));
        lblNama.setForeground(new Color(0x33, 0x41, 0x55));
        lblNama.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lblNama);
        content.add(Box.createVerticalStrut(4));
        JTextField txtNama = new JTextField();
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(txtNama);

        content.add(Box.createVerticalStrut(10));

        JLabel lblNip = new JLabel("Nomor Induk Pegawai (NIP 18 Digit)");
        lblNip.setFont(Fonts.sans(11.5f, Font.BOLD));
        lblNip.setForeground(new Color(0x33, 0x41, 0x55));
        lblNip.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lblNip);
        content.add(Box.createVerticalStrut(4));
        JTextField txtNip = new JTextField();
        txtNip.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNip.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(txtNip);

        content.add(Box.createVerticalStrut(10));

        JLabel lblEmail = new JLabel("Email Dinas Petugas");
        lblEmail.setFont(Fonts.sans(11.5f, Font.BOLD));
        lblEmail.setForeground(new Color(0x33, 0x41, 0x55));
        lblEmail.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lblEmail);
        content.add(Box.createVerticalStrut(4));
        JTextField txtEmail = new JTextField();
        txtEmail.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtEmail.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(txtEmail);

        content.add(Box.createVerticalStrut(10));

        JLabel lblPass = new JLabel("Kata Sandi Akun (min. 6 karakter)");
        lblPass.setFont(Fonts.sans(11.5f, Font.BOLD));
        lblPass.setForeground(new Color(0x33, 0x41, 0x55));
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lblPass);
        content.add(Box.createVerticalStrut(4));
        JPasswordField txtPass = new JPasswordField();
        txtPass.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(txtPass);

        content.add(Box.createVerticalStrut(18));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = new JButton("Batal");
        btnBatal.setFont(Fonts.sans(12f, Font.PLAIN));
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = new JButton("Simpan & Beri Akses");
        btnSimpan.setFont(Fonts.sans(12f, Font.BOLD));
        btnSimpan.setForeground(Color.WHITE);
        btnSimpan.setBackground(new Color(0x4F, 0x46, 0xE5));
        btnSimpan.setOpaque(true);
        btnSimpan.setBorderPainted(false);
        btnSimpan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSimpan.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            String nip = txtNip.getText().trim();
            String email = txtEmail.getText().trim();
            String pass = new String(txtPass.getPassword());

            try {
                if (controller != null && controller.getAuthService() != null) {
                    controller.getAuthService().tambahPetugasOlehAdmin(nama, nip, email, pass);
                }
                refreshTabelPengguna();
                dialog.dispose();
                JOptionPane.showMessageDialog(this,
                        "Akun Petugas " + nama + " (NIP: " + nip + ") berhasil dibuat.\nPetugas sekarang dapat masuk ke sistem.",
                        "Akses Petugas Berhasil Diberikan",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog,
                        ex.getMessage(),
                        "Gagal Membuat Akun Petugas",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }
}