package com.campusfind.repository;

import com.campusfind.exception.CampusFindException.StorageException;
import com.campusfind.model.DataSnapshot;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Klaim;
import com.campusfind.model.Notification;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.model.User;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.repository.Repositories.NotificationRepository;
import com.campusfind.repository.Repositories.PetugasAuditRepository;
import com.campusfind.repository.Repositories.PosRepository;
import com.campusfind.repository.Repositories.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Implementasi repositori berbasis file/in-memory yang membaca dan menulis
 * melalui {@link FileDataStore}. Dikumpulkan dalam satu berkas agar seluruh
 * varian penyimpanan fallback mudah dibandingkan.
 */
public final class FileRepositories {

    /** Membuat instance FileRepositories. */
    private FileRepositories() {
    }

    /**
     * File-backed implementation of {@link ItemRepository}.
     * All operations delegate to the {@link DataSnapshot} managed by {@link FileDataStore}.
     */
    public static class FileItemRepository implements ItemRepository {

        private static final Logger LOG = Logger.getLogger(FileItemRepository.class.getName());

        private final FileDataStore dataStore;

        /** Membuat instance FileItemRepository. */
        public FileItemRepository(FileDataStore dataStore) {
            this.dataStore = dataStore;
        }

        /** Menyimpan data (save). */
        @Override
        public void save(Item item) {
            DataSnapshot snap = dataStore.getSnapshot();
            snap.getItems().put(item.getId(), item);
            dataStore.saveSnapshot();
            LOG.fine("Item disimpan: " + item.getId());
        }

        /** Mencari atau memuat data (find by id). */
        @Override
        public Optional<Item> findById(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            return Optional.ofNullable(snap.getItems().get(id));
        }

        /** Mencari atau memuat data (find all). */
        @Override
        public List<Item> findAll() {
            DataSnapshot snap = dataStore.getSnapshot();
            List<Item> all = new ArrayList<>(snap.getItems().values());
            Collections.reverse(all);
            return List.copyOf(all);
        }

        /** Mencari atau memuat data (find by jenis). */
        @Override
        public List<Item> findByJenis(JenisLaporan jenis) {
            DataSnapshot snap = dataStore.getSnapshot();
            List<Item> result = new ArrayList<>();
            for (Item item : snap.getItems().values()) {
                if (item.getJenis() == jenis) {
                    result.add(item);
                }
            }
            return List.copyOf(result);
        }

        /** Mencari atau memuat data (find by status). */
        @Override
        public List<Item> findByStatus(StatusItem status) {
            DataSnapshot snap = dataStore.getSnapshot();
            List<Item> result = new ArrayList<>();
            for (Item item : snap.getItems().values()) {
                if (item.getStatus() == status) {
                    result.add(item);
                }
            }
            return List.copyOf(result);
        }

        /** Mencari atau memuat data (search). */
        @Override
        public List<Item> search(String query) {
            if (query == null || query.isBlank()) {
                return findAll();
            }
            String lowerQuery = query.toLowerCase();
            DataSnapshot snap = dataStore.getSnapshot();
            List<Item> result = new ArrayList<>();
            for (Item item : snap.getItems().values()) {
                if (containsIgnoreCase(item.getNama(), lowerQuery)
                        || containsIgnoreCase(item.getId(), lowerQuery)
                        || containsIgnoreCase(item.getLokasiKejadian(), lowerQuery)) {
                    result.add(item);
                }
            }
            return List.copyOf(result);
        }

        /** Menjalankan fungsi next id. */
        @Override
        public String nextId() {
            DataSnapshot snap = dataStore.getSnapshot();
            int next = snap.getNextItemSeq() + 1;
            snap.setNextItemSeq(next);
            String id = String.format("ARC-%04d", next);
            dataStore.saveSnapshot();
            LOG.fine("ID item berikutnya: " + id);
            return id;
        }

