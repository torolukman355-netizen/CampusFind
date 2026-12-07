package com.campusfind.service;

import com.campusfind.model.Item;
import com.campusfind.model.ItemFactory;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.StatusItem;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.PosRepository;
import com.campusfind.validation.ValidationResult;
import com.campusfind.validation.Validators.LaporanValidator;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Logika bisnis untuk pengelolaan barang (laporan hilang/temuan).
 */
public class ItemService {

    private static final Logger LOG = Logger.getLogger(ItemService.class.getName());

    private final ItemRepository itemRepository;
    private final PosRepository posRepository;
    private final Clock clock;
    private final List<ItemCreatedListener> itemCreatedListeners = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Membuat instance ItemService. */
    public ItemService(ItemRepository itemRepository, PosRepository posRepository, Clock clock) {
        this.itemRepository = itemRepository;
        this.posRepository = posRepository;
        this.clock = clock;
    }

    /**
     * Melaporkan barang hilang atau temuan.
     *
     * @return item yang telah disimpan
     */
    public Item laporkan(JenisLaporan jenis, String namaBarang, KategoriBarang kategori,
                         String deskripsi, String lokasiKejadian, LocalDate tanggalKejadian,
                         String posId, File foto, String ciriRahasia,
                         String namaPelapor, String nomorIdentitas,
                         String merekAtauWarna, String nomorSeriAtauBahan) {

        ValidationResult result = LaporanValidator.validateAll(
                namaBarang, lokasiKejadian, deskripsi, tanggalKejadian,
                posId, jenis, ciriRahasia, foto, nomorIdentitas, namaPelapor, clock);

        if (!result.isValid()) {
            throw new IllegalArgumentException(String.join("\n", result.getErrors()));
        }

        PosPenyimpanan pos = jenis == JenisLaporan.TEMUAN ? cariPosTerdaftar(posId.trim()) : null;
        String resolvedPosId = pos == null ? null : pos.getId();

        String id = itemRepository.nextId();
        // US-009/US-011: setiap laporan baru wajib masuk antrean verifikasi Petugas
        // terlebih dahulu. Status TERSEDIA/DICARI baru diberikan setelah diverifikasi.
        StatusItem status = StatusItem.DILAPORKAN;

        String fotoPath = null;
        byte[] fotoBytes = null;
        if (foto != null) {
            fotoPath = copyFoto(foto);
            try {
                if (foto.exists()) {
                    fotoBytes = Files.readAllBytes(foto.toPath());
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Gagal membaca bytes foto: " + e.getMessage(), e);
            }
        }

        Item item = ItemFactory.create(
                id, jenis, namaBarang, kategori, deskripsi,
                lokasiKejadian, tanggalKejadian, resolvedPosId, fotoPath, ciriRahasia,
                status, LocalDateTime.now(clock),
                namaPelapor, nomorIdentitas,
                merekAtauWarna, nomorSeriAtauBahan);
        if (fotoBytes != null) {
            item.setFotoBytes(fotoBytes);
        }
        if (pos != null) {
            item.setTempatPenitipan(pos.getNama());
        }

        itemRepository.save(item);
        LOG.info(() -> "Barang dilaporkan: " + item.kode() + " (" + jenis + ")");
        notifyItemCreated(item);
        return item;
    }

    /** Mencari pos penyimpanan terdaftar berdasarkan nama atau lokasinya. */
    private PosPenyimpanan cariPosTerdaftar(String pos) {
        return posRepository.findById(pos)
                .or(() -> posRepository.findAll().stream()
                        .filter(terdaftar -> terdaftar.getNama().equalsIgnoreCase(pos))
                        .findFirst())
                .orElseThrow(() -> new IllegalArgumentException("Pilih pos penyimpanan yang terdaftar."));
    }

    /** Mendaftarkan pemantau yang akan diberi tahu saat laporan baru dibuat. */
    public void addItemCreatedListener(ItemCreatedListener listener) {
        if (listener != null) {
            itemCreatedListeners.add(listener);
        }
    }

    /** Menghapus pemantau laporan baru yang sudah tidak digunakan. */
    public void removeItemCreatedListener(ItemCreatedListener listener) {
        itemCreatedListeners.remove(listener);
    }

    /** Memberi tahu seluruh pemantau bahwa laporan baru telah dibuat. */
    private void notifyItemCreated(Item item) {
        for (ItemCreatedListener listener : itemCreatedListeners) {
            try {
                listener.onItemCreated(item);
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Kegagalan listener saat pemrosesan laporan baru: " + e.getMessage(), e);
            }
        }
    }

    /**
     * Menyalin foto ke direktori data/images/{UUID}.{ext}.
     *
     * @param source berkas sumber foto
     * @return path relatif hasil salinan
     */
    public String copyFoto(File source) {
        try {
            String originalName = source.getName();
            String ext = "";
            int dotIdx = originalName.lastIndexOf('.');
            if (dotIdx >= 0) {
                ext = originalName.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
            }

            String targetName = UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext);
            Path targetDir = Path.of("data", "images");
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(targetName);
            Files.copy(source.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            LOG.fine(() -> "Foto disalin ke " + targetPath);
            return targetDir.resolve(targetName).toString();
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Gagal menyalin foto", e);
            throw new RuntimeException("Gagal menyalin foto: " + e.getMessage(), e);
        }
    }

    /** Mengambil seluruh laporan barang. */
    public List<Item> findAll() {
        return itemRepository.findAll();
    }

    /** Mengambil laporan berdasarkan jenis, yaitu hilang atau temuan. */
    public List<Item> findByJenis(JenisLaporan jenis) {
        return itemRepository.findByJenis(jenis);
    }

    /** Mengambil laporan yang memiliki status tertentu. */
    public List<Item> findByStatus(StatusItem status) {
        return itemRepository.findByStatus(status);
    }

    /** Mencari laporan berdasarkan kata kunci. */
    public List<Item> search(String keyword) {
        return itemRepository.search(keyword);
    }

    /** Mencari satu laporan berdasarkan ID-nya. */
    public Optional<Item> findById(String id) {
        return itemRepository.findById(id);
    }

    /**
     * Memperbarui data barang (misalnya status atau tempat penitipan) oleh Admin/Petugas.
     */
    public Item simpanPerubahan(Item item) {
        if (item == null || item.getId() == null || item.getId().isBlank()) {
            throw new IllegalArgumentException("Data barang tidak valid.");
        }
        itemRepository.save(item);
        return item;
    }

    /**
     * Menghapus laporan barang berdasarkan ID.
     */
    public boolean hapusBarang(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID barang wajib dipilih.");
        }
        return itemRepository.deleteById(id.trim());
    }
}
