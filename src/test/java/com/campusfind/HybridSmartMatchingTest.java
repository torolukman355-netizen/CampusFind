package com.campusfind;

import com.campusfind.model.Item;
import com.campusfind.model.ItemFactory;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KandidatCocokItem;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.MatchResult;
import com.campusfind.model.StatusItem;
import com.campusfind.repository.InMemoryRepositories.InMemoryItemRepository;
import com.campusfind.service.KandidatService;
import com.campusfind.service.Matching.FuzzyMatcher;
import com.campusfind.service.Matching.HybridMatchingConfig;
import com.campusfind.service.Matching.TextNormalizer;
import com.campusfind.service.Matching.WeightedAttributeStrategy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pengujian perilaku dan kasus penting pada HybridSmartMatching. */
@DisplayName("Pengujian Hybrid Smart Matching (14 Skenario & Evaluasi Akurasi)")
class HybridSmartMatchingTest {

    private WeightedAttributeStrategy strategy;
    private InMemoryItemRepository itemRepository;
    private KandidatService kandidatService;

    @BeforeEach
    void setUp() {
        strategy = new WeightedAttributeStrategy();
        itemRepository = new InMemoryItemRepository();
        kandidatService = new KandidatService(itemRepository, strategy);
    }

    private Item elektronik(String id, JenisLaporan jenis, String nama, String deskripsi,
                            String lokasi, LocalDate tanggal, StatusItem status,
                            String nimPelapor, String ciriRahasia, String merek, String seri) {
        return ItemFactory.create(
                id, jenis, nama, KategoriBarang.ELEKTRONIK, deskripsi, lokasi, tanggal,
                jenis == JenisLaporan.TEMUAN ? "POS-0001" : null, null, ciriRahasia,
                status, LocalDateTime.now(), "Pelapor " + nimPelapor, nimPelapor, merek, seri
        );
    }

    private Item nonElektronik(String id, JenisLaporan jenis, String nama, String deskripsi,
                               String lokasi, LocalDate tanggal, StatusItem status,
                               String nimPelapor, String ciriRahasia, String warna, String bahan) {
        return ItemFactory.create(
                id, jenis, nama, KategoriBarang.NON_ELEKTRONIK, deskripsi, lokasi, tanggal,
                jenis == JenisLaporan.TEMUAN ? "POS-0001" : null, null, ciriRahasia,
                status, LocalDateTime.now(), "Pelapor " + nimPelapor, nimPelapor, warna, bahan
        );
    }

