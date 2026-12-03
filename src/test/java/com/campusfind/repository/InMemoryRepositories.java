package com.campusfind.repository;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Klaim;
import com.campusfind.model.Notification;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.repository.Repositories.NotificationRepository;
import com.campusfind.repository.Repositories.PetugasAuditRepository;
import com.campusfind.repository.Repositories.PosRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi repositori in-memory untuk pengujian tanpa file atau database.
 * Seluruh varian dikumpulkan agar mudah dibandingkan dengan versi produksi.
 */
public final class InMemoryRepositories {

    private InMemoryRepositories() {
    }

    /**
     * Penyimpanan item in-memory untuk pengujian tanpa file atau database.
     */
    public static class InMemoryItemRepository implements ItemRepository {

        private final Map<String, Item> store = new LinkedHashMap<>();
        private int nextSeq = 0;

        @Override
        public void save(Item item) {
            if (item != null && item.getId() != null) {
                store.put(item.getId(), item);
            }
        }

        @Override
        public Optional<Item> findById(String id) {
            return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Item> findAll() {
            List<Item> result = new ArrayList<>(store.values());
            java.util.Collections.reverse(result);
            return List.copyOf(result);
        }

        @Override
        public List<Item> findByJenis(JenisLaporan jenis) {
            return store.values().stream().filter(i -> i.getJenis() == jenis).toList();
        }

        @Override
        public List<Item> findByStatus(StatusItem status) {
            return store.values().stream().filter(i -> i.getStatus() == status).toList();
        }

        @Override
        public List<Item> search(String query) {
            if (query == null || query.isBlank()) {
                return findAll();
            }
            String q = query.toLowerCase();
            return store.values().stream()
                    .filter(i -> contains(i.getNama(), q)
                            || contains(i.getId(), q)
                            || contains(i.getLokasiKejadian(), q))
                    .toList();
        }

        @Override
        public String nextId() {
            nextSeq++;
            return String.format("ARC-%04d", nextSeq);
        }

        @Override
        public void updateStatus(String id, StatusItem status) {
            findById(id).ifPresent(item -> item.setStatus(status));
        }

        @Override
        public boolean deleteById(String id) {
            return id != null && store.remove(id) != null;
        }

        private boolean contains(String text, String lowerQuery) {
            return text != null && text.toLowerCase().contains(lowerQuery);
        }
    }

    /**
     * Penyimpanan klaim in-memory untuk pengujian tanpa file atau database.
     */
    public static class InMemoryKlaimRepository implements KlaimRepository {

        private final Map<String, Klaim> store = new LinkedHashMap<>();
        private final Map<Integer, Integer> seqPerTahun = new LinkedHashMap<>();

        @Override
        public void save(Klaim klaim) {
            if (klaim != null && klaim.getId() != null) {
                store.put(klaim.getId(), klaim);
            }
        }

        @Override
        public Optional<Klaim> findById(String id) {
            return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Klaim> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public List<Klaim> findByPengklaim(String nomorIdentitas) {
            return store.values().stream()
                    .filter(k -> k.getPengklaim() != null
                            && nomorIdentitas.equals(k.getPengklaim().getNomorIdentitas()))
                    .toList();
        }

        @Override
        public List<Klaim> findByItemId(String itemId) {
            return store.values().stream()
                    .filter(k -> itemId != null && itemId.equals(k.getItemId()))
                    .toList();
        }

        @Override
        public Optional<Klaim> findAktifByItemId(String itemId) {
            return store.values().stream()
                    .filter(k -> itemId != null && itemId.equals(k.getItemId()))
                    .filter(k -> k.getStatus() == StatusKlaim.DIAJUKAN
                            || k.getStatus() == StatusKlaim.DISETUJUI)
                    .findFirst();
        }

        @Override
        public String nextId(int tahun) {
            int next = seqPerTahun.getOrDefault(tahun, 0) + 1;
            seqPerTahun.put(tahun, next);
            return String.format("CLM-%d-%04d", tahun, next);
        }

        @Override
        public void updateStatus(String id, StatusKlaim status) {
            findById(id).ifPresent(k -> k.setStatus(status));
        }

        @Override
        public void delete(String id) {
            if (id != null) {
                store.remove(id);
            }
        }
    }

