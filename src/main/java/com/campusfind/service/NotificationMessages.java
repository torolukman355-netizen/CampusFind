package com.campusfind.service;

import com.campusfind.model.Item;
import com.campusfind.model.Klaim;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.SesiLayanan;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Pabrik pesan notifikasi terpusat untuk menjaga konsistensi teks dan kemudahan pengujian (ADR-5).
 */
public final class NotificationMessages {

    private static final DateTimeFormatter TANGGAL_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Membuat instance NotificationMessages. */
    private NotificationMessages() {
        // utility class
    }

    /** Menjalankan fungsi judul klaim diterima. */
    public static String judulKlaimDiterima() {
        return "Klaim Diterima";
    }

    /** Memeriksa apakah i klaim diterima. */
    public static String isiKlaimDiterima(Item item, Klaim klaim, PosPenyimpanan pos, LocalDate tanggal, SesiLayanan sesi) {
        String lokasi = (pos != null) ? pos.getLokasiPenyerahan() : (item != null && item.getTempatPenitipan() != null ? item.getTempatPenitipan() : "-");
        return String.format(
                "Pengajuan klaim %s diterima (kode %s). Datang pada %s, %s, di %s.",
                item.kode(),
                klaim.getId(),
                tanggal.format(TANGGAL_FORMAT),
                sesi.getLabel(),
                lokasi
        );
    }

    /** Menjalankan fungsi judul klaim disetujui. */
    public static String judulKlaimDisetujui() {
        return "Klaim Disetujui";
    }

    /** Memeriksa apakah i klaim disetujui. */
    public static String isiKlaimDisetujui(Item item, Klaim klaim) {
        return String.format(
                "Selamat! Pengajuan klaim Anda (%s) untuk barang %s telah disetujui. Silakan lakukan serah terima sesuai jadwal.",
                klaim.getId(),
                item.kode()
        );
    }

    /** Menjalankan fungsi judul klaim ditolak. */
    public static String judulKlaimDitolak() {
        return "Klaim Ditolak";
    }

    /** Memeriksa apakah i klaim ditolak. */
    public static String isiKlaimDitolak(Item item, Klaim klaim, String alasan) {
        String kodeItem = (item != null) ? item.kode() : "(Barang)";
        return String.format(
                "Pengajuan klaim Anda (%s) untuk barang %s ditolak. Alasan: %s",
                klaim.getId(),
                kodeItem,
                alasan
        );
    }

    /** Menjalankan fungsi judul kandidat cocok. */
    public static String judulKandidatCocok() {
        return "Kandidat Cocok Ditemukan";
    }

    /** Memeriksa apakah i kandidat cocok. */
    public static String isiKandidatCocok(Item hilang, Item temuan, int skor) {
        return String.format(
                "Sistem menemukan barang temuan (%s - %s) yang cocok dengan laporan kehilangan Anda %s (%s).",
                temuan.kode(),
                temuan.getNama(),
                hilang.kode(),
                hilang.getNama()
        );
    }
}
