package com.campusfind.model;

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

    /** Mengambil label. */
    public String getLabel() {
        return label;
    }
}