    /**
     * Penyimpanan notifikasi in-memory untuk pengujian tanpa file atau database.
     */
    public static class InMemoryNotificationRepository implements NotificationRepository {

        private final Map<String, Notification> store = new LinkedHashMap<>();

        @Override
        public void save(Notification notification) {
            if (notification != null && notification.getId() != null) {
                store.put(notification.getId(), notification);
            }
        }

        @Override
        public Optional<Notification> findById(String id) {
            return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Notification> findByPenerima(String nomorIdentitas) {
            return store.values().stream()
                    .filter(n -> nomorIdentitas != null
                            && nomorIdentitas.equals(n.getPenerimaNomorIdentitas()))
                    .toList();
        }

        @Override
        public int countBelumDibaca(String nomorIdentitas) {
            return (int) findByPenerima(nomorIdentitas).stream()
                    .filter(n -> !n.isDibaca())
                    .count();
        }

        @Override
        public void markAsRead(String id, String nomorIdentitas) {
            findById(id).ifPresent(n -> {
                if (nomorIdentitas == null || !nomorIdentitas.equals(n.getPenerimaNomorIdentitas())) {
                    throw new SecurityException("Anda tidak berhak menandai notifikasi milik pengguna lain.");
                }
                n.setDibaca(true);
            });
        }

        @Override
        public void markAllAsRead(String nomorIdentitas) {
            findByPenerima(nomorIdentitas).forEach(n -> n.setDibaca(true));
        }

        @Override
        @Deprecated
        public void markAsRead(String id) {
            findById(id).ifPresent(n -> n.setDibaca(true));
        }
    }

    /**
     * Penyimpanan log petugas in-memory untuk pengujian tanpa file atau database.
     */
    public static class InMemoryPetugasAuditRepository implements PetugasAuditRepository {

        private final Map<String, List<String>> logPerItem = new LinkedHashMap<>();
        private final Map<String, String> serahTerima = new LinkedHashMap<>();

        @Override
        public void simpanLog(String itemId, String aksi, String pelaku) {
            logPerItem.computeIfAbsent(itemId, k -> new ArrayList<>())
                    .add(aksi + " (oleh " + pelaku + ")");
        }

        @Override
        public List<String> ambilLog(String itemId) {
            return List.copyOf(logPerItem.getOrDefault(itemId, List.of()));
        }

        @Override
        public void simpanSerahTerima(String itemId, String namaPenerima, LocalDate tanggal, String nipPetugas) {
            serahTerima.put(itemId, namaPenerima + "|" + tanggal + "|" + nipPetugas);
        }

        public Map<String, String> getSerahTerima() {
            return Map.copyOf(serahTerima);
        }
    }

    /**
     * Penyimpanan pos in-memory untuk pengujian tanpa file atau database.
     */
    public static class InMemoryPosRepository implements PosRepository {

        private final Map<String, PosPenyimpanan> store = new LinkedHashMap<>();
        private int nextSeq = 0;

        @Override
        public void save(PosPenyimpanan pos) {
            if (pos != null && pos.getId() != null) {
                store.put(pos.getId(), pos);
            }
        }

        @Override
        public Optional<PosPenyimpanan> findById(String id) {
            return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
        }

        @Override
        public List<PosPenyimpanan> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public boolean existsByNama(String nama) {
            return nama != null && store.values().stream()
                    .anyMatch(p -> nama.equalsIgnoreCase(p.getNama()));
        }

        @Override
        public String nextId() {
            nextSeq++;
            return String.format("POS-%04d", nextSeq);
        }
    }
}
