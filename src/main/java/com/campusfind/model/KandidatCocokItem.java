package com.campusfind.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Pasangan barang temuan beserta hasil evaluasi kecocokan dengan laporan kehilangan.
 */
public class KandidatCocokItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Item itemTemuan;
    private final MatchResult matchResult;

    /** Membuat instance KandidatCocokItem. */
    public KandidatCocokItem(Item itemTemuan, MatchResult matchResult) {
        this.itemTemuan = Objects.requireNonNull(itemTemuan, "itemTemuan tidak boleh null");
        this.matchResult = Objects.requireNonNull(matchResult, "matchResult tidak boleh null");
    }

    /** Mengambil item temuan. */
    public Item getItemTemuan() {
        return itemTemuan;
    }

    /** Mengambil match result. */
    public MatchResult getMatchResult() {
        return matchResult;
    }

    /** Mengembalikan skor kecocokan. */
    public int getSkor() {
        return matchResult.getSkor();
    }
}
