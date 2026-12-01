package com.campusfind.ui.pages;

import com.campusfind.exception.AksesDitolakException;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KandidatCocokItem;
import com.campusfind.model.Klaim;
import com.campusfind.model.NotificationType;
import com.campusfind.model.Petugas;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.repository.KlaimRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.service.QRCodeService;
import com.campusfind.service.ServicePolicy;
import com.campusfind.ui.components.ItemDetailDialog;
import com.campusfind.ui.components.ItemImages;
import com.campusfind.ui.components.PetugasDashboardPanel;
import com.campusfind.ui.components.VectorIcon;
import com.campusfind.ui.theme.Fonts;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * =============================================================================
 * CampusFind - Dashboard & Antrean Kerja Petugas (Executive Professional Edition)
 * =============================================================================
 */
public class PetugasPage extends JPanel {

    private static final Logger LOG = Logger.getLogger(PetugasPage.class.getName());

    // Palet Warna UI Warm Cream & Espresso
    private static final Color COLOR_PAGE_BG = new Color(251, 248, 242);     // Warm Cream #FBF8F2
    private static final Color COLOR_CARD_BG = new Color(255, 253, 249);     // Soft Ivory #FFFDF9
    private static final Color COLOR_CARD_BORDER = new Color(232, 225, 213); // Warm Border #E8E1D5
    private static final Color COLOR_PRIMARY = new Color(42, 36, 32);        // Deep Espresso #2A2420
    private static final Color COLOR_HEADER_DARK = new Color(42, 36, 32);    // Deep Espresso #2A2420
    private static final Color COLOR_ACCENT_BLUE = new Color(92, 75, 60);    // Warm Umber #5C4B3C
    private static final Color COLOR_ACCENT_AMBER = new Color(180, 83, 9);   // Warm Amber
    private static final Color COLOR_ACCENT_PURPLE = new Color(122, 92, 68); // Roasted Chestnut
    private static final Color COLOR_ACCENT_GREEN = new Color(22, 101, 52);  // Forest Olive Green
    private static final Color COLOR_ACCENT_RED = new Color(179, 64, 47);    // Terracotta Red #B3402F

    private final ItemService itemService;
    private final KlaimService klaimService;
    private final KlaimRepository klaimRepository;
    private final KandidatService kandidatService;
    private final PetugasService petugasService;
    private final QRCodeService qrCodeService;
    private final AppSession appSession;

    private final List<MatchPair> daftarKandidatCocok = new ArrayList<>();

    // KPI Counters
    private final JLabel lblCountVerifikasi = new JLabel("0");
    private final JLabel lblCountKlaim = new JLabel("0");
    private final JLabel lblCountMatching = new JLabel("0");
    private final JLabel lblCountSerahTerima = new JLabel("0");
    private final JLabel lblStatusWorker = new JLabel("Smart Matching: Siap");
    private final JProgressBar progressWorker = new JProgressBar();

    // Navigation & Tables
    private JPanel mainWorkspace;
    private JPanel queueArea;
    private JPanel contentCards;
    private PetugasDashboardPanel dashboardPanel;
    private JPanel rightDetailPanel;
    private JTextField txtGlobalSearch;
    private final List<SidebarNavItem> sidebarItems = new ArrayList<>();
    private int activeTabIndex = 0;
    private JTable tblVerifikasi, tblKlaim, tblMatching, tblInventaris, tblSerahTerima;
    private DefaultTableModel modelVerifikasi, modelKlaim, modelMatching, modelInventaris, modelSerahTerima;

    // Right Detail Panel
    private JTextArea txtDetailItem;
    private JLabel fotoPreview;
    private Item currentDetailItem;
    private JPanel actionButtonPanel;

    // Action Buttons
    private JButton btnTerimaLaporan, btnTolakLaporan;
    private JButton btnSetujuiKlaim, btnTolakKlaim;
    private JButton btnKonfirmasiCocok;
    private JButton btnUpdateLokasi, btnLihatSimpanQR;
    private JButton btnSerahTerima;

    public static class MatchPair {
        final Item hilang;
        final Item temuan;
        final int skor;

        public MatchPair(Item hilang, Item temuan, int skor) {
            this.hilang = hilang;
            this.temuan = temuan;
            this.skor = skor;
        }

        public Item getHilang() { return hilang; }
        public Item getTemuan() { return temuan; }
        public int getSkor() { return skor; }
    }

    public PetugasPage(ItemService itemService,
                       KlaimService klaimService,
                       KlaimRepository klaimRepository,
                       KandidatService kandidatService,
                       PetugasService petugasService,
                       QRCodeService qrCodeService,
                       AppSession appSession) {
        this.itemService = itemService;
        this.klaimService = klaimService;
        this.klaimRepository = klaimRepository;
        this.kandidatService = kandidatService;
        this.petugasService = petugasService;
        this.qrCodeService = qrCodeService;
        this.appSession = appSession;

        setLayout(new BorderLayout(0, 0));
        setBorder(null);
        setBackground(new Color(0xF7F8FC));

        if (this.petugasService != null) {
            this.petugasService.pastikanDataAwalLengkap(this.klaimRepository);
        }

        mainWorkspace = new JPanel(new BorderLayout(0, 0));
        mainWorkspace.setBackground(new Color(0xF7F8FC));

        queueArea = new JPanel(new BorderLayout(14, 0));
        queueArea.setOpaque(false);

        initHeaderAndKPI();
        initCenterTabs();
        initRightDetailPanel();

        mainWorkspace.add(queueArea, BorderLayout.CENTER);
        add(mainWorkspace, BorderLayout.CENTER);

        selectTab(0);
        refreshAllQueues();
    }

    private Petugas getCurrentPetugas() {
        if (appSession != null && appSession.isLoggedIn()) {
            return new Petugas(appSession.getNama(), appSession.getNomorIdentitas());
        }
        throw new AksesDitolakException("Sesi petugas tidak aktif. Silakan login terlebih dahulu.");
    }

