package com.campusfind;

import com.campusfind.service.Matching.MatchingStrategy;
import com.campusfind.service.Matching.TokenOverlapStrategy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada TokenOverlapStrategy. */
@DisplayName("Pengujian TokenOverlapStrategy")
class TokenOverlapStrategyTest {

    private MatchingStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new TokenOverlapStrategy();
    }

    @Test
    @DisplayName("Kecocokan persis menghasilkan skor 100")
    void testExactMatch() {
        int skor = strategy.skor("bluetooth airpods pro", "bluetooth airpods pro");
        assertEquals(100, skor);
    }

    @Test
    @DisplayName("Kecocokan parsial menghasilkan skor di antara 1 dan 99")
    void testPartialMatch() {
        // Ciri rahasia: "bluetooth", "airpods", "pro" (3 token)
        // Ciri khusus: "airpods", "warna", "putih"
        // Irisan: "airpods" (1 token) -> 1/3 * 100 = 33
        int skor = strategy.skor("bluetooth airpods pro", "airpods warna putih");
        assertTrue(skor > 0 && skor < 100);
        assertEquals(33, skor);
    }

    @Test
    @DisplayName("Tidak ada token cocok menghasilkan skor 0")
    void testNoMatch() {
        int skor = strategy.skor("bluetooth airpods", "samsung galaxy");
        assertEquals(0, skor);
    }

    @Test
    @DisplayName("Ciri rahasia null menghasilkan skor 0")
    void testNullRahasia() {
        int skor = strategy.skor(null, "anything");
        assertEquals(0, skor);
    }

    @Test
    @DisplayName("Ciri rahasia kosong menghasilkan skor 0")
    void testEmptyRahasia() {
        int skor = strategy.skor("", "anything");
        assertEquals(0, skor);
    }

    @Test
    @DisplayName("Token pendek (< 2 karakter) diabaikan")
    void testShortTokensIgnored() {
        // "a" dan "b" disaring karena panjangnya < 2. Sisa "cd" (1 token).
        // Irisan dengan "cd" adalah 1 / 1 * 100 = 100.
        int skor = strategy.skor("a b cd", "cd");
        assertEquals(100, skor);
    }

    @Test
    @DisplayName("Sinonim dan toleransi typo (Levenshtein <= 1) tetap terdeteksi")
    void testSinonimDanTypo() {
        int skorSinonim = strategy.skor("dompet hitam", "black wallet");
        assertEquals(100, skorSinonim);

        int skorTypo = strategy.skor("stiker bintang", "stikr bntang");
        // "stiker" (6 char) ~ "stikr" (5 char, dist 1); "bintang" (7) ~ "bntang" (6, dist 1)
        assertEquals(100, skorTypo);
    }

    @Test
    @DisplayName("Klaim palsu yang hanya menebak kata umum (stopword) mendapat skor 0")
    void testKlaimPalsuKataUmum() {
        int skor = strategy.skor("gantungan kunci stiker bintang", "ada merk dan warna yang di itu");
        assertEquals(0, skor);
    }

    @Test
    @DisplayName("analisis merinci kata cocok dan tidak cocok beserta persentasenya")
    void analisisMerinciKata() {
        var hasil = new TokenOverlapStrategy().analisis("goresan di casing, stiker kucing", "ada baret pada case");

        assertEquals(50, hasil.skor());
        assertEquals(java.util.List.of("goresan", "casing"), hasil.kataCocok());
        assertEquals(java.util.List.of("stiker", "kucing"), hasil.kataTidakCocok());
    }

    @Test
    @DisplayName("analisis tanpa ciri dari penemu ditandai tidak dapat dinilai")
    void analisisTanpaCiriPenemu() {
        org.junit.jupiter.api.Assertions.assertFalse(
                new TokenOverlapStrategy().analisis(null, "casing hitam").dapatDinilai());
    }
}
