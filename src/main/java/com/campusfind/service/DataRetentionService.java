package com.campusfind.service;

import com.campusfind.model.Klaim;
import com.campusfind.model.StatusKlaim;
import com.campusfind.repository.Repositories.KlaimRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Kebijakan retensi data (R5): menghapus berkas bukti klaim yang sudah selesai
 * (ditolak/dibatalkan/disetujui) setelah melewati masa retensi tertentu.
 */
public class DataRetentionService {

    private static final Logger LOG = Logger.getLogger(DataRetentionService.class.getName());

    private final Clock clock;

    /** Membuat instance DataRetentionService. */
    public DataRetentionService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock tidak boleh null");
    }

    /**
     * Menghapus berkas bukti lokal untuk klaim berstatus selesai yang lebih tua dari
     * {@code hariRetensiBukti} hari.
     *
     * @return jumlah berkas bukti yang berhasil dihapus
     */
    public int bersihkanBuktiKedaluwarsa(KlaimRepository klaimRepository, int hariRetensiBukti) {
        if (klaimRepository == null || hariRetensiBukti <= 0) {
            return 0;
        }
        LocalDateTime batas = LocalDateTime.now(clock).minusDays(hariRetensiBukti);
        List<Klaim> daftar = klaimRepository.findAll();
        int dihapus = 0;

        for (Klaim klaim : daftar) {
            if (klaim == null || !isKlaimSelesai(klaim.getStatus())) {
                continue;
            }
            if (klaim.getDiajukanPada() == null || !klaim.getDiajukanPada().isBefore(batas)) {
                continue;
            }
            String buktiPath = klaim.getBuktiPath();
            if (buktiPath == null || buktiPath.isBlank()) {
                continue;
            }
            try {
                Path path = Path.of(buktiPath);
                if (Files.deleteIfExists(path)) {
                    dihapus++;
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Gagal menghapus berkas bukti retensi: " + buktiPath, e);
            }
        }
        if (dihapus > 0) {
            LOG.info("Retensi data: " + dihapus + " berkas bukti klaim kedaluwarsa dihapus.");
        }
        return dihapus;
    }

    /** Memeriksa apakah klaim selesai. */
    private static boolean isKlaimSelesai(StatusKlaim status) {
        return status == StatusKlaim.DISETUJUI
                || status == StatusKlaim.DITOLAK
                || status == StatusKlaim.DIBATALKAN;
    }
}
