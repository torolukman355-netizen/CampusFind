package com.campusfind.repository;

import com.campusfind.repository.Repositories.AuditLogRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;

/**
 * Implementasi PostgreSQL append-only untuk {@link AuditLogRepository}.
 * Tidak menyediakan operasi ubah atau hapus.
 */
public class JdbcAuditLogRepository implements AuditLogRepository {

    private static final String INSERT_SQL =
            "INSERT INTO audit_log (id, aktor_id, aksi, target_type, target_id, detail) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

    private final DatabaseManager databaseManager;

    /** Membuat instance JdbcAuditLogRepository. */
    public JdbcAuditLogRepository(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "databaseManager");
    }

    @Override
    public void record(String aktorId, String aksi, String targetType, String targetId, String detail) {
        String id = "AUD-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT_SQL)) {
            ps.setString(1, id);
            ps.setString(2, aktorId != null ? aktorId : "SYSTEM");
            ps.setString(3, aksi);
            ps.setString(4, targetType);
            ps.setString(5, targetId);
            ps.setString(6, detail);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw JdbcSupport.failure("mencatat audit log " + aksi, e);
        }
    }
}
