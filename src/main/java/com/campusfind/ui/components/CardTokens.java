package com.campusfind.ui.components;

import java.awt.Color;
import java.awt.Font;

/**
 * Design tokens untuk ItemCard v3 (murni Java Swing tanpa library eksternal).
 */
public final class CardTokens {

    /** Membuat instance CardTokens. */
    private CardTokens() {}

    // Warna permukaan & border
    public static final Color BG_PAGE        = new Color(0xFAF7F2);
    public static final Color BG_CARD        = Color.WHITE;
    public static final Color BG_PLACEHOLDER = new Color(0xF2EEE8);
    public static final Color BORDER         = new Color(0xE5DED3);
    public static final Color BORDER_HOVER   = new Color(0x8C7B6B);
    public static final Color FOCUS_RING     = new Color(0x3B82C4);

    // Warna teks
    public static final Color TEXT_PRIMARY   = new Color(0x2B2520);
    public static final Color TEXT_SECONDARY = new Color(0x6B6158);

    // Badge tipe
    public static final Color LOST_BG  = new Color(0xC0392B);
    public static final Color FOUND_BG = new Color(0x2F7D5B);

    // Badge status
    public static final Color REPORTED_BG = new Color(0xEEF1F5);
    public static final Color REPORTED_FG = new Color(0x3F4A5A);
    public static final Color MATCHED_BG  = new Color(0xE8E6FB);
    public static final Color MATCHED_FG  = new Color(0x3730A3);
    public static final Color VERIFIED_BG = new Color(0xDCEFFB);
    public static final Color VERIFIED_FG = new Color(0x0B5A8C);
    public static final Color DONE_BG     = new Color(0xDDF2E3);
    public static final Color DONE_FG     = new Color(0x1E6B3A);

    // Tombol CTA & sekunder
    public static final Color CTA_BG       = new Color(0x2B2520);
    public static final Color CTA_BG_HOVER = new Color(0x4A4038);
    public static final Color CTA_FG       = Color.WHITE;
    public static final Color SEC_BG_HOVER = new Color(0xF5F1EA);

    // Ukuran & spasi
    public static final int CARD_W   = 280;
    public static final int CARD_H   = 490;
    public static final int COVER_H  = 180;
    public static final int PAD      = 16;
    public static final int RADIUS   = 12;
    public static final int BORDER_W = 2;
    public static final int GAP      = 20;

    // Font logis (tersedia di semua JVM)
    public static final Font TITLE   = new Font(Font.SANS_SERIF, Font.BOLD, 18);
    public static final Font BODY    = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font BODY_B  = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public static final Font SMALL   = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    public static final Font BADGE   = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    public static final Font BTN     = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font BTN_SEC = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
}
