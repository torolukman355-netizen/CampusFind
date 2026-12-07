package com.campusfind.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** Model pengajuan klaim, termasuk bukti, jadwal, pemohon, dan status prosesnya. */
public class Klaim implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String itemId;
    private final User pengklaim;
    private final String ciriKhusus;
    private String buktiPath;
    private byte[] buktiBytes;
    private final LocalDate tanggalSerahTerima;
    private final SesiLayanan sesi;
    private final String posId;
    private final boolean pernyataanIdentitasAsli;
    private final boolean pernyataanKepemilikan;
    private final int skorKecocokan;
    private StatusKlaim status;
    private final LocalDateTime diajukanPada;
    private String catatanPetugas;

    /** Membuat instance Klaim. */
    public Klaim(String id, String itemId, User pengklaim, String ciriKhusus,
                 String buktiPath, LocalDate tanggalSerahTerima, SesiLayanan sesi,
                 String posId, boolean pernyataanIdentitasAsli, boolean pernyataanKepemilikan,
                 int skorKecocokan, StatusKlaim status, LocalDateTime diajukanPada,
                 String catatanPetugas) {
        this.id = id;
        this.itemId = itemId;
        this.pengklaim = pengklaim;
        this.ciriKhusus = ciriKhusus;
        this.buktiPath = buktiPath;
        this.tanggalSerahTerima = tanggalSerahTerima;
        this.sesi = sesi;
        this.posId = posId;
        this.pernyataanIdentitasAsli = pernyataanIdentitasAsli;
        this.pernyataanKepemilikan = pernyataanKepemilikan;
        this.skorKecocokan = skorKecocokan;
        this.status = status;
        this.diajukanPada = diajukanPada;
        this.catatanPetugas = catatanPetugas;
    }

    /** Mengembalikan ID objek ini. */
    public String getId() {
        return id;
    }

    /** Mengambil item id. */
    public String getItemId() {
        return itemId;
    }

    /** Mengambil pengklaim. */
    public User getPengklaim() {
        return pengklaim;
    }

    /** Mengambil ciri khusus. */
    public String getCiriKhusus() {
        return ciriKhusus;
    }

    /** Mengambil bukti path. */
    public String getBuktiPath() {
        return buktiPath;
    }

    /** Mengambil tanggal serah terima. */
    public LocalDate getTanggalSerahTerima() {
        return tanggalSerahTerima;
    }

    /** Mengambil sesi. */
    public SesiLayanan getSesi() {
        return sesi;
    }

    /** Mengembalikan ID pos penyimpanan terkait. */
    public String getPosId() {
        return posId;
    }

    /** Memeriksa apakah pernyataan identitas asli. */
    public boolean isPernyataanIdentitasAsli() {
        return pernyataanIdentitasAsli;
    }

    /** Memeriksa apakah pernyataan kepemilikan. */
    public boolean isPernyataanKepemilikan() {
        return pernyataanKepemilikan;
    }

    /** Mengambil skor kecocokan. */
    public int getSkorKecocokan() {
        return skorKecocokan;
    }

    /** Mengembalikan status objek ini. */
    public StatusKlaim getStatus() {
        return status;
    }

    /** Mengambil diajukan pada. */
    public LocalDateTime getDiajukanPada() {
        return diajukanPada;
    }

    /** Mengambil catatan petugas. */
    public String getCatatanPetugas() {
        return catatanPetugas;
    }

    /** Mengambil alasan penolakan. */
    public String getAlasanPenolakan() {
        return catatanPetugas;
    }

    /** Memperbarui status objek ini. */
    public void setStatus(StatusKlaim status) {
        this.status = status;
    }

    /** Mengatur catatan petugas. */
    public void setCatatanPetugas(String catatanPetugas) {
        this.catatanPetugas = catatanPetugas;
    }

    /** Mengatur alasan penolakan. */
    public void setAlasanPenolakan(String alasanPenolakan) {
        this.catatanPetugas = alasanPenolakan;
    }

    /** Mengatur bukti path. */
    public void setBuktiPath(String buktiPath) {
        this.buktiPath = buktiPath;
    }

    /** Mengambil bukti bytes. */
    public byte[] getBuktiBytes() {
        return buktiBytes != null ? buktiBytes.clone() : null;
    }

    /** Mengatur bukti bytes. */
    public void setBuktiBytes(byte[] buktiBytes) {
        this.buktiBytes = buktiBytes != null ? buktiBytes.clone() : null;
    }

    /** Memeriksa ketersediaan bukti bytes. */
    public boolean hasBuktiBytes() {
        return buktiBytes != null && buktiBytes.length > 0;
    }

    /** Memeriksa apakah data objek ini sama dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Klaim klaim = (Klaim) o;
        return Objects.equals(id, klaim.id);
    }

    /** Membuat nilai hash berdasarkan data objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
