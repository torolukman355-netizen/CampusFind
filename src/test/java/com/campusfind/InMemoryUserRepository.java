package com.campusfind;

import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.repository.Repositories.UserRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi in-memory {@link UserRepository} khusus untuk unit test tanpa file/DB.
 */
public class InMemoryUserRepository implements UserRepository {

    private final Map<String, User> store = new LinkedHashMap<>();
    private final Map<String, Integer> gagalLogin = new LinkedHashMap<>();
    private final Map<String, Long> terkunciSampai = new LinkedHashMap<>();

    @Override
    public User save(User entity) {
        if (entity != null && entity.getNomorIdentitas() != null) {
            store.put(entity.getNomorIdentitas().trim(), entity);
        }
        return entity;
    }

    @Override
    public Optional<User> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id.trim()));
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null) {
            return false;
        }
        return store.remove(id.trim()) != null;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String target = email.trim().toLowerCase();
        return store.values().stream()
                .filter(u -> u.getEmail() != null && u.getEmail().trim().toLowerCase().equals(target))
                .findFirst();
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public boolean existsByNomorIdentitas(String nomorIdentitas) {
        return findById(nomorIdentitas).isPresent();
    }

    @Override
    public void updateRole(String nomorIdentitas, Role role) {
        findById(nomorIdentitas).ifPresent(user -> {
            User pengganti = switch (role) {
                case MAHASISWA -> new com.campusfind.model.Mahasiswa(
                        user.getNama(), user.getNomorIdentitas(), user.getEmail(), user.getPasswordHash(), user.isAktif());
                case PETUGAS -> new com.campusfind.model.Petugas(
                        user.getNama(), user.getNomorIdentitas(), user.getEmail(), user.getPasswordHash(), user.isAktif());
                case ADMIN -> new com.campusfind.model.Admin(
                        user.getNama(), user.getNomorIdentitas(), user.getEmail(), user.getPasswordHash(), user.isAktif());
            };
            pengganti.setHarusGantiPassword(user.isHarusGantiPassword());
            store.put(nomorIdentitas.trim(), pengganti);
        });
    }

    @Override
    public boolean isLoginLocked(String email) {
        String key = key(email);
        Long sampai = terkunciSampai.get(key);
        return sampai != null && sampai > System.currentTimeMillis();
    }

    @Override
    public void recordLoginFailure(String email, int maxAttempts, long lockDurationMillis) {
        String key = key(email);
        int jumlah = gagalLogin.getOrDefault(key, 0) + 1;
        gagalLogin.put(key, jumlah);
        if (jumlah >= maxAttempts) {
            terkunciSampai.put(key, System.currentTimeMillis() + lockDurationMillis);
        }
    }

    @Override
    public void clearLoginFailures(String email) {
        String key = key(email);
        gagalLogin.remove(key);
        terkunciSampai.remove(key);
    }

    private String key(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
