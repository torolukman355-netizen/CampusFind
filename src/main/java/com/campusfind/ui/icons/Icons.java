package com.campusfind.ui.icons;

import javax.swing.Icon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * Kumpulan ikon vektor kecil yang dipakai di seluruh antarmuka CampusFind.
 * Semua ikon memakai kanvas 16x16 (kecuali hamburger 20x20) dan diskalakan
 * sesuai ukuran yang diminta.
 */
public final class Icons {

    /** Membuat instance Icons. */
    private Icons() {
    }

    /**
     * Dasar bersama untuk ikon garis: menyiapkan Graphics2D, warna, dan skala.
     */
    public abstract static class Base implements Icon {

        protected final int size;
        protected final Color color;
        private final float canvas;

        /** Membuat instance Base. */
        protected Base(int size, Color color, float canvas) {
            this.size = size;
            this.color = color;
            this.canvas = canvas;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public final void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.translate(x, y);

            float s = size / canvas;
            g2.setStroke(new BasicStroke(strokeWidth() * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            paint(g2, s);
            g2.dispose();
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        protected abstract void paint(Graphics2D g2, float s);

        /** Mengatur ketebalan garis tepi komponen. */
        protected float strokeWidth() {
            return 1.3f;
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public final int getIconWidth() {
            return size;
        }

        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public final int getIconHeight() {
            return size;
        }
    }

    public static final class ArrowRightIcon extends Base {

        /** Membuat instance ArrowRightIcon. */
        public ArrowRightIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Mengatur ketebalan garis tepi komponen. */
        @Override
        protected float strokeWidth() {
            return 1.6f;
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            // Arrow shaft
            g2.drawLine(Math.round(2 * s), Math.round(8 * s), Math.round(13 * s), Math.round(8 * s));

            // Arrow head
            g2.drawLine(Math.round(9 * s), Math.round(4 * s), Math.round(13 * s), Math.round(8 * s));
            g2.drawLine(Math.round(9 * s), Math.round(12 * s), Math.round(13 * s), Math.round(8 * s));
        }
    }

    public static final class CheckIcon extends Base {

        /** Membuat instance CheckIcon. */
        public CheckIcon(int size, Color color) {
            super(size, color, 14.0f);
        }

        /** Mengatur ketebalan garis tepi komponen. */
        @Override
        protected float strokeWidth() {
            return 1.8f;
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            Path2D check = new Path2D.Float();
            check.moveTo(3 * s, 7 * s);
            check.lineTo(6 * s, 10.5f * s);
            check.lineTo(11 * s, 3.5f * s);
            g2.draw(check);
        }
    }

    public static final class ChevronDownIcon extends Base {

        /** Membuat instance ChevronDownIcon. */
        public ChevronDownIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Mengatur ketebalan garis tepi komponen. */
        @Override
        protected float strokeWidth() {
            return 1.5f;
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            g2.drawLine(Math.round(4 * s), Math.round(6 * s), Math.round(8 * s), Math.round(10 * s));
            g2.drawLine(Math.round(8 * s), Math.round(10 * s), Math.round(12 * s), Math.round(6 * s));
        }
    }

    public static final class CloudUploadIcon extends Base {

        /** Membuat instance CloudUploadIcon. */
        public CloudUploadIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            // Cloud outline
            Path2D cloud = new Path2D.Float();
            cloud.moveTo(4 * s, 11 * s);
            cloud.curveTo(2 * s, 11 * s, 1.5f * s, 9 * s, 3 * s, 7.5f * s);
            cloud.curveTo(2.5f * s, 5 * s, 5 * s, 3.5f * s, 7.5f * s, 4.5f * s);
            cloud.curveTo(8.5f * s, 2.5f * s, 12 * s, 2.5f * s, 13 * s, 5 * s);
            cloud.curveTo(15 * s, 5.5f * s, 15.5f * s, 8 * s, 14.5f * s, 9.5f * s);
            cloud.curveTo(15 * s, 11 * s, 13.5f * s, 11.5f * s, 12 * s, 11.5f * s);
            g2.draw(cloud);

            // Upload arrow (stem + head)
            g2.drawLine(Math.round(8 * s), Math.round(7 * s), Math.round(8 * s), Math.round(13 * s));
            g2.drawLine(Math.round(8 * s), Math.round(7 * s), Math.round(6 * s), Math.round(9 * s));
            g2.drawLine(Math.round(8 * s), Math.round(7 * s), Math.round(10 * s), Math.round(9 * s));
        }
    }

    public static final class HamburgerIcon extends Base {

        /** Membuat instance HamburgerIcon. */
        public HamburgerIcon(int size, Color color) {
            super(size, color, 20.0f);
        }

        /** Mengatur ketebalan garis tepi komponen. */
        @Override
        protected float strokeWidth() {
            return 2.0f;
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            int left = Math.round(3 * s);
            int right = Math.round(17 * s);
            int y1 = Math.round(5 * s);
            int y2 = Math.round(10 * s);
            int y3 = Math.round(15 * s);

            g2.drawLine(left, y1, right, y1);
            g2.drawLine(left, y2, right, y2);
            g2.drawLine(left, y3, right, y3);
        }
    }

    public static final class IdCardIcon extends Base {

        /** Membuat instance IdCardIcon. */
        public IdCardIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Mengatur ketebalan garis tepi komponen. */
        @Override
        protected float strokeWidth() {
            return 1.2f;
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            g2.drawRoundRect(Math.round(1 * s), Math.round(2 * s), Math.round(14 * s), Math.round(11 * s),
                    Math.round(2 * s), Math.round(2 * s));
            g2.drawRoundRect(Math.round(3 * s), Math.round(4.5f * s), Math.round(4 * s), Math.round(4 * s), 1, 1);
            g2.drawLine(Math.round(9 * s), Math.round(5.5f * s), Math.round(13 * s), Math.round(5.5f * s));
            g2.drawLine(Math.round(9 * s), Math.round(8 * s), Math.round(13 * s), Math.round(8 * s));
            g2.drawLine(Math.round(5 * s), Math.round(10.5f * s), Math.round(11 * s), Math.round(10.5f * s));
        }
    }

    public static final class PinIcon extends Base {

        /** Membuat instance PinIcon. */
        public PinIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            // Location pin outline
            Path2D pin = new Path2D.Float();
            pin.moveTo(8 * s, 14.5f * s);
            pin.curveTo(4.5f * s, 10 * s, 3.5f * s, 7.5f * s, 3.5f * s, 5.5f * s);
            pin.curveTo(3.5f * s, 3 * s, 5.5f * s, 1.5f * s, 8 * s, 1.5f * s);
            pin.curveTo(10.5f * s, 1.5f * s, 12.5f * s, 3 * s, 12.5f * s, 5.5f * s);
            pin.curveTo(12.5f * s, 7.5f * s, 11.5f * s, 10 * s, 8 * s, 14.5f * s);
            pin.closePath();
            g2.draw(pin);

            // Inner circle
            float r = 1.8f * s;
            g2.drawOval(Math.round(8 * s - r), Math.round(5.5f * s - r), Math.round(2 * r), Math.round(2 * r));
        }
    }

    public static final class ShieldIcon extends Base {

        /** Membuat instance ShieldIcon. */
        public ShieldIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            Path2D shield = new Path2D.Float();
            shield.moveTo(8 * s, 1.5f * s);
            shield.lineTo(13.5f * s, 3.5f * s);
            shield.curveTo(13.5f * s, 9 * s, 11 * s, 12.5f * s, 8 * s, 14.5f * s);
            shield.curveTo(5 * s, 12.5f * s, 2.5f * s, 9 * s, 2.5f * s, 3.5f * s);
            shield.closePath();
            g2.draw(shield);

            // Inner tick or crest
            Path2D check = new Path2D.Float();
            check.moveTo(5.5f * s, 8 * s);
            check.lineTo(7.5f * s, 10 * s);
            check.lineTo(11 * s, 6 * s);
            g2.draw(check);
        }
    }

    public static final class UserIcon extends Base {

        /** Membuat instance UserIcon. */
        public UserIcon(int size, Color color) {
            super(size, color, 16.0f);
        }

        /** Menggambar komponen beserta seluruh elemennya. */
        @Override
        protected void paint(Graphics2D g2, float s) {
            // Head circle
            float headRadius = 2.8f * s;
            g2.drawOval(Math.round(8 * s - headRadius), Math.round(5 * s - headRadius),
                    Math.round(2 * headRadius), Math.round(2 * headRadius));

            // Shoulders arc
            Path2D shoulders = new Path2D.Float();
            shoulders.moveTo(3.5f * s, 14 * s);
            shoulders.curveTo(3.5f * s, 10.5f * s, 5.5f * s, 9.5f * s, 8 * s, 9.5f * s);
            shoulders.curveTo(10.5f * s, 9.5f * s, 12.5f * s, 10.5f * s, 12.5f * s, 14 * s);
            g2.draw(shoulders);
        }
    }
}
