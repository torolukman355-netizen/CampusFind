package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.StatusItem;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * ItemCard v3 (280 x 540 px) murni Java Swing + Graphics2D.
 * Seluruh blok dikunci tingginya agar tata letak deterministik antar kartu.
 */
public class ItemCard extends JPanel {

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", ID_LOCALE);

    private static final Color[] AVATAR_COLORS = {
            new Color(0x3730A3),
            new Color(0x2F7D5B),
            new Color(0xC0392B),
            new Color(0x0B5A8C),
            new Color(0x8C5E3C),
            new Color(0x6B4C9A)
    };

    private final Item item;
    private final String posName;
    private final String matchPartnerTitle;
    private final Integer matchScorePct;
    private final Consumer<Item> onClaimAction;
    private final Consumer<Item> onSightingAction;
    private Consumer<Item> onDetailAction;

    private boolean hovered;
    private boolean focused;
    private boolean saved;

    /** Membuat instance ItemCard. */
    public ItemCard(
            Item item,
            String posName,
            Consumer<Item> onClaimAction,
            Consumer<Item> onSightingAction
    ) {
        this(item, posName, null, null, onClaimAction, onSightingAction);
    }

    /** Membuat instance ItemCard. */
    public ItemCard(
            Item item,
            String posName,
            String matchPartnerTitle,
            Integer matchScorePct,
            Consumer<Item> onClaimAction,
            Consumer<Item> onSightingAction
    ) {
        this.item = item;
        this.posName = posName;
        this.matchPartnerTitle = matchPartnerTitle;
        this.matchScorePct = matchScorePct;
        this.onClaimAction = onClaimAction;
        this.onSightingAction = onSightingAction;

        setLayout(new BorderLayout(0, 0));
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Dimension fixed = new Dimension(CardTokens.CARD_W, CardTokens.CARD_H);
        setPreferredSize(fixed);
        setMinimumSize(fixed);
        setMaximumSize(fixed);

        add(new CoverPanel(item), BorderLayout.NORTH);
        add(buildBodyPanel(), BorderLayout.CENTER);

        initInteractions();
    }

    /** Mengatur on detail action. */
    public void setOnDetailAction(Consumer<Item> onDetailAction) {
        this.onDetailAction = onDetailAction;
    }