        /** Memperbarui data atau tampilan (update status). */
        @Override
        public void updateStatus(String id, StatusItem status) {
            DataSnapshot snap = dataStore.getSnapshot();
            Item item = snap.getItems().get(id);
            if (item != null) {
                item.setStatus(status);
                dataStore.saveSnapshot();
                LOG.fine("Status item " + id + " diubah ke " + status);
            }
        }

        /** Menghapus data (delete by id). */
        @Override
        public boolean deleteById(String id) {
            if (id == null || id.isBlank()) {
                return false;
            }
            DataSnapshot snap = dataStore.getSnapshot();
            Item removed = snap.getItems().remove(id.trim());
            if (removed != null) {
                dataStore.saveSnapshot();
                LOG.fine("Item " + id + " dihapus.");
                return true;
            }
            return false;
        }

        /** Menjalankan fungsi contains ignore case. */
        private boolean containsIgnoreCase(String text, String lowerQuery) {
            return text != null && text.toLowerCase().contains(lowerQuery);
        }
    }

    /**
     * File-backed implementation of {@link KlaimRepository}.
     * All operations delegate to the {@link DataSnapshot} managed by {@link FileDataStore}.
     */
    public static class FileKlaimRepository implements KlaimRepository {

        private static final Logger LOG = Logger.getLogger(FileKlaimRepository.class.getName());

        private final FileDataStore dataStore;

        /** Membuat instance FileKlaimRepository. */
        public FileKlaimRepository(FileDataStore dataStore) {
            this.dataStore = dataStore;
        }

        /** Memeriksa apakah aktif. */
        private boolean isAktif(StatusKlaim status) {
            return status == StatusKlaim.DIAJUKAN
                    || status == StatusKlaim.DISETUJUI;
        }

        /** Menyimpan data (save). */
        @Override
        public void save(Klaim klaim) {
            DataSnapshot snap = dataStore.getSnapshot();
            snap.getKlaim().put(klaim.getId(), klaim);

            // Update active index if the claim is active
            if (isAktif(klaim.getStatus())) {
                snap.getKlaimAktifIndex().put(klaim.getItemId(), klaim.getId());
            }

            dataStore.saveSnapshot();
            LOG.fine("Klaim disimpan: " + klaim.getId());
        }

        /** Mencari atau memuat data (find by id). */
        @Override
        public Optional<Klaim> findById(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            return Optional.ofNullable(snap.getKlaim().get(id));
        }

        /** Mencari atau memuat data (find all). */
        @Override
        public List<Klaim> findAll() {
            DataSnapshot snap = dataStore.getSnapshot();
            return List.copyOf(snap.getKlaim().values());
        }

        /** Mencari atau memuat data (find by pengklaim). */
        @Override
        public List<Klaim> findByPengklaim(String nomorIdentitas) {
            DataSnapshot snap = dataStore.getSnapshot();
            List<Klaim> result = new ArrayList<>();
            for (Klaim klaim : snap.getKlaim().values()) {
                if (klaim.getPengklaim().getNomorIdentitas().equals(nomorIdentitas)) {
                    result.add(klaim);
                }
            }
            return List.copyOf(result);
        }

        /** Mencari atau memuat data (find by item id). */
        @Override
        public List<Klaim> findByItemId(String itemId) {
            if (itemId == null || itemId.isBlank()) {
                return List.of();
            }
            DataSnapshot snap = dataStore.getSnapshot();
            List<Klaim> result = new ArrayList<>();
            for (Klaim klaim : snap.getKlaim().values()) {
                if (itemId.equals(klaim.getItemId())) {
                    result.add(klaim);
                }
            }
            return List.copyOf(result);
        }

