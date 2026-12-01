package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.StatusItem;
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
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * Panel ringkasan analitik Petugas bergaya modern (murni Java Swing + Graphics2D).
 */
public class PetugasDashboardPanel extends JPanel {

    private static final Color CANVAS_BG   = new Color(0xF7F8FC);
    private static final Color CARD_BG     = Color.WHITE;
    private static final Color CARD_BORDER = new Color(0xEAECEF);
    private static final Color TEXT_DARK   = new Color(0x1E293B);
    private static final Color TEXT_MUTED  = new Color(0x64748B);
    private static final Color INDIGO      = new Color(0x4F46E5);
    private static final Color SKY         = new Color(0x0EA5E9);
    private static final Color EMERALD     = new Color(0x10B981);
    private static final Color CORAL       = new Color(0xF43F5E);
    private static final Color BLUE        = new Color(0x3B82F6);

    private final JLabel valVerif = new JLabel("0");
    private final JLabel valKlaim = new JLabel("0");
    private final JLabel valMatch = new JLabel("0");
    private final JLabel valSerah = new JLabel("0");
    private final JLabel valTotal = new JLabel("0");

    private final JLabel valTemuan = new JLabel("0");
    private final JLabel valHilang = new JLabel("0");
    private final JLabel valDoneMain = new JLabel("0 Selesai");
    private final JLabel valDoneSub = new JLabel("0% tingkat penyelesaian laporan");

    private final HighlightChartPanel highlightChart = new HighlightChartPanel();
    private final MiniBarChartPanel miniBarChart = new MiniBarChartPanel();
    private final MiniLineChartPanel miniLineChart = new MiniLineChartPanel();
    private final DonutChartPanel donutChart = new DonutChartPanel();

    private DefaultTableModel recentModel;

    public PetugasDashboardPanel(Runnable onScanMatching, Runnable onOpenVerifikasi) {
        setLayout(new BorderLayout(0, 14));
        setBackground(CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        add(buildHeaderRow(onScanMatching, onOpenVerifikasi), BorderLayout.NORTH);
        add(buildBodyScroll(), BorderLayout.CENTER);
    }

    private JPanel buildHeaderRow(Runnable onScanMatching, Runnable onOpenVerifikasi) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel eyebrow = new JLabel("Dashboard Petugas");
        eyebrow.setFont(Fonts.sans(12f, Font.PLAIN));
        eyebrow.setForeground(TEXT_MUTED);

        JLabel title = new JLabel("Analytics & Antrean");
        title.setFont(Fonts.sans(22f, Font.BOLD));
        title.setForeground(TEXT_DARK);

        left.add(eyebrow);
        left.add(Box.createVerticalStrut(2));
        left.add(title);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);

        JButton btnQueue = createPillButton("Antrean Verifikasi", Color.WHITE, TEXT_DARK, CARD_BORDER);
        btnQueue.addActionListener(e -> {
            if (onOpenVerifikasi != null) onOpenVerifikasi.run();
        });

        JButton btnMatch = createPillButton("Pindai Matching", INDIGO, Color.WHITE, null);
        btnMatch.addActionListener(e -> {
            if (onScanMatching != null) onScanMatching.run();
        });

        right.add(btnQueue);
        right.add(btnMatch);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JScrollPane buildBodyScroll() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // 1. 5 KPI Cards
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        kpiGrid.setAlignmentX(LEFT_ALIGNMENT);

        kpiGrid.add(createKpiCard("Laporan Masuk", valVerif, "Menunggu verifikasi", INDIGO, new Color(0xEEF2FF), VectorIcon.Kind.FILE_TEXT));
        kpiGrid.add(createKpiCard("Antrean Klaim", valKlaim, "Perlu pemeriksaan", SKY, new Color(0xE0F2FE), VectorIcon.Kind.BADGE_CHECK));
        kpiGrid.add(createKpiCard("Kandidat Cocok", valMatch, "Siap dikonfirmasi", EMERALD, new Color(0xD1FAE5), VectorIcon.Kind.LINK));
        kpiGrid.add(createKpiCard("Siap Serah Terima", valSerah, "Klaim disetujui", CORAL, new Color(0xFFE4E6), VectorIcon.Kind.PACKAGE_CHECK));
        kpiGrid.add(createKpiCard("Total Barang", valTotal, "Semua laporan aktif", BLUE, new Color(0xDBEAFE), VectorIcon.Kind.SEARCH));

        content.add(kpiGrid);
        content.add(Box.createVerticalStrut(14));

