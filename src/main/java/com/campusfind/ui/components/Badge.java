package com.campusfind.ui.components;

import com.campusfind.model.JenisLaporan;
import com.campusfind.model.StatusItem;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Pill badge murni Swing (JComponent) dengan ikon vektor + teks.
 */
public class Badge extends JComponent {

    private static final int PAD_X = 10;
    private static final int PAD_Y = 4;
    private static final int ICON_SIZE = 12;
    private static final int GAP = 5;

    private String text;
    private Color bg;
    private Color fg;
    private VectorIcon icon;

    /** Membuat instance Badge. */
    public Badge(String text, Color bg, Color fg, VectorIcon.Kind iconKind) {
        this.text = text == null ? "" : text;
        this.bg = bg;
        this.fg = fg;
        this.icon = iconKind != null ? new VectorIcon(iconKind, ICON_SIZE, fg) : null;
        setOpaque(false);
        setFont(CardTokens.BADGE);
    }

    /** Menjalankan fungsi of type. */
    public static Badge ofType(JenisLaporan jenis) {
        if (jenis == JenisLaporan.TEMUAN) {
            return new Badge("Temuan", CardTokens.FOUND_BG, Color.WHITE, VectorIcon.Kind.PACKAGE_CHECK);
        }
        return new Badge("Hilang", CardTokens.LOST_BG, Color.WHITE, VectorIcon.Kind.SEARCH);
    }

    /** Menjalankan fungsi of status. */
    public static Badge ofStatus(StatusItem status) {
        if (status == null) {
            return new Badge("Dilaporkan", CardTokens.REPORTED_BG, CardTokens.REPORTED_FG, VectorIcon.Kind.FILE_TEXT);
        }
        return switch (status) {
            case COCOK -> new Badge("Cocok", CardTokens.MATCHED_BG, CardTokens.MATCHED_FG, VectorIcon.Kind.LINK);
            case DIVERIFIKASI, TERSEDIA, DICARI, DALAM_PROSES_KLAIM, DIKLAIM ->
                    new Badge(status == StatusItem.DIVERIFIKASI ? "Terverifikasi" : status.getLabel(),
                            CardTokens.VERIFIED_BG, CardTokens.VERIFIED_FG, VectorIcon.Kind.BADGE_CHECK);
            case DIKEMBALIKAN, DISERAHKAN ->
                    new Badge("Selesai", CardTokens.DONE_BG, CardTokens.DONE_FG, VectorIcon.Kind.CHECK_CIRCLE);
            case DITOLAK ->
                    new Badge("Ditolak", CardTokens.REPORTED_BG, CardTokens.REPORTED_FG, VectorIcon.Kind.ALERT_TRIANGLE);
            case DILAPORKAN ->
                    new Badge("Dilaporkan", CardTokens.REPORTED_BG, CardTokens.REPORTED_FG, VectorIcon.Kind.FILE_TEXT);
        };
    }

    /** Memperbarui data atau tampilan (update). */
    public void update(String text, Color bg, Color fg, VectorIcon.Kind iconKind) {
        this.text = text == null ? "" : text;
        this.bg = bg;
        this.fg = fg;
        this.icon = iconKind != null ? new VectorIcon(iconKind, ICON_SIZE, fg) : null;
        revalidate();
        repaint();
    }

    /** Mengembalikan ukuran ideal komponen untuk layout. */
    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int w = PAD_X * 2 + fm.stringWidth(text) + (icon != null ? ICON_SIZE + GAP : 0);
        int h = Math.max(24, PAD_Y * 2 + fm.getHeight());
        return new Dimension(w, h);
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

        int x = PAD_X;
        if (icon != null) {
            icon.paintIcon(this, g2, x, (h - ICON_SIZE) / 2);
            x += ICON_SIZE + GAP;
        }

        g2.setFont(getFont());
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, x, y);

        g2.dispose();
    }
}
