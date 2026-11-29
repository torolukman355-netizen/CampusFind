package com.campusfind.service;

import com.campusfind.model.Item;

/**
 * Listener untuk memantau laporan yang baru saja diverifikasi oleh Petugas.
 * Dipakai agar proses pencocokan (matching) baru dimulai setelah laporan
 * berstatus DILAPORKAN diverifikasi (US-011 & US-026).
 */
@FunctionalInterface
public interface ItemVerifiedListener {

    /**
     * Dipanggil setelah laporan berhasil diverifikasi dan statusnya diperbarui.
     *
     * @param item barang yang telah diverifikasi
     */
    void onItemVerified(Item item);
}
