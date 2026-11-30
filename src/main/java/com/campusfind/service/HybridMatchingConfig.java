package com.campusfind.service;

/**
 * Konfigurasi bobot atribut, jendela waktu, dan ambang klasifikasi untuk Hybrid Smart Matching.
 */
public final class HybridMatchingConfig {

    private final int weightNama;
    private final int weightDeskripsi;
    private final int weightKategori;
    private final int weightLokasi;
    private final int weightWaktu;
    private final int weightAtributSpesifik;
    private final int maxHariKedekatanWaktu;
    private final int thresholdSangatCocok;
    private final int thresholdCukupCocok;

    public HybridMatchingConfig(int weightNama,
                                int weightDeskripsi,
                                int weightKategori,
                                int weightLokasi,
                                int weightWaktu,
                                int weightAtributSpesifik,
                                int maxHariKedekatanWaktu,
                                int thresholdSangatCocok,
                                int thresholdCukupCocok) {
        int total = weightNama + weightDeskripsi + weightKategori
                + weightLokasi + weightWaktu + weightAtributSpesifik;
        if (total != 100) {
            throw new IllegalArgumentException("Total bobot harus 100%, saat ini: " + total + "%");
        }
        if (maxHariKedekatanWaktu < 0) {
            throw new IllegalArgumentException("maxHariKedekatanWaktu tidak boleh negatif.");
        }
        if (thresholdCukupCocok < 0 || thresholdSangatCocok < thresholdCukupCocok || thresholdSangatCocok > 100) {
            throw new IllegalArgumentException("Ambang klasifikasi tidak valid.");
        }
        this.weightNama = weightNama;
        this.weightDeskripsi = weightDeskripsi;
        this.weightKategori = weightKategori;
        this.weightLokasi = weightLokasi;
        this.weightWaktu = weightWaktu;
        this.weightAtributSpesifik = weightAtributSpesifik;
        this.maxHariKedekatanWaktu = maxHariKedekatanWaktu;
        this.thresholdSangatCocok = thresholdSangatCocok;
        this.thresholdCukupCocok = thresholdCukupCocok;
    }

    public static HybridMatchingConfig defaultConfig() {
        return new HybridMatchingConfig(
                25, // Nama barang
                20, // Deskripsi barang
                10, // Kategori barang
                15, // Lokasi kejadian
                10, // Waktu kejadian
                20, // Atribut spesifik
                ServicePolicy.MAX_HARI_KEDEKATAN_WAKTU,
                85,
                ServicePolicy.MIN_SKOR_KANDIDAT
        );
    }

    public int getWeightNama() {
        return weightNama;
    }

    public int getWeightDeskripsi() {
        return weightDeskripsi;
    }

    public int getWeightKategori() {
        return weightKategori;
    }

    public int getWeightLokasi() {
        return weightLokasi;
    }

    public int getWeightWaktu() {
        return weightWaktu;
    }

    public int getWeightAtributSpesifik() {
        return weightAtributSpesifik;
    }

    public int getMaxHariKedekatanWaktu() {
        return maxHariKedekatanWaktu;
    }

    public int getThresholdSangatCocok() {
        return thresholdSangatCocok;
    }

    public int getThresholdCukupCocok() {
        return thresholdCukupCocok;
    }

    public String klasifikasi(int skor) {
        if (skor >= thresholdSangatCocok) {
            return "Sangat cocok";
        }
        if (skor >= thresholdCukupCocok) {
            return "Cukup cocok";
        }
        return "Kurang cocok";
    }
}
