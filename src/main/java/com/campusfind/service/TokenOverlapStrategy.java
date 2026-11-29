package com.campusfind.service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementasi {@link MatchingStrategy} berbasis token-overlap dengan
 * penghapusan stopword, normalisasi sinonim, dan toleransi salah ketik (Levenshtein <= 1).
 */
public class TokenOverlapStrategy implements MatchingStrategy {

    private static final Set<String> STOPWORDS = Set.of(
            "dan", "yang", "merk", "warna", "ada", "di", "ke", "dari", "itu", "ini", "dengan", "pada"
    );

    private static final Map<String, String> SYNONYMS = Map.ofEntries(
            Map.entry("black", "hitam"),
            Map.entry("blue", "biru"),
            Map.entry("red", "merah"),
            Map.entry("white", "putih"),
            Map.entry("green", "hijau"),
            Map.entry("yellow", "kuning"),
            Map.entry("silver", "perak"),
            Map.entry("gray", "abu"),
            Map.entry("grey", "abu"),
            Map.entry("wallet", "dompet"),
            Map.entry("key", "kunci"),
            Map.entry("bag", "tas"),
            Map.entry("phone", "hp"),
            Map.entry("handphone", "hp"),
            Map.entry("bottle", "botol"),
            Map.entry("tumbler", "botol"),
            Map.entry("card", "kartu"),
            Map.entry("glasses", "kacamata")
    );

    @Override
    public int skor(String ciriRahasia, String ciriKhusus) {
        if (ciriRahasia == null || ciriRahasia.isBlank()) {
            return 0;
        }

        Set<String> rahasiaTokens = tokenize(ciriRahasia);
        if (rahasiaTokens.isEmpty()) {
            return 0;
        }

        Set<String> khususTokens = tokenize(ciriKhusus);

        long intersectionCount = rahasiaTokens.stream()
                .filter(target -> matchesAny(target, khususTokens))
                .count();

        return (int) Math.round((double) intersectionCount / rahasiaTokens.size() * 100);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return Arrays.stream(lower.split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2 && !STOPWORDS.contains(t))
                .map(t -> SYNONYMS.getOrDefault(t, t))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean matchesAny(String target, Set<String> candidates) {
        if (candidates.contains(target)) {
            return true;
        }
        if (target.length() < 5) {
            return false;
        }
        for (String candidate : candidates) {
            if (candidate.length() >= 5 && levenshteinDistance(target, candidate) <= 1) {
                return true;
            }
        }
        return false;
    }

    private static int levenshteinDistance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }
}
