package com.campusfind.repository;

/**
 * Repositori append-only untuk mencatat jejak audit permanen aksi sensitif
 * (perubahan role, status akun, persetujuan/penolakan klaim).
 */
public interface AuditLogRepository {

    void record(String aktorId, String aksi, String targetType, String targetId, String detail);
}
