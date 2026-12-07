package com.campusfind.tools;

import com.campusfind.exception.CampusFindException.StorageException;
import com.campusfind.model.Admin;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Petugas;
import com.campusfind.repository.DatabaseManager;
import com.campusfind.repository.DatabaseSchema;
import com.campusfind.repository.DatabaseSeeder;
import com.campusfind.repository.JdbcItemRepository;
import com.campusfind.repository.JdbcKlaimRepository;
import com.campusfind.repository.JdbcNotificationRepository;
import com.campusfind.repository.JdbcPosRepository;
import com.campusfind.repository.JdbcUserRepository;
import com.campusfind.repository.Repositories.ItemRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.repository.Repositories.NotificationRepository;
import com.campusfind.repository.Repositories.PosRepository;
import com.campusfind.repository.Repositories.UserRepository;

/**
 * Program kecil untuk menguji koneksi ke database PostgreSQL tanpa
 * menjalankan aplikasi Swing.
 * <p>
 * Jalankan dengan:
 * <pre>
 * mvn -q exec:java -Dexec.mainClass=com.campusfind.tools.DatabaseConnectionCheck
 * </pre>
 */
public final class DatabaseConnectionCheck {

    /** Membuat instance DatabaseConnectionCheck. */
    private DatabaseConnectionCheck() {
    }

    /** Titik masuk utama aplikasi CampusFind. */
    public static void main(String[] args) {
        DatabaseManager manager = new DatabaseManager();
        System.out.println("Menguji koneksi ke PostgreSQL di " + manager.safeUrl() + " ...");

        try {
            manager.testConnection();
            DatabaseSchema.ensureSchema(manager);
            PosRepository posRepo = new JdbcPosRepository(manager);
            ItemRepository itemRepo = new JdbcItemRepository(manager);
            KlaimRepository klaimRepo = new JdbcKlaimRepository(manager);
            NotificationRepository notifRepo = new JdbcNotificationRepository(manager);
            UserRepository userRepo = new JdbcUserRepository(manager);

            DatabaseSeeder.seedIfEmpty(posRepo, itemRepo, klaimRepo, notifRepo, userRepo);
            System.out.println("Selesai. Skema dan data awal database siap dipakai.");
        } catch (StorageException e) {
            System.err.println();
            System.err.println("Koneksi database GAGAL.");
            System.err.println("  " + e.getMessage());
            printHint(e);
            System.exit(1);
        }
    }

    /** Menampilkan petunjuk untuk mengatasi kegagalan koneksi database. */
    private static void printHint(StorageException e) {
        String message = String.valueOf(e.getMessage()).toLowerCase();

        if (message.contains("connection refused") || message.contains("connect timed out")) {
            System.err.println("  Kemungkinan server PostgreSQL belum berjalan.");
            System.err.println("  Jalankan: brew services start postgresql@16");
        } else if (message.contains("password authentication failed")) {
            System.err.println("  Periksa db.user dan db.password di database.properties.");
        } else if (message.contains("does not exist")) {
            System.err.println("  Database belum dibuat. Jalankan:");
            System.err.println("    createdb -O campusfind campusfind");
        } else if (message.contains("driver")) {
            System.err.println("  Driver PostgreSQL belum ada di classpath. Jalankan 'mvn compile'.");
        }

        System.err.println();
        System.err.println("Konfigurasi dibaca dari (urutan prioritas):");
        System.err.println("  1. Env CAMPUSFIND_DB_URL / CAMPUSFIND_DB_USER / CAMPUSFIND_DB_PASSWORD");
        System.err.println("  2. File database.properties di folder project");
        System.err.println("  3. Default: jdbc:postgresql://localhost:5432/campusfind (user & password: campusfind)");
    }
}
