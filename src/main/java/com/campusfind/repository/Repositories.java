package com.campusfind.repository;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Klaim;
import com.campusfind.model.Notification;
import com.campusfind.model.PosPenyimpanan;
import com.campusfind.model.Role;
import com.campusfind.model.StatusItem;
import com.campusfind.model.StatusKlaim;
import com.campusfind.model.User;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Kumpulan kontrak repositori CampusFind. Setiap antarmuka mewakili satu
 * agregat data sehingga implementasi file, in-memory, dan JDBC dapat
 * dipertukarkan tanpa mengubah service.
 */
public final class Repositories {

    /** Membuat instance Repositories. */
    private Repositories() {
    }

    /**
     * Interface repositori generik untuk operasi persistensi entitas.
     *
     * @param <T>  tipe entitas
     * @param <ID> tipe identifier primer
     */
    public interface Repository<T, ID> {

        /** Menyimpan perubahan data ke penyimpanan. */
        T save(T entity);

        /** Mencari satu data berdasarkan ID. */
        Optional<T> findById(ID id);

        /** Mengambil seluruh data yang tersimpan. */
        List<T> findAll();

        /** Menghapus data berdasarkan ID. */
        boolean deleteById(ID id);
    }

    /**
     * Repository interface for {@link Item} persistence operations.
     */
    public interface ItemRepository {

        /** Menyimpan perubahan data ke penyimpanan. */
        void save(Item item);

        /** Mencari satu data berdasarkan ID. */
        Optional<Item> findById(String id);

        /** Mengambil seluruh data yang tersimpan. */
        List<Item> findAll();

        /** Mengambil laporan berdasarkan jenisnya. */
        List<Item> findByJenis(JenisLaporan jenis);

        /** Mengambil data yang memiliki status tertentu. */
        List<Item> findByStatus(StatusItem status);

        /**
         * Searches items by matching the query (case-insensitive) against
         * nama, id, and lokasiKejadian.
         */
        List<Item> search(String query);

        /**
         * Generates the next item ID in the format "ARC-" + %04d.
         */
        String nextId();

        /** Memperbarui data atau tampilan (update status). */
        void updateStatus(String id, StatusItem status);

        /** Menghapus data berdasarkan ID. */
        boolean deleteById(String id);
    }

    /**
     * Repository interface for {@link Klaim} persistence operations.
     */
    public interface KlaimRepository {

        /** Menyimpan perubahan data ke penyimpanan. */
        void save(Klaim klaim);

        /** Mencari satu data berdasarkan ID. */
        Optional<Klaim> findById(String id);

        /** Mengambil seluruh data yang tersimpan. */
        List<Klaim> findAll();

        /** Mengambil klaim berdasarkan identitas pengklaim. */
        List<Klaim> findByPengklaim(String nomorIdentitas);

        /**
         * Mengambil seluruh klaim untuk satu item tanpa memuat semua klaim.
         */
        List<Klaim> findByItemId(String itemId);

        /**
         * Finds an active claim for the given item ID.
         * Active means status is DIAJUKAN or DISETUJUI.
         */
        Optional<Klaim> findAktifByItemId(String itemId);

        /**
         * Generates the next claim ID in the format "CLM-" + tahun + "-" + %04d.
         */
        String nextId(int tahun);

        /** Memperbarui data atau tampilan (update status). */
        void updateStatus(String id, StatusKlaim status);

        /** Menghapus data dari penyimpanan. */
        void delete(String id);
    }

    /**
     * Repository interface for {@link Notification} persistence operations.
     */
    public interface NotificationRepository {

        /** Menyimpan perubahan data ke penyimpanan. */
        void save(Notification notification);

        /** Mencari satu data berdasarkan ID. */
        Optional<Notification> findById(String id);

        /** Mengambil notifikasi berdasarkan identitas penerima. */
        List<Notification> findByPenerima(String nomorIdentitas);

        /** Menghitung notifikasi yang belum dibaca. */
        int countBelumDibaca(String nomorIdentitas);

        /** Menandai notifikasi sebagai sudah dibaca. */
        void markAsRead(String id, String nomorIdentitas);

        /** Menandai seluruh notifikasi pengguna sebagai sudah dibaca. */
        void markAllAsRead(String nomorIdentitas);

        /** Menandai notifikasi sebagai sudah dibaca. */
        @Deprecated
        void markAsRead(String id);
    }

    /**
     * Repository interface for {@link PosPenyimpanan} persistence operations.
     */
    public interface PosRepository {

        /** Menyimpan perubahan data ke penyimpanan. */
        void save(PosPenyimpanan pos);

        /** Mencari satu data berdasarkan ID. */
        Optional<PosPenyimpanan> findById(String id);

        /** Mengambil seluruh data yang tersimpan. */
        List<PosPenyimpanan> findAll();

        /**
         * Checks whether a pos with the given name already exists (case-insensitive).
         */
        boolean existsByNama(String nama);

        /**
         * Generates the next pos ID in the format "POS-" + %04d.
         */
        String nextId();
    }

    /**
     * Kontrak penyimpanan log aktivitas petugas dan catatan serah terima barang.
     */
    public interface PetugasAuditRepository {

        /** Menyimpan catatan tindakan ke riwayat audit. */
        void simpanLog(String itemId, String aksi, String pelaku);

        /** Mengambil riwayat tindakan untuk barang. */
        List<String> ambilLog(String itemId);

        /** Menyimpan informasi serah terima barang. */
        void simpanSerahTerima(String itemId, String namaPenerima, LocalDate tanggal, String nipPetugas);
    }

    /**
     * Interface repositori khusus entitas {@link User}.
     */
    public interface UserRepository extends Repository<User, String> {

        /** Mencari akun berdasarkan alamat email. */
        Optional<User> findByEmail(String email);

        /** Memeriksa apakah email sudah digunakan akun lain. */
        boolean existsByEmail(String email);

        /** Memeriksa apakah nomor identitas sudah terdaftar. */
        boolean existsByNomorIdentitas(String nomorIdentitas);

        /**
         * Mengubah role pada kolom database tanpa membuat objek pengguna pengganti.
         */
        default void updateRole(String nomorIdentitas, Role role) {
            throw new UnsupportedOperationException("updateRole belum didukung repositori ini");
        }

        /**
         * @return {@code true} bila akun sedang terkunci karena percobaan login gagal.
         */
        default boolean isLoginLocked(String email) {
            return false;
        }

        /**
         * Mencatat satu percobaan login gagal dan mengunci akun setelah ambang tertentu.
         */
        default void recordLoginFailure(String email, int maxAttempts, long lockDurationMillis) {
        }

        /**
         * Menghapus catatan kegagalan login setelah autentikasi berhasil.
         */
        default void clearLoginFailures(String email) {
        }
    }

    /**
     * Repositori append-only untuk mencatat jejak audit permanen aksi sensitif
     * (perubahan role, status akun, persetujuan/penolakan klaim).
     */
    public interface AuditLogRepository {

        void record(String aktorId, String aksi, String targetType, String targetId, String detail);
    }
}
