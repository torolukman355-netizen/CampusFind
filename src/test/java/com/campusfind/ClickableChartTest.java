package com.campusfind;

import com.campusfind.ui.pages.admin.ClickableChart;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.event.MouseEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Pengujian perilaku dan kasus penting pada ClickableChart. */
@DisplayName("Grafik admin yang bisa diklik")
class ClickableChartTest {

    @Test
    @DisplayName("Klik kolom menampilkan jumlahnya, klik ulang menutupnya")
    void klikMenampilkanJumlah() {
        ClickableChart grafik = new ClickableChart(ClickableChart.Jenis.GARIS, List.of("Nov", "Des"), List.of(
                new ClickableChart.Deret("Laporan Masuk", new int[]{4, 7}, Color.BLACK),
                new ClickableChart.Deret("Dikembalikan", new int[]{1, 2}, Color.GREEN)));
        grafik.setSize(300, 150);

        klik(grafik, grafik.posisiX(1));
        assertEquals("Des — Laporan Masuk: 7, Dikembalikan: 2", grafik.rincianTerpilih());

        klik(grafik, grafik.posisiX(1));
        assertNull(grafik.rincianTerpilih());
    }

    private static void klik(ClickableChart grafik, int x) {
        grafik.dispatchEvent(new MouseEvent(grafik, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                0, x, 60, 1, false, MouseEvent.BUTTON1));
    }
}
