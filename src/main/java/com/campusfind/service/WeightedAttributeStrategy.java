package com.campusfind.service;

import com.campusfind.model.BarangElektronik;
import com.campusfind.model.BarangNonElektronik;
import com.campusfind.model.Item;
import com.campusfind.model.MatchResult;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Strategi pencocokan kandidat berbasis <b>Hybrid Smart Matching</b> (US-015, US-026).
 * <p>
 * Menggabungkan:
 * <ul>
 *   <li><b>Text Normalization</b> ({@link TextNormalizer}) untuk lowercase, tanda baca, stopword, dan sinonim ID/EN.</li>
 *   <li><b>Fuzzy Matching</b> ({@link FuzzyMatcher}) berbasis Levenshtein Distance untuk toleransi salah ketik.</li>
 *   <li><b>Weighted Attribute Scoring</b> ({@link HybridMatchingConfig}) dengan bobot bawaan:
 *       Nama (25%), Deskripsi (20%), Kategori (10%), Lokasi (15%), Waktu (10%), Atribut Spesifik (20%).</li>
 *   <li><b>Pembobotan Dinamis</b>: atribut opsional yang kosong tidak menjadi penalti dan bobot aktif
 *       dinormalisasi kembali ke 100%.</li>
 * </ul>
 *
 * <p><b>KEAMANAN KRITIS:</b> Field {@code ciriRahasia} tidak pernah dievaluasi atau disertakan dalam alasan.
 * Nomor seri utuh tidak pernah dibocorkan.
 */
public class WeightedAttributeStrategy implements CandidateMatchingStrategy {

    private final HybridMatchingConfig config;

    public WeightedAttributeStrategy() {
        this(HybridMatchingConfig.defaultConfig());
    }

    public WeightedAttributeStrategy(HybridMatchingConfig config) {
        this.config = Objects.requireNonNull(config, "config tidak boleh null");
    }

    public HybridMatchingConfig getConfig() {
        return config;
    }

