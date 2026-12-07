package com.campusfind.ui.pages.admin;

import com.campusfind.ui.theme.Fonts;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Grafik garis atau batang yang menampilkan angka di tiap titik. Mengklik sebuah kolom
 * memunculkan rincian jumlahnya; mengklik kolom yang sama sekali lagi menutupnya.
 */
public class ClickableChart extends JComponent {

    public enum Jenis { GARIS, BATANG }

    /** Satu deret data; panjang {@code nilai} harus sama dengan jumlah label. */
    public record Deret(String nama, int[] nilai, Color warna) {
    }

    private static final Color GRID = new Color(0xEFEAE1);
    private static final Color TEKS = new Color(0x2A2420);
    private static final Color TEKS_REDUP = new Color(0x6B6158);
    private static final int PAD_X = 22;
    private static final int PAD_ATAS = 18;
    private static final int PAD_BAWAH = 18;

    private final Jenis jenis;
    private final List<String> label;
    private final List<Deret> deret;
    private int terpilih = -1;
    /** Deret yang titiknya diklik; menentukan tempat balon rincian muncul. */
    private int deretTerpilih;

    /** Membuat instance ClickableChart. */
    public ClickableChart(Jenis jenis, List<String> label, List<Deret> deret) {
        this.jenis = jenis;
        this.label = List.copyOf(label);
        this.deret = List.copyOf(deret);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Klik titik untuk melihat jumlahnya");
        setPreferredSize(new Dimension(120, 80));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int kolom = kolomDi(e.getX());
                int titik = deretTerdekat(kolom, e.getY());
                if (kolom == terpilih && titik == deretTerpilih) {
                    terpilih = -1;
                } else {
                    terpilih = kolom;
                    deretTerpilih = titik;
                }
                repaint();
            }
        });
    }

    /** Rincian kolom yang sedang dipilih, atau {@code null} bila tidak ada. */
    public String rincianTerpilih() {
        if (terpilih < 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder(label.get(terpilih));
        String pemisah = " — ";
        for (Deret d : deret) {
            sb.append(pemisah).append(d.nama()).append(": ").append(d.nilai()[terpilih]);
            pemisah = ", ";
        }
        return sb.toString();
    }

    /** Posisi horizontal pusat kolom ke-{@code i}. */
    public int posisiX(int i) {
        double lebarKolom = (getWidth() - 2.0 * PAD_X) / label.size();
        return (int) Math.round(PAD_X + lebarKolom * (i + 0.5));
    }

    /** Menghitung jarak horizontal antara titik data pada grafik. */
    private int kolomDi(int x) {
        int terdekat = -1;
        for (int i = 0; i < label.size(); i++) {
            if (terdekat < 0 || Math.abs(posisiX(i) - x) < Math.abs(posisiX(terdekat) - x)) {
                terdekat = i;
            }
        }
        return terdekat;
    }

    /** Memilih titik data terdekat dengan posisi klik pengguna. */
    private int deretTerdekat(int kolom, int y) {
        int terdekat = 0;
        for (int s = 1; s < deret.size(); s++) {
            if (Math.abs(posisiY(s, kolom) - y) < Math.abs(posisiY(terdekat, kolom) - y)) {
                terdekat = s;
            }
        }
        return terdekat;
    }

    /** Posisi vertikal titik (atau puncak batang) milik deret {@code s} pada kolom {@code i}. */
    public int posisiY(int s, int i) {
        int maks = 1;
        for (Deret d : deret) {
            for (int v : d.nilai()) {
                maks = Math.max(maks, v);
            }
        }
        int dasar = getHeight() - PAD_BAWAH;
        return dasar - Math.max(1, dasar - PAD_ATAS) * deret.get(s).nilai()[i] / maks;
    }

    /** Menggambar tampilan komponen secara kustom. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int dasar = getHeight() - PAD_BAWAH;
        int tinggi = Math.max(1, dasar - PAD_ATAS);

        g2.setColor(GRID);
        for (int i = 0; i <= 2; i++) {
            int y = dasar - tinggi * i / 2;
            g2.drawLine(PAD_X / 2, y, getWidth() - PAD_X / 2, y);
        }

        g2.setFont(Fonts.sans(10f, java.awt.Font.PLAIN));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < label.size(); i++) {
            g2.setColor(i == terpilih ? TEKS : TEKS_REDUP);
            g2.drawString(label.get(i), posisiX(i) - fm.stringWidth(label.get(i)) / 2, getHeight() - 5);
        }

        for (int s = 0; s < deret.size(); s++) {
            Deret d = deret.get(s);
            g2.setColor(d.warna());
            if (jenis == Jenis.GARIS) {
                Path2D garis = new Path2D.Double();
                for (int i = 0; i < label.size(); i++) {
                    int y = posisiY(s, i);
                    if (i == 0) {
                        garis.moveTo(posisiX(i), y);
                    } else {
                        garis.lineTo(posisiX(i), y);
                    }
                }
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(garis);
            }
            for (int i = 0; i < label.size(); i++) {
                int x = posisiX(i);
                int y = posisiY(s, i);
                g2.setColor(d.warna());
                if (jenis == Jenis.BATANG) {
                    g2.fill(new RoundRectangle2D.Double(x - 8, y, 16, dasar - y, 6, 6));
                } else {
                    double r = i == terpilih ? 5.5 : 3.5;
                    g2.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
                }
                // Angka deret tambahan disembunyikan bila akan menimpa angka deret pertama.
                int yUtama = posisiY(0, i);
                if (s == 0 || Math.abs(yUtama - y) >= 12) {
                    String angka = String.valueOf(d.nilai()[i]);
                    g2.drawString(angka, x - fm.stringWidth(angka) / 2, y - 6);
                }
            }
        }

        if (terpilih >= 0) {
            gambarBalon(g2);
        }
        g2.dispose();
    }

    /** Balon rincian di samping titik yang diklik, digeser seperlunya agar tetap di dalam komponen. */
    private void gambarBalon(Graphics2D g2) {
        g2.setFont(Fonts.sans(10.5f, java.awt.Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        String[] baris = new String[deret.size() + 1];
        baris[0] = label.get(terpilih);
        for (int s = 0; s < deret.size(); s++) {
            baris[s + 1] = deret.get(s).nama() + ": " + deret.get(s).nilai()[terpilih];
        }
        int lebar = 0;
        for (String b : baris) {
            lebar = Math.max(lebar, fm.stringWidth(b));
        }
        lebar += 14;
        int tinggi = baris.length * fm.getHeight() + 8;
        int x = posisiX(terpilih) + 12;
        if (x + lebar > getWidth()) {
            x = Math.max(0, posisiX(terpilih) - 12 - lebar);
        }
        int y = posisiY(deretTerpilih, terpilih) - tinggi / 2;
        y = Math.max(0, Math.min(y, getHeight() - tinggi));
        g2.setColor(TEKS);
        g2.fill(new RoundRectangle2D.Double(x, y, lebar, tinggi, 8, 8));
        g2.setColor(Color.WHITE);
        for (int i = 0; i < baris.length; i++) {
            g2.drawString(baris[i], x + 7, y + 4 + fm.getAscent() + i * fm.getHeight());
        }
    }
}
