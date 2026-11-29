package com.campusfind.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Utilitas hash dan verifikasi kata sandi (US-003 & US-005).
 * <p>
 * Format hash: {@code pbkdf2$<iterasi>$<salt-base64>$<hash-base64>}.
 * Nilai lama yang masih berupa teks biasa tetap dapat diverifikasi agar
 * data yang sudah tersimpan tidak langsung terkunci; pemanggil dapat
 * memanggil {@link #needsRehash(String)} lalu menyimpan hash baru.
 */
public final class PasswordUtil {

    private static final String PREFIX = "pbkdf2$";
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    public static final int ITERATIONS = 600_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
        // utility class
    }

    /**
     * Membuat hash dari kata sandi. Jika nilai sudah berupa hash PBKDF2,
     * nilai tersebut dikembalikan apa adanya agar tidak terjadi hash ganda.
     */
    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            return rawPassword;
        }
        if (isHashed(rawPassword)) {
            return rawPassword;
        }

        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derived = pbkdf2(rawPassword.toCharArray(), salt, ITERATIONS);
        return PREFIX + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derived);
    }

    /**
     * Memeriksa kata sandi terhadap nilai tersimpan (hash PBKDF2 atau teks biasa lama).
     */
    public static boolean verify(String rawPassword, String storedValue) {
        if (rawPassword == null || storedValue == null || storedValue.isBlank()) {
            return false;
        }
        if (!isHashed(storedValue)) {
            // Kompatibilitas data lama: bandingkan dengan waktu konstan.
            return MessageDigest.isEqual(
                    rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    storedValue.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        String[] parts = storedValue.split("\\$");
        if (parts.length != 4 || !PREFIX.substring(0, PREFIX.length() - 1).equals(parts[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(rawPassword.toCharArray(), salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isHashed(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    /**
     * @return {@code true} jika nilai tersimpan masih teks biasa / format lama
     *         atau memakai jumlah iterasi di bawah standar saat ini.
     */
    public static boolean needsRehash(String storedValue) {
        if (storedValue == null || storedValue.isBlank()) {
            return false;
        }
        if (!isHashed(storedValue)) {
            return true;
        }
        String[] parts = storedValue.split("\\$");
        if (parts.length != 4) {
            return true;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            return iterations < ITERATIONS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Algoritma hash kata sandi tidak tersedia.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
