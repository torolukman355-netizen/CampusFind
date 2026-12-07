package com.campusfind.model;

/**
 * Tipe klasifikasi notifikasi sistem CampusFind.
 */
public enum NotificationType {
    /** Membuat instance KLAIM_DITERIMA. */
    KLAIM_DITERIMA("Klaim Diterima"),
    KLAIM_DISETUJUI("Klaim Disetujui"),
    KLAIM_DITOLAK("Klaim Ditolak"),
    KANDIDAT_COCOK("Kandidat Cocok"),
    LAPORAN_DIVERIFIKASI("Laporan Diverifikasi"),
    LAPORAN_DITOLAK("Laporan Ditolak"),
    BARANG_DIKEMBALIKAN("Barang Dikembalikan");

    private final String label;

    /** Membuat instance NotificationType. */
    NotificationType(String label) {
        this.label = label;
    }

    /** Mengembalikan label yang ditampilkan kepada pengguna. */
    public String getLabel() {
        return label;
    }
}