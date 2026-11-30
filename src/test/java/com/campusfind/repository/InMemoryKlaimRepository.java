package com.campusfind.repository;

import com.campusfind.model.Klaim;
import com.campusfind.model.StatusKlaim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Penyimpanan klaim in-memory untuk pengujian tanpa file atau database.
 */
public class InMemoryKlaimRepository implements KlaimRepository {

    private final Map<String, Klaim> store = new LinkedHashMap<>();
    private final Map<Integer, Integer> seqPerTahun = new LinkedHashMap<>();

    @Override
    public void save(Klaim klaim) {
        if (klaim != null && klaim.getId() != null) {
            store.put(klaim.getId(), klaim);
        }
    }

    @Override
    public Optional<Klaim> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Klaim> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public List<Klaim> findByPengklaim(String nomorIdentitas) {
        return store.values().stream()
                .filter(k -> k.getPengklaim() != null
                        && nomorIdentitas.equals(k.getPengklaim().getNomorIdentitas()))
                .toList();
    }

    @Override
    public List<Klaim> findByItemId(String itemId) {
        return store.values().stream()
                .filter(k -> itemId != null && itemId.equals(k.getItemId()))
                .toList();
    }

    @Override
    public Optional<Klaim> findAktifByItemId(String itemId) {
        return store.values().stream()
                .filter(k -> itemId != null && itemId.equals(k.getItemId()))
                .filter(k -> k.getStatus() == StatusKlaim.DIAJUKAN
                        || k.getStatus() == StatusKlaim.DISETUJUI)
                .findFirst();
    }

    @Override
    public String nextId(int tahun) {
        int next = seqPerTahun.getOrDefault(tahun, 0) + 1;
        seqPerTahun.put(tahun, next);
        return String.format("CLM-%d-%04d", tahun, next);
    }

    @Override
    public void updateStatus(String id, StatusKlaim status) {
        findById(id).ifPresent(k -> k.setStatus(status));
    }

    @Override
    public void delete(String id) {
        if (id != null) {
            store.remove(id);
        }
    }
}
