package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.StatusItem;
import com.campusfind.ui.theme.Fonts;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;

/**
 * Panel foto sampul kartu item (tinggi tetap 180 px) dengan:
 * <ul>
 *   <li>Pemuatan gambar asinkron via {@link SwingWorker} + animasi skeleton lembut.</li>
 *   <li>Skala {@code object-fit: cover} (crop tengah) dan sudut atas membulat.</li>
 *   <li>Placeholder per kategori bila belum ada foto, atau indikator peringatan bila gagal muat.</li>
 *   <li>Opasitas 60% ketika status barang {@code Selesai}.</li>
 *   <li>Overlay {@link Badge} tipe dan status di sudut atas.</li>
 * </ul>
 */
public class CoverPanel extends JPanel {

    public static final int COVER_HEIGHT = 180;
    private static final int CORNER_RADIUS = 12;

    private static final Color TYPE_LOST_BG = new Color(0xC0, 0x39, 0x2B);
    private static final Color TYPE_FOUND_BG = new Color(0x2F, 0x7D, 0x5B);
    private static final Color PLACEHOLDER_BG = new Color(0xF4, 0xEF, 0xE6);
    private static final Color PLACEHOLDER_FG = new Color(0x6B, 0x61, 0x58);

    private final Item item;
    private final boolean hasImageSource;
    private final boolean isDone;

    private BufferedImage cachedImage;
    private boolean loading;
    private boolean loadFailed;
    private float skeletonAlpha = 0.55f;
    private boolean skeletonIncreasing = true;
    private Timer skeletonTimer;

    public CoverPanel(Item item, int cardWidth) {
        this.item = item;
        this.hasImageSource = item != null && (item.hasFotoBytes()
                || (item.getFotoPath() != null && !item.getFotoPath().isBlank()));
        this.isDone = item != null && (item.getStatus() == StatusItem.DIKEMBALIKAN
                || item.getStatus() == StatusItem.DISERAHKAN);

        setLayout(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(cardWidth, COVER_HEIGHT));
        setMinimumSize(new Dimension(cardWidth, COVER_HEIGHT));
        setMaximumSize(new Dimension(cardWidth, COVER_HEIGHT));

        buildOverlayBadges();

        if (hasImageSource) {
            startLoadingImage(cardWidth);
        }
    }

    private void buildOverlayBadges() {
        if (item == null) {
            return;
        }
        JPanel topOverlay = new JPanel(new BorderLayout(8, 0));
        topOverlay.setOpaque(false);
        topOverlay.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        // 1. Badge Tipe (Kiri Atas)
        boolean isTemuan = item.getJenis() == JenisLaporan.TEMUAN;
        String typeLabel = isTemuan ? "Temuan" : "Hilang";
        Icon typeIcon = CardIcons.of(
                isTemuan ? CardIcons.Kind.PACKAGE_CHECK : CardIcons.Kind.SEARCH,
                14,
                Color.WHITE
        );
        Badge typeBadge = new Badge(
                typeLabel,
                typeIcon,
                isTemuan ? TYPE_FOUND_BG : TYPE_LOST_BG,
                Color.WHITE,
                isTemuan ? "Barang temuan yang dilaporkan" : "Laporan barang hilang"
        );

        // 2. Badge Status (Kanan Atas)
        Badge statusBadge = createStatusBadge(item.getStatus());

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftWrap.setOpaque(false);
        leftWrap.add(typeBadge);

        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightWrap.setOpaque(false);
        rightWrap.add(statusBadge);

        topOverlay.add(leftWrap, BorderLayout.WEST);
        topOverlay.add(rightWrap, BorderLayout.EAST);
        add(topOverlay, BorderLayout.NORTH);
    }

    private Badge createStatusBadge(StatusItem status) {
        if (status == null) {
            status = StatusItem.DILAPORKAN;
        }
        return switch (status) {
            case COCOK -> new Badge(
                    "Cocok",
                    CardIcons.of(CardIcons.Kind.LINK, 13, new Color(0x37, 0x30, 0xA3)),
                    new Color(0xE8, 0xE6, 0xFB),
                    new Color(0x37, 0x30, 0xA3),
                    "Cocok: sistem menemukan laporan yang mirip"
            );
            case DIVERIFIKASI, TERSEDIA, DICARI -> new Badge(
                    "Terverifikasi",
                    CardIcons.of(CardIcons.Kind.BADGE_CHECK, 13, new Color(0x0B, 0x5A, 0x8C)),
                    new Color(0xDC, 0xEF, 0xFB),
                    new Color(0x0B, 0x5A, 0x8C),
                    "Terverifikasi: laporan sudah diperiksa petugas"
            );
            case DIKLAIM, DALAM_PROSES_KLAIM -> new Badge(
                    "Diproses",
                    CardIcons.of(CardIcons.Kind.CLOCK, 13, new Color(0x92, 0x40, 0x0E)),
                    new Color(0xFE, 0xF3, 0xC7),
                    new Color(0x92, 0x40, 0x0E),
                    "Sedang diverifikasi oleh petugas"
            );
            case DIKEMBALIKAN, DISERAHKAN -> new Badge(
                    "Selesai",
                    CardIcons.of(CardIcons.Kind.CHECK_CIRCLE, 13, new Color(0x1E, 0x6B, 0x3A)),
                    new Color(0xDD, 0xF2, 0xE3),
                    new Color(0x1E, 0x6B, 0x3A),
                    "Selesai: barang sudah kembali ke pemilik"
            );
            default -> new Badge(
                    "Dilaporkan",
                    CardIcons.of(CardIcons.Kind.FILE_TEXT, 13, new Color(0x3F, 0x4A, 0x5A)),
                    new Color(0xEE, 0xF1, 0xF5),
                    new Color(0x3F, 0x4A, 0x5A),
                    "Dilaporkan: laporan baru, belum ada kecocokan"
            );
        };
    }