    @Override
    public MatchResult evaluate(Item hilang, Item temuan) {
        Objects.requireNonNull(hilang, "Item hilang tidak boleh null");
        Objects.requireNonNull(temuan, "Item temuan tidak boleh null");

        // 1. Gerbang keamanan atribut penting: kategori & nama wajib tersedia, dan kategori harus sama
        if (hilang.getKategori() == null || temuan.getKategori() == null
                || hilang.getKategori() != temuan.getKategori()) {
            return new MatchResult(temuan.getId(), 0, Collections.emptyList());
        }
        if (isBlank(hilang.getNama()) || isBlank(temuan.getNama())) {
            return new MatchResult(temuan.getId(), 0, Collections.emptyList());
        }

        List<String> alasan = new ArrayList<>();
        alasan.add("Kategori sama: " + temuan.getKategori().getLabel());

        // 2. Override: Nomor seri identik pada BarangElektronik -> skor 100 (tanpa membocorkan nomor seri)
        if (hilang instanceof BarangElektronik eHilang && temuan instanceof BarangElektronik eTemuan) {
            String seriHilang = safeTrim(eHilang.getNomorSeri());
            String seriTemuan = safeTrim(eTemuan.getNomorSeri());
            if (!seriHilang.isEmpty() && !seriTemuan.isEmpty() && seriHilang.equalsIgnoreCase(seriTemuan)) {
                alasan.add("Nomor seri identik");
                return new MatchResult(temuan.getId(), 100, alasan);
            }
        }

        double activeWeightSum = 0.0;
        double weightedScoreSum = 0.0;

        // 3. Kategori (10%) - sudah terverifikasi sama
        activeWeightSum += config.getWeightKategori();
        weightedScoreSum += config.getWeightKategori() * 1.0;

        // 4. Nama Barang (25%) - hybrid fuzzy + token similarity
        double simNama = FuzzyMatcher.hybridSimilarity(hilang.getNama(), temuan.getNama());
        activeWeightSum += config.getWeightNama();
        weightedScoreSum += config.getWeightNama() * simNama;
        if (simNama >= 0.85) {
            alasan.add("Nama barang memiliki kemiripan tinggi");
        } else if (simNama >= 0.45) {
            alasan.add("Nama barang memiliki kesamaan kata/penulisan");
        }

        // 5. Deskripsi Barang (20%) - dinamis jika keduanya terisi
        if (!isBlank(hilang.getDeskripsi()) && !isBlank(temuan.getDeskripsi())) {
            double simDeskripsi = FuzzyMatcher.hybridSimilarity(hilang.getDeskripsi(), temuan.getDeskripsi());
            activeWeightSum += config.getWeightDeskripsi();
            weightedScoreSum += config.getWeightDeskripsi() * simDeskripsi;
            if (simDeskripsi >= 0.65) {
                alasan.add("Deskripsi barang memiliki kemiripan tinggi");
            } else if (simDeskripsi >= 0.30) {
                alasan.add("Deskripsi memiliki kesamaan");
            }
        }

        // 6. Lokasi Kejadian (15%) - dinamis jika keduanya terisi
        if (!isBlank(hilang.getLokasiKejadian()) && !isBlank(temuan.getLokasiKejadian())) {
            double simLokasi = FuzzyMatcher.hybridSimilarity(hilang.getLokasiKejadian(), temuan.getLokasiKejadian());
            activeWeightSum += config.getWeightLokasi();
            weightedScoreSum += config.getWeightLokasi() * simLokasi;
            if (simLokasi >= 0.85) {
                alasan.add("Lokasi kejadian sama: " + temuan.getLokasiKejadian());
            } else if (simLokasi >= 0.40) {
                alasan.add("Lokasi kejadian berdekatan/mirip: " + temuan.getLokasiKejadian());
            }
        }

        // 7. Waktu Kejadian (10%) - dinamis jika kedua tanggal tersedia
        if (hilang.getTanggalKejadian() != null && temuan.getTanggalKejadian() != null) {
            activeWeightSum += config.getWeightWaktu();
            long selisihHari = ChronoUnit.DAYS.between(hilang.getTanggalKejadian(), temuan.getTanggalKejadian());
            int maxHari = config.getMaxHariKedekatanWaktu();
            if (selisihHari >= 0 && selisihHari <= maxHari) {
                double simWaktu = (double) (maxHari - selisihHari + 1) / (maxHari + 1);
                weightedScoreSum += config.getWeightWaktu() * simWaktu;
                if (selisihHari == 0) {
                    alasan.add("Ditemukan pada hari yang sama dengan kehilangan");
                } else {
                    alasan.add("Ditemukan " + selisihHari + " hari setelah kehilangan");
                }
            }
        }

        // 8. Atribut Spesifik (20%) - dinamis berdasarkan atribut yang terisi
        if (hilang instanceof BarangElektronik eHilang && temuan instanceof BarangElektronik eTemuan) {
            String merekHilang = safeTrim(eHilang.getMerek());
            String merekTemuan = safeTrim(eTemuan.getMerek());
            if (!merekHilang.isEmpty() && !merekTemuan.isEmpty()) {
                double simMerek = FuzzyMatcher.similarityScore(merekHilang, merekTemuan) / 100.0;
                activeWeightSum += config.getWeightAtributSpesifik();
                weightedScoreSum += config.getWeightAtributSpesifik() * simMerek;
                if (simMerek >= 0.99) {
                    alasan.add("Merek sama: " + eTemuan.getMerek());
                } else if (simMerek >= 0.70) {
                    alasan.add("Merek mirip: " + eTemuan.getMerek());
                }
            }
        } else if (hilang instanceof BarangNonElektronik neHilang && temuan instanceof BarangNonElektronik neTemuan) {
            double halfWeight = config.getWeightAtributSpesifik() / 2.0;

            String warnaHilang = safeTrim(neHilang.getWarna());
            String warnaTemuan = safeTrim(neTemuan.getWarna());
            if (!warnaHilang.isEmpty() && !warnaTemuan.isEmpty()) {
                double simWarna = FuzzyMatcher.similarityScore(warnaHilang, warnaTemuan) / 100.0;
                activeWeightSum += halfWeight;
                weightedScoreSum += halfWeight * simWarna;
                if (simWarna >= 0.85) {
                    alasan.add("Warna sama: " + neTemuan.getWarna());
                }
            }

            String bahanHilang = safeTrim(neHilang.getBahan());
            String bahanTemuan = safeTrim(neTemuan.getBahan());
            if (!bahanHilang.isEmpty() && !bahanTemuan.isEmpty()) {
                double simBahan = FuzzyMatcher.similarityScore(bahanHilang, bahanTemuan) / 100.0;
                activeWeightSum += halfWeight;
                weightedScoreSum += halfWeight * simBahan;
                if (simBahan >= 0.85) {
                    alasan.add("Bahan sama: " + neTemuan.getBahan());
                }
            }
        }

        if (activeWeightSum <= 0.0) {
            return new MatchResult(temuan.getId(), 0, Collections.emptyList());
        }

        int finalSkor = (int) Math.round((weightedScoreSum / activeWeightSum) * 100.0);
        finalSkor = Math.min(100, Math.max(0, finalSkor));
        return new MatchResult(temuan.getId(), finalSkor, alasan);
    }

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private static String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }
}