        /** Mencari atau memuat data (find aktif by item id). */
        @Override
        public Optional<Klaim> findAktifByItemId(String itemId) {
            DataSnapshot snap = dataStore.getSnapshot();
            Map<String, String> index = snap.getKlaimAktifIndex();
            String klaimId = index.get(itemId);
            if (klaimId == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(snap.getKlaim().get(klaimId));
        }

        /** Menjalankan fungsi next id. */
        @Override
        public String nextId(int tahun) {
            DataSnapshot snap = dataStore.getSnapshot();
            Map<Integer, Integer> seqMap = snap.getNextKlaimSeqPerTahun();
            int current = seqMap.getOrDefault(tahun, 0);
            int next = current + 1;
            seqMap.put(tahun, next);
            String id = String.format("CLM-%d-%04d", tahun, next);
            dataStore.saveSnapshot();
            LOG.fine("ID klaim berikutnya: " + id);
            return id;
        }

        /** Memperbarui data atau tampilan (update status). */
        @Override
        public void updateStatus(String id, StatusKlaim status) {
            DataSnapshot snap = dataStore.getSnapshot();
            Klaim klaim = snap.getKlaim().get(id);
            if (klaim != null) {
                StatusKlaim oldStatus = klaim.getStatus();
                klaim.setStatus(status);

                // Update active index
                Map<String, String> index = snap.getKlaimAktifIndex();
                boolean wasActive = isAktif(oldStatus);
                boolean isActive = isAktif(status);

                if (wasActive && !isActive) {
                    // Remove from active index
                    index.remove(klaim.getItemId());
                } else if (!wasActive && isActive) {
                    // Add to active index
                    index.put(klaim.getItemId(), klaim.getId());
                }

                dataStore.saveSnapshot();
                LOG.fine("Status klaim " + id + " diubah ke " + status);
            }
        }

        /** Menghapus data (delete). */
        @Override
        public void delete(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            Klaim removed = snap.getKlaim().remove(id);
            if (removed != null) {
                if (isAktif(removed.getStatus())) {
                    snap.getKlaimAktifIndex().remove(removed.getItemId());
                }
                dataStore.saveSnapshot();
                LOG.fine("Klaim dihapus: " + id);
            }
        }
    }

    /**
     * File-backed implementation of {@link NotificationRepository}.
     * All operations delegate to the {@link DataSnapshot} managed by {@link FileDataStore}.
     */
    public static class FileNotificationRepository implements NotificationRepository {

        private static final Logger LOG = Logger.getLogger(FileNotificationRepository.class.getName());

        private final FileDataStore dataStore;

        /** Membuat instance FileNotificationRepository. */
        public FileNotificationRepository(FileDataStore dataStore) {
            this.dataStore = dataStore;
        }

        /** Menyimpan data (save). */
        @Override
        public void save(Notification notification) {
            DataSnapshot snap = dataStore.getSnapshot();
            snap.getNotifikasi().add(notification);
            dataStore.saveSnapshot();
            LOG.fine("Notifikasi disimpan: " + notification.getId());
        }

        /** Mencari atau memuat data (find by id). */
        @Override
        public Optional<Notification> findById(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            for (Notification n : snap.getNotifikasi()) {
                if (n.getId().equals(id)) {
                    return Optional.of(n);
                }
            }
            return Optional.empty();
        }

        /** Mencari atau memuat data (find by penerima). */
        @Override
        public List<Notification> findByPenerima(String nomorIdentitas) {
            DataSnapshot snap = dataStore.getSnapshot();
            List<Notification> result = new ArrayList<>();
            for (Notification n : snap.getNotifikasi()) {
                if (n.getPenerimaNomorIdentitas().equals(nomorIdentitas)) {
                    result.add(n);
                }
            }
            return List.copyOf(result);
        }

        /** Menjalankan fungsi count belum dibaca. */
        @Override
        public int countBelumDibaca(String nomorIdentitas) {
            DataSnapshot snap = dataStore.getSnapshot();
            int count = 0;
            for (Notification n : snap.getNotifikasi()) {
                if (n.getPenerimaNomorIdentitas().equals(nomorIdentitas) && !n.isDibaca()) {
                    count++;
                }
            }
            return count;
        }

