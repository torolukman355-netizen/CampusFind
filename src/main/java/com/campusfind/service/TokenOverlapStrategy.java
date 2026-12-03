package com.campusfind.service;

import com.campusfind.model.HasilKecocokanCiri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Implementasi {@link MatchingStrategy} berbasis token-overlap dengan
 * normalisasi dan sinonim dari {@link TextNormalizer}, serta toleransi salah ketik (Levenshtein <= 1).
 */
public class TokenOverlapStrategy implements MatchingStrategy {

    /** Kata tambahan yang tidak membedakan barang, di luar stopword {@link TextNormalizer}. */
    private static final Set<String> KATA_UMUM = Set.of("merk", "merek", "warna", "berwarna");

    @Override
    public int skor(String ciriRahasia, String ciriKhusus) {
        return analisis(ciriRahasia, ciriKhusus).skor();
    }

    /**
     * Membandingkan kedua teks dan merinci kata mana yang cocok.
     * Skor = jumlah kata ciri penemu yang disebut pemilik / seluruh kata ciri penemu.
     */
    public HasilKecocokanCiri analisis(String ciriRahasia, String ciriKhusus) {
        Map<String, String> penemu = tokenize(ciriRahasia);
        Set<String> pemilik = tokenize(ciriKhusus).keySet();

        List<String> cocok = new ArrayList<>();
        List<String> tidakCocok = new ArrayList<>();
        penemu.forEach((token, kataAsli) ->
                (matchesAny(token, pemilik) ? cocok : tidakCocok).add(kataAsli));

        int skor = penemu.isEmpty() ? 0
                : (int) Math.round((double) cocok.size() / penemu.size() * 100);
        return new HasilKecocokanCiri(skor, cocok, tidakCocok);
    }

    /** Memetakan token ternormalisasi ke kata asli (untuk ditampilkan ke petugas). */
    private Map<String, String> tokenize(String text) {
        Map<String, String> hasil = new LinkedHashMap<>();
        for (String kata : TextNormalizer.normalize(text).split(" ")) {
            if (KATA_UMUM.contains(kata)) {
                continue;
            }
            for (String token : TextNormalizer.tokenize(kata)) {
                hasil.putIfAbsent(token, kata);
            }
        }
        return hasil;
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
