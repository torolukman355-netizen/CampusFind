package com.campusfind.ui.pages.admin;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Klaim;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.ui.components.VectorIcon;
import com.campusfind.ui.theme.Fonts;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * Panel Analytics modern untuk AdminPage (murni Java Swing + Graphics2D).
 */
public class AdminAnalyticsPanel extends JPanel {

    private static final Color CANVAS_BG   = new Color(0xFBF8F2);
    private static final Color CARD_BG     = new Color(0xFFFDF9);
    private static final Color CARD_BORDER = new Color(0xE8E1D5);
    private static final Color TEXT_DARK   = new Color(0x2A2420);
    private static final Color TEXT_MUTED  = new Color(0x6B6158);
    private static final Color INDIGO      = new Color(0x2A2420);
    private static final Color SKY         = new Color(0x7A5C44);
    private static final Color EMERALD     = new Color(0x2F7D5B);
    private static final Color CORAL       = new Color(0xC0392B);
    private static final Color BLUE        = new Color(0x5C4B3C);

    /** Membuat instance AdminAnalyticsPanel. */
    public AdminAnalyticsPanel(
            List<Item> items,
            List<Klaim> klaims,
            long totalHilang,
            long totalTemuan,
            int persenKembali,
            String rataWaktu,
            Runnable onExportCsv,
            java.util.function.Consumer<Item> onItemClick
    ) {
        setLayout(new BorderLayout(0, 14));
        setBackground(CANVAS_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(buildHeader(onExportCsv), BorderLayout.NORTH);
        add(buildBody(items, klaims, totalHilang, totalTemuan, persenKembali, rataWaktu, onItemClick), BorderLayout.CENTER);
    }

    /** Membangun atau menyiapkan build header. */
    private JPanel buildHeader(Runnable onExportCsv) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel eyebrow = new JLabel("Dashboard Admin");
        eyebrow.setFont(Fonts.sans(12f, Font.PLAIN));
        eyebrow.setForeground(TEXT_MUTED);

        JLabel title = new JLabel("Analytics");
        title.setFont(Fonts.sans(22f, Font.BOLD));
        title.setForeground(TEXT_DARK);

        left.add(eyebrow);
        left.add(Box.createVerticalStrut(2));
        left.add(title);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);

        JButton btnPeriod = createPillButton("Semua Periode", Color.WHITE, TEXT_DARK, CARD_BORDER);
        btnPeriod.setEnabled(false);

        JButton btnExport = createPillButton("Ekspor CSV", INDIGO, Color.WHITE, null);
        btnExport.addActionListener(e -> {
            if (onExportCsv != null) onExportCsv.run();
        });

