package com.campusfind.service;

import java.util.Set;

/**
 * Utilitas pencocokan fuzzy berbasis Levenshtein Distance dan kombinasi token similarity.
 */
public final class FuzzyMatcher {

    private FuzzyMatcher() {
    }

    /**
     * Menghitung jarak Levenshtein antara dua string.
     */
    public static int levenshteinDistance(String a, String b) {
        String s1 = a == null ? "" : a;
        String s2 = b == null ? "" : b;
        if (s1.equals(s2)) {
            return 0;
        }
        if (s1.isEmpty()) {
            return s2.length();
        }
        if (s2.isEmpty()) {
            return s1.length();
        }

        int[] prev = new int[s2.length() + 1];
        int[] curr = new int[s2.length() + 1];
        for (int j = 0; j <= s2.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= s1.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[s2.length()];
    }

    /**
     * Menghitung skor kemiripan fuzzy dua string pada rentang 0–100.
     */
    public static int similarityScore(String raw1, String raw2) {
        String s1 = TextNormalizer.normalizeWithSynonyms(raw1);
        String s2 = TextNormalizer.normalizeWithSynonyms(raw2);
        if (s1.isEmpty() || s2.isEmpty()) {
            return 0;
        }
        if (s1.equals(s2)) {
            return 100;
        }
        int maxLen = Math.max(s1.length(), s2.length());
        int dist = levenshteinDistance(s1, s2);
        double ratio = Math.max(0.0, 1.0 - ((double) dist / maxLen));
        return (int) Math.round(ratio * 100.0);
    }

    /**
     * Menghitung kemiripan hibrida (token overlap + fuzzy token match) pada rentang 0.0–1.0.
     */
    public static double hybridSimilarity(String text1, String text2) {
        Set<String> tokens1 = TextNormalizer.tokenize(text1);
        Set<String> tokens2 = TextNormalizer.tokenize(text2);
        if (tokens1.isEmpty() || tokens2.isEmpty()) {
            return 0.0;
        }

        double matchedScore1 = sumBestMatches(tokens1, tokens2);
        double matchedScore2 = sumBestMatches(tokens2, tokens1);
        double diceHybrid = (matchedScore1 + matchedScore2) / (tokens1.size() + tokens2.size());

        // Tambahan sinyal frasa utuh untuk typo pada kata tunggal / nama pendek
        double phraseScore = similarityScore(text1, text2) / 100.0;
        if (tokens1.size() == 1 && tokens2.size() == 1) {
            return Math.max(diceHybrid, phraseScore);
        }
        return Math.max(0.0, Math.min(1.0, (0.75 * diceHybrid) + (0.25 * phraseScore)));
    }

    private static double sumBestMatches(Set<String> source, Set<String> target) {
        double sum = 0.0;
        for (String t1 : source) {
            if (target.contains(t1)) {
                sum += 1.0;
                continue;
            }
            double best = 0.0;
            for (String t2 : target) {
                int maxLen = Math.max(t1.length(), t2.length());
                if (maxLen < 4) {
                    continue;
                }
                int dist = levenshteinDistance(t1, t2);
                int maxAllowed = maxLen >= 7 ? 2 : 1;
                if (dist <= maxAllowed) {
                    double sim = 1.0 - ((double) dist / maxLen);
                    if (sim > best) {
                        best = sim;
                    }
                }
            }
            sum += best;
        }
        return sum;
    }
}
