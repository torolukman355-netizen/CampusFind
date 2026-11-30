package com.campusfind.repository;

import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.StatusItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Penyimpanan item in-memory untuk pengujian tanpa file atau database.
 */
public class InMemoryItemRepository implements ItemRepository {

    private final Map<String, Item> store = new LinkedHashMap<>();
    private int nextSeq = 0;

    @Override
    public void save(Item item) {
        if (item != null && item.getId() != null) {
            store.put(item.getId(), item);
        }
    }

    @Override
    public Optional<Item> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Item> findByQrToken(String qrToken) {
        if (qrToken == null || qrToken.isBlank()) {
            return Optional.empty();
        }
        return store.values().stream()
                .filter(item -> qrToken.equals(item.getQrToken()))
                .findFirst();
    }

    @Override
    public List<Item> findAll() {
        List<Item> result = new ArrayList<>(store.values());
        java.util.Collections.reverse(result);
        return List.copyOf(result);
    }

    @Override
    public List<Item> findByJenis(JenisLaporan jenis) {
        return store.values().stream().filter(i -> i.getJenis() == jenis).toList();
    }

    @Override
    public List<Item> findByStatus(StatusItem status) {
        return store.values().stream().filter(i -> i.getStatus() == status).toList();
    }

    @Override
    public List<Item> search(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String q = query.toLowerCase();
        return store.values().stream()
                .filter(i -> contains(i.getNama(), q)
                        || contains(i.getId(), q)
                        || contains(i.getLokasiKejadian(), q))
                .toList();
    }

    @Override
    public String nextId() {
        nextSeq++;
        return String.format("ARC-%04d", nextSeq);
    }

    @Override
    public void updateStatus(String id, StatusItem status) {
        findById(id).ifPresent(item -> item.setStatus(status));
    }

    @Override
    public boolean deleteById(String id) {
        return id != null && store.remove(id) != null;
    }

    private boolean contains(String text, String lowerQuery) {
        return text != null && text.toLowerCase().contains(lowerQuery);
    }
}
