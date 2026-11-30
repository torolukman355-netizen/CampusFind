package com.campusfind.repository;

import com.campusfind.model.Notification;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Penyimpanan notifikasi in-memory untuk pengujian tanpa file atau database.
 */
public class InMemoryNotificationRepository implements NotificationRepository {

    private final Map<String, Notification> store = new LinkedHashMap<>();

    @Override
    public void save(Notification notification) {
        if (notification != null && notification.getId() != null) {
            store.put(notification.getId(), notification);
        }
    }

    @Override
    public Optional<Notification> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Notification> findByPenerima(String nomorIdentitas) {
        return store.values().stream()
                .filter(n -> nomorIdentitas != null
                        && nomorIdentitas.equals(n.getPenerimaNomorIdentitas()))
                .toList();
    }

    @Override
    public int countBelumDibaca(String nomorIdentitas) {
        return (int) findByPenerima(nomorIdentitas).stream()
                .filter(n -> !n.isDibaca())
                .count();
    }

    @Override
    public void markAsRead(String id, String nomorIdentitas) {
        findById(id).ifPresent(n -> {
            if (nomorIdentitas == null || !nomorIdentitas.equals(n.getPenerimaNomorIdentitas())) {
                throw new SecurityException("Anda tidak berhak menandai notifikasi milik pengguna lain.");
            }
            n.setDibaca(true);
        });
    }

    @Override
    public void markAllAsRead(String nomorIdentitas) {
        findByPenerima(nomorIdentitas).forEach(n -> n.setDibaca(true));
    }

    @Override
    @Deprecated
    public void markAsRead(String id) {
        findById(id).ifPresent(n -> n.setDibaca(true));
    }
}
