package com.campusfind.ui.components;

import com.campusfind.ui.theme.Fonts;
import com.campusfind.ui.theme.Theme;

import javax.swing.JLabel;

import java.awt.Font;

/**
 * Label kecil untuk formulir: label field (uppercase + tracking) dan label
 * pesan error yang bisa ditampilkan/disembunyikan.
 */
public final class FormLabels {

    /** Membuat instance FormLabels. */
    private FormLabels() {
    }


    public static class FieldLabel extends JLabel {

        /** Membuat instance FieldLabel. */
        public FieldLabel(String text) {
            super(text.toUpperCase());
            setFont(Fonts.trackedSans(10.5f, Font.BOLD, 0.12));
            setForeground(Theme.TEXT_PRIMARY);
            setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        }
    }

    public static class ErrorLabel extends JLabel {

        /** Membuat instance ErrorLabel. */
        public ErrorLabel(String text) {
            super(text);
            setFont(Fonts.sans(11.5f, Font.PLAIN));
            setForeground(Theme.ERROR_COLOR);
            setVisible(text != null && !text.isEmpty());
        }

        /** Membuat instance ErrorLabel. */
        public ErrorLabel() {
            this("");
        }

        /** Mengatur error. */
        public void setError(String text) {
            if (text != null && !text.trim().isEmpty()) {
                setText(text.trim());
                setVisible(true);
            } else {
                setText("");
                setVisible(false);
            }
        }

        /** Menghapus data (clear error). */
        public void clearError() {
            setText("");
            setVisible(false);
        }
    }
}
