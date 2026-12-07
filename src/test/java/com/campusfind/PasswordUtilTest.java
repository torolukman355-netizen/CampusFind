package com.campusfind;

import com.campusfind.util.PasswordUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada PasswordUtil. */
@DisplayName("Pengujian Hash dan Verifikasi Kata Sandi")
class PasswordUtilTest {

    @Test
    @DisplayName("Hash PBKDF2 tidak menyimpan teks biasa dan dapat diverifikasi")
    void hashDanVerifikasi() {
        String hash = PasswordUtil.hash("rahasia123");

        assertTrue(PasswordUtil.isHashed(hash));
        assertNotEquals("rahasia123", hash);
        assertTrue(PasswordUtil.verify("rahasia123", hash));
        assertFalse(PasswordUtil.verify("salah", hash));
        assertFalse(PasswordUtil.needsRehash(hash));
    }

    @Test
    @DisplayName("Dua hash untuk kata sandi yang sama tetap berbeda karena salt acak")
    void saltAcak() {
        String hash1 = PasswordUtil.hash("rahasia123");
        String hash2 = PasswordUtil.hash("rahasia123");

        assertNotEquals(hash1, hash2);
        assertTrue(PasswordUtil.verify("rahasia123", hash1));
        assertTrue(PasswordUtil.verify("rahasia123", hash2));
    }

    @Test
    @DisplayName("Hash yang sudah ada tidak di-hash ulang")
    void tidakHashGanda() {
        String hash = PasswordUtil.hash("rahasia123");
        assertEquals(hash, PasswordUtil.hash(hash));
    }

    @Test
    @DisplayName("Kata sandi teks biasa ditolak oleh verify dan ditandai perlu rehash")
    void kompatibilitasDataLama() {
        assertFalse(PasswordUtil.verify("password123", "password123"));
        assertFalse(PasswordUtil.verify("salah", "password123"));
        assertTrue(PasswordUtil.needsRehash("password123"));
        assertFalse(PasswordUtil.verify("password123", null));
    }
}