        // 2. Middle Analytics Row (Highlight Left + Mini Charts & Donut Right)
        JPanel midRow = new JPanel(new GridBagLayout());
        midRow.setOpaque(false);
        midRow.setAlignmentX(LEFT_ALIGNMENT);
        midRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        // Left: Highlight Chart
        RoundedCardPanel highlightCard = new RoundedCardPanel(new BorderLayout(0, 8));
        highlightCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel hlHeader = new JPanel(new BorderLayout());
        hlHeader.setOpaque(false);
        JLabel hlTitle = new JLabel("Highlight Aktivitas");
        hlTitle.setFont(Fonts.sans(14f, Font.BOLD));
        hlTitle.setForeground(TEXT_DARK);

        JPanel hlLegend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        hlLegend.setOpaque(false);
        hlLegend.add(createLegendDot("Laporan", INDIGO));
        hlLegend.add(createLegendDot("Selesai", EMERALD));
        hlHeader.add(hlTitle, BorderLayout.WEST);
        hlHeader.add(hlLegend, BorderLayout.EAST);

        highlightCard.add(hlHeader, BorderLayout.NORTH);
        highlightCard.add(highlightChart, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 14);
        midRow.add(highlightCard, gbc);

        // Right: 2 Mini Cards + Donut Card
        JPanel rightCol = new JPanel(new BorderLayout(0, 12));
        rightCol.setOpaque(false);

        JPanel topMini = new JPanel(new GridLayout(1, 2, 12, 0));
        topMini.setOpaque(false);
        topMini.setPreferredSize(new Dimension(0, 128));

        RoundedCardPanel temuanCard = new RoundedCardPanel(new BorderLayout(0, 4));
        temuanCard.setBorder(new EmptyBorder(12, 14, 10, 14));
        JLabel lblT = new JLabel("Temuan");
        lblT.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblT.setForeground(TEXT_MUTED);
        valTemuan.setFont(Fonts.sans(18f, Font.BOLD));
        valTemuan.setForeground(TEXT_DARK);
        JPanel tHead = new JPanel();
        tHead.setLayout(new BoxLayout(tHead, BoxLayout.Y_AXIS));
        tHead.setOpaque(false);
        tHead.add(lblT);
        tHead.add(valTemuan);
        temuanCard.add(tHead, BorderLayout.NORTH);
        temuanCard.add(miniBarChart, BorderLayout.CENTER);

        RoundedCardPanel hilangCard = new RoundedCardPanel(new BorderLayout(0, 4));
        hilangCard.setBorder(new EmptyBorder(12, 14, 10, 14));
        JLabel lblH = new JLabel("Hilang");
        lblH.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblH.setForeground(TEXT_MUTED);
        valHilang.setFont(Fonts.sans(18f, Font.BOLD));
        valHilang.setForeground(TEXT_DARK);
        JPanel hHead = new JPanel();
        hHead.setLayout(new BoxLayout(hHead, BoxLayout.Y_AXIS));
        hHead.setOpaque(false);
        hHead.add(lblH);
        hHead.add(valHilang);
        hilangCard.add(hHead, BorderLayout.NORTH);
        hilangCard.add(miniLineChart, BorderLayout.CENTER);

        topMini.add(temuanCard);
        topMini.add(hilangCard);

        RoundedCardPanel donutCard = new RoundedCardPanel(new BorderLayout(12, 0));
        donutCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel donutLeft = new JPanel();
        donutLeft.setLayout(new BoxLayout(donutLeft, BoxLayout.Y_AXIS));
        donutLeft.setOpaque(false);
        JLabel dTitle = new JLabel("Penyelesaian");
        dTitle.setFont(Fonts.sans(14f, Font.BOLD));
        dTitle.setForeground(TEXT_DARK);
        JLabel dSub = new JLabel("Total Barang");
        dSub.setFont(Fonts.sans(11f, Font.PLAIN));
        dSub.setForeground(TEXT_MUTED);
        valDoneMain.setFont(Fonts.sans(20f, Font.BOLD));
        valDoneMain.setForeground(TEXT_DARK);
        valDoneSub.setFont(Fonts.sans(11f, Font.PLAIN));
        valDoneSub.setForeground(TEXT_MUTED);

        donutLeft.add(dTitle);
        donutLeft.add(Box.createVerticalStrut(4));
        donutLeft.add(dSub);
        donutLeft.add(Box.createVerticalStrut(4));
        donutLeft.add(valDoneMain);
        donutLeft.add(Box.createVerticalGlue());
        donutLeft.add(valDoneSub);

        donutCard.add(donutLeft, BorderLayout.CENTER);
        donutCard.add(donutChart, BorderLayout.EAST);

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

        JLabel tblTitle = new JLabel("Aktivitas Laporan Terbaru");
        tblTitle.setFont(Fonts.sans(14f, Font.BOLD));
        tblTitle.setForeground(TEXT_DARK);
        tableCard.add(tblTitle, BorderLayout.NORTH);

