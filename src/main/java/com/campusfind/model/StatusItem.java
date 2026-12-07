package com.campusfind.model;

/** Daftar status yang menggambarkan tahapan penanganan laporan barang. */
public enum StatusItem {
    /** Membuat instance DILAPORKAN. */
    DILAPORKAN("Dilaporkan"),
    DIVERIFIKASI("Diverifikasi"),
    DITOLAK("Ditolak"),
    COCOK("Cocok"),
    DICARI("Dicari"),
    TERSEDIA("Tersedia"),
    DALAM_PROSES_KLAIM("Dalam Proses Klaim"),
    DIKLAIM("Diklaim"),
    DIKEMBALIKAN("Dikembalikan"),
    DISERAHKAN("Diserahkan");

    private final String label;

    /** Membuat instance StatusItem. */
    StatusItem(String label) {
        this.label = label;
    }

    /** Mengembalikan label yang ditampilkan kepada pengguna. */
    public String getLabel() {
        return label;
    }

    /** Memeriksa boleh berubah ke. */
    public boolean bolehBerubahKe(StatusItem tujuan) {
        if (tujuan == null || this == tujuan) return false;
        return switch (this) {
            case DILAPORKAN -> tujuan == DIVERIFIKASI || tujuan == DITOLAK;
            case DIVERIFIKASI, DICARI, TERSEDIA -> tujuan == COCOK || tujuan == DIKLAIM || tujuan == DALAM_PROSES_KLAIM;
            case COCOK -> tujuan == DIKLAIM || tujuan == DALAM_PROSES_KLAIM;
            case DALAM_PROSES_KLAIM, DIKLAIM -> tujuan == DIKEMBALIKAN || tujuan == DISERAHKAN || tujuan == TERSEDIA;
            case DITOLAK, DIKEMBALIKAN, DISERAHKAN -> false;
        };
    }

    /** Mengembalikan status berikutnya dalam alur penanganan barang. */
    public StatusItem berikutnya() {
        return switch (this) {
            case DILAPORKAN -> DIVERIFIKASI;
            case DIVERIFIKASI, DICARI, TERSEDIA -> COCOK;
            case COCOK -> DIKLAIM;
            case DALAM_PROSES_KLAIM, DIKLAIM -> DIKEMBALIKAN;
            case DITOLAK, DIKEMBALIKAN, DISERAHKAN -> throw new IllegalStateException("Status akhir sudah tercapai dan terkunci.");
        };
    }
}