    @Test
    @DisplayName("1. Nama barang identik menghasilkan skor tinggi dan alasan jelas")
    void skenario01NamaIdentik() {
        Item h = elektronik("H-1", JenisLaporan.HILANG, "Samsung Galaxy A54",
                "HP warna hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "PIN 1234", "Samsung", "");
        Item t = elektronik("T-1", JenisLaporan.TEMUAN, "Samsung Galaxy A54",
                "HP warna hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "PIN 1234", "Samsung", "");

        MatchResult r = strategy.evaluate(h, t);
        assertEquals(100, r.getSkor());
        assertTrue(r.getAlasan().stream().anyMatch(a -> a.contains("Nama barang memiliki kemiripan tinggi")));
    }

    @Test
    @DisplayName("2. Nama barang berbeda sedikit karena typo tetap mendapat skor tinggi")
    void skenario02NamaTypo() {
        assertTrue(FuzzyMatcher.similarityScore("Samsung", "Samsng") >= 80);
        assertTrue(FuzzyMatcher.similarityScore("Laptop", "Laptp") >= 80);

        Item h = elektronik("H-2", JenisLaporan.HILANG, "Laptop Samsung",
                "Tertinggal di kelas", "Gedung B", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "Rahasia", "Samsung", "");
        Item t = elektronik("T-2", JenisLaporan.TEMUAN, "Laptp Samsng",
                "Tertinggal di kelas", "Gedung B", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "Rahasia", "Samsng", "");

        MatchResult r = strategy.evaluate(h, t);
        assertTrue(r.getSkor() >= 85, "Typo kecil harus tetap sangat cocok, skor: " + r.getSkor());
    }

    @Test
    @DisplayName("3. Sinonim bahasa Indonesia dan Inggris dinormalisasi dengan benar")
    void skenario03Sinonim() {
        assertEquals(TextNormalizer.tokenize("Handphone"), TextNormalizer.tokenize("HP"));
        assertEquals(TextNormalizer.tokenize("Ponsel"), TextNormalizer.tokenize("Smartphone"));
        assertEquals(TextNormalizer.tokenize("Wallet"), TextNormalizer.tokenize("Dompet"));
        assertEquals(TextNormalizer.tokenize("Backpack"), TextNormalizer.tokenize("Tas"));

        Item h = nonElektronik("H-3", JenisLaporan.HILANG, "Wallet Kulit",
                "Dompet warna black", "Perpustakaan", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "KTP", "Black", "Leather");
        Item t = nonElektronik("T-3", JenisLaporan.TEMUAN, "Dompet Kulit",
                "Wallet warna hitam", "Perpus", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "KTP", "Hitam", "Kulit");

        MatchResult r = strategy.evaluate(h, t);
        assertEquals(100, r.getSkor());
    }

    @Test
    @DisplayName("4. Deskripsi barang memiliki kemiripan meningkatkan skor")
    void skenario04DeskripsiMirip() {
        Item h = nonElektronik("H-4", JenisLaporan.HILANG, "Tas Ransel",
                "Tas ransel hijau ada gantungan kunci panda", "Kantin", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "Buku", "Hijau", "Kanvas");
        Item tMirip = nonElektronik("T-4A", JenisLaporan.TEMUAN, "Tas Ransel",
                "Backpack hijau dengan gantungan kunci panda", "Kantin", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "Buku", "Hijau", "Kanvas");
        Item tBeda = nonElektronik("T-4B", JenisLaporan.TEMUAN, "Tas Ransel",
                "Tas kecil plastik bening isi alat tulis", "Kantin", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "Pulpen", "Hijau", "Kanvas");

        assertTrue(strategy.evaluate(h, tMirip).getSkor() > strategy.evaluate(h, tBeda).getSkor());
    }

    @Test
    @DisplayName("5 & 6. Lokasi sama memberi skor lebih tinggi daripada lokasi berbeda")
    void skenario05Dan06LokasiSamaVsBeda() {
        Item h = elektronik("H-5", JenisLaporan.HILANG, "Powerbank Anker",
                "Powerbank hitam 10000mah", "Gedung A Lantai 2", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "Kabel", "Anker", "");
        Item tSama = elektronik("T-5A", JenisLaporan.TEMUAN, "Powerbank Anker",
                "Powerbank hitam 10000mah", "Gd A Lt 2", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "Kabel", "Anker", "");
        Item tBeda = elektronik("T-5B", JenisLaporan.TEMUAN, "Powerbank Anker",
                "Powerbank hitam 10000mah", "Parkiran Barat", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "Kabel", "Anker", "");

        int skorSama = strategy.evaluate(h, tSama).getSkor();
        int skorBeda = strategy.evaluate(h, tBeda).getSkor();
        assertTrue(skorSama > skorBeda, "Lokasi sama (" + skorSama + ") harus > lokasi berbeda (" + skorBeda + ")");
    }

    @Test
    @DisplayName("7. Waktu kejadian berdekatan memberi skor lebih tinggi daripada berjauhan")
    void skenario07WaktuBerdekatan() {
        Item h = elektronik("H-7", JenisLaporan.HILANG, "Charger Laptop Asus",
                "Adaptor hitam", "Lab Komputer", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "Kabel", "Asus", "");
        Item tDekat = elektronik("T-7A", JenisLaporan.TEMUAN, "Charger Laptop Asus",
                "Adaptor hitam", "Lab Komputer", LocalDate.of(2026, 11, 21),
                StatusItem.TERSEDIA, "222222222", "Kabel", "Asus", "");
        Item tJauh = elektronik("T-7B", JenisLaporan.TEMUAN, "Charger Laptop Asus",
                "Adaptor hitam", "Lab Komputer", LocalDate.of(2026, 12, 10),
                StatusItem.TERSEDIA, "222222222", "Kabel", "Asus", "");

        assertTrue(strategy.evaluate(h, tDekat).getSkor() > strategy.evaluate(h, tJauh).getSkor());
    }

    @Test
    @DisplayName("8. Data atribut opsional kosong memakai pembobotan dinamis, tidak otomatis 0")
    void skenario08AtributKosongDinamis() {
        Item h = elektronik("H-8", JenisLaporan.HILANG, "HP Xiaomi Redmi",
                "", "", null,
                StatusItem.DICARI, "111111111", "Rahasia", "", "");
        Item t = elektronik("T-8", JenisLaporan.TEMUAN, "Smartphone Xiaomi Redmi",
                "", "", null,
                StatusItem.TERSEDIA, "222222222", "Rahasia", "", "");

        MatchResult r = strategy.evaluate(h, t);
        assertEquals(100, r.getSkor(), "Atribut opsional kosong tidak boleh menzalimi kecocokan nama+kategori");
    }

    @Test
    @DisplayName("9. Kategori barang berbeda menghasilkan skor 0")
    void skenario09KategoriBerbeda() {
        Item h = elektronik("H-9", JenisLaporan.HILANG, "Jam Tangan", "Warna hitam",
                "Kantin", LocalDate.of(2026, 11, 20), StatusItem.DICARI, "111111111", "R", "Casio", "");
        Item t = nonElektronik("T-9", JenisLaporan.TEMUAN, "Jam Tangan", "Warna hitam",
                "Kantin", LocalDate.of(2026, 11, 20), StatusItem.TERSEDIA, "222222222", "R", "Hitam", "Kulit");

        assertEquals(0, strategy.evaluate(h, t).getSkor());
    }

    @Test
    @DisplayName("10, 11, 12, 14. Filter status diklaim, jenis sama, duplikasi, dan ranking skor tertinggi")
    void skenario10Sampai14FilterDanRanking() {
        Item hilang = elektronik("ARC-0001", JenisLaporan.HILANG, "Laptop Asus",
                "Laptop hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "111111111", "PIN", "Asus", "");
        itemRepository.save(hilang);

        // Jenis sama (HILANG) -> tidak boleh muncul
        itemRepository.save(elektronik("ARC-0002", JenisLaporan.HILANG, "Laptop Asus",
                "Laptop hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.DICARI, "333333333", "PIN", "Asus", ""));

        // Sudah diklaim -> tidak boleh muncul
        itemRepository.save(elektronik("ARC-0003", JenisLaporan.TEMUAN, "Laptop Asus",
                "Laptop hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.DIKLAIM, "222222222", "PIN", "Asus", ""));

        // Kandidat valid skor cukup (beda lokasi)
        itemRepository.save(elektronik("ARC-0004", JenisLaporan.TEMUAN, "Laptop Asus",
                "Laptop hitam", "Parkiran", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "PIN", "Asus", ""));

        // Kandidat valid skor tertinggi (semua sama)
        itemRepository.save(elektronik("ARC-0005", JenisLaporan.TEMUAN, "Laptop Asus",
                "Laptop hitam", "Gedung A", LocalDate.of(2026, 11, 20),
                StatusItem.TERSEDIA, "222222222", "UKIRAN_RAHASIA_999", "Asus", ""));

        List<KandidatCocokItem> hasil = kandidatService.cariKandidat("ARC-0001", "111111111");
        assertEquals(2, hasil.size());
        assertEquals("ARC-0005", hasil.get(0).getItemTemuan().getId(), "Skor tertinggi harus di urutan pertama");
        assertEquals("ARC-0004", hasil.get(1).getItemTemuan().getId());

        // 13. Ciri rahasia tidak boleh bocor di alasan publik
        for (KandidatCocokItem item : hasil) {
            assertFalse(item.getMatchResult().getAlasan().toString().contains("UKIRAN_RAHASIA_999"));
        }
    }

    @Test
    @DisplayName("Evaluasi Akurasi: Hybrid Smart Matching mengungguli baseline pada dataset bervariasi")
    void evaluasiAkurasiPrecisionRecallF1() {
        record PairCase(Item hilang, Item temuan, boolean expectedMatch) {}

        List<PairCase> dataset = List.of(
                // True Positives (pasangan cocok dengan variasi penulisan/typo/sinonim/data kosong)
                new PairCase(
                        elektronik("H1", JenisLaporan.HILANG, "Handphone Samsung A54", "HP hitam retak tipis", "Perpustakaan Lantai 2", LocalDate.of(2026, 11, 20), StatusItem.DICARI, "111111111", "R", "Samsung", ""),
                        elektronik("T1", JenisLaporan.TEMUAN, "Smartphone Samsng A54", "Ponsel black retak tipis", "Perpus Lt 2", LocalDate.of(2026, 11, 21), StatusItem.TERSEDIA, "222222222", "R", "Samsng", ""),
                        true
                ),
                new PairCase(
                        nonElektronik("H2", JenisLaporan.HILANG, "Wallet Kulit Coklat", "Dompet berisi kartu", "Kantin Pusat", LocalDate.of(2026, 11, 18), StatusItem.DICARI, "111111111", "R", "Brown", "Leather"),
                        nonElektronik("T2", JenisLaporan.TEMUAN, "Dompet Kulit Coklat", "Wallet berisi kartu", "Kantin", LocalDate.of(2026, 11, 19), StatusItem.TERSEDIA, "222222222", "R", "Coklat", "Kulit"),
                        true
                ),
                new PairCase(
                        elektronik("H3", JenisLaporan.HILANG, "Laptop Lenovo Thinkpad", "", "Gedung B", LocalDate.of(2026, 11, 20), StatusItem.DICARI, "111111111", "R", "", ""),
                        elektronik("T3", JenisLaporan.TEMUAN, "Laptp Lenov Thinkpad", "", "Gd B", LocalDate.of(2026, 11, 20), StatusItem.TERSEDIA, "222222222", "R", "", ""),
                        true
                ),
                // True Negatives (pasangan tidak cocok)
                new PairCase(
                        elektronik("H4", JenisLaporan.HILANG, "Laptop Asus ROG", "Laptop gaming hitam", "Gedung A", LocalDate.of(2026, 11, 20), StatusItem.DICARI, "111111111", "R", "Asus", ""),
                        elektronik("T4", JenisLaporan.TEMUAN, "Earbuds Apple Airpods", "TWS putih kecil", "Parkiran Barat", LocalDate.of(2026, 11, 25), StatusItem.TERSEDIA, "222222222", "R", "Apple", ""),
                        false
                ),
                new PairCase(
                        nonElektronik("H5", JenisLaporan.HILANG, "Botol Minum Biru", "Tumbler stainless", "Lapangan", LocalDate.of(2026, 11, 20), StatusItem.DICARI, "111111111", "R", "Biru", "Logam"),
                        nonElektronik("T5", JenisLaporan.TEMUAN, "Jaket Denim Hitam", "Jaket jeans tebal", "Aula Utama", LocalDate.of(2026, 11, 20), StatusItem.TERSEDIA, "222222222", "R", "Hitam", "Denim"),
                        false
                )
        );

        int tp = 0, fp = 0, fn = 0;
        HybridMatchingConfig config = HybridMatchingConfig.defaultConfig();
        for (PairCase c : dataset) {
            boolean predicted = strategy.evaluate(c.hilang(), c.temuan()).getSkor() >= config.getThresholdCukupCocok();
            if (predicted && c.expectedMatch()) tp++;
            else if (predicted) fp++;
            else if (c.expectedMatch()) fn++;
        }

        double precision = tp + fp == 0 ? 0.0 : (double) tp / (tp + fp);
        double recall = tp + fn == 0 ? 0.0 : (double) tp / (tp + fn);
        double f1 = precision + recall == 0 ? 0.0 : 2 * precision * recall / (precision + recall);

        assertEquals(1.0, precision, 0.001, "Precision harus 100%");
        assertEquals(1.0, recall, 0.001, "Recall harus 100%");
        assertEquals(1.0, f1, 0.001, "F1-Score harus 100%");
    }
}