        right.add(btnPeriod);
        right.add(btnExport);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    /** Membangun atau menyiapkan build body. */
    private JScrollPane buildBody(
            List<Item> items,
            List<Klaim> klaims,
            long totalHilang,
            long totalTemuan,
            int persenKembali,
            String rataWaktu,
            java.util.function.Consumer<Item> onItemClick
    ) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // 1. 5 KPI Cards
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setAlignmentX(LEFT_ALIGNMENT);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));

        int totalItems = items != null ? items.size() : 0;
        kpiGrid.add(createKpiCard("Total Laporan", String.valueOf(totalItems), "Semua laporan", INDIGO, new Color(0xEFEAE1), VectorIcon.Kind.FILE_TEXT));
        kpiGrid.add(createKpiCard("Barang Hilang", String.valueOf(totalHilang), "Laporan hilang", CORAL, new Color(0xFDE8E8), VectorIcon.Kind.SEARCH));
        kpiGrid.add(createKpiCard("Barang Temuan", String.valueOf(totalTemuan), "Barang ditemukan", EMERALD, new Color(0xDDF2E3), VectorIcon.Kind.PACKAGE_CHECK));
        kpiGrid.add(createKpiCard("Pengembalian", persenKembali + "%", "Tingkat kembali", SKY, new Color(0xF4EFE6), VectorIcon.Kind.CHECK_CIRCLE));
        kpiGrid.add(createKpiCard("Rata-rata Waktu", rataWaktu, "Waktu proses", BLUE, new Color(0xEFEAE1), VectorIcon.Kind.CLOCK));

        content.add(kpiGrid);
        content.add(Box.createVerticalStrut(14));

        // 2. Middle Row: Highlight Area Chart + Right Mini Cards & Donut
        JPanel midRow = new JPanel(new GridBagLayout());
        midRow.setOpaque(false);
        midRow.setAlignmentX(LEFT_ALIGNMENT);
        midRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 440));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        int[] monthlyTotal = new int[6];
        int[] monthlyDone = new int[6];
        YearMonth bulanIni = YearMonth.now();
        long diluarRentang = 0;
        long elektronikCount = 0;
        long nonElektronikCount = 0;
        long doneCount = 0;

        if (items != null) {
            for (Item it : items) {
                if (it.getKategori() == KategoriBarang.ELEKTRONIK) elektronikCount++;
                else nonElektronikCount++;

                boolean isDone = it.getStatus() == StatusItem.DIKEMBALIKAN || it.getStatus() == StatusItem.DISERAHKAN;
                if (isDone) doneCount++;

                YearMonth bulan = it.getDibuatPada() != null ? YearMonth.from(it.getDibuatPada()) : bulanIni;
                long selisih = ChronoUnit.MONTHS.between(bulan, bulanIni);
                if (selisih < 0 || selisih > 5) {
                    diluarRentang++;
                    continue;
                }
                int bucket = 5 - (int) selisih;
                monthlyTotal[bucket]++;
                if (isDone) monthlyDone[bucket]++;
            }
        }

        long klaimApproved = klaims == null ? 0 : klaims.stream()
                .filter(k -> k.getStatus() == StatusKlaim.DISETUJUI)
                .count();
        int totalKlaim = klaims == null ? 0 : klaims.size();

        // Highlight Card
        RoundedCardPanel highlightCard = new RoundedCardPanel(new BorderLayout(0, 8));
        highlightCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel hlHeader = new JPanel(new BorderLayout());
        hlHeader.setOpaque(false);
        JLabel hlTitle = new JLabel("Highlight 6 Bulan Terakhir");
        hlTitle.setFont(Fonts.sans(14f, Font.BOLD));
        hlTitle.setForeground(TEXT_DARK);
        JPanel hlLegend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        hlLegend.setOpaque(false);
        hlLegend.add(createLegendDot("Laporan Masuk", INDIGO));
        hlLegend.add(createLegendDot("Dikembalikan", EMERALD));
        hlHeader.add(hlTitle, BorderLayout.WEST);
        hlHeader.add(hlLegend, BorderLayout.EAST);
        highlightCard.add(hlHeader, BorderLayout.NORTH);
        Locale indonesia = Locale.forLanguageTag("id-ID");
        List<String> labelBulan = IntStream.rangeClosed(0, 5)
                .mapToObj(i -> bulanIni.minusMonths(5 - i).getMonth().getDisplayName(TextStyle.SHORT, indonesia))
                .toList();
        highlightCard.add(new ClickableChart(ClickableChart.Jenis.GARIS, labelBulan, List.of(
                new ClickableChart.Deret("Laporan Masuk", monthlyTotal, INDIGO),
                new ClickableChart.Deret("Dikembalikan", monthlyDone, EMERALD))), BorderLayout.CENTER);
        if (diluarRentang > 0) {
            JLabel catatan = new JLabel(diluarRentang + " laporan lebih lama dari 6 bulan tidak ditampilkan di grafik ini.");
            catatan.setFont(Fonts.sans(10.5f, Font.PLAIN));
            catatan.setForeground(TEXT_MUTED);
            highlightCard.add(catatan, BorderLayout.SOUTH);
        }

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 14);
        midRow.add(highlightCard, gbc);

        // Right Column
        JPanel rightCol = new JPanel(new BorderLayout(0, 12));
        rightCol.setOpaque(false);

        JPanel topMini = new JPanel(new GridLayout(2, 1, 0, 12));
        topMini.setOpaque(false);
        topMini.setPreferredSize(new Dimension(0, 300));

        RoundedCardPanel katCard = new RoundedCardPanel(new BorderLayout(0, 4));
        katCard.setBorder(new EmptyBorder(12, 14, 10, 14));
        JLabel lblKat = new JLabel("Elektronik / Non");
        lblKat.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKat.setForeground(TEXT_MUTED);
        JLabel valKat = new JLabel(elektronikCount + " / " + nonElektronikCount);
        valKat.setFont(Fonts.sans(17f, Font.BOLD));
        valKat.setForeground(TEXT_DARK);
        JPanel kHead = new JPanel();
        kHead.setLayout(new BoxLayout(kHead, BoxLayout.Y_AXIS));
        kHead.setOpaque(false);
        kHead.add(lblKat);
        kHead.add(valKat);
        katCard.add(kHead, BorderLayout.NORTH);
        katCard.add(new ClickableChart(ClickableChart.Jenis.BATANG, List.of("Elektronik", "Non-Elektronik"), List.of(
                new ClickableChart.Deret("Laporan",
                        new int[]{(int) elektronikCount, (int) nonElektronikCount}, INDIGO))), BorderLayout.CENTER);

        RoundedCardPanel klaimCard = new RoundedCardPanel(new BorderLayout(0, 4));
        klaimCard.setBorder(new EmptyBorder(12, 14, 10, 14));
        JLabel lblK = new JLabel("Total Klaim");
        lblK.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblK.setForeground(TEXT_MUTED);
        JLabel valK = new JLabel(totalKlaim + " (" + klaimApproved + " disetujui)");
        valK.setFont(Fonts.sans(14.5f, Font.BOLD));
        valK.setForeground(TEXT_DARK);
        JPanel klHead = new JPanel();
        klHead.setLayout(new BoxLayout(klHead, BoxLayout.Y_AXIS));
        klHead.setOpaque(false);
        klHead.add(lblK);
        klHead.add(valK);
        klaimCard.add(klHead, BorderLayout.NORTH);
        StatusKlaim[] statusKlaim = StatusKlaim.values();
        int[] perStatus = new int[statusKlaim.length];
        if (klaims != null) {
            klaims.forEach(k -> perStatus[k.getStatus().ordinal()]++);
        }
        klaimCard.add(new ClickableChart(ClickableChart.Jenis.GARIS,
                Arrays.stream(statusKlaim).map(StatusKlaim::getLabel).toList(),
                List.of(new ClickableChart.Deret("Klaim", perStatus, INDIGO))), BorderLayout.CENTER);

        topMini.add(katCard);
        topMini.add(klaimCard);

        RoundedCardPanel donutCard = new RoundedCardPanel(new BorderLayout(12, 0));
        donutCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel dLeft = new JPanel();
        dLeft.setLayout(new BoxLayout(dLeft, BoxLayout.Y_AXIS));
        dLeft.setOpaque(false);
        JLabel dTitle = new JLabel("Pengembalian");
        dTitle.setFont(Fonts.sans(14f, Font.BOLD));
        dTitle.setForeground(TEXT_DARK);
        JLabel dSub = new JLabel("Total Selesai");
        dSub.setFont(Fonts.sans(11f, Font.PLAIN));
        dSub.setForeground(TEXT_MUTED);
        JLabel dVal = new JLabel(doneCount + " Barang");
        dVal.setFont(Fonts.sans(20f, Font.BOLD));
        dVal.setForeground(TEXT_DARK);
        JLabel dFoot = new JLabel(persenKembali + "% dari " + totalItems + " laporan");
        dFoot.setFont(Fonts.sans(11f, Font.PLAIN));
        dFoot.setForeground(TEXT_MUTED);

        dLeft.add(dTitle);
        dLeft.add(Box.createVerticalStrut(4));
        dLeft.add(dSub);
        dLeft.add(Box.createVerticalStrut(4));
        dLeft.add(dVal);
        dLeft.add(Box.createVerticalGlue());
        dLeft.add(dFoot);

        donutCard.add(dLeft, BorderLayout.CENTER);
        donutCard.add(new DonutChartPanel(persenKembali), BorderLayout.EAST);

        rightCol.add(topMini, BorderLayout.NORTH);
        rightCol.add(donutCard, BorderLayout.CENTER);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        midRow.add(rightCol, gbc);

        content.add(midRow);
        content.add(Box.createVerticalStrut(14));

        // 3. Recent Items Table
        RoundedCardPanel tableCard = new RoundedCardPanel(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        tableCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel tblTitle = new JLabel("Laporan Terbaru (Klik baris untuk detail)");
        tblTitle.setFont(Fonts.sans(14f, Font.BOLD));
        tblTitle.setForeground(TEXT_DARK);
        tableCard.add(tblTitle, BorderLayout.NORTH);

        List<Item> sorted = items == null ? List.of() : items.stream()
                .sorted(Comparator.comparing(Item::getDibuatPada).reversed())
                .limit(8)
                .toList();

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Nama Barang", "Pelapor", "Kategori", "Lokasi", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        for (Item it : sorted) {
            String pelapor = it.getPelapor() != null ? it.getPelapor().getNama() : "-";
            model.addRow(new Object[]{
                    it.getId(),
                    it.getNama(),
                    pelapor,
                    it.getKategori().getLabel(),
                    it.getLokasiKejadian(),
                    it.getStatus().getLabel()
            });
        }

        JTable table = new JTable(model);
        table.setRowHeight(36);
        table.setFont(Fonts.sans(12f, Font.PLAIN));
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xE8E1D5));
        table.getTableHeader().setFont(Fonts.sans(12f, Font.BOLD));
        table.getTableHeader().setBackground(new Color(0xF4EFE6));
        table.getTableHeader().setForeground(TEXT_DARK);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusPillRenderer());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int r = table.getSelectedRow();
                if (r >= 0 && r < sorted.size() && onItemClick != null) {
                    onItemClick.accept(sorted.get(r));
                }
            }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xF1F5F9)));
        sp.getViewport().setBackground(Color.WHITE);
        sp.setPreferredSize(new Dimension(0, 220));
        tableCard.add(sp, BorderLayout.CENTER);

        content.add(tableCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        return mainScroll;
    }

    /** Membangun atau menyiapkan create kpi card. */
    private JPanel createKpiCard(String title, String value, String sub, Color accent, Color softBg, VectorIcon.Kind iconKind) {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(10, 6));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);

        JComponent iconCircle = new JComponent() {
            private final VectorIcon icon = new VectorIcon(iconKind, 16, accent);

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(36, 36);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(softBg);
                g2.fill(new Ellipse2D.Double(0, 0, 36, 36));
                icon.paintIcon(this, g2, 10, 10);
                g2.dispose();
            }
        };

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(Fonts.sans(11f, Font.PLAIN));
        lblTitle.setForeground(TEXT_MUTED);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(Fonts.sans(19f, Font.BOLD));
        valueLabel.setForeground(TEXT_DARK);

        textCol.add(lblTitle);
        textCol.add(valueLabel);

        top.add(iconCircle, BorderLayout.WEST);
        top.add(textCol, BorderLayout.CENTER);

        JLabel badge = new JLabel(sub);
        badge.setFont(Fonts.sans(10.5f, Font.BOLD));
        badge.setForeground(accent);

        card.add(top, BorderLayout.CENTER);
        card.add(badge, BorderLayout.SOUTH);
        return card;
    }

    /** Membangun atau menyiapkan create legend dot. */
    private static JPanel createLegendDot(String label, Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        p.setOpaque(false);
        JComponent dot = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(8, 8);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, 8, 8);
                g2.dispose();
            }
        };
        JLabel lbl = new JLabel(label);
        lbl.setFont(Fonts.sans(11f, Font.PLAIN));
        lbl.setForeground(TEXT_MUTED);
        p.add(dot);
        p.add(lbl);
        return p;
    }

    /** Membangun atau menyiapkan create pill button. */
    private static JButton createPillButton(String text, Color bg, Color fg, Color border) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
                if (border != null) {
                    g2.setColor(border);
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 16, 16));
                }
                g2.setFont(getFont());
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        btn.setFont(Fonts.sans(12f, Font.BOLD));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 24, 34));
        return btn;
    }

    private static final class RoundedCardPanel extends JPanel {
        /** Membuat instance RoundedCardPanel. */
        RoundedCardPanel(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARD_BG);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
            g2.setColor(CARD_BORDER);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 14, 14));
            g2.dispose();
        }
    }

    private static final class DonutChartPanel extends JComponent {
        private final int percent;

        /** Membuat instance DonutChartPanel. */
        DonutChartPanel(int percent) {
            this.percent = Math.max(0, Math.min(100, percent));
            setPreferredSize(new Dimension(92, 92));
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = 76;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xE8E1D5));
            g2.draw(new Arc2D.Double(x, y, size, size, 0, 360, Arc2D.OPEN));
            double angle = -(percent * 360.0) / 100.0;
            g2.setColor(INDIGO);
            g2.draw(new Arc2D.Double(x, y, size, size, 90, angle, Arc2D.OPEN));
            g2.setFont(Fonts.sans(14f, Font.BOLD));
            g2.setColor(TEXT_DARK);
            String txt = percent + "%";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, (getWidth() - fm.stringWidth(txt)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private static final class StatusPillRenderer extends DefaultTableCellRenderer {
        /** Menyiapkan komponen tampilan sel pada tabel. */
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(Fonts.sans(11f, Font.BOLD));
            String s = value != null ? value.toString() : "";
            if (s.equalsIgnoreCase("Dikembalikan") || s.equalsIgnoreCase("Diserahkan")) {
                lbl.setForeground(new Color(0x166534));
                lbl.setBackground(new Color(0xDCFCE7));
            } else if (s.equalsIgnoreCase("Cocok")) {
                lbl.setForeground(new Color(0x3730A3));
                lbl.setBackground(new Color(0xE0E7FF));
            } else {
                lbl.setForeground(new Color(0x334155));
                lbl.setBackground(new Color(0xF1F5F9));
            }
            lbl.setOpaque(true);
            return lbl;
        }
    }
}
