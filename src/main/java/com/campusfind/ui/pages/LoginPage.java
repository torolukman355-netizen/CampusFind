package com.campusfind.ui.pages;

import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.service.AppSession;
import com.campusfind.service.AuthService;
import com.campusfind.ui.theme.Fonts;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Halaman Masuk / Login CampusFind dengan desain Split-Screen modern.
 * Panel kiri: Brand CampusFind dark navy dengan 4 fitur utama.
 * Panel kanan: Kartu form masuk putih dengan tombol role cepat (Mahasiswa, Petugas, Admin).
 */
public class LoginPage extends JPanel {

    private final NavigationController controller;
    private final AuthService authService;
    private final AppSession appSession;

    private CardLayout rightCardLayout;
    private JPanel rightCardContainer;
    private JPanel loginCard;
    private JPanel registerCard;
    private boolean isShowingRegister = false;

    // Login Form Components
    private CustomInputField emailField;
    private CustomPasswordField passwordField;
    private JLabel errorLabel;
    private JButton masukButton;

    // Register Form Components (Khusus Mahasiswa)
    private CustomInputField regNamaField;
    private CustomInputField regNimField;
    private CustomInputField regEmailField;
    private CustomPasswordField regPasswordField;
    private CustomPasswordField regConfirmPasswordField;
    private JLabel regErrorLabel;
    private JButton regDaftarButton;

    // Color Palette (Warm Cream & Espresso)
    private static final Color NAVY_BG = new Color(0x2A, 0x24, 0x20);          // Deep Espresso
    private static final Color NAVY_CIRCLE_TOP = new Color(0x5C, 0x4B, 0x3C, 140);
    private static final Color NAVY_CIRCLE_BOTTOM = new Color(0x3E, 0x37, 0x31, 190);
    private static final Color CARD_NAVY_BG = new Color(0x38, 0x30, 0x2B);     // Roasted Cocoa Card
    private static final Color CARD_NAVY_BORDER = new Color(0x4D, 0x42, 0x3B);

    private static final Color RIGHT_PANEL_BG = new Color(0xFB, 0xF8, 0xF2);   // Warm Cream
    private static final Color WHITE_CARD_BG = new Color(0xFF, 0xFD, 0xF9);    // Soft Ivory Card
    private static final Color WHITE_CARD_BORDER = new Color(0xE8, 0xE1, 0xD5);

    private static final Color PRIMARY_INDIGO = new Color(0x2B, 0x26, 0x22);   // Espresso Dark
    private static final Color PRIMARY_INDIGO_HOVER = new Color(0x3E, 0x37, 0x31);
    private static final Color PRIMARY_INDIGO_PRESSED = new Color(0x1E, 0x1A, 0x17);

    private static final Color TEXT_DARK = new Color(0x2A, 0x24, 0x20);        // Deep Espresso
    private static final Color TEXT_LABEL = new Color(0x4A, 0x43, 0x3C);       // Cocoa Gray
    private static final Color TEXT_MUTED = new Color(0x6E, 0x65, 0x5C);       // Warm Taupe
    private static final Color TEXT_NAVY_MUTED = new Color(0xC9, 0xBF, 0xB3);  // Warm Sand Text
    private static final Color ERROR_RED = new Color(0xB3, 0x40, 0x2F);        // Terracotta Red

    /** Membuat instance LoginPage. */
    public LoginPage(NavigationController controller, AuthService authService, AppSession appSession) {
        super(new GridLayout(1, 2));
        this.controller = controller;
        this.authService = authService;
        this.appSession = appSession;

        initComponents();
    }