        /** Menjalankan fungsi mark as read. */
        @Override
        public void markAsRead(String id, String nomorIdentitas) {
            DataSnapshot snap = dataStore.getSnapshot();
            for (Notification n : snap.getNotifikasi()) {
                if (n.getId().equals(id)) {
                    if (!n.getPenerimaNomorIdentitas().equals(nomorIdentitas)) {
                        throw new SecurityException("Anda tidak memiliki akses untuk menandai notifikasi pengguna lain.");
                    }
                    n.setDibaca(true);
                    dataStore.saveSnapshot();
                    LOG.fine("Notifikasi ditandai dibaca: " + id + " oleh pemilik " + nomorIdentitas);
                    return;
                }
            }
        }

        /** Menjalankan fungsi mark all as read. */
        @Override
        public void markAllAsRead(String nomorIdentitas) {
            DataSnapshot snap = dataStore.getSnapshot();
            boolean changed = false;
            for (Notification n : snap.getNotifikasi()) {
                if (n.getPenerimaNomorIdentitas().equals(nomorIdentitas) && !n.isDibaca()) {
                    n.setDibaca(true);
                    changed = true;
                }
            }
            if (changed) {
                dataStore.saveSnapshot();
                LOG.fine("Semua notifikasi ditandai dibaca untuk penerima: " + nomorIdentitas);
            }
        }

        /** Menjalankan fungsi mark as read. */
        @Override
        @Deprecated
        public void markAsRead(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            for (Notification n : snap.getNotifikasi()) {
                if (n.getId().equals(id)) {
                    n.setDibaca(true);
                    dataStore.saveSnapshot();
                    LOG.fine("Notifikasi ditandai dibaca (legacy): " + id);
                    return;
                }
            }
        }
    }

    /**
     * Implementasi berbasis file (DataSnapshot) untuk penyimpanan log status dan serah terima petugas.
     */
    public static class FilePetugasAuditRepository implements PetugasAuditRepository {

        private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        private final FileDataStore dataStore;

        /** Membuat instance FilePetugasAuditRepository. */
        public FilePetugasAuditRepository(FileDataStore dataStore) {
            this.dataStore = Objects.requireNonNull(dataStore, "dataStore");
        }

        /** Menyimpan data (simpan log). */
        @Override
        public void simpanLog(String itemId, String aksi, String pelaku) {
            dataStore.runAtomically(() -> {
                DataSnapshot snap = dataStore.getSnapshot();
                String entry = "[" + LocalDateTime.now().format(DTF) + "] " + aksi + " (oleh " + pelaku + ")";
                snap.getStatusLogs().computeIfAbsent(itemId, k -> new ArrayList<>()).add(entry);
                dataStore.saveSnapshot();
            });
        }

        /** Mencari atau memuat data (ambil log). */
        @Override
        public List<String> ambilLog(String itemId) {
            DataSnapshot snap = dataStore.getSnapshot();
            List<String> logs = snap.getStatusLogs().get(itemId);
            return logs == null ? List.of() : List.copyOf(logs);
        }

        /** Menyimpan data (simpan serah terima). */
        @Override
        public void simpanSerahTerima(String itemId, String namaPenerima, LocalDate tanggal, String nipPetugas) {
            dataStore.runAtomically(() -> {
                DataSnapshot snap = dataStore.getSnapshot();
                String info = namaPenerima + "|" + (tanggal != null ? tanggal : LocalDate.now()) + "|" + nipPetugas;
                snap.getSerahTerima().put(itemId, info);
                dataStore.saveSnapshot();
            });
        }
    }

    /**
     * File-backed implementation of {@link PosRepository}.
     * All operations delegate to the {@link DataSnapshot} managed by {@link FileDataStore}.
     */
    public static class FilePosRepository implements PosRepository {

        private static final Logger LOG = Logger.getLogger(FilePosRepository.class.getName());

        private final FileDataStore dataStore;

