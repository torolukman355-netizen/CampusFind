package com.campusfind.model;

import java.io.Serializable;

/**
 * Kategori barang. Hanya dibedakan menjadi barang elektronik dan
 * non-elektronik; kategori elektronik memakai subclass {@link BarangElektronik}.
 */
public enum KategoriBarang implements Serializable {
    /** Membuat instance ELEKTRONIK. */
    ELEKTRONIK("Elektronik"),
    NON_ELEKTRONIK("Non-Elektronik");

    private final String label;

    /** Membuat instance KategoriBarang. */
    KategoriBarang(String label) {
        this.label = label;
    }

    /** Mengambil label. */
    public String getLabel() {
        return label;
    }
}