    /** Membuat dan mengatur komponen antarmuka halaman. */
    private void initComponents() {
        // -------------------------------------------------------------
        // 1. PANEL KIRI (Brand, Hero, 4 Feature Cards, Footer)
        // -------------------------------------------------------------
        JPanel leftPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // Base navy background
                g2.setColor(NAVY_BG);
                g2.fillRect(0, 0, w, h);

                // Decorative top-right circle
                g2.setColor(NAVY_CIRCLE_TOP);
                int r1 = (int) (w * 0.7);
                g2.fillOval((int) (w * 0.55), (int) (-h * 0.1), r1, r1);

                // Decorative bottom-left circle
                g2.setColor(NAVY_CIRCLE_BOTTOM);
                int r2 = (int) (w * 0.65);
                g2.fillOval((int) (-w * 0.25), (int) (h * 0.65), r2, r2);

                g2.dispose();
            }
        };
        leftPanel.setBorder(new EmptyBorder(40, 56, 36, 56));
        leftPanel.setOpaque(false);

        // Header: Logo & Brand
        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandRow.setOpaque(false);

        JLabel logoIcon = new JLabel(new CampusLogoIcon(38));
        JLabel brandTitle = new JLabel("CampusFind");
        brandTitle.setFont(Fonts.sans(22f, Font.BOLD));
        brandTitle.setForeground(Color.WHITE);

        brandRow.add(logoIcon);
        brandRow.add(brandTitle);
        leftPanel.add(brandRow, BorderLayout.NORTH);

        // Center: Hero text + Feature Cards (2x2)
        JPanel centerContainer = new JPanel();
        centerContainer.setLayout(new BoxLayout(centerContainer, BoxLayout.Y_AXIS));
        centerContainer.setOpaque(false);

        centerContainer.add(Box.createVerticalStrut(40));

        // Headline
        JLabel line1 = new JLabel("Barang hilang,");
        line1.setFont(Fonts.sans(36f, Font.BOLD));
        line1.setForeground(Color.WHITE);
        line1.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerContainer.add(line1);

        JLabel line2 = new JLabel("ketemu lebih cepat.");
        line2.setFont(Fonts.sans(36f, Font.BOLD));
        line2.setForeground(Color.WHITE);
        line2.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerContainer.add(line2);

        centerContainer.add(Box.createVerticalStrut(14));

        // Subtitle
        JLabel subtitle = new JLabel("<html><body style='width: 380px;'>"
                + "Satu sistem untuk lapor, cocokkan otomatis, verifikasi klaim terstruktur, "
                + "dan serahkan hanya kepada pemilik sah.</body></html>");
        subtitle.setFont(Fonts.sans(14.5f, Font.PLAIN));
        subtitle.setForeground(TEXT_NAVY_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerContainer.add(subtitle);
        leftPanel.add(centerContainer, BorderLayout.CENTER);

        // Footer note
        JLabel footerLabel = new JLabel("Pemrograman Berorientasi Objek Lanjutan · Kelompok 4");
        footerLabel.setFont(Fonts.sans(12f, Font.PLAIN));
        footerLabel.setForeground(new Color(0x64, 0x74, 0x8B));
        leftPanel.add(footerLabel, BorderLayout.SOUTH);

        add(leftPanel);

        // -------------------------------------------------------------
        // 2. PANEL KANAN (White Login Card in Light Background)
        // -------------------------------------------------------------
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(RIGHT_PANEL_BG);

        // Card Container
        loginCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int r = 16;

                // Card background
                g2.setColor(WHITE_CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                // Card border
                g2.setColor(WHITE_CARD_BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                g2.dispose();
                super.paintComponent(g);
            }
        };
        loginCard.setLayout(new BoxLayout(loginCard, BoxLayout.Y_AXIS));
        loginCard.setOpaque(false);
        loginCard.setPreferredSize(new Dimension(420, 425));
        loginCard.setMaximumSize(new Dimension(440, 440));
        loginCard.setBorder(new EmptyBorder(32, 34, 26, 34));

        // Title & Subtitle
        JLabel cardTitle = new JLabel("Masuk");
        cardTitle.setFont(Fonts.sans(24f, Font.BOLD));
        cardTitle.setForeground(TEXT_DARK);
        cardTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(cardTitle);

        loginCard.add(Box.createVerticalStrut(6));

        JLabel cardSub = new JLabel("Gunakan akun kampus Anda untuk melanjutkan.");
        cardSub.setFont(Fonts.sans(13.5f, Font.PLAIN));
        cardSub.setForeground(TEXT_MUTED);
        cardSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(cardSub);

        loginCard.add(Box.createVerticalStrut(24));

        // Email Field Section
        JLabel emailLabel = new JLabel("Email");
        emailLabel.setFont(Fonts.sans(13f, Font.BOLD));
        emailLabel.setForeground(TEXT_LABEL);
        emailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(emailLabel);

        loginCard.add(Box.createVerticalStrut(6));

        emailField = new CustomInputField("", "nama@kampus.ac", new EnvelopeIcon(18, new Color(0x94, 0xA3, 0xB8)));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(emailField);

        loginCard.add(Box.createVerticalStrut(4));

        // Error message label (initially hidden or shown on validation error)
        errorLabel = new JLabel(" Format email tidak valid.");
        errorLabel.setIcon(new AlertCircleIcon(13, ERROR_RED));
        errorLabel.setFont(Fonts.sans(11.5f, Font.PLAIN));
        errorLabel.setForeground(ERROR_RED);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setVisible(false);
        loginCard.add(errorLabel);

        loginCard.add(Box.createVerticalStrut(14));

        // Password Field Section
        JLabel passLabel = new JLabel("Kata sandi");
        passLabel.setFont(Fonts.sans(13f, Font.BOLD));
        passLabel.setForeground(TEXT_LABEL);
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(passLabel);

        loginCard.add(Box.createVerticalStrut(6));

        passwordField = new CustomPasswordField("", "Masukkan kata sandi", new LockIcon(18, new Color(0x94, 0xA3, 0xB8)));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginCard.add(passwordField);

        loginCard.add(Box.createVerticalStrut(20));

        // Masuk Button (Full Width, Indigo)
        masukButton = new JButton("Masuk", new LoginArrowIcon(18, Color.WHITE)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int r = 8;

                if (getModel().isPressed()) {
                    g2.setColor(PRIMARY_INDIGO_PRESSED);
                } else if (getModel().isRollover()) {
                    g2.setColor(PRIMARY_INDIGO_HOVER);
                } else {
                    g2.setColor(PRIMARY_INDIGO);
                }

                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, r, r));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        masukButton.setFont(Fonts.sans(14f, Font.BOLD));
        masukButton.setForeground(Color.WHITE);
        masukButton.setFocusPainted(false);
        masukButton.setBorderPainted(false);
        masukButton.setContentAreaFilled(false);
        masukButton.setOpaque(false);
        masukButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        masukButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        masukButton.setPreferredSize(new Dimension(368, 44));
        masukButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        masukButton.setHorizontalTextPosition(SwingConstants.RIGHT);
        masukButton.setIconTextGap(8);

        masukButton.addActionListener(e -> executeLogin());
        loginCard.add(masukButton);

        // Enter key action
        KeyAdapter enterListener = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    executeLogin();
                }
            }
        };
        emailField.addKeyListener(enterListener);
        passwordField.addKeyListener(enterListener);

        loginCard.add(Box.createVerticalStrut(14));

        // Toggle to register form
        JPanel regPromptRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        regPromptRow.setOpaque(false);
        regPromptRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        regPromptRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JLabel belumPunyaLbl = new JLabel("Belum punya akun?");
        belumPunyaLbl.setFont(Fonts.sans(12f, Font.PLAIN));
        belumPunyaLbl.setForeground(TEXT_MUTED);

        JButton bukaDaftarBtn = new JButton("Daftar sebagai Mahasiswa →");
        bukaDaftarBtn.setFont(Fonts.sans(12f, Font.BOLD));
        bukaDaftarBtn.setForeground(PRIMARY_INDIGO);
        bukaDaftarBtn.setBorderPainted(false);
        bukaDaftarBtn.setContentAreaFilled(false);
        bukaDaftarBtn.setFocusPainted(false);
        bukaDaftarBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bukaDaftarBtn.addActionListener(e -> showRegisterCard());

        regPromptRow.add(belumPunyaLbl);
        regPromptRow.add(bukaDaftarBtn);
        loginCard.add(regPromptRow);

        loginCard.add(Box.createVerticalStrut(6));

        JPanel backHomeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        backHomeRow.setOpaque(false);
        backHomeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        backHomeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JButton kembaliBerandaBtn = new JButton("← Kembali ke Beranda");
        kembaliBerandaBtn.setFont(Fonts.sans(11.5f, Font.PLAIN));
        kembaliBerandaBtn.setForeground(TEXT_MUTED);
        kembaliBerandaBtn.setBorderPainted(false);
        kembaliBerandaBtn.setContentAreaFilled(false);
        kembaliBerandaBtn.setFocusPainted(false);
        kembaliBerandaBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        kembaliBerandaBtn.addActionListener(e -> {
            if (controller != null) {
                controller.consumePendingLoginAction();
                controller.navigateToTemuan();
            }
        });
        backHomeRow.add(kembaliBerandaBtn);
        loginCard.add(backHomeRow);

        // Register Card setup
        registerCard = createRegisterCard();

        rightCardLayout = new CardLayout();
        rightCardContainer = new JPanel(rightCardLayout) {
            @Override
            public Dimension getPreferredSize() {
                if (isShowingRegister && registerCard != null) {
                    return registerCard.getPreferredSize();
                } else if (loginCard != null) {
                    return loginCard.getPreferredSize();
                }
                return super.getPreferredSize();
            }
        };
        rightCardContainer.setOpaque(false);
        rightCardContainer.add(loginCard, "LOGIN");
        rightCardContainer.add(registerCard, "REGISTER");

        // Add card container to right panel centered
        rightPanel.add(rightCardContainer, new GridBagConstraints());
        add(rightPanel);
    }

    /** Menangani aksi show login card. */
    public void showLoginCard() {
        isShowingRegister = false;
        if (rightCardLayout != null && rightCardContainer != null) {
            rightCardLayout.show(rightCardContainer, "LOGIN");
            rightCardContainer.revalidate();
            rightCardContainer.repaint();
            if (emailField != null) {
                emailField.requestFocusInWindow();
            }
        }
    }

    /** Menangani aksi show register card. */
    public void showRegisterCard() {
        isShowingRegister = true;
        if (rightCardLayout != null && rightCardContainer != null) {
            rightCardLayout.show(rightCardContainer, "REGISTER");
            rightCardContainer.revalidate();
            rightCardContainer.repaint();
            if (regNamaField != null) {
                regNamaField.requestFocusInWindow();
            }
        }
    }

    /** Membuat kartu formulir pendaftaran akun baru. */
    private JPanel createRegisterCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int r = 16;

                g2.setColor(WHITE_CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                g2.setColor(WHITE_CARD_BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(440, 580));
        card.setMaximumSize(new Dimension(460, 620));
        card.setBorder(new EmptyBorder(26, 36, 24, 36));

        // Title
        JLabel title = new JLabel("Daftar Akun Mahasiswa");
        title.setFont(Fonts.sans(22f, Font.BOLD));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);

        card.add(Box.createVerticalStrut(4));

        JLabel subtitle = new JLabel("Khusus mahasiswa untuk layanan rekonsiliasi kampus.");
        subtitle.setFont(Fonts.sans(12.5f, Font.PLAIN));
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(subtitle);

        card.add(Box.createVerticalStrut(12));

        // 1. Nama Lengkap
        JLabel lblNama = new JLabel("Nama Lengkap");
        lblNama.setFont(Fonts.sans(12f, Font.BOLD));
        lblNama.setForeground(TEXT_LABEL);
        lblNama.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblNama);
        card.add(Box.createVerticalStrut(3));

        regNamaField = new CustomInputField("", "Nama lengkap mahasiswa", new UserMiniIcon(16, new Color(0x94, 0xA3, 0xB8)));
        regNamaField.setAlignmentX(Component.LEFT_ALIGNMENT);
        regNamaField.setPreferredSize(new Dimension(368, 38));
        card.add(regNamaField);

        card.add(Box.createVerticalStrut(8));

        // 2. NIM
        JLabel lblNim = new JLabel("Nomor Induk Mahasiswa (NIM 9 Digit)");
        lblNim.setFont(Fonts.sans(12f, Font.BOLD));
        lblNim.setForeground(TEXT_LABEL);
        lblNim.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblNim);
        card.add(Box.createVerticalStrut(3));

        regNimField = new CustomInputField("", "9 digit NIM", new IdCardMiniIcon(16, new Color(0x94, 0xA3, 0xB8)));
        regNimField.setAlignmentX(Component.LEFT_ALIGNMENT);
        regNimField.setPreferredSize(new Dimension(368, 38));
        card.add(regNimField);

        card.add(Box.createVerticalStrut(8));

        // 3. Email
        JLabel lblEmail = new JLabel("Email Mahasiswa");
        lblEmail.setFont(Fonts.sans(12f, Font.BOLD));
        lblEmail.setForeground(TEXT_LABEL);
        lblEmail.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblEmail);
        card.add(Box.createVerticalStrut(3));

        regEmailField = new CustomInputField("", "nama@student.kampus.ac", new EnvelopeIcon(16, new Color(0x94, 0xA3, 0xB8)));
        regEmailField.setAlignmentX(Component.LEFT_ALIGNMENT);
        regEmailField.setPreferredSize(new Dimension(368, 38));
        card.add(regEmailField);

        card.add(Box.createVerticalStrut(8));

        // 4. Kata Sandi
        JLabel lblPass = new JLabel("Kata Sandi (min. 6 karakter)");
        lblPass.setFont(Fonts.sans(12f, Font.BOLD));
        lblPass.setForeground(TEXT_LABEL);
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblPass);
        card.add(Box.createVerticalStrut(3));

        regPasswordField = new CustomPasswordField("", "Minimal 6 karakter", new LockIcon(16, new Color(0x94, 0xA3, 0xB8)));
        regPasswordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        regPasswordField.setPreferredSize(new Dimension(368, 38));
        card.add(regPasswordField);

        card.add(Box.createVerticalStrut(8));

        // 5. Konfirmasi Sandi
        JLabel lblConfirm = new JLabel("Konfirmasi Kata Sandi");
        lblConfirm.setFont(Fonts.sans(12f, Font.BOLD));
        lblConfirm.setForeground(TEXT_LABEL);
        lblConfirm.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblConfirm);
        card.add(Box.createVerticalStrut(3));

        regConfirmPasswordField = new CustomPasswordField("", "Ulangi kata sandi", new LockIcon(16, new Color(0x94, 0xA3, 0xB8)));
        regConfirmPasswordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        regConfirmPasswordField.setPreferredSize(new Dimension(368, 38));
        card.add(regConfirmPasswordField);

        card.add(Box.createVerticalStrut(6));

        // Error message label
        regErrorLabel = new JLabel(" Validasi gagal");
        regErrorLabel.setIcon(new AlertCircleIcon(13, ERROR_RED));
        regErrorLabel.setFont(Fonts.sans(11f, Font.PLAIN));
        regErrorLabel.setForeground(ERROR_RED);
        regErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        regErrorLabel.setVisible(false);
        card.add(regErrorLabel);

        card.add(Box.createVerticalStrut(10));

        // Enter key action in register fields
        KeyAdapter regEnterListener = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    executeRegister();
                }
            }
        };
        regNamaField.addKeyListener(regEnterListener);
        regNimField.addKeyListener(regEnterListener);
        regEmailField.addKeyListener(regEnterListener);
        regPasswordField.addKeyListener(regEnterListener);
        regConfirmPasswordField.addKeyListener(regEnterListener);

        // Tombol Daftar
        regDaftarButton = new JButton("Daftar Akun Mahasiswa") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int r = 8;

                if (getModel().isPressed()) {
                    g2.setColor(PRIMARY_INDIGO_PRESSED);
                } else if (getModel().isRollover()) {
                    g2.setColor(PRIMARY_INDIGO_HOVER);
                } else {
                    g2.setColor(PRIMARY_INDIGO);
                }

                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, r, r));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        regDaftarButton.setFont(Fonts.sans(13.5f, Font.BOLD));
        regDaftarButton.setForeground(Color.WHITE);
        regDaftarButton.setFocusPainted(false);
        regDaftarButton.setBorderPainted(false);
        regDaftarButton.setContentAreaFilled(false);
        regDaftarButton.setOpaque(false);
        regDaftarButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        regDaftarButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        regDaftarButton.setPreferredSize(new Dimension(368, 40));
        regDaftarButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        regDaftarButton.addActionListener(e -> executeRegister());
        card.add(regDaftarButton);

        card.add(Box.createVerticalStrut(10));

        // Back to login row
        JPanel loginPromptRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        loginPromptRow.setOpaque(false);
        loginPromptRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginPromptRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JLabel sudahPunyaLbl = new JLabel("Sudah punya akun?");
        sudahPunyaLbl.setFont(Fonts.sans(12f, Font.PLAIN));
        sudahPunyaLbl.setForeground(TEXT_MUTED);

        JButton bukaLoginBtn = new JButton("Masuk di sini →");
        bukaLoginBtn.setFont(Fonts.sans(12f, Font.BOLD));
        bukaLoginBtn.setForeground(PRIMARY_INDIGO);
        bukaLoginBtn.setBorderPainted(false);
        bukaLoginBtn.setContentAreaFilled(false);
        bukaLoginBtn.setFocusPainted(false);
        bukaLoginBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bukaLoginBtn.addActionListener(e -> showLoginCard());

        loginPromptRow.add(sudahPunyaLbl);
        loginPromptRow.add(bukaLoginBtn);
        card.add(loginPromptRow);

        return card;
    }

    /** Menghapus pesan kesalahan dari formulir pendaftaran. */
    private void resetRegErrors() {
        if (regNamaField != null) regNamaField.setError(false);
        if (regNimField != null) regNimField.setError(false);
        if (regEmailField != null) regEmailField.setError(false);
        if (regPasswordField != null) regPasswordField.setError(false);
        if (regConfirmPasswordField != null) regConfirmPasswordField.setError(false);
        if (regErrorLabel != null) regErrorLabel.setVisible(false);
    }

    /** Menangani aksi show reg error. */
    private void showRegError(JComponent comp, String message) {
        if (comp instanceof CustomInputField field) {
            field.setError(true);
            field.requestFocusInWindow();
        } else if (comp instanceof CustomPasswordField pass) {
            pass.setError(true);
            pass.requestFocusInWindow();
        }
        if (regErrorLabel != null) {
            regErrorLabel.setText(" " + message);
            regErrorLabel.setVisible(true);
        }
        revalidate();
        repaint();
    }

    /** Menangani aksi execute register. */
    private void executeRegister() {
        String nama = regNamaField.getText() == null ? "" : regNamaField.getText().trim();
        String nim = regNimField.getText() == null ? "" : regNimField.getText().trim();
        String email = regEmailField.getText() == null ? "" : regEmailField.getText().trim();
        String password = new String(regPasswordField.getPassword());
        String confirmPassword = new String(regConfirmPasswordField.getPassword());

        resetRegErrors();

        if (nama.isBlank()) {
            showRegError(regNamaField, "Nama lengkap wajib diisi.");
            return;
        }

        if (nim.isBlank()) {
            showRegError(regNimField, "NIM wajib diisi.");
            return;
        }
        if (!nim.matches("\\d+")) {
            showRegError(regNimField, "NIM hanya boleh berisi angka.");
            return;
        }
        if (nim.length() != 9) {
            showRegError(regNimField, "NIM Mahasiswa harus tepat 9 digit angka.");
            return;
        }

        if (email.isBlank() || !email.contains("@") || !email.contains(".") || email.length() < 5) {
            showRegError(regEmailField, "Format email tidak valid (contoh: nama@student.kampus.ac).");
            return;
        }

        if (password.length() < 6) {
            showRegError(regPasswordField, "Kata sandi minimal 6 karakter.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showRegError(regConfirmPasswordField, "Konfirmasi kata sandi tidak cocok.");
            return;
        }

        try {
            User mhs = authService.daftarMahasiswa(nama, nim, email, password);
            if (controller != null) {
                controller.updateNotificationCount();
                controller.setNavBarVisible(true);
                Runnable pending = controller.consumePendingLoginAction();
                if (pending != null) {
                    pending.run();
                } else {
                    controller.navigateToTemuan();
                }
            }
        } catch (Exception ex) {
            showRegError(regEmailField, ex.getMessage());
        }
    }

    /** Menangani aksi execute login. */
    private void executeLogin() {
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        boolean validFormat = email.contains("@") && email.contains(".") && email.length() >= 5;

        if (!validFormat) {
            emailField.setError(true);
            errorLabel.setText(" Format email tidak valid.");
            errorLabel.setVisible(true);
            emailField.requestFocusInWindow();
            revalidate();
            repaint();
            return;
        }

        emailField.setError(false);
        errorLabel.setVisible(false);

        String password = new String(passwordField.getPassword());
        try {
            User user = authService.loginWithEmail(email, password);
            if (user.isHarusGantiPassword() && !dialogGantiPasswordWajib(user)) {
                authService.logout();
                controller.setNavBarVisible(false);
                return;
            }
            controller.updateNotificationCount();
            controller.setNavBarVisible(true);

            Runnable pending = controller.consumePendingLoginAction();
            if (pending != null) {
                pending.run();
            } else if (user.getRole() == Role.ADMIN) {
                controller.navigateToAdmin();
            } else if (user.getRole() == Role.PETUGAS) {
                controller.navigateToPetugas();
            } else {
                controller.navigateToTemuan();
            }
        } catch (Exception ex) {
            emailField.setError(true);
            errorLabel.setText(" " + ex.getMessage());
            errorLabel.setVisible(true);
            revalidate();
            repaint();
        }
    }

    /**
     * Dialog wajib ganti kata sandi saat login pertama.
     *
     * @return {@code true} bila kata sandi berhasil diganti, {@code false} bila dibatalkan.
     */
    private boolean dialogGantiPasswordWajib(User user) {
        JPasswordField lama = new JPasswordField();
        JPasswordField baru = new JPasswordField();
        JPasswordField ulangi = new JPasswordField();
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.add(new JLabel("Halo " + user.getNama() + ", kata sandi awal Anda wajib diganti."));
        panel.add(new JLabel("Kata sandi saat ini:"));
        panel.add(lama);
        panel.add(new JLabel("Kata sandi baru (min. 10 karakter):"));
        panel.add(baru);
        panel.add(new JLabel("Ulangi kata sandi baru:"));
        panel.add(ulangi);

        while (true) {
            int pilihan = JOptionPane.showConfirmDialog(
                    this,
                    panel,
                    "Ganti Kata Sandi Wajib",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (pilihan != JOptionPane.OK_OPTION) {
                return false;
            }
            String baruStr = new String(baru.getPassword());
            if (!baruStr.equals(new String(ulangi.getPassword()))) {
                JOptionPane.showMessageDialog(this,
                        "Konfirmasi kata sandi baru tidak cocok.",
                        "Kata Sandi Tidak Cocok", JOptionPane.ERROR_MESSAGE);
                continue;
            }
            try {
                authService.gantiPasswordWajib(new String(lama.getPassword()), baruStr);
                JOptionPane.showMessageDialog(this,
                        "Kata sandi berhasil diganti. Selamat menggunakan CampusFind.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                return true;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        ex.getMessage(),
                        "Gagal Mengganti Kata Sandi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Membuat kartu ringkasan fitur pada halaman login. */
    private JPanel createFeatureCard(Icon icon, String title, String subtitle) {
        JPanel card = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int r = 12;

                g2.setColor(CARD_NAVY_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                g2.setColor(CARD_NAVY_BORDER);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, r, r));

                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel iconLabel = new JLabel(icon);
        card.add(iconLabel, BorderLayout.WEST);

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Fonts.sans(13.5f, Font.BOLD));
        titleLbl.setForeground(Color.WHITE);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(Fonts.sans(11.5f, Font.PLAIN));
        subLbl.setForeground(TEXT_NAVY_MUTED);

        textCol.add(titleLbl);
        textCol.add(Box.createVerticalStrut(2));
        textCol.add(subLbl);

        card.add(textCol, BorderLayout.CENTER);
        return card;
    }

    // -----------------------------------------------------------------
    // Custom Input Fields with Inside Vector Icons
    // -----------------------------------------------------------------
    private static class CustomInputField extends JTextField {
        private final Icon leadingIcon;
        private final String placeholder;
        private boolean error = false;
        private boolean focused = false;

        /** Membuat instance CustomInputField. */
        public CustomInputField(String text, Icon leadingIcon) {
            this(text, "", leadingIcon);
        }

        /** Membuat instance CustomInputField. */
        public CustomInputField(String text, String placeholder, Icon leadingIcon) {
            super(text);
            this.placeholder = placeholder != null ? placeholder : "";
            this.leadingIcon = leadingIcon;
            init();
        }

        /** Menyiapkan komponen dan nilai awal objek ini. */
        private void init() {
            setFont(Fonts.sans(13.5f, Font.PLAIN));
            setForeground(TEXT_DARK);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 42, 8, 12));
            setCaretColor(PRIMARY_INDIGO);
            setPreferredSize(new Dimension(368, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            addFocusListener(new FocusListener() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        /** Mengatur error. */
        public void setError(boolean error) {
            this.error = error;
            repaint();
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int r = 8;

            // Background
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r));
            g2.dispose();

            super.paintComponent(g);

            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Leading Icon
            if (leadingIcon != null) {
                int iconY = (h - leadingIcon.getIconHeight()) / 2;
                leadingIcon.paintIcon(this, g3, 14, iconY);
            }

            // Placeholder Text
            if (getText().isEmpty() && !focused && !placeholder.isEmpty()) {
                g3.setColor(new Color(0x94, 0xA3, 0xB8));
                g3.setFont(getFont());
                FontMetrics fm = g3.getFontMetrics();
                int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
                g3.drawString(placeholder, 42, textY);
            }

            // Smooth Rounded Border
            if (error) {
                g3.setColor(ERROR_RED);
                g3.setStroke(new BasicStroke(1.5f));
            } else if (focused) {
                g3.setColor(PRIMARY_INDIGO);
                g3.setStroke(new BasicStroke(1.8f));
            } else {
                g3.setColor(new Color(0xD1, 0xD5, 0xDB));
                g3.setStroke(new BasicStroke(1.0f));
            }
            g3.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r));

            g3.dispose();
        }

        /** Menggambar garis batas komponen. */
        @Override
        protected void paintBorder(Graphics g) {
            // Suppress default LookAndFeel border
        }
    }

    private static class CustomPasswordField extends JPasswordField {
        private final Icon leadingIcon;
        private final String placeholder;
        private boolean error = false;
        private boolean focused = false;
        private boolean passwordVisible = false;
        private char defaultEchoChar;

        /** Membuat instance CustomPasswordField. */
        public CustomPasswordField(String text, Icon leadingIcon) {
            this(text, "", leadingIcon);
        }

        /** Membuat instance CustomPasswordField. */
        public CustomPasswordField(String text, String placeholder, Icon leadingIcon) {
            super(text);
            this.placeholder = placeholder != null ? placeholder : "";
            this.leadingIcon = leadingIcon;
            init();
        }

        /** Menyiapkan komponen dan nilai awal objek ini. */
        private void init() {
            this.defaultEchoChar = getEchoChar();
            if (this.defaultEchoChar == 0) {
                this.defaultEchoChar = '•';
                setEchoChar(this.defaultEchoChar);
            }
            setFont(Fonts.sans(13.5f, Font.PLAIN));
            setForeground(TEXT_DARK);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 42, 8, 40));
            setCaretColor(PRIMARY_INDIGO);
            setPreferredSize(new Dimension(368, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            addFocusListener(new FocusListener() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getX() >= getWidth() - 38) {
                        passwordVisible = !passwordVisible;
                        setEchoChar(passwordVisible ? (char) 0 : defaultEchoChar);
                        repaint();
                    }
                }
            });

            addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    setCursor(e.getX() >= getWidth() - 38
                            ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
                }
            });
        }

        /** Mengatur error. */
        public void setError(boolean error) {
            this.error = error;
            repaint();
        }

        /** Menggambar tampilan komponen secara kustom. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int r = 8;

            // Background
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r));
            g2.dispose();

            super.paintComponent(g);

            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Leading Icon
            if (leadingIcon != null) {
                int iconY = (h - leadingIcon.getIconHeight()) / 2;
                leadingIcon.paintIcon(this, g3, 14, iconY);
            }

            // Placeholder Text
            if (getPassword().length == 0 && !focused && !placeholder.isEmpty()) {
                g3.setColor(new Color(0x94, 0xA3, 0xB8));
                g3.setFont(getFont());
                FontMetrics fm = g3.getFontMetrics();
                int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
                g3.drawString(placeholder, 42, textY);
            }

            // Smooth Rounded Border
            if (error) {
                g3.setColor(ERROR_RED);
                g3.setStroke(new BasicStroke(1.5f));
            } else if (focused) {
                g3.setColor(PRIMARY_INDIGO);
                g3.setStroke(new BasicStroke(1.8f));
            } else {
                g3.setColor(new Color(0xD1, 0xD5, 0xDB));
                g3.setStroke(new BasicStroke(1.0f));
            }
            g3.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, r, r));

            // Eye Toggle Icon (kanan)
            drawEyeIcon(g3, w - 29, (h - 16) / 2, passwordVisible);

            g3.dispose();
        }

        /** Menggambar ikon untuk mengubah visibilitas kata sandi. */
        private static void drawEyeIcon(Graphics2D g2, int x, int y, boolean visible) {
            Graphics2D g = (Graphics2D) g2.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            g.setColor(visible ? PRIMARY_INDIGO : new Color(0x64, 0x74, 0x8B));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            java.awt.geom.Path2D eye = new java.awt.geom.Path2D.Double();
            eye.moveTo(1, 8);
            eye.curveTo(4, 3, 14, 3, 17, 8);
            eye.curveTo(14, 13, 4, 13, 1, 8);
            g.draw(eye);
            g.draw(new java.awt.geom.Ellipse2D.Double(6.5, 5.5, 5, 5));

            if (!visible) {
                g.drawLine(3, 14, 15, 2);
            }
            g.dispose();
        }

        /** Menggambar garis batas komponen. */
        @Override
        protected void paintBorder(Graphics g) {
            // Suppress default LookAndFeel border
        }
    }

    // -----------------------------------------------------------------
    // Vector Icons (Pixel-perfect matching mockups)
    // -----------------------------------------------------------------
    private static class CampusLogoIcon implements Icon {
        private final int size;

        /** Membuat instance CampusLogoIcon. */
        public CampusLogoIcon(int size) {
            this.size = size;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);

            // Rounded badge
            g2.setColor(PRIMARY_INDIGO);
            g2.fillRoundRect(0, 0, size, size, 10, 10);

            // Search Pin inside (white)
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Magnifying glass circle
            int d = (int) (size * 0.42);
            int cx = (int) (size * 0.22);
            int cy = (int) (size * 0.22);
            g2.drawOval(cx, cy, d, d);

            // Pin dot inside glass
            g2.fillOval(cx + d / 2 - 2, cy + d / 2 - 2, 4, 4);

            // Handle
            int hx1 = cx + (int) (d * 0.85);
            int hy1 = cy + (int) (d * 0.85);
            int hx2 = (int) (size * 0.78);
            int hy2 = (int) (size * 0.78);
            g2.drawLine(hx1, hy1, hx2, hy2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class EnvelopeIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance EnvelopeIcon. */
        public EnvelopeIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int w = size;
            int h = (int) (size * 0.75);
            int top = (size - h) / 2;

            g2.drawRoundRect(1, top, w - 2, h, 3, 3);
            g2.drawLine(2, top + 1, w / 2, top + h / 2);
            g2.drawLine(w - 2, top + 1, w / 2, top + h / 2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class LockIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance LockIcon. */
        public LockIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Shackle
            int sw = size - 6;
            int sh = size / 2;
            g2.drawArc(4, 1, sw - 2, sh, 0, 180);

            // Body
            int by = size / 2 - 1;
            int bh = size / 2;
            g2.fillRoundRect(2, by, size - 4, bh, 3, 3);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class LoginArrowIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance LoginArrowIcon. */
        public LoginArrowIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Door / bracket
            g2.drawLine(size - 3, 3, size - 3, size - 3);
            g2.drawLine(size - 7, 3, size - 3, 3);
            g2.drawLine(size - 7, size - 3, size - 3, size - 3);

            // Arrow shaft
            g2.drawLine(2, size / 2, size - 6, size / 2);
            // Arrow head
            g2.drawLine(size - 9, size / 2 - 4, size - 6, size / 2);
            g2.drawLine(size - 9, size / 2 + 4, size - 6, size / 2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class AlertCircleIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance AlertCircleIcon. */
        public AlertCircleIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);

            g2.fillOval(0, 0, size, size);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(size / 2, 3, size / 2, size - 5);
            g2.fillOval(size / 2 - 1, size - 3, 2, 2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class SparkleIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance SparkleIcon. */
        public SparkleIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Wand wand line
            g2.drawLine(3, size - 3, size - 6, 6);

            // Sparkles
            g2.drawLine(size - 3, 4, size - 3, 4);
            g2.drawLine(size - 7, 2, size - 7, 2);
            g2.drawLine(size - 2, 8, size - 2, 8);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class QrMiniIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance QrMiniIcon. */
        public QrMiniIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);

            int b = size / 2 - 2;
            g2.drawRect(1, 1, b, b);
            g2.fillRect(3, 3, b - 4, b - 4);

            g2.drawRect(size / 2 + 1, 1, b, b);
            g2.fillRect(size / 2 + 3, 3, b - 4, b - 4);

            g2.drawRect(1, size / 2 + 1, b, b);
            g2.fillRect(3, size / 2 + 3, b - 4, b - 4);

            g2.fillRect(size / 2 + 3, size / 2 + 3, b - 2, b - 2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class ShieldMiniIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance ShieldMiniIcon. */
        public ShieldMiniIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int[] px = {2, size - 2, size - 2, size / 2, 2};
            int[] py = {3, 3, size / 2, size - 2, size / 2};
            g2.drawPolygon(px, py, 5);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class BellMiniIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance BellMiniIcon. */
        public BellMiniIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Bell outline
            g2.drawArc(4, 3, size - 8, size - 6, 0, 180);
            g2.drawLine(4, size / 2, 2, size - 4);
            g2.drawLine(size - 4, size / 2, size - 2, size - 4);
            g2.drawLine(2, size - 4, size - 2, size - 4);

            // Clapper
            g2.drawLine(size / 2 - 1, size - 2, size / 2 + 1, size - 2);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class MortarboardIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance MortarboardIcon. */
        public MortarboardIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Diamond cap
            int[] px = {size / 2, size - 1, size / 2, 1};
            int[] py = {2, 7, 12, 7};
            g2.fillPolygon(px, py, 4);

            // Cap base
            g2.drawArc(4, 9, size - 8, 8, 180, 180);

            // Tassel
            g2.drawLine(size - 3, 8, size - 3, 14);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class OfficerBadgeIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance OfficerBadgeIcon. */
        public OfficerBadgeIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Head
            g2.fillOval(size / 2 - 4, 1, 8, 8);

            // Shoulders & tie/badge
            g2.drawArc(2, 10, size - 4, 10, 0, 180);
            g2.drawLine(size / 2, 10, size / 2, 15);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class AdminShieldIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance AdminShieldIcon. */
        public AdminShieldIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Head
            g2.fillOval(size / 2 - 4, 1, 8, 8);

            // Body
            g2.drawArc(2, 10, size - 4, 10, 0, 180);

            // Small gear / badge
            g2.fillOval(size - 6, size - 6, 5, 5);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class UserMiniIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance UserMiniIcon. */
        public UserMiniIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Head
            int r = size / 3;
            g2.drawOval(size / 2 - r / 2, 2, r, r);
            // Shoulders arc
            g2.drawArc(2, size / 2, size - 4, size / 2 + 2, 0, 180);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }

    private static class IdCardMiniIcon implements Icon {
        private final int size;
        private final Color color;

        /** Membuat instance IdCardMiniIcon. */
        public IdCardMiniIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        /** Menggambar ikon vektor pada komponen. */
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Card outline
            g2.drawRoundRect(1, 2, size - 2, size - 4, 3, 3);
            // Photo rectangle
            g2.drawRect(3, 5, 4, 4);
            // Text lines
            g2.drawLine(9, 6, size - 4, 6);
            g2.drawLine(9, 9, size - 4, 9);

            g2.dispose();
        }

        /** Mengembalikan lebar ikon dalam piksel. */
        @Override
        public int getIconWidth() { return size; }
        /** Mengembalikan tinggi ikon dalam piksel. */
        @Override
        public int getIconHeight() { return size; }
    }
}
