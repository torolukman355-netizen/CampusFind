package com.campusfind.model;

import java.util.List;

/**
 * Rincian perbandingan ciri barang menurut penemu dengan ciri menurut pemilik.
 *
 * @param skor           persentase kecocokan 0–100
 * @param kataCocok      kata ciri dari penemu yang juga disebut pemilik
 * @param kataTidakCocok kata ciri dari penemu yang tidak disebut pemilik
 */
public record HasilKecocokanCiri(int skor, List<String> kataCocok, List<String> kataTidakCocok) {

    public HasilKecocokanCiri {
        kataCocok = List.copyOf(kataCocok);
        kataTidakCocok = List.copyOf(kataTidakCocok);
    }

    /** false jika penemu tidak menuliskan ciri yang bisa dibandingkan. */
    public boolean dapatDinilai() {
        return !kataCocok.isEmpty() || !kataTidakCocok.isEmpty();
    }
}
