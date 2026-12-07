package com.campusfind.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Pilihan waktu layanan untuk jadwal serah terima barang. */
public enum SesiLayanan {
    /** Membuat instance PAGI. */
    PAGI("Sesi Pagi", LocalTime.of(8, 30), LocalTime.of(10, 30)),
    SIANG("Sesi Siang", LocalTime.of(13, 30), LocalTime.of(15, 30));

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("H.mm");

    private final String label;
    private final LocalTime mulai;
    private final LocalTime selesai;

    /** Membuat instance SesiLayanan. */
    SesiLayanan(String label, LocalTime mulai, LocalTime selesai) {
        this.label = label;
        this.mulai = mulai;
        this.selesai = selesai;
    }

    /** Mengembalikan label yang ditampilkan kepada pengguna. */
    public String getLabel() {
        return label + " (" + mulai.format(FORMAT) + " \u2013 " + selesai.format(FORMAT) + " WIB)";
    }

    /** Mengambil mulai. */
    public LocalTime getMulai() {
        return mulai;
    }

    /** Mengambil selesai. */
    public LocalTime getSelesai() {
        return selesai;
    }

    /** Membuat representasi teks untuk objek ini. */
    @Override
    public String toString() {
        return getLabel();
    }
}
