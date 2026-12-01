package com.campusfind.ui.components;

import com.campusfind.model.KategoriBarang;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Kumpulan ikon vektor Graphics2D (HiDPI-safe) untuk menggantikan emoji pada {@link ItemCard}.
 */
public final class CardIcons {

    private CardIcons() {
    }

    public enum Kind {
        SEARCH,
        PACKAGE_CHECK,
        FILE_TEXT,
        LINK,
        BADGE_CHECK,
        CHECK_CIRCLE,
        MAP_PIN,
        CLOCK,
        SHARE,
        BOOKMARK_OUTLINE,
        BOOKMARK_FILLED,
        ALERT_TRIANGLE
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    public static Icon categoryPlaceholder(KategoriBarang kategori, int size, Color color) {
        return new CategoryIcon(kategori, size, color);
    }

    private static final class VectorIcon implements Icon {
        private final Kind kind;
        private final int size;
        private final Color color;

        VectorIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            float strokeW = Math.max(1.3f, size / 10.0f);
            g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            double s = size / 16.0;
            g2.scale(s, s);

            switch (kind) {
                case SEARCH -> {
                    g2.drawOval(2, 2, 9, 9);
                    g2.drawLine(10, 10, 14, 14);
                }
                case PACKAGE_CHECK -> {
                    g2.drawRoundRect(2, 3, 12, 10, 2, 2);
                    g2.drawLine(2, 6, 14, 6);
                    g2.drawLine(5, 10, 7, 12);
                    g2.drawLine(7, 12, 11, 8);
                }
                case FILE_TEXT -> {
                    g2.drawRoundRect(3, 1, 10, 14, 2, 2);
                    g2.drawLine(5, 5, 11, 5);
                    g2.drawLine(5, 8, 11, 8);
                    g2.drawLine(5, 11, 9, 11);
                }
                case LINK -> {
                    g2.drawRoundRect(2, 6, 6, 4, 3, 3);
                    g2.drawRoundRect(8, 6, 6, 4, 3, 3);
                    g2.drawLine(6, 8, 10, 8);
                }
                case BADGE_CHECK, CHECK_CIRCLE -> {
                    g2.drawOval(1, 1, 14, 14);
                    g2.drawLine(5, 8, 7, 11);
                    g2.drawLine(7, 11, 11, 5);
                }
                case MAP_PIN -> {
                    g2.drawOval(4, 2, 8, 8);
                    g2.drawOval(7, 5, 2, 2);
                    g2.drawLine(5, 9, 8, 14);
                    g2.drawLine(11, 9, 8, 14);
                }
                case CLOCK -> {
                    g2.drawOval(2, 2, 12, 12);
                    g2.drawLine(8, 5, 8, 8);
                    g2.drawLine(8, 8, 11, 10);
                }
                case SHARE -> {
                    g2.drawOval(10, 2, 4, 4);
                    g2.drawOval(2, 6, 4, 4);
                    g2.drawOval(10, 10, 4, 4);
                    g2.drawLine(6, 7, 10, 4);
                    g2.drawLine(6, 9, 10, 12);
                }
                case BOOKMARK_OUTLINE -> {
                    int[] px = {4, 12, 12, 8, 4};
                    int[] py = {2, 2, 14, 11, 14};
                    g2.drawPolygon(px, py, 5);
                }
                case BOOKMARK_FILLED -> {
                    int[] px = {4, 12, 12, 8, 4};
                    int[] py = {2, 2, 14, 11, 14};
                    g2.fillPolygon(px, py, 5);
                }
                case ALERT_TRIANGLE -> {
                    int[] px = {8, 15, 1};
                    int[] py = {2, 14, 14};
                    g2.drawPolygon(px, py, 3);
                    g2.drawLine(8, 6, 8, 10);
                    g2.drawLine(8, 12, 8, 12);
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    private static final class CategoryIcon implements Icon {
        private final KategoriBarang kategori;
        private final int size;
        private final Color color;

        CategoryIcon(KategoriBarang kategori, int size, Color color) {
            this.kategori = kategori;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            double s = size / 48.0;
            g2.scale(s, s);

            if (kategori == KategoriBarang.ELEKTRONIK) {
                // Ikon laptop
                g2.drawRoundRect(8, 10, 32, 22, 4, 4);
                g2.drawLine(4, 36, 44, 36);
                g2.drawLine(8, 32, 4, 36);
                g2.drawLine(40, 32, 44, 36);
            } else {
                // Ikon dompet / tas non-elektronik
                g2.drawRoundRect(8, 14, 32, 22, 5, 5);
                g2.drawRoundRect(16, 9, 16, 6, 3, 3);
                g2.drawLine(8, 22, 40, 22);
                g2.fillOval(22, 25, 4, 4);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
