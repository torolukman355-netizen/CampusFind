package com.campusfind;

import com.campusfind.model.User;
import com.campusfind.repository.UserRepository;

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
}
