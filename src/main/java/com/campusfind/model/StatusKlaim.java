package com.campusfind.model;

public enum StatusKlaim {
    DIAJUKAN("Diajukan"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak"),
    DIBATALKAN("Dibatalkan"),
    SELESAI("Selesai");

    private final String label;

    StatusKlaim(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
