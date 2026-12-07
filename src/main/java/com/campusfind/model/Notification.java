package com.campusfind.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entitas notifikasi in-app untuk pengguna.
 */
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String penerimaNomorIdentitas;
    private final String judul;
    private final String isi;
    private final LocalDateTime dibuatPada;
    private boolean dibaca;
    private NotificationType tipe;
    private String referensiId;

    /** Membuat instance Notification. */
    public Notification(String id,
                        String penerimaNomorIdentitas,
                        NotificationType tipe,
                        String judul,
                        String isi,
                        String referensiId,
                        LocalDateTime dibuatPada,
                        boolean dibaca) {
        this.id = id;
        this.penerimaNomorIdentitas = penerimaNomorIdentitas;
        this.tipe = (tipe != null) ? tipe : NotificationType.KLAIM_DITERIMA;
        this.judul = judul;
        this.isi = isi;
        this.referensiId = referensiId;
        this.dibuatPada = dibuatPada;
        this.dibaca = dibaca;
    }

    /**
     * Konstruktor kompatibilitas untuk versi lama.
     */
    public Notification(String id,
                        String penerimaNomorIdentitas,
                        String judul,
                        String isi,
                        LocalDateTime dibuatPada,
                        boolean dibaca) {
        this(id, penerimaNomorIdentitas, NotificationType.KLAIM_DITERIMA, judul, isi, null, dibuatPada, dibaca);
    }

    /** Mengembalikan ID objek ini. */
    public String getId() {
        return id;
    }

    /** Mengambil penerima nomor identitas. */
    public String getPenerimaNomorIdentitas() {
        return penerimaNomorIdentitas;
    }

    /** Mengambil tipe. */
    public NotificationType getTipe() {
        return (tipe != null) ? tipe : NotificationType.KLAIM_DITERIMA;
    }

    /** Mengatur tipe. */
    public void setTipe(NotificationType tipe) {
        this.tipe = tipe;
    }

    /** Mengambil referensi id. */
    public String getReferensiId() {
        return referensiId;
    }

    /** Mengatur referensi id. */
    public void setReferensiId(String referensiId) {
        this.referensiId = referensiId;
    }

    /** Mengambil judul. */
    public String getJudul() {
        return judul;
    }

    /** Mengambil isi. */
    public String getIsi() {
        return isi;
    }

    /** Mengembalikan waktu pembuatan data. */
    public LocalDateTime getDibuatPada() {
        return dibuatPada;
    }

    /** Memeriksa apakah dibaca. */
    public boolean isDibaca() {
        return dibaca;
    }

    /** Mengatur dibaca. */
    public void setDibaca(boolean dibaca) {
        this.dibaca = dibaca;
    }

    /** Memeriksa apakah data objek ini sama dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Notification that = (Notification) o;
        return Objects.equals(id, that.id);
    }

    /** Membuat nilai hash berdasarkan data objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
