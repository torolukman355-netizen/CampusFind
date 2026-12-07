package com.campusfind.ui.components;

import javax.swing.JPanel;
import javax.swing.border.AbstractBorder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Panel Swing dengan latar dan tepi membulat. */
public class RoundedPanel extends JPanel {

    private Color backgroundColor;
    private Color borderColor;
    private int radius;
    private float strokeWidth = 1.0f;

    /** Membuat instance RoundedPanel. */
    public RoundedPanel(LayoutManager layout, Color backgroundColor, Color borderColor, int radius) {
        super(layout);
        this.backgroundColor = backgroundColor;
        this.borderColor = borderColor;
        this.radius = radius;
        setOpaque(false);
    }

    /** Membuat instance RoundedPanel. */
    public RoundedPanel(Color backgroundColor, Color borderColor, int radius) {
        this(null, backgroundColor, borderColor, radius);
    }

    /** Mengatur background color. */
    public void setBackgroundColor(Color backgroundColor) {
        this.backgroundColor = backgroundColor;
        repaint();
    }

    /** Mengatur border color. */
    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        // Background
        if (backgroundColor != null) {
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, width, height, radius, radius);
        }

        // Border
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(strokeWidth));
            float offset = strokeWidth / 2.0f;
            g2.drawRoundRect(
                    Math.round(offset),
                    Math.round(offset),
                    Math.round(width - strokeWidth),
                    Math.round(height - strokeWidth),
                    radius, radius
            );
        }

        g2.dispose();
        super.paintComponent(g);
    }

    /**
     * Border garis membulat untuk komponen yang tidak memakai RoundedPanel.
     */
    public static class RoundedBorder extends AbstractBorder {

    private final Color color;
    private final int radius;
    private final float thickness;

    /** Membuat instance RoundedBorder. */
    public RoundedBorder(Color color, int radius, float thickness) {
        this.color = color;
        this.radius = radius;
        this.thickness = thickness;
    }

    /** Membuat instance RoundedBorder. */
    public RoundedBorder(Color color, int radius) {
        this(color, radius, 1.0f);
    }

    /** Menggambar garis batas komponen. */
    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(thickness));
        float pad = thickness / 2.0f;
        g2.drawRoundRect(
                Math.round(x + pad),
                Math.round(y + pad),
                Math.round(width - thickness),
                Math.round(height - thickness),
                radius, radius
        );
        g2.dispose();
    }

    /** Mengambil border insets. */
    @Override
    public Insets getBorderInsets(Component c) {
        int pad = Math.round(thickness) + 4;
        return new Insets(pad, pad, pad, pad);
    }

    /** Mengambil border insets. */
    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        int pad = Math.round(thickness) + 4;
        insets.left = insets.top = insets.right = insets.bottom = pad;
        return insets;
    }
    }
}