        /** Membuat instance FilePosRepository. */
        public FilePosRepository(FileDataStore dataStore) {
            this.dataStore = dataStore;
        }

        /** Menyimpan data (save). */
        @Override
        public void save(PosPenyimpanan pos) {
            DataSnapshot snap = dataStore.getSnapshot();
            snap.getPos().put(pos.getId(), pos);
            dataStore.saveSnapshot();
            LOG.fine("PosPenyimpanan disimpan: " + pos.getId());
        }

        /** Mencari atau memuat data (find by id). */
        @Override
        public Optional<PosPenyimpanan> findById(String id) {
            DataSnapshot snap = dataStore.getSnapshot();
            return Optional.ofNullable(snap.getPos().get(id));
        }

        /** Mencari atau memuat data (find all). */
        @Override
        public List<PosPenyimpanan> findAll() {
            DataSnapshot snap = dataStore.getSnapshot();
            return List.copyOf(snap.getPos().values());
        }

        /** Menjalankan fungsi exists by nama. */
        @Override
        public boolean existsByNama(String nama) {
            if (nama == null) {
                return false;
            }
            DataSnapshot snap = dataStore.getSnapshot();
            String lowerNama = nama.toLowerCase();
            for (PosPenyimpanan pos : snap.getPos().values()) {
                if (pos.getNama().toLowerCase().equals(lowerNama)) {
                    return true;
                }
            }
            return false;
        }

        /** Menjalankan fungsi next id. */
        @Override
        public String nextId() {
            DataSnapshot snap = dataStore.getSnapshot();
            int nextSeq = snap.getPos().size() + 1;
            String id = String.format("POS-%04d", nextSeq);
            LOG.fine("ID pos berikutnya: " + id);
            return id;
        }
    }

    /**
     * Implementasi in-memory / file fallback untuk {@link UserRepository}.
     */
    public static class FileUserRepository implements UserRepository {

        private final Map<String, User> userMap = Collections.synchronizedMap(new LinkedHashMap<>());

        /** Menyimpan data (save). */
        @Override
        public User save(User user) {
            Objects.requireNonNull(user, "user tidak boleh null");
            String email = user.getEmail();
            if (email != null && !email.isBlank()) {
                for (User existing : userMap.values()) {
                    if (email.equalsIgnoreCase(existing.getEmail())
                            && !existing.getNomorIdentitas().equals(user.getNomorIdentitas())) {
                        throw new StorageException("Email sudah terdaftar: " + email);
                    }
                }
            }
            userMap.put(user.getNomorIdentitas(), user);
            return user;
        }

        /** Mencari atau memuat data (find by id). */
        @Override
        public Optional<User> findById(String nomorIdentitas) {
            if (nomorIdentitas == null) return Optional.empty();
            return Optional.ofNullable(userMap.get(nomorIdentitas.trim()));
        }

        /** Mencari atau memuat data (find by email). */
        @Override
        public Optional<User> findByEmail(String email) {
            if (email == null) return Optional.empty();
            String target = email.trim().toLowerCase();
            return userMap.values().stream()
                    .filter(u -> target.equalsIgnoreCase(u.getEmail()))
                    .findFirst();
        }

        /** Mencari atau memuat data (find all). */
        @Override
        public List<User> findAll() {
            return List.copyOf(userMap.values());
        }

        /** Menghapus data (delete by id). */
        @Override
        public boolean deleteById(String nomorIdentitas) {
            if (nomorIdentitas == null) return false;
            return userMap.remove(nomorIdentitas.trim()) != null;
        }

        /** Menjalankan fungsi exists by email. */
        @Override
        public boolean existsByEmail(String email) {
            return findByEmail(email).isPresent();
        }

        /** Menjalankan fungsi exists by nomor identitas. */
        @Override
        public boolean existsByNomorIdentitas(String nomorIdentitas) {
            return findById(nomorIdentitas).isPresent();
        }
    }
}
