package com.campusfind.ui.pages.admin;

import com.campusfind.ui.theme.Fonts;
import com.campusfind.ui.theme.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;

/**
 * Komponen grafik batang kustom menggunakan Java Graphics2D (US-031).
 * Otomatis menyesuaikan lebar/tinggi saat jendela diubah ukurannya dan menampilkan
 * pesan kosong bila belum ada data.
 */
public class AdminBarChartPanel extends JPanel {

    private final Map<String, Long> data;
    private final Color barColor;

    public AdminBarChartPanel(Map<String, Long> data, Color barColor) {
        this.data = data == null ? Map.of() : data;
        this.barColor = barColor;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        long maxVal = data.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        if (data.isEmpty() || maxVal == 0L) {
            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Fonts.sans(12f, Font.ITALIC));
            String emptyMsg = "Belum ada data laporan untuk ditampilkan";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(emptyMsg, (w - fm.stringWidth(emptyMsg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int padLeft = 34;
        int padRight = 14;
        int padTop = 22;
        int padBottom = 34;

        int plotW = Math.max(40, w - padLeft - padRight);
        int plotH = Math.max(40, h - padTop - padBottom);
        int baseLineY = padTop + plotH;

        // Garis bantu horizontal (grid)
        g2.setColor(Theme.CARD_DIVIDER);
        g2.drawLine(padLeft, baseLineY, padLeft + plotW, baseLineY);
        g2.drawLine(padLeft, padTop + plotH / 2, padLeft + plotW, padTop + plotH / 2);

        g2.setFont(Fonts.sans(10f, Font.PLAIN));
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString("0", 10, baseLineY + 3);
        g2.drawString(String.valueOf(maxVal), 10, padTop + 4);

        int count = data.size();
        int slotW = plotW / count;
        int barW = Math.max(16, Math.min(48, (int) (slotW * 0.52)));

        int idx = 0;
        for (Map.Entry<String, Long> entry : data.entrySet()) {
            long val = entry.getValue();
            int barH = (int) Math.round((val * 1.0 / maxVal) * (plotH - 6));
            int centerX = padLeft + (idx * slotW) + (slotW / 2);
            int barX = centerX - (barW / 2);
            int barY = baseLineY - barH;

            g2.setColor(barColor);
            g2.fillRoundRect(barX, barY, barW, Math.max(2, barH), 8, 8);

            // Nilai di atas batang
            String valStr = String.valueOf(val);
            g2.setFont(Fonts.sans(11f, Font.BOLD));
            g2.setColor(Theme.TEXT_PRIMARY);
            FontMetrics fmVal = g2.getFontMetrics();
            g2.drawString(valStr, centerX - (fmVal.stringWidth(valStr) / 2), barY - 5);

            // Label sumbu X
            String label = entry.getKey();
            g2.setFont(Fonts.sans(10.5f, Font.PLAIN));
            g2.setColor(Theme.TEXT_SECONDARY);
            FontMetrics fmLbl = g2.getFontMetrics();
            int maxLabelW = Math.max(24, slotW - 6);
            while (fmLbl.stringWidth(label) > maxLabelW && label.length() > 3) {
                label = label.substring(0, label.length() - 2) + ".";
            }
            g2.drawString(label, centerX - (fmLbl.stringWidth(label) / 2), baseLineY + 17);

            idx++;
        }

        g2.dispose();
    }
}
