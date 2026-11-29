package com.campusfind.validation;

import java.util.ArrayList;
import java.util.List;

/**
 * Kebijakan kekuatan kata sandi untuk registrasi, pembuatan akun, dan ubah kata sandi.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;

    private PasswordPolicy() {
    }

    public static ValidationResult validate(String password, String nomorIdentitas, String email) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.length() < MIN_LENGTH) {
            errors.add("Kata sandi minimal " + MIN_LENGTH + " karakter.");
            return ValidationResult.fail(errors);
        }

        String lowerPass = password.trim().toLowerCase();
        if (nomorIdentitas != null && !nomorIdentitas.isBlank()
                && lowerPass.equals(nomorIdentitas.trim().toLowerCase())) {
            errors.add("Kata sandi tidak boleh sama dengan NIM/NIP.");
        }
        if (email != null && !email.isBlank()) {
            String emailLower = email.trim().toLowerCase();
            if (lowerPass.equals(emailLower)) {
                errors.add("Kata sandi tidak boleh sama dengan email.");
            }
            int at = emailLower.indexOf('@');
            if (at > 0 && lowerPass.equals(emailLower.substring(0, at))) {
                errors.add("Kata sandi tidak boleh sama dengan nama pengguna email.");
            }
        }
        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
    }
}