    /** Membangun atau menyiapkan build body panel. */
    private JPanel buildBodyPanel() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(12, CardTokens.PAD, 12, CardTokens.PAD));

        int innerW = CardTokens.CARD_W - (CardTokens.PAD * 2);

        // 1. Judul (24 px, 1 baris + ellipsis)
        String rawTitle = item != null && item.getNama() != null && !item.getNama().isBlank()
                ? item.getNama().trim()
                : "Barang Tanpa Nama";
        TitleLabel titleComp = new TitleLabel(rawTitle, innerW);
        titleComp.setToolTipText(rawTitle);
        body.add(lockHeight(left(titleComp), 24));
        body.add(Box.createVerticalStrut(4));

        // 2. Deskripsi (36 px, selalu mencadangkan 2 baris)
        String rawDesc = item != null && item.getDeskripsi() != null && !item.getDeskripsi().isBlank()
                ? item.getDeskripsi().trim().replaceAll("\\s+", " ")
                : "Belum ada deskripsi tambahan.";
        DescriptionBlock descComp = new DescriptionBlock(rawDesc, innerW);
        descComp.setToolTipText(rawDesc);
        body.add(lockHeight(left(descComp), 36));
        body.add(Box.createVerticalStrut(8));

        // 3. Divider (1 px)
        body.add(lockHeight(left(divider()), 1));
        body.add(Box.createVerticalStrut(8));

        // 4. Meta: Lokasi & Tanggal (44 px = 2 x 22 px)
        JPanel metaPanel = new JPanel();
        metaPanel.setLayout(new BoxLayout(metaPanel, BoxLayout.Y_AXIS));
        metaPanel.setOpaque(false);
        metaPanel.add(lockHeight(left(buildMetaRow(
                VectorIcon.Kind.MAP_PIN,
                resolveLokasiText(),
                innerW
        )), 22));
        metaPanel.add(lockHeight(left(buildMetaRow(
                VectorIcon.Kind.CLOCK,
                resolveTanggalText(),
                innerW
        )), 22));
        body.add(lockHeight(left(metaPanel), 44));
        body.add(Box.createVerticalStrut(8));

        // 5. Pelapor (40 px)
        body.add(lockHeight(left(buildReporterRow(innerW)), 40));
        body.add(Box.createVerticalStrut(8));

        // 6. Strip Cocok (slot tetap 36 px agar tombol selalu sejajar)
        body.add(lockHeight(left(buildMatchStripSlot(innerW)), 36));

        // Dorong blok aksi ke dasar kartu
        body.add(Box.createVerticalGlue());

        // 7. Tombol Aksi Utama (40 px)
        RoundedButton primaryBtn = buildPrimaryButton();
        body.add(lockHeight(left(primaryBtn), 40));

        return body;
    }

    /** Membangun atau menyiapkan build meta row. */
    private JPanel buildMetaRow(VectorIcon.Kind iconKind, String text, int maxW) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);

        JLabel iconLbl = new JLabel(new VectorIcon(iconKind, 14, CardTokens.TEXT_SECONDARY));
        iconLbl.setPreferredSize(new Dimension(16, 22));
        row.add(iconLbl, BorderLayout.WEST);

        EllipsizedLabel textLbl = new EllipsizedLabel(text, CardTokens.BODY, CardTokens.TEXT_SECONDARY, maxW - 22);
        textLbl.setToolTipText(text);
        row.add(textLbl, BorderLayout.CENTER);
        return row;
    }

    /** Membangun atau menyiapkan build reporter row. */
    private JPanel buildReporterRow(int maxW) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);

        String reporterName = resolveReporterName();
        String roleText = (item != null && item.getJenis() == JenisLaporan.TEMUAN)
                ? "Ditemukan oleh"
                : "Dilaporkan oleh";

        AvatarCircle avatar = new AvatarCircle(reporterName);
        row.add(avatar, BorderLayout.WEST);

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel roleLbl = new JLabel(roleText);
        roleLbl.setFont(CardTokens.SMALL);
        roleLbl.setForeground(CardTokens.TEXT_SECONDARY);
        textCol.add(left(roleLbl));

        EllipsizedLabel nameLbl = new EllipsizedLabel(reporterName, CardTokens.BODY_B, CardTokens.TEXT_PRIMARY, maxW - 38);
        nameLbl.setToolTipText(reporterName);
        textCol.add(left(nameLbl));

        row.add(textCol, BorderLayout.CENTER);
        return row;
    }

    /** Membangun atau menyiapkan build match strip slot. */
    private JComponent buildMatchStripSlot(int innerW) {
        if (item == null || item.getStatus() != StatusItem.COCOK) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            return empty;
        }
        return new MatchStrip(matchPartnerTitle, matchScorePct, innerW);
    }

    /** Membangun atau menyiapkan build primary button. */
    private RoundedButton buildPrimaryButton() {
        StatusItem status = item != null ? item.getStatus() : StatusItem.DILAPORKAN;
        JenisLaporan jenis = item != null ? item.getJenis() : JenisLaporan.HILANG;

        String label;
        boolean enabled = true;
        Runnable action;

        if (status == StatusItem.DIKEMBALIKAN || status == StatusItem.DISERAHKAN || status == StatusItem.DITOLAK) {
            label = status == StatusItem.DITOLAK ? "Ditolak" : "Selesai";
            enabled = false;
            action = null;
        } else if (jenis == JenisLaporan.TEMUAN) {
            label = "Klaim Barang Ini";
            action = () -> {
                if (onClaimAction != null) {
                    onClaimAction.accept(item);
                } else if (onDetailAction != null) {
                    onDetailAction.accept(item);
                }
            };
        } else {
            label = "Saya Melihat Ini";
            action = () -> {
                if (onSightingAction != null) {
                    onSightingAction.accept(item);
                } else if (onDetailAction != null) {
                    onDetailAction.accept(item);
                }
            };
        }

        RoundedButton btn = RoundedButton.primary(label);
        btn.setEnabled(enabled);
        if (action != null) {
            btn.addActionListener(e -> action.run());
        }
        return btn;
    }

    /** Menangani aksi handle share. */
    private void handleShare() {
        if (item == null) {
            return;
        }
        String summary = String.format(
                "[CampusFind] %s - %s | Lokasi: %s",
                item.getJenis() == JenisLaporan.TEMUAN ? "Temuan" : "Hilang",
                item.getNama(),
                resolveLokasiText()
        );
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(summary), null);
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Ringkasan barang disalin ke clipboard:\n" + summary,
                    "Bagikan Barang",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ignored) {
        }
    }

    /** Menjalankan fungsi resolve lokasi text. */
    private String resolveLokasiText() {
        if (item != null && item.getLokasiKejadian() != null && !item.getLokasiKejadian().isBlank()) {
            return item.getLokasiKejadian().trim();
        }
        if (posName != null && !posName.isBlank()) {
            return posName.trim();
        }
        return "Lokasi belum dicatat";
    }

    /** Menjalankan fungsi resolve tanggal text. */
    private String resolveTanggalText() {
        String prefix = (item != null && item.getJenis() == JenisLaporan.TEMUAN) ? "Ditemukan: " : "Hilang: ";
        LocalDate date = item != null ? item.getTanggalKejadian() : null;
        if (date == null && item != null && item.getDibuatPada() != null) {
            date = item.getDibuatPada().toLocalDate();
        }
        if (date == null) {
            return prefix + "Baru saja";
        }
        String formatted = date.format(DATE_FMT);
        String relative = formatRelative(date);
        return prefix + formatted + " (" + relative + ")";
    }

    /** Memproses dan mengolah format relative. */
    private static String formatRelative(LocalDate date) {
        LocalDate today = LocalDate.now();
        long days = ChronoUnit.DAYS.between(date, today);
        if (days <= 0) {
            return "hari ini";
        }
        if (days == 1) {
            return "kemarin";
        }
        if (days < 30) {
            return days + " hr lalu";
        }
        long months = ChronoUnit.MONTHS.between(date, today);
        if (months < 12) {
            return Math.max(1, months) + " bln lalu";
        }
        long years = ChronoUnit.YEARS.between(date, today);
        return Math.max(1, years) + " thn lalu";
    }

    /** Menjalankan fungsi resolve reporter name. */
    private String resolveReporterName() {
        if (item != null && item.getPelapor() != null && item.getPelapor().getNama() != null && !item.getPelapor().getNama().isBlank()) {
            return item.getPelapor().getNama().trim();
        }
        return "Pengguna Kampus";
    }

    /** Membangun atau menyiapkan init interactions. */
    private void initInteractions() {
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

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && onDetailAction != null && item != null) {
                    onDetailAction.accept(item);
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focused = false;
                repaint();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if ((e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE)
                        && onDetailAction != null && item != null) {
                    onDetailAction.accept(item);
                }
            }
        });
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(CardTokens.BG_CARD);
        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), CardTokens.RADIUS * 2.0, CardTokens.RADIUS * 2.0));
        g2.dispose();
    }

    /** Menggambar komponen beserta seluruh elemennya. */
    @Override
    public void paint(Graphics g) {
        super.paint(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color borderColor = focused
                ? CardTokens.FOCUS_RING
                : (hovered ? CardTokens.BORDER_HOVER : CardTokens.BORDER);

        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(CardTokens.BORDER_W));
        double half = CardTokens.BORDER_W / 2.0;
        g2.draw(new RoundRectangle2D.Double(
                half,
                half,
                getWidth() - CardTokens.BORDER_W,
                getHeight() - CardTokens.BORDER_W,
                CardTokens.RADIUS * 2.0,
                CardTokens.RADIUS * 2.0
        ));
        g2.dispose();
    }

    // --- Helper layout pengunci ukuran v3 ---

    /** Menjalankan fungsi left. */
    private static JComponent left(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    /** Menjalankan fungsi lock height. */
    private static JComponent lockHeight(JComponent c, int h) {
        c.setPreferredSize(new Dimension(CardTokens.CARD_W - CardTokens.PAD * 2, h));
        c.setMinimumSize(new Dimension(0, h));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        return c;
    }

    /** Menjalankan fungsi divider. */
    private static JComponent divider() {
        JPanel line = new JPanel();
        line.setBackground(CardTokens.BORDER);
        line.setOpaque(true);
        return line;
    }

    /** Menjalankan fungsi ellipsize. */
    private static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellW = fm.stringWidth(ellipsis);
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end)) + ellW > maxWidth) {
            end--;
        }
        return text.substring(0, end).trim() + ellipsis;
    }

    // --- Sub-komponen kustom murni Swing ---

    private static final class TitleLabel extends JComponent {
        private final String text;
        private final int maxW;

        /** Membuat instance TitleLabel. */
        TitleLabel(String text, int maxW) {
            this.text = text;
            this.maxW = maxW;
            setFont(CardTokens.TITLE);
            setForeground(CardTokens.TEXT_PRIMARY);
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int avail = getWidth() > 0 ? getWidth() : maxW;
            String drawn = ellipsize(text, fm, avail);
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(drawn, 0, y);
            g2.dispose();
        }
    }

    private static final class EllipsizedLabel extends JComponent {
        private final String text;
        private final int maxW;

        /** Membuat instance EllipsizedLabel. */
        EllipsizedLabel(String text, java.awt.Font font, Color fg, int maxW) {
            this.text = text;
            this.maxW = maxW;
            setFont(font);
            setForeground(fg);
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int avail = getWidth() > 0 ? getWidth() : maxW;
            String drawn = ellipsize(text, fm, avail);
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(drawn, 0, y);
            g2.dispose();
        }
    }

    private static final class DescriptionBlock extends JComponent {
        private final String text;
        private final int maxW;

        /** Membuat instance DescriptionBlock. */
        DescriptionBlock(String text, int maxW) {
            this.text = text;
            this.maxW = maxW;
            setFont(CardTokens.BODY);
            setForeground(CardTokens.TEXT_SECONDARY);
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int avail = getWidth() > 0 ? getWidth() : maxW;

            List<String> lines = wrapTwoLines(text, fm, avail);
            int lineH = 18;
            for (int i = 0; i < lines.size() && i < 2; i++) {
                int y = i * lineH + fm.getAscent();
                g2.drawString(lines.get(i), 0, y);
            }
            g2.dispose();
        }

        /** Membangun atau menyiapkan wrap two lines. */
        private static List<String> wrapTwoLines(String text, FontMetrics fm, int maxW) {
            List<String> result = new ArrayList<>(2);
            String[] words = text.split("\\s+");
            StringBuilder line1 = new StringBuilder();
            int idx = 0;

            while (idx < words.length) {
                String candidate = line1.isEmpty() ? words[idx] : line1 + " " + words[idx];
                if (fm.stringWidth(candidate) <= maxW) {
                    line1.setLength(0);
                    line1.append(candidate);
                    idx++;
                } else {
                    if (line1.isEmpty()) {
                        line1.append(ellipsize(words[idx], fm, maxW));
                        idx++;
                    }
                    break;
                }
            }
            result.add(line1.toString());

            if (idx < words.length) {
                StringBuilder rest = new StringBuilder();
                for (int i = idx; i < words.length; i++) {
                    if (!rest.isEmpty()) {
                        rest.append(' ');
                    }
                    rest.append(words[i]);
                }
                result.add(ellipsize(rest.toString(), fm, maxW));
            }
            return result;
        }
    }

    private static final class AvatarCircle extends JComponent {
        private final String initials;
        private final Color bg;

        /** Membuat instance AvatarCircle. */
        AvatarCircle(String name) {
            this.initials = extractInitials(name);
            int idx = Math.abs(name.hashCode()) % AVATAR_COLORS.length;
            this.bg = AVATAR_COLORS[idx];
            setPreferredSize(new Dimension(28, 40));
            setMinimumSize(new Dimension(28, 40));
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int size = 28;
            int y = (getHeight() - size) / 2;
            g2.setColor(bg);
            g2.fill(new Ellipse2D.Double(0, y, size, size));

            g2.setFont(CardTokens.SMALL);
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (size - fm.stringWidth(initials)) / 2;
            int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, tx, ty);
            g2.dispose();
        }

        /** Memproses dan mengolah extract initials. */
        private static String extractInitials(String name) {
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 0 || parts[0].isEmpty()) {
                return "?";
            }
            if (parts.length == 1) {
                return parts[0].substring(0, 1).toUpperCase(ID_LOCALE);
            }
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(ID_LOCALE);
        }
    }

    private static final class MatchStrip extends JComponent {
        private final String partnerTitle;
        private final Integer scorePct;
        private final int maxW;
        private final VectorIcon linkIcon;

        /** Membuat instance MatchStrip. */
        MatchStrip(String partnerTitle, Integer scorePct, int maxW) {
            this.partnerTitle = partnerTitle;
            this.scorePct = scorePct;
            this.maxW = maxW;
            this.linkIcon = new VectorIcon(VectorIcon.Kind.LINK, 13, CardTokens.MATCHED_FG);
            setFont(CardTokens.BADGE);
            setOpaque(false);
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth() > 0 ? getWidth() : maxW;
            int h = getHeight();
            g2.setColor(CardTokens.MATCHED_BG);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));

            linkIcon.paintIcon(this, g2, 10, (h - 13) / 2);

            g2.setFont(getFont());
            g2.setColor(CardTokens.MATCHED_FG);
            FontMetrics fm = g2.getFontMetrics();
            int textX = 10 + 13 + 6;
            int avail = Math.max(20, w - textX - 10);

            String text;
            if (partnerTitle != null && !partnerTitle.isBlank()) {
                String prefix = "Cocok dengan: ";
                String suffix = scorePct != null ? " (" + scorePct + "%)" : "";
                int titleMax = Math.max(20, avail - fm.stringWidth(prefix) - fm.stringWidth(suffix));
                text = prefix + ellipsize(partnerTitle.trim(), fm, titleMax) + suffix;
            } else {
                text = ellipsize("Cocok: kandidat ditemukan", fm, avail);
            }

            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, textX, textY);
            g2.dispose();
        }
    }
}
