package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.StatusItem;
import com.campusfind.ui.theme.Fonts;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Komponen kartu barang hilang & temuan sesuai spesifikasi desain ItemCard (280 x 440 px).
 * <p>
 * Struktur:
 * <ul>
 *   <li>{@code NORTH}: {@link CoverPanel} (180 px, crop cover, skeleton, overlay badge)</li>
 *   <li>{@code CENTER}: BodyPanel (judul, deskripsi 2 baris, divider, lokasi, tanggal relatif, pelapor)</li>
 *   <li>{@code SOUTH}: ActionPanel (strip Cocok jika ada, tombol primer 40 px, Bagikan &amp; Simpan)</li>
 * </ul>
 */
public class ItemCard extends JPanel {

    public static final int CARD_WIDTH = 280;
    public static final int CARD_HEIGHT = 440;
    private static final int CORNER_RADIUS = 12;

    // Design Tokens
    private static final Color BG_CARD = new Color(0xFF, 0xFF, 0xFF);
    private static final Color BORDER_DEFAULT = new Color(0xE5, 0xDE, 0xD3);
    private static final Color BORDER_HOVER = new Color(0x8C, 0x7B, 0x6B);
    private static final Color FOCUS_RING = new Color(0x3B, 0x82, 0xC4);
    private static final Color TEXT_PRIMARY = new Color(0x2B, 0x25, 0x20);
    private static final Color TEXT_SECONDARY = new Color(0x6B, 0x61, 0x58);
    private static final Color CTA_BG = new Color(0x2B, 0x25, 0x20);
    private static final Color CTA_HOVER = new Color(0x3E, 0x37, 0x31);
    private static final Color DISABLED_BTN_BG = new Color(0xF4, 0xEF, 0xE6);
    private static final Color DISABLED_BTN_FG = new Color(0x6B, 0x61, 0x58);

    private static final Color[] AVATAR_PALETTE = {
            new Color(0xC9, 0x7B, 0x2D),
            new Color(0x2D, 0x7D, 0x6B),
            new Color(0x5B, 0x5B, 0xD6),
            new Color(0xB4, 0x45, 0x7A),
            new Color(0x3B, 0x82, 0xC4)
    };

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"));

    private final Item item;
    private final String posNama;
    private final Consumer<Item> onClaimAction;
    private final Consumer<Item> onSightingAction;
    private Consumer<Item> onDetailAction;

    private boolean isHovered;
    private boolean isFocused;
    private boolean isSaved;

    public ItemCard(Item item,
                    String posNama,
                    Consumer<Item> onClaimAction,
                    Consumer<Item> onSightingAction) {
        this.item = item;
        this.posNama = posNama != null ? posNama : "-";
        this.onClaimAction = onClaimAction;
        this.onSightingAction = onSightingAction;

        setPreferredSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
        setMinimumSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
        setMaximumSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
        setLayout(new BorderLayout());
        setOpaque(false);
        setFocusable(true);

        buildAccessibleName();

        add(new CoverPanel(item, CARD_WIDTH), BorderLayout.NORTH);
        add(buildBodyPanel(), BorderLayout.CENTER);
        add(buildActionPanel(), BorderLayout.SOUTH);

        installInteractions();
    }

    public void setOnDetailAction(Consumer<Item> onDetailAction) {
        this.onDetailAction = onDetailAction;
    }

    private void buildAccessibleName() {
        if (item == null) {
            return;
        }
        String jenis = item.getJenis() == JenisLaporan.TEMUAN ? "Temuan" : "Hilang";
        String nama = item.getNama() != null ? item.getNama() : "Barang";
        String lokasi = item.getLokasiKejadian() != null ? item.getLokasiKejadian() : "-";
        String status = item.getStatus() != null ? item.getStatus().getLabel() : "-";
        getAccessibleContext().setAccessibleName(jenis + ", " + nama + ", " + lokasi + ", status " + status);
    }

