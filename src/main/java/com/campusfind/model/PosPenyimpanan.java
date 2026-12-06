package com.campusfind.model;

import java.io.Serializable;
import java.util.Objects;

public class PosPenyimpanan implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nama;
    private final String lokasiPenyerahan;
    private final String labelPendek;

    /** Membuat instance PosPenyimpanan. */
    public PosPenyimpanan(String id, String nama, String lokasiPenyerahan, String labelPendek) {
        this.id = id;
        this.nama = nama;
        this.lokasiPenyerahan = lokasiPenyerahan;
        this.labelPendek = labelPendek;
    }

    /** Mengambil id. */
    public String getId() {
        return id;
    }

    /** Mengambil nama. */
    public String getNama() {
        return nama;
    }

    /** Mengambil lokasi penyerahan. */
    public String getLokasiPenyerahan() {
        return lokasiPenyerahan;
    }

    /** Mengambil label pendek. */
    public String getLabelPendek() {
        return labelPendek;
    }

    /** Membandingkan kesetaraan objek ini dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PosPenyimpanan that = (PosPenyimpanan) o;
        return Objects.equals(id, that.id);
    }

    /** Menghasilkan nilai hash untuk objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
