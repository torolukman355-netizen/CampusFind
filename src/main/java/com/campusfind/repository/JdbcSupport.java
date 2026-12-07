package com.campusfind.repository;

import com.campusfind.exception.CampusFindException.StorageException;
import com.campusfind.model.Admin;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Petugas;
import com.campusfind.model.Role;
import com.campusfind.model.User;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Helper kecil untuk pemetaan tipe Java ↔ tipe SQL yang dipakai repository JDBC.
 */
final class JdbcSupport {

    /** Membuat instance JdbcSupport. */
    private JdbcSupport() {
    }

    /** Membuat pengecualian penyimpanan dengan pesan dan penyebab SQL. */
    static StorageException failure(String action, SQLException e) {
        return new StorageException("Gagal " + action + ": " + e.getMessage(), e);
    }

    /**
     * Membaca enum dengan aman; nilai yang tidak dikenal memakai fallback
     * agar data lama tidak membuat aplikasi berhenti.
     */
    static <E extends Enum<E>> E enumOr(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /** Membaca tanggal dari hasil query dengan aman terhadap nilai null. */
    static LocalDate readDate(ResultSet rs, String column) throws SQLException {
        Date date = rs.getDate(column);
        return date == null ? null : date.toLocalDate();
    }

    /** Membaca waktu dari hasil query dengan aman terhadap nilai null. */
    static LocalDateTime readTimestamp(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    /** Mengatur tanggal yang ditampilkan pada kolom ini. */
    static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(value));
        }
    }

    /** Mengatur timestamp. */
    static void setTimestamp(PreparedStatement ps, int index, LocalDateTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(value));
        }
    }

    /** Mengatur string or null. */
    static void setStringOrNull(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    /** Mengatur bytes or null. */
    static void setBytesOrNull(PreparedStatement ps, int index, byte[] value) throws SQLException {
        if (value == null || value.length == 0) {
            ps.setNull(index, Types.BINARY);
        } else {
            ps.setBytes(index, value);
        }
    }
}

/**
 * Membangun objek {@link User} dari kolom-kolom yang tersimpan di database.
 * <p>
 * Aplikasi belum punya tabel akun tersendiri; identitas pelapor/pengklaim
 * disimpan bersama baris item/klaim agar data tetap lengkap.
 */
final class JdbcUserFactory {

    /** Membuat instance JdbcUserFactory. */
    private JdbcUserFactory() {
    }

    /** Membuat objek pengguna dari data satu baris database. */
    static User fromRow(String role, String nama, String nomorIdentitas) {
        if (nomorIdentitas == null || nomorIdentitas.isBlank()) {
            return null;
        }
        String namaTampilan = (nama == null || nama.isBlank()) ? nomorIdentitas : nama;
        Role rolePengguna;
        try {
            rolePengguna = role == null ? null : Role.valueOf(role);
        } catch (IllegalArgumentException e) {
            rolePengguna = null;
        }
        if (rolePengguna == null) {
            rolePengguna = Role.dariNomorIdentitas(nomorIdentitas);
        }
        return switch (rolePengguna) {
            case PETUGAS -> new Petugas(namaTampilan, nomorIdentitas);
            case ADMIN -> new Admin(namaTampilan, nomorIdentitas);
            case MAHASISWA -> new Mahasiswa(namaTampilan, nomorIdentitas);
        };
    }

    /** Mengubah nilai role database menjadi enum aplikasi. */
    static String roleOf(User user) {
        return user == null ? null : user.getRole().name();
    }

    /** Mengambil nama pengguna dari data database sesuai role. */
    static String namaOf(User user) {
        return user == null ? null : user.getNama();
    }

    /** Mengambil nomor identitas pengguna dari data database sesuai role. */
    static String nomorOf(User user) {
        return user == null ? null : user.getNomorIdentitas();
    }
}

/**
 * Penghasil nomor urut persisten untuk ID buatan aplikasi (item, klaim, pos).
 * <p>
 * Nilai disimpan di tabel {@code app_sequence} sehingga ID tidak terpakai ulang
 * setelah data dihapus. Nilai awal diambil dari data yang sudah ada
 * ({@code floor}) agar aman ketika database diisi lewat migrasi.
 */
final class JdbcSequence {

    /** Membuat instance JdbcSequence. */
    private JdbcSequence() {
    }

    /** Menentukan nilai urutan berikutnya untuk ID baru. */
    static int next(DatabaseManager databaseManager, String key, int floor) {
        Objects.requireNonNull(databaseManager, "databaseManager");
        String ensure = """
                INSERT INTO app_sequence (nama, nilai) VALUES (?, ?)
                ON CONFLICT (nama) DO UPDATE
                    SET nilai = GREATEST(app_sequence.nilai, EXCLUDED.nilai)
                """;
        String select = "SELECT nilai FROM app_sequence WHERE nama = ? FOR UPDATE";
        String update = "UPDATE app_sequence SET nilai = ? WHERE nama = ?";

        try (Connection connection = databaseManager.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement ps = connection.prepareStatement(ensure)) {
                    ps.setString(1, key);
                    ps.setInt(2, Math.max(floor, 0));
                    ps.executeUpdate();
                }

                int current;
                try (PreparedStatement ps = connection.prepareStatement(select)) {
                    ps.setString(1, key);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Baris sequence tidak ditemukan: " + key);
                        }
                        current = rs.getInt(1);
                    }
                }

                int next = current + 1;
                try (PreparedStatement ps = connection.prepareStatement(update)) {
                    ps.setInt(1, next);
                    ps.setString(2, key);
                    ps.executeUpdate();
                }

                connection.commit();
                return next;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new StorageException("Gagal membuat nomor urut " + key + ": " + e.getMessage(), e);
        }
    }

    /** Menentukan batas urutan berikutnya dari ID yang sudah tersimpan. */
    static int floorFromIds(DatabaseManager databaseManager, String sql, String parameter) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setString(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new StorageException("Gagal membaca nomor urut terakhir: " + e.getMessage(), e);
        }
    }
}
