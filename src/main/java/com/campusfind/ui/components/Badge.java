package com.campusfind.ui.components;

import com.campusfind.ui.theme.Fonts;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Komponen badge pill (radius 999) dengan dukungan ikon vektor dan tooltip aksesibel.
 */
public class Badge extends JLabel {

    private final Color bgColor;

    public Badge(String text, Icon icon, Color bgColor, Color fgColor, String tooltip) {
        super(text, icon, SwingConstants.CENTER);
        this.bgColor = bgColor;
        setForeground(fgColor);
        setFont(Fonts.sans(12f, Font.BOLD));
        setIconTextGap(5);
        setOpaque(false);
        setBorder(new EmptyBorder(4, 10, 4, 10));
        if (tooltip != null && !tooltip.isBlank()) {
            setToolTipText(tooltip);
        }
        getAccessibleContext().setAccessibleName(text);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bgColor);
        int arc = getHeight();
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        g2.dispose(); 
        super.paintComponent(g);
    }
}
