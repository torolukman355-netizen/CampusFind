package com.campusfind.ui.components;

import com.campusfind.model.Item;
import com.campusfind.model.KategoriBarang;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

/**
 * Ikon vektor murni Java2D tanpa dependensi SVG/library eksternal.
 * Semua ikon digambar dari koordinat 24x24 yang diskalakan presisi.
 */
public final class VectorIcon implements Icon {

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
        ALERT_TRIANGLE,
        // Placeholder kategori
        CUP,
        LAPTOP,
        WALLET,
        KEY,
        PHONE,
        BAG,
        PACKAGE
    }

    private final Kind kind;
    private final int size;
    private final Color color;

    /** Membuat instance VectorIcon. */
    public VectorIcon(Kind kind, int size, Color color) {
        this.kind = kind;
        this.size = size;
        this.color = color;
    }

    /** Mengembalikan lebar ikon dalam piksel. */
    @Override
    public int getIconWidth() {
        return size;
    }

    /** Mengembalikan tinggi ikon dalam piksel. */
    @Override
    public int getIconHeight() {
        return size;
    }

    /** Menjalankan fungsi kind for. */
    public static Kind kindFor(Item item) {
        if (item == null) {
            return Kind.PACKAGE;
        }
        return kindFor(item.getNama(), item.getKategori());
    }

    /** Menjalankan fungsi kind for. */
    public static Kind kindFor(String namaBarang, KategoriBarang kategori) {
        String text = namaBarang == null ? "" : namaBarang.toLowerCase(Locale.ROOT);
        if (text.contains("tumbler") || text.contains("botol") || text.contains("minum") || text.contains("gelas") || text.contains("cangkir")) {
            return Kind.CUP;
        }
        if (text.contains("laptop") || text.contains("macbook") || text.contains("notebook") || text.contains("thinkpad")) {
            return Kind.LAPTOP;
        }
        if (text.contains("dompet") || text.contains("wallet") || text.contains("kartu") || text.contains("ktm")) {
            return Kind.WALLET;
        }
        if (text.contains("kunci") || text.contains("key") || text.contains("gantungan")) {
            return Kind.KEY;
        }
        if (text.contains("hp") || text.contains("ponsel") || text.contains("iphone") || text.contains("samsung") || text.contains("xiaomi") || text.contains("handphone")) {
            return Kind.PHONE;
        }
        if (text.contains("tas") || text.contains("ransel") || text.contains("backpack") || text.contains("sling")) {
            return Kind.BAG;
        }
        if (kategori == KategoriBarang.ELEKTRONIK) {
            return Kind.LAPTOP;
        }
        return Kind.PACKAGE;
    }

    /** Menggambar ikon vektor pada komponen. */
    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(size / 24.0, size / 24.0);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (kind) {
            case SEARCH -> {
                g2.draw(new Ellipse2D.Double(3.5, 3.5, 13, 13));
                g2.draw(new Line2D.Double(14.8, 14.8, 20.5, 20.5));
            }
            case PACKAGE_CHECK -> {
                Path2D box = new Path2D.Double();
                box.moveTo(12, 2.5);
                box.lineTo(20, 7);
                box.lineTo(20, 15.5);
                box.lineTo(12, 20);
                box.lineTo(4, 15.5);
                box.lineTo(4, 7);
                box.closePath();
                g2.draw(box);
                g2.draw(new Line2D.Double(4, 7, 12, 11.5));
                g2.draw(new Line2D.Double(20, 7, 12, 11.5));
                g2.draw(new Line2D.Double(12, 11.5, 12, 20));
            }
            case FILE_TEXT -> {
                g2.draw(new RoundRectangle2D.Double(5, 2.5, 14, 19, 2.5, 2.5));
                g2.draw(new Line2D.Double(8.5, 8.5, 15.5, 8.5));
                g2.draw(new Line2D.Double(8.5, 12.5, 15.5, 12.5));
                g2.draw(new Line2D.Double(8.5, 16.5, 12.5, 16.5));
            }
            case LINK -> {
                g2.draw(new RoundRectangle2D.Double(3, 8.5, 9.5, 7, 3.5, 3.5));
                g2.draw(new RoundRectangle2D.Double(11.5, 8.5, 9.5, 7, 3.5, 3.5));
            }
            case BADGE_CHECK -> {
                g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                drawCheck(g2, 8, 12, 11, 15, 16.5, 9);
            }
            case CHECK_CIRCLE -> {
                g2.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                drawCheck(g2, 7.5, 12.2, 10.6, 15.2, 16.8, 8.8);
            }
            case MAP_PIN -> {
                Path2D pin = new Path2D.Double();
                pin.moveTo(12, 21.5);
                pin.curveTo(12, 21.5, 5.5, 14.8, 5.5, 9.8);
                pin.curveTo(5.5, 6.2, 8.4, 3.2, 12, 3.2);
                pin.curveTo(15.6, 3.2, 18.5, 6.2, 18.5, 9.8);
                pin.curveTo(18.5, 14.8, 12, 21.5, 12, 21.5);
                g2.draw(pin);
                g2.draw(new Ellipse2D.Double(9.5, 7.2, 5, 5));
            }
            case CLOCK -> {
                g2.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                g2.draw(new Line2D.Double(12, 6.8, 12, 12.2));
                g2.draw(new Line2D.Double(12, 12.2, 15.8, 14.2));
            }
            case SHARE -> {
                g2.draw(new Ellipse2D.Double(15.5, 3.5, 5, 5));
                g2.draw(new Ellipse2D.Double(3.5, 9.5, 5, 5));
                g2.draw(new Ellipse2D.Double(15.5, 15.5, 5, 5));
                g2.draw(new Line2D.Double(8.2, 10.8, 15.8, 7.2));
                g2.draw(new Line2D.Double(8.2, 13.2, 15.8, 16.8));
            }
            case BOOKMARK_OUTLINE -> {
                Path2D bm = buildBookmarkPath();
                g2.draw(bm);
            }
            case BOOKMARK_FILLED -> {
                Path2D bm = buildBookmarkPath();
                g2.fill(bm);
                g2.draw(bm);
            }
            case ALERT_TRIANGLE -> {
                Path2D tri = new Path2D.Double();
                tri.moveTo(12, 3.5);
                tri.lineTo(21, 19.5);
                tri.lineTo(3, 19.5);
                tri.closePath();
                g2.draw(tri);
                g2.draw(new Line2D.Double(12, 9.5, 12, 13.5));
                g2.fill(new Ellipse2D.Double(11, 16, 2, 2));
            }
            case CUP -> {
                // Tumbler / botol minum
                g2.draw(new RoundRectangle2D.Double(7.5, 3.5, 9, 3, 1.5, 1.5));
                Path2D body = new Path2D.Double();
                body.moveTo(7, 6.5);
                body.lineTo(17, 6.5);
                body.lineTo(15.8, 20.5);
                body.lineTo(8.2, 20.5);
                body.closePath();
                g2.draw(body);
                g2.draw(new Line2D.Double(8, 11.5, 16, 11.5));
            }
            case LAPTOP -> {
                g2.draw(new RoundRectangle2D.Double(4, 5, 16, 11, 2, 2));
                g2.draw(new Line2D.Double(2, 19, 22, 19));
                g2.draw(new Line2D.Double(9.5, 16, 14.5, 16));
            }
            case WALLET -> {
                g2.draw(new RoundRectangle2D.Double(3, 5.5, 18, 13.5, 2.5, 2.5));
                g2.draw(new RoundRectangle2D.Double(14.5, 10, 6.5, 4.5, 1.5, 1.5));
                g2.fill(new Ellipse2D.Double(16.2, 11.5, 1.8, 1.8));
            }
            case KEY -> {
                g2.draw(new Ellipse2D.Double(3.5, 7, 7, 7));
                g2.draw(new Line2D.Double(10.5, 10.5, 20.5, 10.5));
                g2.draw(new Line2D.Double(17, 10.5, 17, 14.5));
                g2.draw(new Line2D.Double(20.5, 10.5, 20.5, 14.5));
            }
            case PHONE -> {
                g2.draw(new RoundRectangle2D.Double(6.5, 2.5, 11, 19, 2.5, 2.5));
                g2.draw(new Line2D.Double(10.5, 18.2, 13.5, 18.2));
            }
            case BAG -> {
                g2.draw(new RoundRectangle2D.Double(4.5, 8, 15, 12.5, 2.5, 2.5));
                Path2D handle = new Path2D.Double();
                handle.moveTo(8.5, 8);
                handle.curveTo(8.5, 4, 15.5, 4, 15.5, 8);
                g2.draw(handle);
                g2.draw(new Line2D.Double(4.5, 13, 19.5, 13));
            }
            case PACKAGE -> {
                Path2D box = new Path2D.Double();
                box.moveTo(12, 2.5);
                box.lineTo(20, 7);
                box.lineTo(20, 17);
                box.lineTo(12, 21.5);
                box.lineTo(4, 17);
                box.lineTo(4, 7);
                box.closePath();
                g2.draw(box);
                g2.draw(new Line2D.Double(4, 7, 12, 11.5));
                g2.draw(new Line2D.Double(20, 7, 12, 11.5));
                g2.draw(new Line2D.Double(12, 11.5, 12, 21.5));
            }
        }
        g2.dispose();
    }

    /** Menjalankan fungsi draw check. */
    private static void drawCheck(Graphics2D g2, double x1, double y1, double x2, double y2, double x3, double y3) {
        Path2D check = new Path2D.Double();
        check.moveTo(x1, y1);
        check.lineTo(x2, y2);
        check.lineTo(x3, y3);
        g2.draw(check);
    }

    /** Membangun atau menyiapkan build bookmark path. */
    private static Path2D buildBookmarkPath() {
        Path2D bm = new Path2D.Double();
        bm.moveTo(6, 3.5);
        bm.lineTo(18, 3.5);
        bm.lineTo(18, 20.5);
        bm.lineTo(12, 16);
        bm.lineTo(6, 20.5);
        bm.closePath();
        return bm;
    }
}
