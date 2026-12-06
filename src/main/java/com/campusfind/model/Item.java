package com.campusfind.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public abstract class Item implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final JenisLaporan jenis;
    private final String nama;
    private final KategoriBarang kategori;
    private final String deskripsi;
    private final String lokasiKejadian;
    private final LocalDate tanggalKejadian;
    private String posId;
    private String tempatPenitipan;
    private String fotoPath;
    private byte[] fotoBytes;
    private final String ciriRahasia;
    private StatusItem status;
    private final LocalDateTime dibuatPada;
    private final User pelapor;

    /** Membuat instance Item. */
    protected Item(String id, JenisLaporan jenis, String nama, KategoriBarang kategori,
                   String deskripsi, String lokasiKejadian, LocalDate tanggalKejadian,
                   String posId, String fotoPath, String ciriRahasia,
                   StatusItem status, LocalDateTime dibuatPada, User pelapor) {
        this.id = id;
        this.jenis = jenis;
        this.nama = nama;
        this.kategori = kategori;
        this.deskripsi = deskripsi;
        this.lokasiKejadian = lokasiKejadian;
        this.tanggalKejadian = tanggalKejadian;
        this.posId = posId;
        this.tempatPenitipan = posId;
        this.fotoPath = fotoPath;
        this.ciriRahasia = ciriRahasia;
        this.status = status;
        this.dibuatPada = dibuatPada;
        this.pelapor = pelapor;
    }

    /** Menjalankan fungsi kode. */
    public String kode() {
        return "#" + id;
    }

    /** Mengambil id. */
    public String getId() {
        return id;
    }

    /** Mengambil jenis. */
    public JenisLaporan getJenis() {
        return jenis;
    }

    /** Mengambil nama. */
    public String getNama() {
        return nama;
    }

    /** Mengambil kategori. */
    public KategoriBarang getKategori() {
        return kategori;
    }

    /** Mengambil deskripsi. */
    public String getDeskripsi() {
        return deskripsi;
    }

    /** Mengambil lokasi kejadian. */
    public String getLokasiKejadian() {
        return lokasiKejadian;
    }

    /** Mengambil tanggal kejadian. */
    public LocalDate getTanggalKejadian() {
        return tanggalKejadian;
    }

    /** Mengambil pos id. */
    public String getPosId() {
        return posId;
    }

    /** Mengambil foto path. */
    public String getFotoPath() {
        return fotoPath;
    }

    /** Mengambil foto bytes. */
    public byte[] getFotoBytes() {
        return fotoBytes;
    }

    /** Mengatur foto bytes. */
    public void setFotoBytes(byte[] fotoBytes) {
        this.fotoBytes = fotoBytes;
    }

    /** Memeriksa ketersediaan foto bytes. */
    public boolean hasFotoBytes() {
        return fotoBytes != null && fotoBytes.length > 0;
    }

    /** Mengambil ciri rahasia. */
    public String getCiriRahasia() {
        return ciriRahasia;
    }

    /** Mengambil status. */
    public StatusItem getStatus() {
        return status;
    }

    /** Mengambil dibuat pada. */
    public LocalDateTime getDibuatPada() {
        return dibuatPada;
    }

    /** Mengambil pelapor. */
    public User getPelapor() {
        return pelapor;
    }

    /** Mengatur status. */
    public void setStatus(StatusItem status) {
        this.status = status;
    }

    /** Mengatur foto path. */
    public void setFotoPath(String fotoPath) {
        this.fotoPath = fotoPath;
    }

    /** Mengatur pos id. */
    public void setPosId(String posId) {
        this.posId = posId;
    }

    /** Mengambil tempat penitipan. */
    public String getTempatPenitipan() {
        return (tempatPenitipan != null && !tempatPenitipan.isBlank()) ? tempatPenitipan : posId;
    }

    /** Mengatur tempat penitipan. */
    public void setTempatPenitipan(String tempatPenitipan) {
        this.tempatPenitipan = tempatPenitipan;
        if (this.posId == null || this.posId.isBlank()) {
            this.posId = tempatPenitipan;
        }
    }

    /**
     * Memeriksa apakah barang temuan dapat diajukan klaim oleh mahasiswa.
     * Hanya barang berjenis TEMUAN dengan status TERSEDIA, DIVERIFIKASI, atau COCOK yang dapat diklaim.
     */
    public boolean isBisaDiklaim() {
        return jenis == JenisLaporan.TEMUAN &&
                (status == StatusItem.TERSEDIA
                 || status == StatusItem.DIVERIFIKASI
                 || status == StatusItem.COCOK);
    }

    /**
     * US-008: Method polimorfik untuk menampilkan rincian lengkap barang
     * sesuai tipe spesifiknya (BarangElektronik / BarangNonElektronik).
     *
     * @return representasi string rincian objek barang
     */
    public abstract String tampilkanDetail();

    /**
     * Memeriksa apakah data barang sudah terkunci permanen setelah diserahterimakan (US-021).
     *
     * @return true jika status adalah DIKEMBALIKAN atau DISERAHKAN
     */
    public boolean isTerkunci() {
        return status == StatusItem.DIKEMBALIKAN || status == StatusItem.DISERAHKAN;
    }

    /** Membandingkan kesetaraan objek ini dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Item item = (Item) o;
        return Objects.equals(id, item.id);
    }

    /** Menghasilkan nilai hash untuk objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