    // =========================================================================
    // 1. Top Bar Modern (Search + Quick Actions + Petugas Profile)
    // =========================================================================
    private void initHeaderAndKPI() {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(Color.WHITE);
        topBar.setPreferredSize(new Dimension(0, 58));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(0xEAECEF)),
                new EmptyBorder(10, 22, 10, 22)
        ));

        // Search Box
        JPanel searchWrap = new JPanel(new BorderLayout(8, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xF8FAFC));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
                g2.setColor(new Color(0xE2E8F0));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 18, 18));
                g2.dispose();
            }
        };
        searchWrap.setOpaque(false);
        searchWrap.setPreferredSize(new Dimension(300, 36));
        searchWrap.setBorder(new EmptyBorder(0, 12, 0, 12));
        searchWrap.add(new JLabel(new VectorIcon(VectorIcon.Kind.SEARCH, 14, new Color(0x64748B))), BorderLayout.WEST);

        txtGlobalSearch = new JTextField();
        txtGlobalSearch.setBorder(null);
        txtGlobalSearch.setOpaque(false);
        txtGlobalSearch.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtGlobalSearch.setForeground(new Color(0x1E293B));
        txtGlobalSearch.setToolTipText("Cari laporan, nama barang, lokasi, atau pelapor...");
        txtGlobalSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyTableFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyTableFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyTableFilter(); }
        });
        searchWrap.add(txtGlobalSearch, BorderLayout.CENTER);

        JPanel leftBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftBar.setOpaque(false);
        leftBar.add(searchWrap);

        // Right Controls
        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);

        lblStatusWorker.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblStatusWorker.setForeground(new Color(0x64748B));

        progressWorker.setPreferredSize(new Dimension(72, 12));
        progressWorker.setVisible(false);

        JButton btnCariQR = createModernButton("Lacak QR", new Color(0xF1F5F9), new Color(0x1E293B));
        btnCariQR.setToolTipText("Lacak dan verifikasi barang fisik menggunakan QR Code unik");
        btnCariQR.addActionListener(e -> dialogLacakBarangQR());

        JButton btnRefresh = createModernButton("Segarkan", new Color(0xEEF2FF), new Color(0x4F46E5));
        btnRefresh.setToolTipText("Muat ulang seluruh antrean data");
        btnRefresh.addActionListener(e -> {
            refreshAllQueues();
            JOptionPane.showMessageDialog(this, "Seluruh antrean data berhasil disegarkan.", "Informasi", JOptionPane.INFORMATION_MESSAGE);
        });

        String namaP = (appSession != null && appSession.isLoggedIn()) ? appSession.getNama() : "Petugas";
        JLabel lblProfile = new JLabel(namaP);
        lblProfile.setFont(Fonts.sans(12.5f, Font.BOLD));
        lblProfile.setForeground(new Color(0x1E293B));
        lblProfile.setBorder(new EmptyBorder(0, 6, 0, 0));

        rightControls.add(lblStatusWorker);
        rightControls.add(progressWorker);
        rightControls.add(btnCariQR);
        rightControls.add(btnRefresh);
        rightControls.add(lblProfile);

        topBar.add(leftBar, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);
        mainWorkspace.add(topBar, BorderLayout.NORTH);
    }

    private JPanel createKpiCard(String title, JLabel countLabel, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(6, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(COLOR_CARD_BORDER, 1, true),
                BorderFactory.createCompoundBorder(
                        new MatteBorder(3, 0, 0, 0, accentColor),
                        new EmptyBorder(12, 14, 12, 14)
                )
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Fonts.sans(11f, Font.BOLD));
        lblTitle.setForeground(new Color(100, 116, 139));

        countLabel.setFont(Fonts.sans(26f, Font.BOLD));
        countLabel.setForeground(accentColor);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(Fonts.sans(11f, Font.PLAIN));
        lblSub.setForeground(new Color(148, 163, 184));

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(countLabel, BorderLayout.CENTER);
        card.add(lblSub, BorderLayout.SOUTH);
        return card;
    }

    // =========================================================================
    // 2. White Sidebar Navigation + Card Content
    // =========================================================================
    private void initCenterTabs() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Color.WHITE);
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(0xEAECEF)),
                new EmptyBorder(16, 14, 16, 14)
        ));

        // Brand Header
        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(LEFT_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JLabel brandIcon = new JLabel(new VectorIcon(VectorIcon.Kind.BADGE_CHECK, 22, new Color(0x4F46E5)));
        JLabel brandTitle = new JLabel("Panel Petugas");
        brandTitle.setFont(Fonts.sans(16f, Font.BOLD));
        brandTitle.setForeground(new Color(0x1E293B));
        brandRow.add(brandIcon);
        brandRow.add(brandTitle);

        sidebar.add(brandRow);
        sidebar.add(Box.createVerticalStrut(18));

        contentCards = new JPanel(new CardLayout());
        contentCards.setOpaque(false);

        dashboardPanel = new PetugasDashboardPanel(
                this::jalankanSmartMatchingSemua,
                () -> selectTab(1)
        );

        modelVerifikasi = createReadOnlyModel(new String[]{"ID", "Jenis", "Nama Barang", "Kategori", "Lokasi Kejadian", "Pelapor", "Status"});
        tblVerifikasi = createModernTable(modelVerifikasi);
        setupTableSelection(tblVerifikasi, "VERIFIKASI");

        modelKlaim = createReadOnlyModel(new String[]{"ID Klaim", "ID Barang", "Pengaju", "Ciri Khusus / Bukti", "Skor", "Status Klaim"});
        tblKlaim = createModernTable(modelKlaim);
        setupTableSelection(tblKlaim, "KLAIM");

        modelMatching = createReadOnlyModel(new String[]{"ID Hilang", "Nama Barang Hilang", "ID Temuan", "Nama Barang Temuan", "Skor Kecocokan (%)"});
        tblMatching = createModernTable(modelMatching);
        setupTableSelection(tblMatching, "MATCHING");

        modelInventaris = createReadOnlyModel(new String[]{"ID", "Jenis", "Nama Barang", "Status", "Lokasi Simpan Fisik", "Kode QR Unik"});
        tblInventaris = createModernTable(modelInventaris);
        setupTableSelection(tblInventaris, "INVENTARIS");

        modelSerahTerima = createReadOnlyModel(new String[]{"ID Barang", "Nama Barang", "Kategori", "Lokasi Simpan", "Status", "Proteksi Data"});
        tblSerahTerima = createModernTable(modelSerahTerima);
        setupTableSelection(tblSerahTerima, "SERAH_TERIMA");

        sidebarItems.clear();
        addSidebarSection(sidebar, 0, "Dashboard", VectorIcon.Kind.PACKAGE_CHECK, false, dashboardPanel);
        addSidebarSection(sidebar, 1, "Verifikasi Laporan", VectorIcon.Kind.FILE_TEXT, true, wrapQueueCard("1. Verifikasi Laporan Masuk", tblVerifikasi));
        addSidebarSection(sidebar, 2, "Antrean Klaim", VectorIcon.Kind.BADGE_CHECK, true, wrapQueueCard("2. Antrean Pemeriksaan Klaim", tblKlaim));
        addSidebarSection(sidebar, 3, "Rekomendasi Cocok", VectorIcon.Kind.LINK, true, wrapQueueCard("3. Rekomendasi Smart Matching", tblMatching));
        addSidebarSection(sidebar, 4, "Lokasi & QR Code", VectorIcon.Kind.MAP_PIN, false, wrapQueueCard("4. Lokasi Penyimpanan & QR Code", tblInventaris));
        addSidebarSection(sidebar, 5, "Serah Terima", VectorIcon.Kind.CHECK_CIRCLE, true, wrapQueueCard("5. Pencatatan Serah Terima", tblSerahTerima));

        sidebar.add(Box.createVerticalGlue());

        add(sidebar, BorderLayout.WEST);
        queueArea.add(contentCards, BorderLayout.CENTER);
    }

    private JPanel wrapQueueCard(String title, JTable table) {
        JPanel outer = new JPanel(new BorderLayout(0, 12));
        outer.setOpaque(false);
        outer.setBorder(new EmptyBorder(18, 22, 18, 8));

        JLabel lbl = new JLabel(title);
        lbl.setFont(Fonts.sans(18f, Font.BOLD));
        lbl.setForeground(new Color(0x1E293B));
        outer.add(lbl, BorderLayout.NORTH);
        outer.add(wrapTableInScrollPane(table), BorderLayout.CENTER);
        return outer;
    }

    private void addSidebarSection(JPanel sidebar, int index, String title, VectorIcon.Kind iconKind, boolean showBadge, Component content) {
        SidebarNavItem navItem = new SidebarNavItem(title, iconKind, showBadge);
        navItem.addActionListener(e -> selectTab(index));
        sidebarItems.add(navItem);
        sidebar.add(navItem);
        sidebar.add(Box.createVerticalStrut(4));
        contentCards.add(content, "TAB_" + index);
    }

    private void selectTab(int index) {
        if (contentCards == null || index < 0 || index >= sidebarItems.size()) {
            return;
        }
        activeTabIndex = index;
        CardLayout cl = (CardLayout) contentCards.getLayout();
        cl.show(contentCards, "TAB_" + index);
        for (int i = 0; i < sidebarItems.size(); i++) {
            sidebarItems.get(i).setActive(i == index);
        }
        if (rightDetailPanel != null) {
            rightDetailPanel.setVisible(index > 0);
        }
        applyTableFilter();
        clearDetailPanel();
    }

    private void updateSidebarCounts(int countVerif, int countKlaim, int countMatching, int countSerah) {
        if (sidebarItems.size() < 6) {
            return;
        }
        sidebarItems.get(1).setCount(countVerif);
        sidebarItems.get(2).setCount(countKlaim);
        sidebarItems.get(3).setCount(countMatching);
        sidebarItems.get(5).setCount(countSerah);
    }

    @SuppressWarnings("unchecked")
    private void applyTableFilter() {
        String q = txtGlobalSearch != null ? txtGlobalSearch.getText().trim() : "";
        JTable target = switch (activeTabIndex) {
            case 1 -> tblVerifikasi;
            case 2 -> tblKlaim;
            case 3 -> tblMatching;
            case 4 -> tblInventaris;
            case 5 -> tblSerahTerima;
            default -> null;
        };
        if (target == null) return;
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) target.getRowSorter();
        if (sorter == null) {
            sorter = new TableRowSorter<>((DefaultTableModel) target.getModel());
            target.setRowSorter(sorter);
        }
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
        }
    }

    private JScrollPane wrapTableInScrollPane(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(COLOR_CARD_BORDER, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setOpaque(true);
        scroll.setBackground(Color.WHITE);
        return scroll;
    }

    private JTable createModernTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(38);
        table.setFont(Fonts.sans(12f, Font.PLAIN));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(232, 225, 213));
        table.setSelectionBackground(new Color(237, 230, 218));
        table.setSelectionForeground(COLOR_PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.setFont(Fonts.sans(12f, Font.BOLD));
        header.setBackground(new Color(244, 239, 230));
        header.setForeground(COLOR_PRIMARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_CARD_BORDER));
        header.setReorderingAllowed(false);

        for (int i = 0; i < table.getColumnCount(); i++) {
            String colName = table.getColumnName(i).toLowerCase();
            if (colName.contains("status") || colName.contains("jenis") || colName.contains("proteksi")) {
                table.getColumnModel().getColumn(i).setCellRenderer(new BadgeCellRenderer());
            } else if (colName.contains("id") || colName.contains("skor") || colName.contains("qr")) {
                table.getColumnModel().getColumn(i).setCellRenderer(new ModernTextRenderer(SwingConstants.CENTER));
            } else {
                table.getColumnModel().getColumn(i).setCellRenderer(new ModernTextRenderer(SwingConstants.LEFT));
            }
        }

        return table;
    }

    private static class BadgeCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            String text = (value != null) ? value.toString() : "-";
            String upper = text.toUpperCase();

            Color bg = new Color(241, 245, 249);
            Color fg = new Color(71, 85, 105);

            if (upper.contains("DILAPORKAN") || upper.contains("DIAJUKAN")) {
                bg = new Color(254, 243, 199);
                fg = new Color(180, 83, 9);
            } else if (upper.contains("DIVERIFIKASI") || upper.contains("TERSEDIA") || upper.contains("DICARI")) {
                bg = new Color(239, 246, 255);
                fg = new Color(29, 78, 216);
            } else if (upper.contains("COCOK")) {
                bg = new Color(245, 243, 255);
                fg = new Color(109, 40, 217);
            } else if (upper.contains("DIKLAIM") || upper.contains("PROSES") || upper.contains("DISETUJUI")) {
                bg = new Color(255, 237, 213);
                fg = new Color(194, 65, 12);
            } else if (upper.contains("DIKEMBALIKAN") || upper.contains("DISERAHKAN") || upper.contains("TERKUNCI")) {
                bg = new Color(209, 250, 229);
                fg = new Color(4, 120, 87);
            } else if (upper.contains("TOLAK") || upper.contains("DITOLAK")) {
                bg = new Color(254, 226, 226);
                fg = new Color(185, 28, 28);
            } else if (upper.equals("TEMUAN")) {
                bg = new Color(209, 250, 229);
                fg = new Color(4, 120, 87);
            } else if (upper.equals("HILANG")) {
                bg = new Color(255, 228, 230);
                fg = new Color(225, 29, 72);
            }

            final Color badgeBg = bg;
            final Color badgeFg = fg;

            JPanel pillPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
            pillPanel.setOpaque(true);
            pillPanel.setBackground(isSelected ? new Color(237, 230, 218) : (row % 2 == 0 ? COLOR_CARD_BG : COLOR_PAGE_BG));

            JLabel badge = new JLabel(text, SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(badgeBg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setOpaque(false);
            badge.setFont(Fonts.sans(11f, Font.BOLD));
            badge.setForeground(badgeFg);
            badge.setBorder(new EmptyBorder(2, 9, 2, 9));

            pillPanel.add(badge);
            return pillPanel;
        }
    }

    private static class ModernTextRenderer extends DefaultTableCellRenderer {
        public ModernTextRenderer(int alignment) {
            setHorizontalAlignment(alignment);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setFont(Fonts.sans(12f, Font.PLAIN));

            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? COLOR_CARD_BG : COLOR_PAGE_BG);
                c.setForeground(COLOR_PRIMARY);
            } else {
                c.setBackground(new Color(237, 230, 218));
                c.setForeground(COLOR_PRIMARY);
            }
            return c;
        }
    }

    private DefaultTableModel createReadOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // =========================================================================
    // 3. Right Detail Panel & Action Bar
    // =========================================================================
    private void initRightDetailPanel() {
        JPanel rightPanel = new JPanel(new BorderLayout(10, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
        };
        rightPanel.setPreferredSize(new Dimension(410, 0));
        rightPanel.setOpaque(false);
        rightPanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(COLOR_CARD_BORDER, 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JPanel headerPanel = new JPanel(new BorderLayout(6, 0));
        headerPanel.setOpaque(false);

        JLabel lblDetailHeader = new JLabel("Rincian & Aksi Petugas");
        lblDetailHeader.setFont(Fonts.sans(14f, Font.BOLD));
        lblDetailHeader.setForeground(COLOR_HEADER_DARK);

        JButton btnDetailLengkap = createModernButton("Detail Lengkap →", new Color(241, 245, 249), COLOR_ACCENT_BLUE);
        btnDetailLengkap.setFont(Fonts.sans(11.5f, Font.BOLD));
        btnDetailLengkap.addActionListener(e -> {
            if (currentDetailItem != null) {
                ItemDetailDialog.show(PetugasPage.this, currentDetailItem);
            }
        });

        headerPanel.add(lblDetailHeader, BorderLayout.WEST);
        headerPanel.add(btnDetailLengkap, BorderLayout.EAST);

        fotoPreview = new JLabel("📷 Pilih barang untuk melihat foto", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(COLOR_CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        fotoPreview.setFont(Fonts.sans(12f, Font.PLAIN));
        fotoPreview.setForeground(new Color(148, 163, 184));
        fotoPreview.setOpaque(false);
        fotoPreview.setPreferredSize(new Dimension(350, 175));
        fotoPreview.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fotoPreview.setToolTipText("Klik untuk membuka detail lengkap");
        fotoPreview.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (currentDetailItem != null) {
                    ItemDetailDialog.show(PetugasPage.this, currentDetailItem);
                }
            }
        });

        txtDetailItem = new JTextArea();
        txtDetailItem.setEditable(false);
        txtDetailItem.setLineWrap(true);
        txtDetailItem.setWrapStyleWord(true);
        txtDetailItem.setFont(Fonts.sans(12f, Font.PLAIN));
        txtDetailItem.setBackground(new Color(248, 250, 252));
        txtDetailItem.setForeground(new Color(30, 41, 59));
        txtDetailItem.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);
        centerPanel.add(fotoPreview, BorderLayout.NORTH);
        JScrollPane scrollDetail = new JScrollPane(txtDetailItem);
        scrollDetail.setBorder(new LineBorder(COLOR_CARD_BORDER, 1));
        centerPanel.add(scrollDetail, BorderLayout.CENTER);

        actionButtonPanel = new JPanel(new GridLayout(2, 1, 8, 8));
        actionButtonPanel.setOpaque(false);

        btnTerimaLaporan = createModernButton("✔ Terima & Verifikasi Laporan", COLOR_ACCENT_GREEN, Color.WHITE);
        btnTerimaLaporan.addActionListener(e -> aksiTerimaLaporan());

        btnTolakLaporan = createModernButton("✖ Tolak Laporan", COLOR_ACCENT_RED, Color.WHITE);
        btnTolakLaporan.addActionListener(e -> aksiTolakLaporan());

        btnSetujuiKlaim = createModernButton("✔ Setujui Klaim", COLOR_ACCENT_BLUE, Color.WHITE);
        btnSetujuiKlaim.addActionListener(e -> aksiSetujuiKlaim());

        btnTolakKlaim = createModernButton("✖ Tolak Klaim", COLOR_ACCENT_RED, Color.WHITE);
        btnTolakKlaim.addActionListener(e -> aksiTolakKlaim());

        btnKonfirmasiCocok = createModernButton("★ Konfirmasi Pasangan Cocok", COLOR_ACCENT_PURPLE, Color.WHITE);
        btnKonfirmasiCocok.addActionListener(e -> aksiKonfirmasiCocok());

        btnUpdateLokasi = createModernButton("📦 Atur Lokasi Simpan Pos", COLOR_ACCENT_AMBER, Color.WHITE);
        btnUpdateLokasi.addActionListener(e -> aksiUpdateLokasiSimpan());

        btnLihatSimpanQR = createModernButton("🖨 Lihat / Cetak QR Code", new Color(14, 165, 233), Color.WHITE);
        btnLihatSimpanQR.addActionListener(e -> aksiLihatDanSimpanQR());

        btnSerahTerima = createModernButton("🤝 Selesaikan Serah Terima", COLOR_ACCENT_GREEN, Color.WHITE);
        btnSerahTerima.addActionListener(e -> aksiSerahTerimaBarang());

        rightPanel.add(headerPanel, BorderLayout.NORTH);
        rightPanel.add(centerPanel, BorderLayout.CENTER);
        rightPanel.add(actionButtonPanel, BorderLayout.SOUTH);

        JPanel eastWrap = new JPanel(new BorderLayout());
        eastWrap.setOpaque(false);
        eastWrap.setBorder(new EmptyBorder(18, 0, 18, 22));
        eastWrap.add(rightPanel, BorderLayout.CENTER);
        rightDetailPanel = eastWrap;
        rightDetailPanel.setVisible(activeTabIndex > 0);
        queueArea.add(rightDetailPanel, BorderLayout.EAST);
    }

    private JButton createModernButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(bg.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(bg.brighter());
                } else {
                    g2.setColor(bg);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Fonts.sans(12f, Font.BOLD));
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private void setupTableSelection(JTable table, String tipeTab) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() != -1) {
                tampilkanDetailBaris(table.getSelectedRow(), tipeTab);
            }
        });
    }

    // =========================================================================
    // 4. Integrasi Polimorfisme & Rincian Baris
    // =========================================================================
    private void tampilkanDetailBaris(int row, String tipeTab) {
        actionButtonPanel.removeAll();
        currentDetailItem = null;
        tampilkanFoto(null);

        if ("VERIFIKASI".equals(tipeTab)) {
            String id = (String) modelVerifikasi.getValueAt(row, 0);
            itemService.findById(id).ifPresent(item -> {
                currentDetailItem = item;
                tampilkanFoto(item);
                txtDetailItem.setText(formatDetailLengkap(item));
                actionButtonPanel.setLayout(new GridLayout(2, 1, 8, 8));
                actionButtonPanel.add(btnTerimaLaporan);
                actionButtonPanel.add(btnTolakLaporan);
            });
        } else if ("KLAIM".equals(tipeTab)) {
            String idKlaim = (String) modelKlaim.getValueAt(row, 0);
            klaimRepository.findById(idKlaim).ifPresent(klaim -> {
                Item item = itemService.findById(klaim.getItemId()).orElse(null);
                currentDetailItem = item;
                tampilkanFoto(item);
                String detailKlaim = "========================================\n" +
                        "  PEMERIKSAAN KLAIM MAHASISWA (US-020)\n" +
                        "========================================\n" +
                        "ID Klaim       : " + klaim.getId() + "\n" +
                        "Status Klaim   : " + klaim.getStatus().name() + "\n" +
                        "Skor Algoritma : " + klaim.getSkorKecocokan() + "% Kecocokan\n" +
                        "Pengaju Klaim  : " + klaim.getPengklaim().getNama() + " (" + klaim.getPengklaim().getNomorIdentitas() + ")\n" +
                        "Bukti Diajukan : " + klaim.getCiriKhusus() + "\n" +
                        "Lampiran File  : " + (klaim.getBuktiPath() != null ? klaim.getBuktiPath() : "(Tidak ada lampiran)") + "\n\n" +
                        (item != null ? formatDetailLengkap(item) : "Barang tidak ditemukan.");
                txtDetailItem.setText(detailKlaim);
                actionButtonPanel.setLayout(new GridLayout(2, 1, 8, 8));
                actionButtonPanel.add(btnSetujuiKlaim);
                actionButtonPanel.add(btnTolakKlaim);
            });
        } else if ("MATCHING".equals(tipeTab)) {
            if (row < daftarKandidatCocok.size()) {
                MatchPair match = daftarKandidatCocok.get(row);
                currentDetailItem = match.temuan;
                tampilkanFoto(match.temuan);
                String txt = "========================================\n" +
                        "  REKOMENDASI SMART MATCHING (US-015)\n" +
                        "========================================\n" +
                        "Skor Kemiripan : " + match.skor + "% (Ambang Batas >= " + ServicePolicy.MIN_SKOR_KANDIDAT + "%)\n\n" +
                        "--- LAPORAN HILANG ---\n" +
                        "ID Barang : " + match.hilang.getId() + "\n" +
                        "Nama      : " + match.hilang.getNama() + "\n" +
                        "Lokasi    : " + match.hilang.getLokasiKejadian() + "\n" +
                        "Pelapor   : " + (match.hilang.getPelapor() != null ? match.hilang.getPelapor().getNama() : "-") + "\n\n" +
                        "--- BARANG TEMUAN ---\n" +
                        "ID Barang : " + match.temuan.getId() + "\n" +
                        "Nama      : " + match.temuan.getNama() + "\n" +
                        "Lokasi    : " + match.temuan.getLokasiKejadian() + "\n" +
                        "Pos Simpan: " + petugasService.getLokasiSimpan(match.temuan) + "\n\n" +
                        "Aksi Petugas:\n" +
                        "Tekan 'Konfirmasi Status -> COCOK' untuk menetapkan kedua barang saling berpasangan resmi.";
                txtDetailItem.setText(txt);
                actionButtonPanel.setLayout(new GridLayout(1, 1, 8, 8));
                actionButtonPanel.add(btnKonfirmasiCocok);
            }
        } else if ("INVENTARIS".equals(tipeTab)) {
            String id = (String) modelInventaris.getValueAt(row, 0);
            itemService.findById(id).ifPresent(item -> {
                currentDetailItem = item;
                tampilkanFoto(item);
                txtDetailItem.setText(formatDetailLengkap(item));
                actionButtonPanel.setLayout(new GridLayout(2, 1, 8, 8));
                actionButtonPanel.add(btnUpdateLokasi);
                actionButtonPanel.add(btnLihatSimpanQR);
            });
        } else if ("SERAH_TERIMA".equals(tipeTab)) {
            String id = (String) modelSerahTerima.getValueAt(row, 0);
            itemService.findById(id).ifPresent(item -> {
                currentDetailItem = item;
                tampilkanFoto(item);
                txtDetailItem.setText(formatDetailLengkap(item));
                actionButtonPanel.setLayout(new GridLayout(1, 1, 8, 8));
                if (!petugasService.isTerkunci(item)) {
                    actionButtonPanel.add(btnSerahTerima);
                } else {
                    JLabel lblLocked = new JLabel("🔒 Data barang sudah dikembalikan & terkunci permanen.", SwingConstants.CENTER);
                    lblLocked.setFont(Fonts.sans(11.5f, Font.ITALIC));
                    lblLocked.setForeground(COLOR_ACCENT_GREEN);
                    actionButtonPanel.add(lblLocked);
                }
            });
        }

        actionButtonPanel.revalidate();
        actionButtonPanel.repaint();
    }

    private void tampilkanFoto(Item item) {
        BufferedImage foto = ItemImages.load(item);
        if (foto != null) {
            fotoPreview.setIcon(new ImageIcon(ItemImages.fit(foto, 350, 175)));
            fotoPreview.setText("");
        } else {
            fotoPreview.setIcon(null);
            fotoPreview.setText(item == null
                    ? "📷 Pilih barang pada tabel untuk melihat foto"
                    : "📷 Foto barang belum diunggah");
        }
    }

    private String formatDetailLengkap(Item item) {
        String polymorphicDetails = item.tampilkanDetail();
        String qrStr = petugasService.getKodeQR(item);
        String lokasiFisik = petugasService.getLokasiSimpan(item);
        String auditLogs = petugasService.getRiwayatLog(item.getId());

        return polymorphicDetails + "\n" +
                "Lokasi Simpan   : " + lokasiFisik + "\n" +
                "Kode QR Unik    : " + qrStr + "\n\n" +
                "--- RIWAYAT AUDIT STATUS OLEH PETUGAS (US-012) ---\n" +
                auditLogs;
    }

    // =========================================================================
    // 5. Eksekusi Aksi Petugas
    // =========================================================================

    private void aksiTerimaLaporan() {
        int row = tblVerifikasi.getSelectedRow();
        if (row == -1) return;

        String id = (String) modelVerifikasi.getValueAt(row, 0);
        try {
            Item item = itemService.findById(id).orElseThrow();
            petugasService.verifikasiLaporan(id, true, null, getCurrentPetugas());

            String msgQR = "";
            if (item.getJenis() == JenisLaporan.TEMUAN) {
                msgQR = "\nKode QR unik resmi (" + petugasService.getKodeQR(item) + ") otomatis dibuat.";
            }

            JOptionPane.showMessageDialog(this,
                    "Laporan '" + item.getNama() + "' (" + id + ") berhasil diverifikasi!" + msgQR +
                            "\nBarang kini aktif dalam sistem dan otomatis masuk ke proses Smart Matching.",
                    "Verifikasi Berhasil (US-011)", JOptionPane.INFORMATION_MESSAGE);

            refreshAllQueues();
            jalankanSmartMatchingBackground(item);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal Verifikasi: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiTolakLaporan() {
        int row = tblVerifikasi.getSelectedRow();
        if (row == -1) return;

        String alasan = JOptionPane.showInputDialog(this,
                "Masukkan alasan penolakan laporan (Wajib diisi & akan dikirim ke pelapor):",
                "Tolak Laporan Palsu / Tidak Valid (US-011)", JOptionPane.WARNING_MESSAGE);
        if (alasan == null) return;

        if (alasan.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Alasan penolakan wajib diisi secara tertulis!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = (String) modelVerifikasi.getValueAt(row, 0);
        try {
            petugasService.verifikasiLaporan(id, false, alasan.trim(), getCurrentPetugas());
            JOptionPane.showMessageDialog(this,
                    "Laporan ditolak secara resmi. Laporan ini tidak akan disertakan dalam pencocokan.",
                    "Laporan Ditolak", JOptionPane.INFORMATION_MESSAGE);
            refreshAllQueues();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void jalankanSmartMatchingBackground(Item itemBaru) {
        SwingWorker<List<MatchPair>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MatchPair> doInBackground() {
                SwingUtilities.invokeLater(() -> {
                    lblStatusWorker.setText("Smart Matching: Menganalisis...");
                    progressWorker.setIndeterminate(true);
                    progressWorker.setVisible(true);
                });

                List<MatchPair> temuanBaru = new ArrayList<>();
                if (kandidatService == null) return temuanBaru;

                try {
                    if (itemBaru.getJenis() == JenisLaporan.HILANG && itemBaru.getPelapor() != null) {
                        List<KandidatCocokItem> kandidat = kandidatService.cariKandidat(
                                itemBaru.getId(), itemBaru.getPelapor().getNomorIdentitas());
                        for (KandidatCocokItem k : kandidat) {
                            if (k.getSkor() >= ServicePolicy.MIN_SKOR_KANDIDAT) {
                                temuanBaru.add(new MatchPair(itemBaru, k.getItemTemuan(), k.getSkor()));
                            }
                        }
                    } else if (itemBaru.getJenis() == JenisLaporan.TEMUAN) {
                        for (Item hilang : itemService.findByJenis(JenisLaporan.HILANG)) {
                            if (hilang.getPelapor() != null && (hilang.getStatus() == StatusItem.DICARI || hilang.getStatus() == StatusItem.DIVERIFIKASI)) {
                                List<KandidatCocokItem> kandidat = kandidatService.cariKandidat(
                                        hilang.getId(), hilang.getPelapor().getNomorIdentitas());
                                for (KandidatCocokItem k : kandidat) {
                                    if (k.getItemTemuan().getId().equals(itemBaru.getId())
                                            && k.getSkor() >= ServicePolicy.MIN_SKOR_KANDIDAT) {
                                        temuanBaru.add(new MatchPair(hilang, itemBaru, k.getSkor()));
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "Gagal menjalankan Smart Matching latar belakang", ex);
                    SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(PetugasPage.this,
                                    "Gagal memproses Smart Matching: " + ex.getMessage(),
                                    "Peringatan Smart Matching", JOptionPane.WARNING_MESSAGE));
                }
                return temuanBaru;
            }

            @Override
            protected void done() {
                try {
                    List<MatchPair> hasil = get();
                    for (MatchPair mp : hasil) {
                        boolean ada = daftarKandidatCocok.stream()
                                .anyMatch(e -> e.hilang.getId().equals(mp.hilang.getId())
                                        && e.temuan.getId().equals(mp.temuan.getId()));
                        if (!ada) {
                            daftarKandidatCocok.add(mp);
                        }
                    }
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "Gagal memperbarui hasil Smart Matching", ex);
                } finally {
                    lblStatusWorker.setText("Smart Matching: Siap");
                    progressWorker.setIndeterminate(false);
                    progressWorker.setVisible(false);
                    refreshAllQueues();
                }
            }
        };
        worker.execute();
    }

    private void jalankanSmartMatchingSemua() {
        SwingWorker<List<MatchPair>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MatchPair> doInBackground() {
                SwingUtilities.invokeLater(() -> {
                    lblStatusWorker.setText("Smart Matching: Memindai semua...");
                    progressWorker.setIndeterminate(true);
                    progressWorker.setVisible(true);
                });

                List<MatchPair> list = new ArrayList<>();
                if (kandidatService == null) return list;

                for (Item hilang : itemService.findByJenis(JenisLaporan.HILANG)) {
                    if ((hilang.getStatus() == StatusItem.DICARI || hilang.getStatus() == StatusItem.DIVERIFIKASI)
                            && hilang.getPelapor() != null) {
                        try {
                            List<KandidatCocokItem> kandidat = kandidatService.cariKandidat(
                                    hilang.getId(), hilang.getPelapor().getNomorIdentitas());
                            for (KandidatCocokItem k : kandidat) {
                                if (k.getSkor() >= ServicePolicy.MIN_SKOR_KANDIDAT) {
                                    list.add(new MatchPair(hilang, k.getItemTemuan(), k.getSkor()));
                                }
                            }
                        } catch (Exception ex) {
                            LOG.log(Level.WARNING, "Gagal memindai kandidat untuk item " + hilang.getId(), ex);
                        }
                    }
                }
                return list;
            }

            @Override
            protected void done() {
                try {
                    daftarKandidatCocok.clear();
                    daftarKandidatCocok.addAll(get());
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "Gagal mengambil hasil pemindaian Smart Matching", ex);
                    JOptionPane.showMessageDialog(PetugasPage.this,
                            "Terjadi kendala saat memindai kandidat: " + ex.getMessage(),
                            "Peringatan", JOptionPane.WARNING_MESSAGE);
                } finally {
                    lblStatusWorker.setText("Smart Matching: Siap");
                    progressWorker.setIndeterminate(false);
                    progressWorker.setVisible(false);
                    refreshAllQueues();
                    selectTab(3);
                }
            }
        };
        worker.execute();
    }

    private void aksiSetujuiKlaim() {
        int row = tblKlaim.getSelectedRow();
        if (row == -1) return;

        String idKlaim = (String) modelKlaim.getValueAt(row, 0);
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Setujui klaim " + idKlaim + "?\n" +
                        "Status barang akan berubah menjadi DIKLAIM, notifikasi dikirim ke pemilik,\n" +
                        "dan klaim-klaim lain pada barang yang sama akan otomatis ditolak.",
                "Konfirmasi Persetujuan Klaim (US-020)", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) return;

        try {
            klaimService.setujui(idKlaim, getCurrentPetugas());
            JOptionPane.showMessageDialog(this,
                    "Klaim berhasil disetujui! Barang siap diambil pada Pos Satpam (Status: DIKLAIM).",
                    "Klaim Disetujui", JOptionPane.INFORMATION_MESSAGE);
            refreshAllQueues();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyetujui klaim: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiTolakKlaim() {
        int row = tblKlaim.getSelectedRow();
        if (row == -1) return;

        String alasan = JOptionPane.showInputDialog(this,
                "Masukkan alasan penolakan klaim (Wajib diisi, minimal 5 karakter):",
                "Tolak Klaim (US-020)", JOptionPane.WARNING_MESSAGE);
        if (alasan == null) return;

        if (alasan.trim().length() < 5) {
            JOptionPane.showMessageDialog(this, "Alasan penolakan tidak valid (minimal 5 karakter)!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String idKlaim = (String) modelKlaim.getValueAt(row, 0);
        try {
            klaimService.tolak(idKlaim, alasan.trim(), getCurrentPetugas());
            JOptionPane.showMessageDialog(this,
                    "Klaim telah ditolak dan status barang dikembalikan menjadi TERSEDIA untuk diklaim pemilik sah.",
                    "Klaim Ditolak", JOptionPane.INFORMATION_MESSAGE);
            refreshAllQueues();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menolak klaim: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiKonfirmasiCocok() {
        int row = tblMatching.getSelectedRow();
        if (row == -1 || row >= daftarKandidatCocok.size()) return;

        MatchPair match = daftarKandidatCocok.get(row);
        Petugas aktor = getCurrentPetugas();
        StatusItem statusHilangAwal = match.hilang.getStatus();

        try {
            petugasService.ubahStatusBarang(match.hilang.getId(), StatusItem.COCOK, aktor);
            try {
                petugasService.ubahStatusBarang(match.temuan.getId(), StatusItem.COCOK, aktor);
            } catch (Exception secondEx) {
                // Rollback status item pertama jika item kedua gagal diubah
                match.hilang.setStatus(statusHilangAwal);
                throw secondEx;
            }

            daftarKandidatCocok.remove(row);

            JOptionPane.showMessageDialog(this,
                    "Pasangan barang (" + match.hilang.getId() + " & " + match.temuan.getId() + ") berhasil dikonfirmasi!\n" +
                            "Status kedua barang kini resmi menjadi COCOK.",
                    "Konfirmasi Berhasil (US-015)", JOptionPane.INFORMATION_MESSAGE);
            refreshAllQueues();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal Konfirmasi: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiUpdateLokasiSimpan() {
        int row = tblInventaris.getSelectedRow();
        if (row == -1) return;

        String id = (String) modelInventaris.getValueAt(row, 0);
        Item item = itemService.findById(id).orElse(null);
        if (item == null) return;

        if (item.getJenis() != JenisLaporan.TEMUAN) {
            JOptionPane.showMessageDialog(this,
                    "Sistem Menolak: Lokasi penyimpanan fisik HANYA dapat diisi pada barang berjenis TEMUAN!\n" +
                            "(Barang Hilang berada di luar kepemilikan fisik pos).",
                    "Akses Ditolak (US-013)", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String currentLoc = petugasService.getLokasiSimpan(item);
        String lokasiBaru = JOptionPane.showInputDialog(this,
                "Masukkan lokasi penyimpanan fisik di Pos Satpam (contoh: 'Loker B-2 Ruang Satpam'):",
                "-".equals(currentLoc) ? "Loker B-2 Ruang Satpam" : currentLoc);
        if (lokasiBaru == null || lokasiBaru.trim().isEmpty()) return;

        try {
            petugasService.aturLokasiPenyimpanan(id, lokasiBaru.trim(), getCurrentPetugas());
            JOptionPane.showMessageDialog(this, "Lokasi penyimpanan fisik berhasil diperbarui menjadi: " + lokasiBaru.trim(),
                    "Lokasi Tersimpan (US-013)", JOptionPane.INFORMATION_MESSAGE);
            refreshAllQueues();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiLihatDanSimpanQR() {
        int row = tblInventaris.getSelectedRow();
        if (row == -1) return;

        String id = (String) modelInventaris.getValueAt(row, 0);
        Item item = itemService.findById(id).orElse(null);
        if (item == null) return;

        if (item.getJenis() != JenisLaporan.TEMUAN) {
            JOptionPane.showMessageDialog(this,
                    "QR Code unik hanya diterbitkan untuk barang berjenis TEMUAN yang diamankan pos.",
                    "QR Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String kodeQr = petugasService.getKodeQR(item);
        BufferedImage qrImage = qrCodeService.generateQRImage(kodeQr, 260, 260);

        JPanel panelQR = new JPanel(new BorderLayout(10, 10));
        panelQR.setBackground(Color.WHITE);
        panelQR.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblTitle = new JLabel("<html><center><b>KODE QR RESMI BARANG TEMUAN</b><br>" +
                "<font color='#2563EB'>" + kodeQr + "</font> (" + item.getNama() + ")<br>" +
                "<font color='#64748B'>Lokasi Simpan: " + petugasService.getLokasiSimpan(item) + "</font></center></html>", SwingConstants.CENTER);
        lblTitle.setFont(Fonts.sans(13f, Font.PLAIN));

        panelQR.add(lblTitle, BorderLayout.NORTH);
        panelQR.add(new JLabel(new ImageIcon(qrImage)), BorderLayout.CENTER);

        int pilihan = JOptionPane.showOptionDialog(this, panelQR,
                "Manajemen QR Code Barang (US-017)",
                JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new String[]{"💾 Simpan Gambar .PNG", "Tutup"}, "💾 Simpan Gambar .PNG");

        if (pilihan == JOptionPane.YES_OPTION) {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Simpan Gambar QR Code Barang (.PNG)");
            fileChooser.setSelectedFile(new File(kodeQr + ".png"));
            fileChooser.setFileFilter(new FileNameExtensionFilter("Gambar PNG (*.png)", "png"));

            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    File targetFile = fileChooser.getSelectedFile();
                    File saved = qrCodeService.saveQRToPng(kodeQr, targetFile, 350);
                    JOptionPane.showMessageDialog(this,
                            "File gambar QR Code berhasil disimpan ke:\n" + saved.getAbsolutePath() +
                                    "\nSilakan cetak dan tempelkan pada fisik barang temuan.",
                            "QR Tersimpan", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Gagal menyimpan file QR: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void dialogLacakBarangQR() {
        String[] opsi = {"⌨ Ketik Kode Unik QR", "📁 Buka File Gambar QR (.PNG/.JPG)"};
        int mode = JOptionPane.showOptionDialog(this,
                "Pilih metode pelacakan barang via QR Code:",
                "Pelacakan Barang via QR (US-018)",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opsi, opsi[0]);

        String kodeDicari = null;
        try {
            if (mode == 0) {
                kodeDicari = JOptionPane.showInputDialog(this,
                        "Masukkan Kode QR unik atau ID Barang (contoh: QR-T-101 atau T-101):",
                        "Lacak Barang via Kode QR", JOptionPane.QUESTION_MESSAGE);
            } else if (mode == 1) {
                JFileChooser chooser = new JFileChooser();
                chooser.setDialogTitle("Pilih File Gambar QR Code untuk Didekode");
                chooser.setFileFilter(new FileNameExtensionFilter("Berkas Gambar QR (*.png, *.jpg, *.jpeg)", "png", "jpg", "jpeg"));
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    kodeDicari = qrCodeService.decodeQRFromFile(chooser.getSelectedFile());
                }
            }

            if (kodeDicari == null || kodeDicari.trim().isEmpty()) return;

            Item ditemukan = petugasService.cariBarangByQR(kodeDicari.trim());
            JOptionPane.showMessageDialog(this,
                    formatDetailLengkap(ditemukan),
                    "Hasil Pelacakan Barang: " + kodeDicari,
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Pelacakan QR", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void aksiSerahTerimaBarang() {
        int row = tblSerahTerima.getSelectedRow();
        if (row == -1) return;

        String id = (String) modelSerahTerima.getValueAt(row, 0);
        Item item = itemService.findById(id).orElse(null);
        if (item == null) return;

        if (item.getStatus() != StatusItem.DIKLAIM) {
            JOptionPane.showMessageDialog(this,
                    "Serah terima hanya dapat dilakukan untuk barang berstatus DIKLAIM.\n" +
                            "Setujui klaim terlebih dahulu sebelum menyerahkan barang.",
                    "Status Belum Siap", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (petugasService.isTerkunci(item)) {
            JOptionPane.showMessageDialog(this, "Barang ini sudah diserahterimakan dan terkunci permanen!", "Data Terkunci", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JTextField txtPenerima = new JTextField();
        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JTextField txtPetugasSerah = new JTextField(getCurrentPetugas().getNama());
        txtPetugasSerah.setEditable(false);

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.setBorder(new EmptyBorder(10, 10, 10, 10));
        form.add(new JLabel("Nama Penerima / Pemilik Sah:"));
        form.add(txtPenerima);
        form.add(new JLabel("Tanggal Penyerahan (YYYY-MM-DD):"));
        form.add(txtTanggal);
        form.add(new JLabel("Petugas Pos yang Menyerahkan:"));
        form.add(txtPetugasSerah);
        form.add(new JLabel("Peringatan Sistem:"));
        form.add(new JLabel("<html><font color='#DC2626'><b>Status akan DIKEMBALIKAN & Data Terkunci</b></font></html>"));

        int res = JOptionPane.showConfirmDialog(this, form,
                "Formulir Berita Acara Serah Terima Barang (" + item.getId() + ")",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            String penerima = txtPenerima.getText();
            if (penerima == null || penerima.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama penerima barang wajib dicatat!", "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
                return;
            }

            LocalDate tanggalInput;
            try {
                tanggalInput = LocalDate.parse(txtTanggal.getText().trim());
                if (tanggalInput.isAfter(LocalDate.now())) {
                    JOptionPane.showMessageDialog(this, "Tanggal serah terima tidak boleh di masa depan!", "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            } catch (DateTimeParseException dtEx) {
                JOptionPane.showMessageDialog(this, "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: " + LocalDate.now() + ").", "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                petugasService.prosesSerahTerima(id, penerima.trim(), tanggalInput, getCurrentPetugas());
                JOptionPane.showMessageDialog(this,
                        "Serah terima berhasil dicatat!\n" +
                                "Status barang resmi menjadi DIKEMBALIKAN dan data dikunci secara permanen dari pengajuan klaim baru.",
                        "Serah Terima Berhasil (US-021)", JOptionPane.INFORMATION_MESSAGE);
                refreshAllQueues();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal Serah Terima: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // =========================================================================
    // 6. Refresh Seluruh Antrean & Sinkronisasi Real-Time
    // =========================================================================
    public void refreshAllQueues() {
        modelVerifikasi.setRowCount(0);
        modelKlaim.setRowCount(0);
        modelMatching.setRowCount(0);
        modelInventaris.setRowCount(0);
        modelSerahTerima.setRowCount(0);

        int countVerif = 0;
        int countKlaim = 0;
        int countSerah = 0;

        for (Item item : itemService.findAll()) {
            String pelaporNama = (item.getPelapor() != null) ? item.getPelapor().getNama() : "-";

            if (item.getStatus() == StatusItem.DILAPORKAN) {
                modelVerifikasi.addRow(new Object[]{
                        item.getId(),
                        item.getJenis().name(),
                        item.getNama(),
                        item.getKategori().getLabel(),
                        item.getLokasiKejadian(),
                        pelaporNama,
                        item.getStatus().name()
                });
                countVerif++;
            }

            modelInventaris.addRow(new Object[]{
                    item.getId(),
                    item.getJenis().name(),
                    item.getNama(),
                    item.getStatus().getLabel(),
                    petugasService.getLokasiSimpan(item),
                    petugasService.getKodeQR(item)
            });

            if (item.getStatus() == StatusItem.DALAM_PROSES_KLAIM
                    || item.getStatus() == StatusItem.DIKLAIM
                    || item.getStatus() == StatusItem.DIKEMBALIKAN
                    || item.getStatus() == StatusItem.DISERAHKAN) {
                boolean siapSerah = item.getStatus() == StatusItem.DIKLAIM;
                modelSerahTerima.addRow(new Object[]{
                        item.getId(),
                        item.getNama(),
                        item.getKategori().getLabel(),
                        petugasService.getLokasiSimpan(item),
                        item.getStatus().getLabel(),
                        petugasService.isTerkunci(item) ? "TERKUNCI 🔒" : "AKTIF"
                });
                if (siapSerah) countSerah++;
            }
        }

        if (klaimRepository != null) {
            for (Klaim k : klaimRepository.findAll()) {
                if (k.getStatus() == StatusKlaim.DIAJUKAN) {
                    modelKlaim.addRow(new Object[]{
                            k.getId(),
                            k.getItemId(),
                            k.getPengklaim().getNama(),
                            k.getCiriKhusus(),
                            k.getSkorKecocokan() + "%",
                            k.getStatus().name()
                    });
                    countKlaim++;
                }
            }
        }

        for (MatchPair m : daftarKandidatCocok) {
            modelMatching.addRow(new Object[]{
                    m.hilang.getId(),
                    m.hilang.getNama(),
                    m.temuan.getId(),
                    m.temuan.getNama(),
                    m.skor + "%"
            });
        }

        lblCountVerifikasi.setText(String.valueOf(countVerif));
        lblCountKlaim.setText(String.valueOf(countKlaim));
        lblCountMatching.setText(String.valueOf(daftarKandidatCocok.size()));
        lblCountSerahTerima.setText(String.valueOf(countSerah));

        updateSidebarCounts(countVerif, countKlaim, daftarKandidatCocok.size(), countSerah);
        if (dashboardPanel != null) {
            dashboardPanel.updateStats(itemService.findAll(), countVerif, countKlaim, daftarKandidatCocok.size(), countSerah);
        }

        clearDetailPanel();
    }

    private void clearDetailPanel() {
        currentDetailItem = null;
        if (fotoPreview == null || txtDetailItem == null || actionButtonPanel == null) {
            return;
        }
        tampilkanFoto(null);
        txtDetailItem.setText("Pilih salah satu baris pada antrean tabel di samping untuk melihat rincian barang dan melakukan aksi petugas.");
        actionButtonPanel.removeAll();
        actionButtonPanel.revalidate();
        actionButtonPanel.repaint();
    }

    private final class SidebarNavItem extends JButton {
        private final VectorIcon.Kind iconKind;
        private final boolean showBadge;
        private int count;
        private boolean active;
        private boolean hovered;

        SidebarNavItem(String title, VectorIcon.Kind iconKind, boolean showBadge) {
            super(title);
            this.iconKind = iconKind;
            this.showBadge = showBadge;
            setFont(Fonts.sans(12.5f, Font.BOLD));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(200, 40));
            setMinimumSize(new Dimension(200, 40));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        void setCount(int count) {
            this.count = count;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Color indigo = new Color(0x4F46E5);
            Color dark = new Color(0x334155);

            if (active) {
                g2.setColor(indigo);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
            } else if (hovered) {
                g2.setColor(new Color(0xF1F5F9));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
            }

            Color fg = active ? Color.WHITE : dark;
            if (iconKind != null) {
                VectorIcon icon = new VectorIcon(iconKind, 15, active ? Color.WHITE : new Color(0x64748B));
                icon.paintIcon(this, g2, 12, (h - 15) / 2);
            }

            g2.setFont(getFont());
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), 34, textY);

            if (showBadge) {
                String badgeText = String.valueOf(count);
                Font badgeFont = Fonts.sans(11f, Font.BOLD);
                g2.setFont(badgeFont);
                FontMetrics bfm = g2.getFontMetrics();
                int bw = Math.max(22, bfm.stringWidth(badgeText) + 12);
                int bh = 20;
                int bx = w - bw - 10;
                int by = (h - bh) / 2;

                g2.setColor(active ? new Color(255, 255, 255, 48) : new Color(0xEEF2FF));
                g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh));

                g2.setColor(active ? Color.WHITE : indigo);
                int btx = bx + (bw - bfm.stringWidth(badgeText)) / 2;
                int bty = by + (bh - bfm.getHeight()) / 2 + bfm.getAscent();
                g2.drawString(badgeText, btx, bty);
            }
            g2.dispose();
        }
    }
}