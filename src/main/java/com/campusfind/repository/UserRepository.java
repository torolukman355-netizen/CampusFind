package com.campusfind.repository;

import com.campusfind.model.Role;
import com.campusfind.model.User;

import java.util.Optional;

/**
 * Interface repositori khusus entitas {@link User}.
 */
public interface UserRepository extends Repository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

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
