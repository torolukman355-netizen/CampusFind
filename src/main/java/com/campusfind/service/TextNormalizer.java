package com.campusfind.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Utilitas normalisasi teks dan kamus sinonim untuk Hybrid Smart Matching.
 * <p>
 * Melakukan lowercase, penghapusan tanda baca, normalisasi spasi, penyaringan stopword,
 * serta penyamaan sinonim umum Bahasa Indonesia dan Bahasa Inggris tanpa mengubah makna kata.
 */
public final class TextNormalizer {

    private static final Set<String> STOPWORDS = Set.of(
            "yang", "di", "dan", "dengan", "ke", "dari", "ini", "itu", "untuk",
            "pada", "adalah", "sebagai", "oleh", "saat", "atau", "juga", "ada",
            "saya", "kami", "dia", "mereka", "nya", "dalam", "atas", "bawah",
            "the", "and", "with", "in", "on", "at", "of", "for", "a", "an"
    );

    private static final Map<String, String> SYNONYMS = Map.ofEntries(
            // Perangkat & barang umum (ID <-> EN <-> singkatan)
            Map.entry("handphone", "hp"),
            Map.entry("ponsel", "hp"),
            Map.entry("smartphone", "hp"),
            Map.entry("phone", "hp"),
            Map.entry("telepon", "hp"),
            Map.entry("wallet", "dompet"),
            Map.entry("backpack", "tas"),
            Map.entry("ransel", "tas"),
            Map.entry("bag", "tas"),
            Map.entry("notebook", "laptop"),
            Map.entry("watch", "jam"),
            Map.entry("smartwatch", "jam"),
            Map.entry("key", "kunci"),
            Map.entry("keys", "kunci"),
            Map.entry("bottle", "botol"),
            Map.entry("tumbler", "botol"),
            Map.entry("card", "kartu"),
            Map.entry("glasses", "kacamata"),
            Map.entry("earphone", "earbuds"),
            Map.entry("headset", "earbuds"),
            Map.entry("tws", "earbuds"),
            // Warna
            Map.entry("black", "hitam"),
            Map.entry("white", "putih"),
            Map.entry("blue", "biru"),
            Map.entry("red", "merah"),
            Map.entry("green", "hijau"),
            Map.entry("yellow", "kuning"),
            Map.entry("brown", "coklat"),
            Map.entry("silver", "perak"),
            Map.entry("gray", "abu"),
            Map.entry("grey", "abu"),
            // Bahan
            Map.entry("leather", "kulit"),
            Map.entry("plastic", "plastik"),
            Map.entry("metal", "logam"),
            Map.entry("stainless", "logam"),
            // Ciri fisik barang
            Map.entry("goresan", "gores"),
            Map.entry("tergores", "gores"),
            Map.entry("baret", "gores"),
            Map.entry("lecet", "gores"),
            Map.entry("scratch", "gores"),
            Map.entry("sticker", "stiker"),
            Map.entry("case", "casing"),
            Map.entry("retakan", "retak"),
            Map.entry("crack", "retak"),
            Map.entry("keychain", "gantungan"),
            // Lokasi kampus umum
            Map.entry("lt", "lantai"),
            Map.entry("gd", "gedung"),
            Map.entry("perpus", "perpustakaan"),
            Map.entry("library", "perpustakaan"),
            Map.entry("canteen", "kantin"),
            Map.entry("parking", "parkiran"),
            Map.entry("parkir", "parkiran")
    );

    private TextNormalizer() {
    }

    /**
     * Menormalisasi teks: lowercase, hapus tanda baca, dan rapikan spasi berlebih.
     */
    public static String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * Memecah teks menjadi himpunan token unik yang sudah dinormalisasi, bebas stopword,
     * dan dipetakan melalui kamus sinonim.
     */
    public static Set<String> tokenize(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return Collections.emptySet();
        }
        return Arrays.stream(normalized.split("\\s+"))
                .filter(t -> t.length() > 1 && !STOPWORDS.contains(t))
                .map(t -> SYNONYMS.getOrDefault(t, t))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * Menormalisasi teks menjadi string token berurutan (berguna untuk perbandingan frasa/fuzzy utuh).
     */
    public static String normalizeWithSynonyms(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return "";
        }
        List<String> tokens = Arrays.stream(normalized.split("\\s+"))
                .filter(t -> !t.isEmpty() && !STOPWORDS.contains(t))
                .map(t -> SYNONYMS.getOrDefault(t, t))
                .toList();
        return String.join(" ", tokens);
    }
}