    private void startLoadingImage(int targetWidth) {
        this.loading = true;
        this.skeletonTimer = new Timer(55, e -> {
            if (skeletonIncreasing) {
                skeletonAlpha += 0.03f;
                if (skeletonAlpha >= 0.85f) {
                    skeletonAlpha = 0.85f;
                    skeletonIncreasing = false;
                }
            } else {
                skeletonAlpha -= 0.03f;
                if (skeletonAlpha <= 0.45f) {
                    skeletonAlpha = 0.45f;
                    skeletonIncreasing = true;
                }
            }
            repaint();
        });
        skeletonTimer.start();

        new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() {
                try {
                    BufferedImage original = null;
                    if (item.hasFotoBytes()) {
                        original = ImageIO.read(new ByteArrayInputStream(item.getFotoBytes()));
                    } else if (item.getFotoPath() != null) {
                        File file = new File(item.getFotoPath());
                        if (!file.exists()) {
                            file = new File("data" + File.separator + item.getFotoPath());
                        }
                        if (file.exists()) {
                            original = ImageIO.read(file);
                        }
                    }
                    if (original != null) {
                        return createCropToFill(original, targetWidth, COVER_HEIGHT);
                    }
                } catch (Exception ignored) {
                    // Akan ditangani pada done() sebagai error muat foto
                }
                return null;
            }

            @Override
            protected void done() {
                loading = false;
                if (skeletonTimer != null) {
                    skeletonTimer.stop();
                }
                try {
                    BufferedImage img = get();
                    if (img != null) {
                        cachedImage = img;
                    } else {
                        loadFailed = true;
                    }
                } catch (Exception e) {
                    loadFailed = true;
                }
                repaint();
            }
        }.execute();
    }

    private static BufferedImage createCropToFill(BufferedImage src, int targetW, int targetH) {
        BufferedImage dest = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dest.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double srcW = src.getWidth();
        double srcH = src.getHeight();
        double scale = Math.max((double) targetW / srcW, (double) targetH / srcH);
        int scaledW = (int) Math.round(srcW * scale);
        int scaledH = (int) Math.round(srcH * scale);

        int dx = (targetW - scaledW) / 2;
        int dy = (targetH - scaledH) / 2;
        g2.drawImage(src, dx, dy, scaledW, scaledH, null);
        g2.dispose();
        return dest;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setClip(new RoundRectangle2D.Float(0, 0, w, h + CORNER_RADIUS, CORNER_RADIUS, CORNER_RADIUS));

        if (loading) {
            int shade = Math.round(220 + (skeletonAlpha * 25));
            g2.setColor(new Color(shade, shade - 3, shade - 6));
            g2.fillRect(0, 0, w, h);
        } else if (cachedImage != null) {
            if (isDone) {
                g2.setComposite(AlphaComposite.SrcOver.derive(0.60f));
            }
            g2.drawImage(cachedImage, 0, 0, w, h, null);
            g2.setComposite(AlphaComposite.SrcOver);
        } else {
            g2.setColor(PLACEHOLDER_BG);
            g2.fillRect(0, 0, w, h);

            KategoriBarang kategori = item != null ? item.getKategori() : null;
            Icon catIcon = CardIcons.categoryPlaceholder(kategori, 44, PLACEHOLDER_FG);
            int iconX = (w - catIcon.getIconWidth()) / 2;
            int iconY = (h / 2) - 28;
            catIcon.paintIcon(this, g2, iconX, iconY);

            String caption = loadFailed ? "Foto gagal dimuat" : "Belum ada foto";
            g2.setFont(Fonts.sans(12f, Font.PLAIN));
            g2.setColor(PLACEHOLDER_FG);
            FontMetrics fm = g2.getFontMetrics();
            int textX = (w - fm.stringWidth(caption)) / 2;
            int textY = iconY + catIcon.getIconHeight() + 18;
            g2.drawString(caption, textX, textY);

            if (loadFailed) {
                Icon warnIcon = CardIcons.of(CardIcons.Kind.ALERT_TRIANGLE, 14, new Color(0xC0, 0x39, 0x2B));
                warnIcon.paintIcon(this, g2, textX - 18, textY - 12);
            }
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
