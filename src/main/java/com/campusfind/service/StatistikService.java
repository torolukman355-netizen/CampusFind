package com.campusfind.service;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Klaim;
import com.campusfind.model.StatusItem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Layanan perhitungan statistik kehilangan dan pengembalian barang (US-023).
 */
public class StatistikService {

    private static final DateTimeFormatter MONTH_LABEL_FMT =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("id-ID"));

    /** Menghitung jumlah laporan untuk setiap kategori barang. */
    public Map<KategoriBarang, Long> hitungPerKategori(List<Item> items) {
        Map<KategoriBarang, Long> hasil = new EnumMap<>(KategoriBarang.class);
        for (KategoriBarang kategori : KategoriBarang.values()) {
            hasil.put(kategori, 0L);
        }
        if (items == null || items.isEmpty()) {
            return hasil;
        }
        for (Item item : items) {
            if (item != null && item.getKategori() != null) {
                hasil.merge(item.getKategori(), 1L, Long::sum);
            }
        }
        return hasil;
    }

    /** Menghitung jumlah laporan per bulan kejadian. */
    public Map<String, Long> hitungPerBulan(List<Item> items) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<YearMonth, Long> terurut = new TreeMap<>();
        for (Item item : items) {
            if (item == null) continue;
            YearMonth ym = ekstrakBulan(item);
            if (ym != null) {
                terurut.merge(ym, 1L, Long::sum);
            }
        }
        Map<String, Long> hasil = new LinkedHashMap<>();
        for (Map.Entry<YearMonth, Long> entry : terurut.entrySet()) {
            hasil.put(entry.getKey().format(MONTH_LABEL_FMT), entry.getValue());
        }
        return hasil;
    }

    /** Menghitung jumlah laporan hilang atau temuan sesuai jenis yang diminta. */
    public long hitungPerJenis(List<Item> items, JenisLaporan jenis) {
        if (items == null || jenis == null) {
            return 0L;
        }
        return items.stream()
                .filter(item -> item != null && item.getJenis() == jenis)
                .count();
    }

    /**
     * Menghitung tingkat pengembalian (0 - 100%) berdasarkan jumlah barang dikembalikan
     * dibagi jumlah laporan HILANG terverifikasi (atau total HILANG bila belum ada yang terverifikasi).
     */
    public double hitungTingkatPengembalianPersen(List<Item> items) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        long hilangTerverifikasi = items.stream()
                .filter(i -> i != null && i.getJenis() == JenisLaporan.HILANG)
                .filter(i -> i.getStatus() != StatusItem.DILAPORKAN && i.getStatus() != StatusItem.DITOLAK)
                .count();

        long pembagi = hilangTerverifikasi > 0 ? hilangTerverifikasi : hitungPerJenis(items, JenisLaporan.HILANG);
        if (pembagi == 0) {
            return 0.0;
        }

        long dikembalikan = items.stream()
                .filter(i -> i != null && (i.getStatus() == StatusItem.DIKEMBALIKAN
                        || i.getStatus() == StatusItem.DISERAHKAN))
                .count();

        return Math.min(100.0, (dikembalikan * 100.0) / pembagi);
    }

    /**
     * Menghitung rata-rata durasi (dalam jam) dari laporan dibuat hingga barang diserahterimakan.
     * Tanggal serah terima diambil dari klaim terkait item, karena tanggal tersebut tidak
     * disimpan pada {@link Item}. Mengembalikan 0.0 jika belum ada barang yang dikembalikan.
     */
    public double hitungRataRataWaktuPengembalianJam(List<Item> items, List<Klaim> daftarKlaim) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        Map<String, LocalDate> tanggalSerahPerItem = petaTanggalSerahTerima(daftarKlaim);
        long totalJam = 0L;
        long jumlahSelesai = 0L;

        for (Item item : items) {
            if (item == null) continue;
            if (item.getStatus() == StatusItem.DIKEMBALIKAN || item.getStatus() == StatusItem.DISERAHKAN) {
                LocalDateTime mulai = item.getDibuatPada();
                LocalDate tglSelesai = tanggalSerahPerItem.get(item.getId());
                if (mulai != null && tglSelesai != null) {
                    LocalDateTime akhir = tglSelesai.atTime(17, 0);
                    if (akhir.isBefore(mulai)) {
                        akhir = mulai.plusHours(1);
                    }
                    long jam = Math.max(1L, Duration.between(mulai, akhir).toHours());
                    totalJam += jam;
                    jumlahSelesai++;
                }
            }
        }
        return jumlahSelesai == 0 ? 0.0 : (double) totalJam / jumlahSelesai;
    }

    /** Mengubah rata-rata waktu pengembalian menjadi teks jam atau hari. */
    public String formatRataRataWaktuPengembalian(List<Item> items, List<Klaim> daftarKlaim) {
        double rataJam = hitungRataRataWaktuPengembalianJam(items, daftarKlaim);
        if (rataJam <= 0.0) {
            return "Belum ada";
        }
        if (rataJam < 24.0) {
            return String.format(Locale.US, "%.1f jam", rataJam);
        }
        double hari = rataJam / 24.0;
        return String.format(Locale.US, "%.1f hari", hari);
    }

    /** Memetakan ID barang ke tanggal serah terima klaimnya. */
    private Map<String, LocalDate> petaTanggalSerahTerima(List<Klaim> daftarKlaim) {
        Map<String, LocalDate> hasil = new HashMap<>();
        if (daftarKlaim == null) {
            return hasil;
        }
        for (Klaim klaim : daftarKlaim) {
            if (klaim == null || klaim.getItemId() == null || klaim.getTanggalSerahTerima() == null) {
                continue;
            }
            hasil.putIfAbsent(klaim.getItemId(), klaim.getTanggalSerahTerima());
        }
        return hasil;
    }

    /** Mengambil bulan kejadian, atau bulan pembuatan jika tanggal kejadian kosong. */
    private YearMonth ekstrakBulan(Item item) {
        if (item.getTanggalKejadian() != null) {
            return YearMonth.from(item.getTanggalKejadian());
        }
        if (item.getDibuatPada() != null) {
            return YearMonth.from(item.getDibuatPada());
        }
        return null;
    }

    /**
     * Mengekspor ringkasan statistik dan daftar item ke berkas CSV UTF-8 (R5).
     */
    public Path eksporStatistikCsv(List<Item> items, List<Klaim> daftarKlaim, Path outputFile) throws IOException {
        if (outputFile == null) {
            throw new IllegalArgumentException("Lokasi berkas CSV wajib ditentukan.");
        }
        List<Item> safeItems = items == null ? List.of() : items;
        List<Klaim> safeKlaim = daftarKlaim == null ? List.of() : daftarKlaim;

        StringBuilder sb = new StringBuilder();
        sb.append("Bagian,Metrik,Nilai\n");
        sb.append("Ringkasan,Total Laporan,").append(safeItems.size()).append('\n');
        sb.append("Ringkasan,Barang Hilang,").append(hitungPerJenis(safeItems, JenisLaporan.HILANG)).append('\n');
        sb.append("Ringkasan,Barang Temuan,").append(hitungPerJenis(safeItems, JenisLaporan.TEMUAN)).append('\n');
        sb.append("Ringkasan,Tingkat Pengembalian (%),")
                .append(Math.round(hitungTingkatPengembalianPersen(safeItems))).append('\n');
        sb.append("Ringkasan,Rata-rata Waktu Kembali,")
                .append(csvEscape(formatRataRataWaktuPengembalian(safeItems, safeKlaim))).append('\n');

        for (Map.Entry<KategoriBarang, Long> entry : hitungPerKategori(safeItems).entrySet()) {
            sb.append("Kategori,").append(csvEscape(entry.getKey().getLabel()))
                    .append(',').append(entry.getValue()).append('\n');
        }
        Map<StatusItem, Long> perStatus = new EnumMap<>(StatusItem.class);
        for (StatusItem st : StatusItem.values()) {
            perStatus.put(st, 0L);
        }
        for (Item it : safeItems) {
            if (it != null && it.getStatus() != null) {
                perStatus.merge(it.getStatus(), 1L, Long::sum);
            }
        }
        for (Map.Entry<StatusItem, Long> entry : perStatus.entrySet()) {
            sb.append("Status,").append(csvEscape(entry.getKey().getLabel()))
                    .append(',').append(entry.getValue()).append('\n');
        }

        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }
        Files.writeString(outputFile, sb.toString(), StandardCharsets.UTF_8);
        return outputFile;
    }

    /** Mengapit dan menggandakan tanda kutip agar teks aman ditulis ke CSV. */
    private static String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
