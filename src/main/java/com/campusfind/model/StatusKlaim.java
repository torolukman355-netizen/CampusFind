package com.campusfind.model;

/** Daftar status untuk proses pengajuan klaim barang. */
public enum StatusKlaim {
    /** Membuat instance DIAJUKAN. */
    DIAJUKAN("Diajukan"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak"),
    DIBATALKAN("Dibatalkan"),
    SELESAI("Selesai");

    private final String label;

    /** Membuat instance StatusKlaim. */
    StatusKlaim(String label) {
        this.label = label;
    }

    /** Mengembalikan label yang ditampilkan kepada pengguna. */
    public String getLabel() {
        return label;
    }
}
