package com.campusfind.ui.components;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Layout grid responsif murni Swing untuk kartu berukuran tetap (280 x 540 px)
 * dengan jarak 20 px antar kartu dan perataan tengah horizontal.
 */
public class CardGridLayout implements LayoutManager {

    private final int cardW;
    private final int cardH;
    private final int gap;

    /** Membuat instance CardGridLayout. */
    public CardGridLayout() {
        this(CardTokens.CARD_W, CardTokens.CARD_H, CardTokens.GAP);
    }

    /** Membuat instance CardGridLayout. */
    public CardGridLayout(int cardW, int cardH, int gap) {
        this.cardW = cardW;
        this.cardH = cardH;
        this.gap = gap;
    }

    /** Menambahkan komponen ke dalam layout. */
    @Override
    public void addLayoutComponent(String name, Component comp) {
        // tidak diperlukan
    }

    /** Menghapus komponen dari layout. */
    @Override
    public void removeLayoutComponent(Component comp) {
        // tidak diperlukan
    }

    /** Menghitung ukuran preferensi container. */
    @Override
    public Dimension preferredLayoutSize(Container parent) {
        Insets ins = parent.getInsets();
        int count = visibleCount(parent);
        int parentW = parent.getWidth();
        if (parentW <= 0 && parent.getParent() != null) {
            parentW = parent.getParent().getWidth();
        }
        int availW = parentW > 0 ? Math.max(cardW, parentW - ins.left - ins.right) : (cardW * 3 + gap * 2);
        int cols = Math.max(1, (availW + gap) / (cardW + gap));
        int rows = count == 0 ? 1 : (int) Math.ceil(count / (double) cols);

        int prefW = ins.left + ins.right + cols * cardW + Math.max(0, cols - 1) * gap;
        int prefH = ins.top + ins.bottom + rows * cardH + Math.max(0, rows - 1) * gap;
        return new Dimension(prefW, prefH);
    }

    /** Menghitung ukuran minimum container. */
    @Override
    public Dimension minimumLayoutSize(Container parent) {
        Insets ins = parent.getInsets();
        return new Dimension(cardW + ins.left + ins.right, cardH + ins.top + ins.bottom);
    }

    /** Menata posisi komponen anak di dalam container. */
    @Override
    public void layoutContainer(Container parent) {
        Insets ins = parent.getInsets();
        int availW = Math.max(cardW, parent.getWidth() - ins.left - ins.right);
        int cols = Math.max(1, (availW + gap) / (cardW + gap));
        int totalGridW = cols * cardW + (cols - 1) * gap;
        int startX = ins.left + Math.max(0, (availW - totalGridW) / 2);

        int col = 0;
        int row = 0;
        for (int i = 0; i < parent.getComponentCount(); i++) {
            Component c = parent.getComponent(i);
            if (!c.isVisible()) {
                continue;
            }
            int x = startX + col * (cardW + gap);
            int y = ins.top + row * (cardH + gap);
            c.setBounds(x, y, cardW, cardH);
            col++;
            if (col >= cols) {
                col = 0;
                row++;
            }
        }
    }

    /** Menjalankan fungsi visible count. */
    private static int visibleCount(Container parent) {
        int n = 0;
        for (int i = 0; i < parent.getComponentCount(); i++) {
            if (parent.getComponent(i).isVisible()) {
                n++;
            }
        }
        return n;
    }
}
