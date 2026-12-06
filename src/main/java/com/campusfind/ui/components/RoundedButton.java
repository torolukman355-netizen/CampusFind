package com.campusfind.ui.components;

import javax.swing.Icon;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Tombol kustom murni Swing dengan sudut membulat 8 px, hover, dan focus ring.
 * Tidak bergantung pada Look & Feel sistem.
 */
public class RoundedButton extends JButton {

    private final Color bg;
    private final Color bgHover;
    private final Color fg;
    private final Color borderColor;
    private final int radius;
    private boolean hovered;

    /** Menjalankan fungsi primary. */
    public static RoundedButton primary(String text) {
        return new RoundedButton(
                text, null,
                CardTokens.CTA_BG, CardTokens.CTA_BG_HOVER, CardTokens.CTA_FG,
                null, 8, CardTokens.BTN
        );
    }

    /** Menjalankan fungsi secondary. */
    public static RoundedButton secondary(String text, Icon icon) {
        return new RoundedButton(
                text, icon,
                CardTokens.BG_CARD, CardTokens.SEC_BG_HOVER, CardTokens.TEXT_SECONDARY,
                CardTokens.BORDER, 8, CardTokens.BTN_SEC
        );
    }

    /** Membuat instance RoundedButton. */
    public RoundedButton(
            String text,
            Icon icon,
            Color bg,
            Color bgHover,
            Color fg,
            Color borderColor,
            int radius,
            Font font
    ) {
        super(text, icon);
        this.bg = bg;
        this.bgHover = bgHover;
        this.fg = fg;
        this.borderColor = borderColor;
        this.radius = radius;

        setFont(font);
        setForeground(fg);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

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
        });
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color fill = hovered && isEnabled() ? bgHover : bg;
        if (!isEnabled()) {
            fill = CardTokens.BG_PLACEHOLDER;
        }
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, radius * 2.0, radius * 2.0));

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, radius * 2.0, radius * 2.0));
        }

        if (isFocusOwner()) {
            g2.setColor(CardTokens.FOCUS_RING);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Double(1, 1, w - 2.0, h - 2.0, radius * 2.0, radius * 2.0));
        }

        String text = getText() == null ? "" : getText();
        Icon icon = getIcon();
        FontMetrics fm = g2.getFontMetrics(getFont());
        int textW = fm.stringWidth(text);
        int iconW = icon != null ? icon.getIconWidth() : 0;
        int gap = (icon != null && !text.isEmpty()) ? 6 : 0;
        int totalW = iconW + gap + textW;
        int startX = (w - totalW) / 2;

        if (icon != null) {
            int iy = (h - icon.getIconHeight()) / 2;
            icon.paintIcon(this, g2, startX, iy);
            startX += iconW + gap;
        }

        g2.setFont(getFont());
        g2.setColor(isEnabled() ? getForeground() : CardTokens.TEXT_SECONDARY);
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, startX, textY);

        g2.dispose();
    }
}
