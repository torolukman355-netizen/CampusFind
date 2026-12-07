package com.campusfind.service;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.MatchResult;
import com.campusfind.model.NotificationType;
import com.campusfind.model.StatusItem;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.NotificationRepository;
import com.campusfind.service.Matching.CandidateMatchingStrategy;

import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Notifier otomatis untuk mendeteksi kecocokan saat laporan baru dibuat (US-026, ADR-4).
 * Mengimplementasikan ItemCreatedListener dan bersifat idempoten.
 */
public class KandidatNotifier implements ItemCreatedListener {

    private static final Logger LOG = Logger.getLogger(KandidatNotifier.class.getName());

    private final ItemRepository itemRepository;
    private final CandidateMatchingStrategy matchingStrategy;
    private final NotificationService notificationService;
    private final NotificationRepository notificationRepository;

    /** Membuat instance KandidatNotifier. */
    public KandidatNotifier(ItemRepository itemRepository,
                            CandidateMatchingStrategy matchingStrategy,
                            NotificationService notificationService,
                            NotificationRepository notificationRepository) {
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository tidak boleh null");
        this.matchingStrategy = Objects.requireNonNull(matchingStrategy, "matchingStrategy tidak boleh null");
        this.notificationService = Objects.requireNonNull(notificationService, "notificationService tidak boleh null");
        this.notificationRepository = Objects.requireNonNull(notificationRepository, "notificationRepository tidak boleh null");
    }

    /** Memulai pencocokan otomatis saat laporan baru dibuat. */
    @Override
    public void onItemCreated(Item item) {
        prosesPencocokan(item);
    }

    /**
     * Dipanggil setelah laporan diverifikasi Petugas. Pencocokan hanya boleh
     * dimulai untuk laporan yang sudah diverifikasi (US-011 & US-026).
     */
    public void onItemVerified(Item item) {
        prosesPencocokan(item);
    }

    /** Memilih alur pencocokan sesuai jenis laporan yang baru aktif. */
    private void prosesPencocokan(Item item) {
        if (item == null) return;

        // Laporan yang masih menunggu verifikasi / sudah ditolak tidak boleh
        // ikut dalam pencocokan otomatis.
        if (item.getStatus() != StatusItem.TERSEDIA && item.getStatus() != StatusItem.DICARI) {
            return;
        }

        try {
            if (item.getJenis() == JenisLaporan.HILANG) {
                evaluasiUntukLaporanHilang(item);
            } else if (item.getJenis() == JenisLaporan.TEMUAN) {
                evaluasiUntukBarangTemuan(item);
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Terjadi kesalahan saat memproses evaluasi kandidat cocok: " + e.getMessage(), e);
        }
    }

    /** Membandingkan laporan kehilangan dengan seluruh barang temuan yang tersedia. */
    private void evaluasiUntukLaporanHilang(Item hilang) {
        if (hilang.getPelapor() == null || hilang.getPelapor().getNomorIdentitas() == null) {
            return;
        }
        String peminta = hilang.getPelapor().getNomorIdentitas();

        List<Item> temuanList = itemRepository.findByJenis(JenisLaporan.TEMUAN);
        for (Item temuan : temuanList) {
            if (temuan.getStatus() != StatusItem.TERSEDIA) {
                continue;
            }
            if (temuan.getPelapor() != null && peminta.equals(temuan.getPelapor().getNomorIdentitas())) {
                continue;
            }

            prosesPasangan(hilang, temuan);
        }
    }

    /** Membandingkan barang temuan dengan laporan kehilangan yang masih dicari. */
    private void evaluasiUntukBarangTemuan(Item temuan) {
        if (temuan.getStatus() != StatusItem.TERSEDIA) {
            return;
        }

        List<Item> hilangList = itemRepository.findByJenis(JenisLaporan.HILANG);
        for (Item hilang : hilangList) {
            if (hilang.getStatus() != StatusItem.DICARI) {
                continue;
            }
            if (hilang.getPelapor() == null || hilang.getPelapor().getNomorIdentitas() == null) {
                continue;
            }
            if (temuan.getPelapor() != null && hilang.getPelapor().getNomorIdentitas().equals(temuan.getPelapor().getNomorIdentitas())) {
                continue;
            }

            prosesPasangan(hilang, temuan);
        }
    }

    /** Menilai satu pasangan laporan dan mengirim notifikasi jika skornya cukup. */
    private void prosesPasangan(Item hilang, Item temuan) {
        MatchResult result = matchingStrategy.evaluate(hilang, temuan);
        if (result.getSkor() >= ServicePolicy.MIN_SKOR_KANDIDAT) {
            String penerima = hilang.getPelapor().getNomorIdentitas();
            String dedupKey = hilang.getId() + ":" + temuan.getId();

            // Cek idempotensi: apakah notifikasi untuk pasangan ini sudah pernah dikirim ke pelapor hilang
            boolean sudahAda = notificationRepository.findByPenerima(penerima).stream()
                    .anyMatch(n -> n.getTipe() == NotificationType.KANDIDAT_COCOK && dedupKey.equals(n.getReferensiId()));

            if (!sudahAda) {
                notificationService.kirim(
                        penerima,
                        NotificationType.KANDIDAT_COCOK,
                        NotificationMessages.judulKandidatCocok(),
                        NotificationMessages.isiKandidatCocok(hilang, temuan, result.getSkor()),
                        dedupKey
                );
                LOG.info(() -> "Notifikasi kandidat cocok dikirim untuk pasangan: " + dedupKey);
            }
        }
    }
}