    private JPanel buildBodyPanel() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));

        int textMaxW = CARD_WIDTH - 32;

        // 1. Judul (Title Case ringan, maks 1 baris + ellipsis)
        String rawTitle = (item != null && item.getNama() != null && !item.getNama().isBlank())
                ? toTitleCaseLight(item.getNama().trim())
                : "Nama Barang";
        JLabel titleLabel = new JLabel(rawTitle);
        Font titleFont = Fonts.sans(17f, Font.BOLD);
        titleLabel.setFont(titleFont);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setText(ellipsize(rawTitle, titleLabel.getFontMetrics(titleFont), textMaxW));
        titleLabel.setToolTipText(rawTitle);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(titleLabel);

        body.add(Box.createVerticalStrut(6));

        // 2. Deskripsi (maks 2 baris dengan ellipsize Manual, atau italic kosong)
        String rawDesc = (item != null && item.getDeskripsi() != null) ? item.getDeskripsi().trim() : "";
        Font descFont = Fonts.sans(13f, rawDesc.isEmpty() ? Font.ITALIC : Font.PLAIN);
        if (rawDesc.isEmpty()) {
            JLabel emptyDesc = new JLabel("Belum ada deskripsi");
            emptyDesc.setFont(descFont);
            emptyDesc.setForeground(new Color(0x8F, 0x87, 0x7E));
            emptyDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(emptyDesc);
        } else {
            JLabel probe = new JLabel();
            List<String> lines = wrapTwoLines(rawDesc, probe.getFontMetrics(descFont), textMaxW);
            for (String line : lines) {
                JLabel lbl = new JLabel(line);
                lbl.setFont(descFont);
                lbl.setForeground(TEXT_SECONDARY);
                lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                body.add(lbl);
            }
        }

        body.add(Box.createVerticalStrut(10));

        // 3. Divider 1 px
        JPanel divider = new JPanel();
        divider.setBackground(BORDER_DEFAULT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(textMaxW, 1));
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(divider);

        body.add(Box.createVerticalStrut(10));

        // 4. Meta Lokasi (ikon vektor + ellipsize)
        String lokasi = (item != null && item.getLokasiKejadian() != null && !item.getLokasiKejadian().isBlank())
                ? item.getLokasiKejadian().trim()
                : "-";
        Font metaFont = Fonts.sans(12.5f, Font.PLAIN);
        JLabel lokasiLabel = new JLabel(CardIcons.of(CardIcons.Kind.MAP_PIN, 14, TEXT_SECONDARY));
        lokasiLabel.setFont(metaFont);
        lokasiLabel.setForeground(TEXT_SECONDARY);
        lokasiLabel.setIconTextGap(6);
        lokasiLabel.setText(ellipsize(lokasi, lokasiLabel.getFontMetrics(metaFont), textMaxW - 22));
        lokasiLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lokasiLabel);

        body.add(Box.createVerticalStrut(4));

        // 5. Meta Tanggal + Waktu Relatif + Penanda "Lama" (> 90 hari)
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateRow.setOpaque(false);
        dateRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        String prefix = (item != null && item.getJenis() == JenisLaporan.TEMUAN) ? "Ditemukan: " : "Hilang: ";
        LocalDate tgl = item != null ? item.getTanggalKejadian() : null;
        String dateText = (tgl != null)
                ? prefix + tgl.format(DATE_FORMAT) + " · " + formatRelativeDate(tgl)
                : prefix + "-";

        JLabel dateLabel = new JLabel(dateText, CardIcons.of(CardIcons.Kind.CLOCK, 14, TEXT_SECONDARY), JLabel.LEFT);
        dateLabel.setFont(metaFont);
        dateLabel.setForeground(TEXT_SECONDARY);
        dateLabel.setIconTextGap(6);
        dateRow.add(dateLabel);

        if (tgl != null && ChronoUnit.DAYS.between(tgl, LocalDate.now()) > 90) {
            dateRow.add(Box.createHorizontalStrut(6));
            Badge lamaBadge = new Badge("Lama", null, new Color(0xEE, 0xF1, 0xF5), new Color(0x52, 0x58, 0x66),
                    "Laporan lebih dari 90 hari");
            lamaBadge.setFont(Fonts.sans(10.5f, Font.BOLD));
            lamaBadge.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            dateRow.add(lamaBadge);
        }
        body.add(dateRow);

        body.add(Box.createVerticalStrut(10));

        // 6. Pelapor (Avatar 28 px berwarna per nama + Role label + Nama depan + inisial belakang)
        String namaAsli = (item != null && item.getPelapor() != null && item.getPelapor().getNama() != null)
                ? item.getPelapor().getNama().trim()
                : "Pengguna Kampus";
        String namaSingkat = formatPrivacyName(namaAsli);
        String inisial = namaAsli.isBlank() ? "U" : namaAsli.substring(0, 1).toUpperCase(Locale.ROOT);
        Color avatarBg = avatarColor(namaAsli);

        JPanel reporterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        reporterRow.setOpaque(false);
        reporterRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel avatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(avatarBg);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(Fonts.sans(12f, Font.BOLD));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(inisial)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(inisial, x, y);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(28, 28));

        JPanel reporterText = new JPanel();
        reporterText.setOpaque(false);
        reporterText.setLayout(new BoxLayout(reporterText, BoxLayout.Y_AXIS));

        String roleCaption = (item != null && item.getJenis() == JenisLaporan.TEMUAN)
                ? "Ditemukan oleh" : "Dilaporkan oleh";
        JLabel lblRole = new JLabel(roleCaption);
        lblRole.setFont(Fonts.sans(11f, Font.PLAIN));
        lblRole.setForeground(TEXT_SECONDARY);

        JLabel lblNamaPelapor = new JLabel(namaSingkat);
        lblNamaPelapor.setFont(Fonts.sans(13f, Font.BOLD));
        lblNamaPelapor.setForeground(TEXT_PRIMARY);

        reporterText.add(lblRole);
        reporterText.add(lblNamaPelapor);

        reporterRow.add(avatar);
        reporterRow.add(reporterText);
        body.add(reporterRow);

        return body;
    }

    private JPanel buildActionPanel() {
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));

        StatusItem status = item != null ? item.getStatus() : null;
        boolean isDone = status == StatusItem.DIKEMBALIKAN || status == StatusItem.DISERAHKAN;

        // Strip khusus status COCOK
        if (status == StatusItem.COCOK) {
            JPanel matchStrip = new JPanel(new BorderLayout(6, 0));
            matchStrip.setBackground(new Color(0xE8, 0xE6, 0xFB));
            matchStrip.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            matchStrip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            matchStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
            matchStrip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel lblMatch = new JLabel("Cocok: sistem temukan kandidat",
                    CardIcons.of(CardIcons.Kind.LINK, 13, new Color(0x37, 0x30, 0xA3)), JLabel.LEFT);
            lblMatch.setFont(Fonts.sans(11.5f, Font.BOLD));
            lblMatch.setForeground(new Color(0x37, 0x30, 0xA3));

            JLabel lblView = new JLabel("Lihat");
            lblView.setFont(Fonts.sans(11.5f, Font.BOLD));
            lblView.setForeground(new Color(0x37, 0x30, 0xA3));

            matchStrip.add(lblMatch, BorderLayout.CENTER);
            matchStrip.add(lblView, BorderLayout.EAST);
            matchStrip.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    bukaDetail();
                }
            });

            south.add(matchStrip);
            south.add(Box.createVerticalStrut(6));
        }

        // Tombol primer (disembunyikan ketika status Selesai)
        if (!isDone) {
            JButton primaryBtn = createPrimaryActionButton();
            primaryBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            primaryBtn.setPreferredSize(new Dimension(CARD_WIDTH - 32, 40));
            primaryBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            south.add(primaryBtn);
            south.add(Box.createVerticalStrut(6));
        }

        // Baris Aksi Sekunder: Bagikan · Simpan
        JPanel secondaryRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        secondaryRow.setOpaque(false);
        secondaryRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnShare = createSecondaryIconButton(
                "Bagikan",
                CardIcons.of(CardIcons.Kind.SHARE, 14, TEXT_SECONDARY),
                "Bagikan informasi barang"
        );
        btnShare.addActionListener(e -> aksiBagikan());

        JButton btnSave = createSecondaryIconButton(
                "Simpan",
                CardIcons.of(CardIcons.Kind.BOOKMARK_OUTLINE, 14, TEXT_SECONDARY),
                "Simpan ke daftar pantauan"
        );
        btnSave.addActionListener(e -> {
            isSaved = !isSaved;
            btnSave.setIcon(CardIcons.of(
                    isSaved ? CardIcons.Kind.BOOKMARK_FILLED : CardIcons.Kind.BOOKMARK_OUTLINE,
                    14,
                    isSaved ? CTA_BG : TEXT_SECONDARY
            ));
            btnSave.setText(isSaved ? "Tersimpan" : "Simpan");
        });

        secondaryRow.add(btnShare);
        secondaryRow.add(btnSave);
        south.add(secondaryRow);

        return south;
    }

    private JButton createPrimaryActionButton() {
        if (item == null) {
            return createCardButton("Detail", DISABLED_BTN_BG, DISABLED_BTN_FG, false, null);
        }
        StatusItem status = item.getStatus();
        if (status == StatusItem.DIKLAIM || status == StatusItem.DALAM_PROSES_KLAIM) {
            return createCardButton("Sedang diverifikasi", DISABLED_BTN_BG, DISABLED_BTN_FG, false, null);
        }
        if (item.getJenis() == JenisLaporan.TEMUAN) {
            return createCardButton("Ini barang saya", CTA_BG, Color.WHITE, true, e -> {
                if (onClaimAction != null) {
                    onClaimAction.accept(item);
                }
            });
        }
        return createCardButton("Saya menemukan barang ini", CTA_BG, Color.WHITE, true, e -> {
            if (onSightingAction != null) {
                onSightingAction.accept(item);
            }
        });
    }

    private JButton createCardButton(String text,
                                     Color bg,
                                     Color fg,
                                     boolean enabled,
                                     java.awt.event.ActionListener al) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color currentBg = (enabled && getModel().isRollover()) ? CTA_HOVER : bg;
                g2.setColor(currentBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

                g2.setFont(Fonts.sans(13.5f, Font.BOLD));
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        btn.putClientProperty("JButton.buttonType", "roundRect");
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setEnabled(enabled);
        btn.getAccessibleContext().setAccessibleName(text);
        if (enabled) {
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (al != null) {
                btn.addActionListener(al);
            }
        }
        return btn;
    }

    private JButton createSecondaryIconButton(String label, javax.swing.Icon icon, String tooltip) {
        JButton btn = new JButton(label, icon);
        btn.setFont(Fonts.sans(11.5f, Font.PLAIN));
        btn.setForeground(TEXT_SECONDARY);
        btn.setIconTextGap(4);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        btn.setToolTipText(tooltip);
        btn.getAccessibleContext().setAccessibleName(label + " - " + tooltip);
        return btn;
    }

    private void aksiBagikan() {
        if (item == null) {
            return;
        }
        String ringkasan = (item.getJenis() == JenisLaporan.TEMUAN ? "[Barang Temuan] " : "[Barang Hilang] ")
                + item.getNama()
                + " — Lokasi: " + (item.getLokasiKejadian() != null ? item.getLokasiKejadian() : "-")
                + " (" + item.kode() + ")";
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(ringkasan), null);
        JOptionPane.showMessageDialog(this,
                "Ringkasan laporan disalin ke clipboard:\n" + ringkasan,
                "Tautan Disalin",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void installInteractions() {
        MouseAdapter cardHoverAndClick = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                isHovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!containsPointer(e)) {
                    isHovered = false;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!(e.getComponent() instanceof JButton)) {
                    bukaDetail();
                }
            }
        };
        attachRecursiveMouseListener(this, cardHoverAndClick);

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                isFocused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                isFocused = false;
                repaint();
            }
        });

        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "openDetail");
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "openDetail");
        getActionMap().put("openDetail", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                bukaDetail();
            }
        });
    }

    private void attachRecursiveMouseListener(Component comp, MouseAdapter listener) {
        comp.addMouseListener(listener);
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                attachRecursiveMouseListener(child, listener);
            }
        }
    }

    private boolean containsPointer(MouseEvent e) {
        try {
            java.awt.Point p = javax.swing.SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), this);
            return p.x >= 0 && p.y >= 0 && p.x < getWidth() && p.y < getHeight();
        } catch (Exception ex) {
            return false;
        }
    }

    private void bukaDetail() {
        if (onDetailAction != null && item != null) {
            onDetailAction.accept(item);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Subtle hover shadow
        if (isHovered) {
            g2.setColor(new Color(0, 0, 0, 14));
            g2.fillRoundRect(2, 3, w - 3, h - 3, CORNER_RADIUS, CORNER_RADIUS);
        }

        // Card background
        g2.setColor(BG_CARD);
        g2.fillRoundRect(0, 0, w - 1, h - 1, CORNER_RADIUS, CORNER_RADIUS);

        // Border (Focus ring 2px -> Hover 2px -> Normal 1px)
        if (isFocused) {
            g2.setColor(FOCUS_RING);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, CORNER_RADIUS, CORNER_RADIUS);
        } else if (isHovered) {
            g2.setColor(BORDER_HOVER);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, CORNER_RADIUS, CORNER_RADIUS);
        } else {
            g2.setColor(BORDER_DEFAULT);
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, CORNER_RADIUS, CORNER_RADIUS);
        }

        g2.dispose();
    }

    // ── Static Text & Visual Helpers ──────────────────────────────────────

    public static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String dots = "…";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + dots) > maxWidth) {
            end--;
        }
        return text.substring(0, end).trim() + dots;
    }

    private static List<String> wrapTwoLines(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>(2);
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        int idx = 0;

        while (idx < words.length) {
            String candidate = current.isEmpty() ? words[idx] : current + " " + words[idx];
            if (fm.stringWidth(candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
                idx++;
            } else {
                if (lines.isEmpty()) {
                    lines.add(current.isEmpty() ? ellipsize(words[idx], fm, maxWidth) : current.toString());
                    if (current.isEmpty()) {
                        idx++;
                    }
                    current.setLength(0);
                } else {
                    StringBuilder rest = new StringBuilder(current);
                    for (int k = idx; k < words.length; k++) {
                        if (!rest.isEmpty()) {
                            rest.append(' ');
                        }
                        rest.append(words[k]);
                    }
                    lines.add(ellipsize(rest.toString(), fm, maxWidth));
                    return lines;
                }
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String toTitleCaseLight(String input) {
        String[] words = input.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            if (w.equals(w.toUpperCase(Locale.ROOT)) && w.length() <= 5) {
                sb.append(w);
            } else {
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }

    public static Color avatarColor(String name) {
        String safe = (name == null || name.isBlank()) ? "U" : name;
        return AVATAR_PALETTE[Math.floorMod(safe.hashCode(), AVATAR_PALETTE.length)];
    }

    public static String formatPrivacyName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Pengguna";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        String last = parts[parts.length - 1];
        return parts[0] + " " + Character.toUpperCase(last.charAt(0)) + ".";
    }

    public static String formatRelativeDate(LocalDate date) {
        long days = ChronoUnit.DAYS.between(date, LocalDate.now());
        if (days <= 0) {
            return "hari ini";
        }
        if (days == 1) {
            return "kemarin";
        }
        if (days < 7) {
            return days + " hari lalu";
        }
        if (days < 30) {
            return (days / 7) + " minggu lalu";
        }
        if (days < 365) {
            return (days / 30) + " bln lalu";
        }
        return (days / 365) + " thn lalu";
    }

    public Item getItem() {
        return item;
    }
}