        recentModel = new DefaultTableModel(new String[]{"ID", "Nama Barang", "Jenis", "Lokasi", "Pelapor", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable table = new JTable(recentModel);
        table.setRowHeight(36);
        table.setFont(Fonts.sans(12f, Font.PLAIN));
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xF1F5F9));
        table.getTableHeader().setFont(Fonts.sans(12f, Font.BOLD));
        table.getTableHeader().setBackground(new Color(0xF8FAFC));
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusPillRenderer());

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xF1F5F9)));
        sp.getViewport().setBackground(Color.WHITE);
        sp.setPreferredSize(new Dimension(0, 200));
        tableCard.add(sp, BorderLayout.CENTER);

        content.add(tableCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        return mainScroll;
    }

    public void updateStats(List<Item> allItems, int countVerif, int countKlaim, int countMatch, int countSerah) {
        int total = allItems != null ? allItems.size() : 0;
        valVerif.setText(String.valueOf(countVerif));
        valKlaim.setText(String.valueOf(countKlaim));
        valMatch.setText(String.valueOf(countMatch));
        valSerah.setText(String.valueOf(countSerah));
        valTotal.setText(String.valueOf(total));

        int temuan = 0;
        int hilang = 0;
        int done = 0;

        int[] monthlyTotal = new int[6];
        int[] monthlyDone = new int[6];
        int currentMonth = java.time.LocalDate.now().getMonthValue();

        if (recentModel != null) {
            recentModel.setRowCount(0);
        }

        if (allItems != null) {
            for (int i = 0; i < allItems.size(); i++) {
                Item it = allItems.get(i);
                if (it.getJenis() == JenisLaporan.TEMUAN) {
                    temuan++;
                } else {
                    hilang++;
                }
                boolean isDone = it.getStatus() == StatusItem.DIKEMBALIKAN || it.getStatus() == StatusItem.DISERAHKAN;
                if (isDone) {
                    done++;
                }

                int m = it.getDibuatPada() != null ? it.getDibuatPada().getMonthValue() : currentMonth;
                int bucket = Math.floorMod(5 - Math.floorMod(currentMonth - m, 12), 6);
                monthlyTotal[bucket]++;
                if (isDone) {
                    monthlyDone[bucket]++;
                }

                if (recentModel != null && i < 6) {
                    String pelapor = it.getPelapor() != null ? it.getPelapor().getNama() : "-";
                    recentModel.addRow(new Object[]{
                            it.getId(),
                            it.getNama(),
                            it.getJenis().name(),
                            it.getLokasiKejadian(),
                            pelapor,
                            it.getStatus().getLabel()
                    });
                }
            }
        }

        valTemuan.setText(String.valueOf(temuan));
        valHilang.setText(String.valueOf(hilang));
        int pct = total == 0 ? 0 : (int) Math.round((done * 100.0) / total);
        valDoneMain.setText(done + " Selesai");
        valDoneSub.setText(pct + "% dari total " + total + " laporan");

        highlightChart.setData(monthlyTotal, monthlyDone);
        miniBarChart.setValues(new int[]{
                Math.max(1, temuan / 2),
                Math.max(1, temuan),
                Math.max(1, (temuan + hilang) / 2),
                Math.max(1, countVerif + 1),
                Math.max(1, done + 1)
        });
        miniLineChart.setValues(new int[]{
                Math.max(1, hilang / 2),
                Math.max(2, hilang),
                Math.max(1, countKlaim + 1),
                Math.max(2, countMatch + 2),
                Math.max(1, total)
        });
        donutChart.setPercent(pct);
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String sub, Color accent, Color softBg, VectorIcon.Kind iconKind) {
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

        valueLabel.setFont(Fonts.sans(20f, Font.BOLD));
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
        RoundedCardPanel(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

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

    private static final class HighlightChartPanel extends JComponent {
        private int[] primary = {2, 4, 3, 5, 4, 6};
        private int[] secondary = {1, 2, 2, 3, 3, 4};

        void setData(int[] primary, int[] secondary) {
            this.primary = primary;
            this.secondary = secondary;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int padL = 16, padR = 16, padT = 14, padB = 24;
            int cw = Math.max(40, w - padL - padR);
            int ch = Math.max(40, h - padT - padB);

            // Grid lines
            g2.setColor(new Color(0xF1F5F9));
            for (int i = 0; i <= 3; i++) {
                int gy = padT + (ch * i) / 3;
                g2.drawLine(padL, gy, padL + cw, gy);
            }

            int maxVal = 1;
            for (int v : primary) maxVal = Math.max(maxVal, v);
            for (int v : secondary) maxVal = Math.max(maxVal, v);

            drawSeries(g2, primary, maxVal, padL, padT, cw, ch, INDIGO, new Color(0x4F46E5, true));
            drawSeries(g2, secondary, maxVal, padL, padT, cw, ch, EMERALD, new Color(0x10B981, true));

            // Month labels
            g2.setFont(Fonts.sans(10.5f, Font.PLAIN));
            g2.setColor(TEXT_MUTED);
            Month cur = java.time.LocalDate.now().getMonth();
            Locale id = Locale.forLanguageTag("id-ID");
            for (int i = 0; i < 6; i++) {
                Month m = cur.minus(5 - i);
                String lbl = m.getDisplayName(TextStyle.SHORT, id);
                int x = padL + (cw * i) / 5;
                g2.drawString(lbl, Math.max(padL, x - 10), h - 6);
            }
            g2.dispose();
        }

        private static void drawSeries(Graphics2D g2, int[] vals, int maxVal, int x0, int y0, int cw, int ch, Color line, Color fillBase) {
            int n = vals.length;
            double[] xs = new double[n];
            double[] ys = new double[n];
            for (int i = 0; i < n; i++) {
                xs[i] = x0 + (cw * i) / (double) Math.max(1, n - 1);
                double ratio = vals[i] / (double) Math.max(1, maxVal);
                ys[i] = y0 + ch - (ratio * (ch - 8));
            }

            Path2D area = new Path2D.Double();
            area.moveTo(xs[0], y0 + ch);
            for (int i = 0; i < n; i++) {
                area.lineTo(xs[i], ys[i]);
            }
            area.lineTo(xs[n - 1], y0 + ch);
            area.closePath();

            g2.setPaint(new GradientPaint(0, y0, new Color(line.getRed(), line.getGreen(), line.getBlue(), 45),
                    0, y0 + ch, new Color(line.getRed(), line.getGreen(), line.getBlue(), 0)));
            g2.fill(area);

            Path2D stroke = new Path2D.Double();
            stroke.moveTo(xs[0], ys[0]);
            for (int i = 1; i < n; i++) {
                stroke.lineTo(xs[i], ys[i]);
            }
            g2.setColor(line);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(stroke);

            for (int i = 0; i < n; i++) {
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Double(xs[i] - 3.5, ys[i] - 3.5, 7, 7));
                g2.setColor(line);
                g2.fill(new Ellipse2D.Double(xs[i] - 2.2, ys[i] - 2.2, 4.4, 4.4));
            }
        }
    }

    private static final class MiniBarChartPanel extends JComponent {
        private int[] values = {2, 4, 3, 5, 4};

        void setValues(int[] values) {
            this.values = values;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int max = 1;
            for (int v : values) max = Math.max(max, v);

            int bw = 8;
            int step = Math.max(14, (w - 16) / values.length);
            for (int i = 0; i < values.length; i++) {
                int x = 8 + i * step;
                g2.setColor(new Color(0xEEF2FF));
                g2.fill(new RoundRectangle2D.Double(x, 6, bw, h - 12, bw, bw));

                int bh = Math.max(8, (int) Math.round(((h - 12) * values[i]) / (double) max));
                g2.setColor(INDIGO);
                g2.fill(new RoundRectangle2D.Double(x, h - 6 - bh, bw, bh, bw, bw));
            }
            g2.dispose();
        }
    }

    private static final class MiniLineChartPanel extends JComponent {
        private int[] values = {2, 3, 2, 5, 4};

        void setValues(int[] values) {
            this.values = values;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int max = 1;
            for (int v : values) max = Math.max(max, v);

            Path2D p = new Path2D.Double();
            double[] xs = new double[values.length];
            double[] ys = new double[values.length];
            for (int i = 0; i < values.length; i++) {
                xs[i] = 8 + ((w - 16) * i) / (double) Math.max(1, values.length - 1);
                ys[i] = (h - 10) - ((values[i] / (double) max) * (h - 20));
                if (i == 0) p.moveTo(xs[i], ys[i]);
                else p.lineTo(xs[i], ys[i]);
            }
            g2.setColor(INDIGO);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(p);
            for (int i = 0; i < values.length; i++) {
                g2.fill(new Ellipse2D.Double(xs[i] - 2.5, ys[i] - 2.5, 5, 5));
            }
            g2.dispose();
        }
    }

    private static final class DonutChartPanel extends JComponent {
        private int percent;

        DonutChartPanel() {
            setPreferredSize(new Dimension(92, 92));
        }

        void setPercent(int percent) {
            this.percent = Math.max(0, Math.min(100, percent));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = 76;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;

            g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xE2E8F0));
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
