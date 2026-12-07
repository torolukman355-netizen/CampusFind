package com.campusfind.model;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import com.campusfind.util.PasswordUtil;

/** Kelas dasar akun pengguna, identitas, kredensial, status, dan hak akses. */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nama;
    private final String nomorIdentitas;
    private final String email;
    private String passwordHash;
    private boolean aktif;
    private boolean harusGantiPassword;
    protected final Set<HakAkses> daftarHakAkses = new HashSet<>();

    /** Membuat instance User. */
    protected User(String nama, String nomorIdentitas) {
        this(nama, nomorIdentitas, null, null, true);
    }

    /** Membuat instance User. */
    protected User(String nama, String nomorIdentitas, String email, String passwordHash, boolean aktif) {
        this.nama = nama;
        this.nomorIdentitas = nomorIdentitas;
        this.email = (email != null && !email.isBlank()) ? email.trim() : generateDefaultEmail(nomorIdentitas);
        this.passwordHash = PasswordUtil.hash(passwordHash);
        this.aktif = aktif;
    }

    /** Membuat alamat email bawaan dari identitas pengguna. */
    private static String generateDefaultEmail(String nomorIdentitas) {
        if (nomorIdentitas == null || nomorIdentitas.isBlank()) {
            return "user@kampus.ac";
        }
        return nomorIdentitas.toLowerCase().replaceAll("[^a-z0-9]", "") + "@kampus.ac";
    }

    /** Mengembalikan nama objek ini. */
    public String getNama() {
        return nama;
    }

    /** Mengambil nomor identitas. */
    public String getNomorIdentitas() {
        return nomorIdentitas;
    }

    /** Mengambil email. */
    public String getEmail() {
        return email;
    }

    /** Mengambil password hash. */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Memeriksa kata sandi pengguna. Mendukung hash PBKDF2 dan data lama
     * berupa teks biasa.
     */
    public boolean cekPassword(String password) {
        return PasswordUtil.verify(password, passwordHash);
    }

    /**
     * Mengganti kata sandi. Nilai yang diberikan akan di-hash terlebih dahulu
     * (hash yang sudah ada tidak di-hash ulang).
     */
    public void setPasswordHash(String password) {
        this.passwordHash = PasswordUtil.hash(password);
    }

    /** Memeriksa apakah akun atau data ini berstatus aktif. */
    public boolean isAktif() {
        return aktif;
    }

    /** Mengatur aktif. */
    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    /**
     * Apakah pengguna wajib mengganti kata sandi sebelum memakai aplikasi.
     * Dipakai untuk akun hasil seed / kata sandi awal dari administrator.
     */
    public boolean isHarusGantiPassword() {
        return harusGantiPassword;
    }

    /** Mengatur harus ganti password. */
    public void setHarusGantiPassword(boolean harusGantiPassword) {
        this.harusGantiPassword = harusGantiPassword;
    }

    /**
     * Role pengguna, ditentukan oleh subclass masing-masing.
     */
    public abstract Role getRole();

    /**
     * Memeriksa hak akses pengguna. Keputusan diambil dari {@link Role}
     * atau {@code daftarHakAkses} sehingga pemanggil tidak perlu mengetahui kelas konkret pengguna.
     *
     * @param hakAkses hak yang ingin diperiksa
     * @return {@code true} jika role pengguna memiliki hak tersebut
     */
    public boolean punyaHak(HakAkses hakAkses) {
        if (hakAkses == null) return false;
        if (daftarHakAkses.contains(hakAkses)) return true;
        return getRole() != null && getRole().boleh(hakAkses);
    }

    /**
     * Alias kompatibilitas untuk memeriksa hak akses.
     */
    public boolean punyaAkses(HakAkses hakAkses) {
        return punyaHak(hakAkses);
    }

    /** Mengambil daftar hak akses. */
    public Set<HakAkses> getDaftarHakAkses() {
        if (!daftarHakAkses.isEmpty()) {
            return Collections.unmodifiableSet(daftarHakAkses);
        }
        return getRole() != null ? getRole().getHakAkses() : Collections.emptySet();
    }

    /** Memilih halaman beranda sesuai role pengguna. */
    public String tampilDashboard() {
        return "Dashboard Pengguna: " + getNama() + " (" + getRole().getLabel() + ")";
    }

    /**
     * Label role untuk ditampilkan di antarmuka.
     */
    public String getLabelRole() {
        return getRole().getLabel();
    }

    /** Membuat representasi teks untuk objek ini. */
    @Override
    public String toString() {
        return nama + " (" + getRole().getLabel() + ")";
    }

    /** Memeriksa apakah data objek ini sama dengan objek lain. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(nomorIdentitas, user.nomorIdentitas);
    }

    /** Membuat nilai hash berdasarkan data objek ini. */
    @Override
    public int hashCode() {
        return Objects.hash(nomorIdentitas);
    }
}
