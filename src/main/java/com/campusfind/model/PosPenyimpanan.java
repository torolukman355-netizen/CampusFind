package com.campusfind.model;

import java.io.Serializable;
import java.util.Objects;

/** Model pos tempat barang temuan disimpan atau diserahkan. */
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

    /** Mengembalikan ID objek ini. */
    public String getId() {
        return id;
    }

    /** Mengembalikan nama objek ini. */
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

    /** Memeriksa apakah data objek ini sama dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PosPenyimpanan that = (PosPenyimpanan) o;
        return Objects.equals(id, that.id);
    }

    /** Membuat nilai hash berdasarkan data objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
