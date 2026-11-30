package com.campusfind.repository;

import com.campusfind.model.PosPenyimpanan;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Penyimpanan pos in-memory untuk pengujian tanpa file atau database.
 */
public class InMemoryPosRepository implements PosRepository {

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
