package com.campusfind.service;

import com.campusfind.model.BarangElektronik;
import com.campusfind.model.BarangNonElektronik;
import com.campusfind.model.HasilKecocokanCiri;
import com.campusfind.model.Item;
import com.campusfind.model.MatchResult;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Modul pencocokan barang: kontrak strategi, implementasi token/atribut,
 * konfigurasi hybrid, dan utilitas normalisasi teks. Dikumpulkan dalam satu
 * berkas agar alur smart matching mudah ditelusuri dari kontrak ke algoritma.
 */
public final class Matching {

    /** Membuat instance Matching. */
    private Matching() {
    }

    /**
     * Strategi pencocokan ciri rahasia terhadap ciri khusus yang diklaim.
     */
    public interface MatchingStrategy {

        /**
         * Menghitung skor kecocokan antara ciri rahasia (dari pelapor)
         * dan ciri khusus (dari pengklaim).
         *
         * @param ciriRahasia  ciri rahasia yang disimpan oleh pelapor
         * @param ciriKhusus   ciri khusus yang dideskripsikan oleh pengklaim
         * @return skor kecocokan 0–100
         */
        int skor(String ciriRahasia, String ciriKhusus);
    }

    /**
     * Kontrak strategi pencocokan kandidat antara laporan kehilangan (HILANG) dan barang temuan (TEMUAN).
     * Dipisahkan dari MatchingStrategy yang menilai ciri rahasia vs ciri khusus klaim (ADR-2).
     */
    public interface CandidateMatchingStrategy {

        /**
         * Mengevaluasi kecocokan antara barang hilang dan barang temuan.
         *
         * @param hilang laporan barang hilang
         * @param temuan laporan barang temuan
         * @return {@link MatchResult} hasil evaluasi skor (0-100) dan daftar alasan kecocokan
         */
        MatchResult evaluate(Item hilang, Item temuan);
    }

    /**
     * Implementasi {@link MatchingStrategy} berbasis token-overlap dengan
     * normalisasi dan sinonim dari {@link TextNormalizer}, serta toleransi salah ketik (Levenshtein <= 1).
     */
    public static class TokenOverlapStrategy implements MatchingStrategy {

        /** Kata tambahan yang tidak membedakan barang, di luar stopword {@link TextNormalizer}. */
        private static final Set<String> KATA_UMUM = Set.of("merk", "merek", "warna", "berwarna");

        /** Menghasilkan skor persentase kecocokan dua deskripsi ciri. */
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

        /** Memeriksa kecocokan token persis atau dengan toleransi satu salah ketik. */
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

        /** Menghitung jumlah perubahan minimum untuk mengubah satu kata menjadi kata lain. */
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
    public static class WeightedAttributeStrategy implements CandidateMatchingStrategy {

        private final HybridMatchingConfig config;

        /** Membuat instance WeightedAttributeStrategy. */
        public WeightedAttributeStrategy() {
            this(HybridMatchingConfig.defaultConfig());
        }

        /** Membuat instance WeightedAttributeStrategy. */
        public WeightedAttributeStrategy(HybridMatchingConfig config) {
            this.config = Objects.requireNonNull(config, "config tidak boleh null");
        }

        /** Mengambil config. */
        public HybridMatchingConfig getConfig() {
            return config;
        }

        /** Menghitung skor dan alasan kecocokan dari atribut kedua laporan barang. */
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

        /** Memeriksa apakah teks kosong atau hanya berisi spasi. */
        private static boolean isBlank(String text) {
            return text == null || text.trim().isEmpty();
        }

        /** Menghapus spasi tepi dan mengubah teks null menjadi teks kosong. */
        private static String safeTrim(String text) {
            return text == null ? "" : text.trim();
        }
    }

    /**
     * Konfigurasi bobot atribut, jendela waktu, dan ambang klasifikasi untuk Hybrid Smart Matching.
     */
    public static final class HybridMatchingConfig {

        private final int weightNama;
        private final int weightDeskripsi;
        private final int weightKategori;
        private final int weightLokasi;
        private final int weightWaktu;
        private final int weightAtributSpesifik;
        private final int maxHariKedekatanWaktu;
        private final int thresholdSangatCocok;
        private final int thresholdCukupCocok;

        /** Membuat instance HybridMatchingConfig. */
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

        /** Membuat konfigurasi bobot dan ambang pencocokan bawaan. */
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

        /** Mengambil weight nama. */
        public int getWeightNama() {
            return weightNama;
        }

        /** Mengambil weight deskripsi. */
        public int getWeightDeskripsi() {
            return weightDeskripsi;
        }

        /** Mengambil weight kategori. */
        public int getWeightKategori() {
            return weightKategori;
        }

        /** Mengambil weight lokasi. */
        public int getWeightLokasi() {
            return weightLokasi;
        }

        /** Mengambil weight waktu. */
        public int getWeightWaktu() {
            return weightWaktu;
        }

        /** Mengambil weight atribut spesifik. */
        public int getWeightAtributSpesifik() {
            return weightAtributSpesifik;
        }

        /** Mengambil max hari kedekatan waktu. */
        public int getMaxHariKedekatanWaktu() {
            return maxHariKedekatanWaktu;
        }

        /** Mengambil threshold sangat cocok. */
        public int getThresholdSangatCocok() {
            return thresholdSangatCocok;
        }

        /** Mengambil threshold cukup cocok. */
        public int getThresholdCukupCocok() {
            return thresholdCukupCocok;
        }

        /** Mengelompokkan skor menjadi sangat cocok, cukup cocok, atau kurang cocok. */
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

    /**
     * Utilitas pencocokan fuzzy berbasis Levenshtein Distance dan kombinasi token similarity.
     */
    public static final class FuzzyMatcher {

        /** Membuat instance FuzzyMatcher. */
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

        /** Menjumlahkan skor pasangan token terbaik dengan toleransi typo. */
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

    /**
     * Utilitas normalisasi teks dan kamus sinonim untuk Hybrid Smart Matching.
     * <p>
     * Melakukan lowercase, penghapusan tanda baca, normalisasi spasi, penyaringan stopword,
     * serta penyamaan sinonim umum Bahasa Indonesia dan Bahasa Inggris tanpa mengubah makna kata.
     */
    public static final class TextNormalizer {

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

        /** Membuat instance TextNormalizer. */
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
}
