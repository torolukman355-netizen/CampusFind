package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.StatusItem;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URI;
import java.util.Base64;

/**
 * Area cover foto 180 px dengan overlay badge tipe (kiri atas) & status (kanan atas),
 * object-fit: cover, skeleton gradient, placeholder kategori VectorIcon,
 * serta redup 60% saat status Selesai.
 */
public class CoverPanel extends JPanel {

    private final Badge typeBadge;
    private final Badge statusBadge;
    private final VectorIcon.Kind placeholderKind;
    private final boolean muted;

    private BufferedImage coverImage;
    private boolean loading;

    /** Membuat instance CoverPanel. */
    public CoverPanel(Item item) {
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(CardTokens.CARD_W, CardTokens.COVER_H));
        setMinimumSize(new Dimension(CardTokens.CARD_W, CardTokens.COVER_H));
        setMaximumSize(new Dimension(CardTokens.CARD_W, CardTokens.COVER_H));

        this.placeholderKind = VectorIcon.kindFor(item);
        StatusItem st = item != null ? item.getStatus() : null;
        this.muted = st == StatusItem.DIKEMBALIKAN || st == StatusItem.DISERAHKAN;

        this.typeBadge = Badge.ofType(item != null ? item.getJenis() : null);
        this.statusBadge = Badge.ofStatus(item != null ? item.getStatus() : null);
        add(typeBadge);
        add(statusBadge);

        loadPhotoAsync(item);
    }

    /** Mengatur posisi dan ukuran komponen anak. */
    @Override
    public void doLayout() {
        int w = getWidth();
        Dimension td = typeBadge.getPreferredSize();
        Dimension sd = statusBadge.getPreferredSize();
        typeBadge.setBounds(12, 12, td.width, td.height);
        statusBadge.setBounds(Math.max(12, w - sd.width - 12), 12, sd.width, sd.height);
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();
        int r = CardTokens.RADIUS;

        // Klip sudut atas mengikuti kartu, bagian bawah lurus
        RoundRectangle2D topClip = new RoundRectangle2D.Double(0, 0, w, h + r, r * 2.0, r * 2.0);
        g2.clip(topClip);

        if (muted) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.60f));
        }

        if (coverImage != null) {
            drawCoverImage(g2, coverImage, w, h);
        } else if (loading) {
            g2.setPaint(new GradientPaint(0, 0, CardTokens.BG_PLACEHOLDER, w, h, new Color(0xEAE4DA)));
            g2.fillRect(0, 0, w, h);
        } else {
            g2.setColor(CardTokens.BG_PLACEHOLDER);
            g2.fillRect(0, 0, w, h);
            VectorIcon icon = new VectorIcon(placeholderKind, 48, CardTokens.TEXT_SECONDARY);
            icon.paintIcon(this, g2, (w - 48) / 2, (h - 48) / 2 + 8);
        }

        // Garis tipis pemisah bawah cover
        g2.setComposite(AlphaComposite.SrcOver);
        g2.setColor(CardTokens.BORDER);
        g2.fillRect(0, h - 1, w, 1);

        g2.dispose();
    }

    /** Menjalankan fungsi draw cover image. */
    private static void drawCoverImage(Graphics2D g2, BufferedImage img, int w, int h) {
        double scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        int dw = (int) Math.round(img.getWidth() * scale);
        int dh = (int) Math.round(img.getHeight() * scale);
        int dx = (w - dw) / 2;
        int dy = (h - dh) / 2;
        g2.drawImage(img, dx, dy, dw, dh, null);
    }

    /** Mencari atau memuat data (load photo async). */
    private void loadPhotoAsync(Item item) {
        byte[] bytes = (item != null && item.hasFotoBytes()) ? item.getFotoBytes() : null;
        String path = item != null ? item.getFotoPath() : null;
        if (bytes == null && (path == null || path.isBlank())) {
            loading = false;
            return;
        }
        loading = true;
        new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() {
                try {
                    if (bytes != null) {
                        return ImageIO.read(new ByteArrayInputStream(bytes));
                    }
                    if (path.startsWith("data:image")) {
                        int comma = path.indexOf(',');
                        if (comma > 0) {
                            byte[] decoded = Base64.getDecoder().decode(path.substring(comma + 1));
                            return ImageIO.read(new ByteArrayInputStream(decoded));
                        }
                    }
                    if (path.startsWith("http://") || path.startsWith("https://")) {
                        return ImageIO.read(URI.create(path).toURL());
                    }
                    File file = new File(path);
                    if (file.exists() && file.isFile()) {
                        return ImageIO.read(file);
                    }
                } catch (Exception ignored) {
                }
                return null;
            }

            @Override
            protected void done() {
                loading = false;
                try {
                    coverImage = get();
                } catch (Exception ignored) {
                    coverImage = null;
                }
                repaint();
            }
        }.execute();
    }
}
