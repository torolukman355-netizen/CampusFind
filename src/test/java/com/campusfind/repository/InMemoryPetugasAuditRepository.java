package com.campusfind.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Penyimpanan log petugas in-memory untuk pengujian tanpa file atau database.
 */
public class InMemoryPetugasAuditRepository implements PetugasAuditRepository {

    private final Map<String, List<String>> logPerItem = new LinkedHashMap<>();
    private final Map<String, String> serahTerima = new LinkedHashMap<>();

    @Override
    public void simpanLog(String itemId, String aksi, String pelaku) {
        logPerItem.computeIfAbsent(itemId, k -> new ArrayList<>())
                .add(aksi + " (oleh " + pelaku + ")");
    }

    @Override
    public List<String> ambilLog(String itemId) {
        return List.copyOf(logPerItem.getOrDefault(itemId, List.of()));
    }

    @Override
    public void simpanSerahTerima(String itemId, String namaPenerima, LocalDate tanggal, String nipPetugas) {
        serahTerima.put(itemId, namaPenerima + "|" + tanggal + "|" + nipPetugas);
    }

    public Map<String, String> getSerahTerima() {
        return Map.copyOf(serahTerima);
    }
}
