package com.campusfind.ui.pages;

import com.campusfind.model.HakAkses;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.Klaim;
import com.campusfind.model.User;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.ui.components.FlatButton;
import com.campusfind.ui.components.FooterBar;
import com.campusfind.ui.components.ItemDetailDialog;
import com.campusfind.ui.components.PageHeader;
import com.campusfind.ui.components.ResponsivePage;
import com.campusfind.ui.components.RoundedPanel;
import com.campusfind.ui.theme.Fonts;
import com.campusfind.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;
import java.util.List;

/**
 * Halaman Profil Pengguna: menampilkan identitas akun aktif,
 * ringkasan aktivitas laporan & klaim, serta daftar laporan milik pengguna.
 */
public class ProfilPage extends ResponsivePage {

    private final NavigationController controller;
    private final AppSession appSession;
    private final PageHeader header;
    private final JPanel statRow;

    /** Membuat instance ProfilPage. */
    public ProfilPage(NavigationController controller,
                      ItemService itemService,
                      KlaimRepository klaimRepository,
                      AppSession appSession) {
        super(960);
        this.controller = controller;
        this.appSession = appSession;

        User user = appSession != null ? appSession.getUser() : null;
        String nama = user != null ? user.getNama() : "Pengguna";
        String nomorId = user != null ? user.getNomorIdentitas() : "-";
        String email = user != null ? user.getEmail() : "-";
        String roleLabel = user != null ? user.getLabelRole() : "Tamu";
        boolean aktif = user != null && user.isAktif();

        List<Item> laporanSaya = (itemService == null || user == null)
                ? List.of()
                : itemService.findAll().stream()
                .filter(it -> it.getPelapor() != null
                        && nomorId.equals(it.getPelapor().getNomorIdentitas()))
                .sorted(Comparator.comparing(Item::getDibuatPada).reversed())
                .toList();

        List<Klaim> klaimSaya = (klaimRepository == null || user == null)
                ? List.of()
                : klaimRepository.findByPengklaim(nomorId);

        long totalHilang = laporanSaya.stream().filter(i -> i.getJenis() == JenisLaporan.HILANG).count();
        long totalTemuan = laporanSaya.stream().filter(i -> i.getJenis() == JenisLaporan.TEMUAN).count();

        // 1. Page Header
        header = new PageHeader(
                "AKUN PENGGUNA",
                "Profil Saya",
                "Informasi identitas akun kampus, ringkasan aktivitas, dan riwayat laporan Anda."
        );
        addContent(header);
        addContentStrut(24);

        // 2. Kartu Identitas Utama
        RoundedPanel profileCard = buildProfileCard(nama, nomorId, email, roleLabel, aktif);
        profileCard.setMaximumSize(new Dimension(getCurrentContentWidth(), Integer.MAX_VALUE));
        addContent(profileCard);
        addContentStrut(20);

        // 3. Ringkasan Aktivitas (3 Stat Cards)
        statRow = new JPanel(new GridLayout(1, 3, 16, 0));
        statRow.setOpaque(false);
        statRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        statRow.setMaximumSize(new Dimension(getCurrentContentWidth(), 110));
        statRow.add(buildStatCard("Total Laporan", String.valueOf(laporanSaya.size()), "laporan dibuat oleh Anda"));
        statRow.add(buildStatCard("Hilang / Temuan", totalHilang + " / " + totalTemuan, "rincian jenis laporan"));
        statRow.add(buildStatCard("Klaim Diajukan", String.valueOf(klaimSaya.size()), "pengajuan verifikasi milik Anda"));
        addContent(statRow);
        addContentStrut(20);

        // 4. Riwayat Laporan Saya
        RoundedPanel historyCard = buildLaporanHistoryCard(laporanSaya);
        historyCard.setMaximumSize(new Dimension(getCurrentContentWidth(), Integer.MAX_VALUE));
        addContent(historyCard);
        addContentStrut(32);
    }

    /** Membuat kartu yang menampilkan informasi profil pengguna. */
    private RoundedPanel buildProfileCard(String nama,
                                          String nomorId,
                                          String email,
                                          String roleLabel,
                                          boolean aktif) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(24, 16),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Kiri: Avatar Inisial + Info Utama
        JPanel topRow = new JPanel(new BorderLayout(20, 0));
        topRow.setOpaque(false);

        JPanel avatar = createAvatarCircle(getInitials(nama));
        topRow.add(avatar, BorderLayout.WEST);

        JPanel identityCol = new JPanel();
        identityCol.setLayout(new BoxLayout(identityCol, BoxLayout.Y_AXIS));
        identityCol.setOpaque(false);

        JPanel nameAndBadges = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nameAndBadges.setOpaque(false);
        nameAndBadges.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel(nama);
        lblNama.setFont(Fonts.sans(22f, Font.BOLD));
        lblNama.setForeground(Theme.TEXT_PRIMARY);
        nameAndBadges.add(lblNama);

        nameAndBadges.add(createBadge(roleLabel, Theme.NUMBER_CIRCLE_BG, Color.WHITE));
        nameAndBadges.add(createBadge(
                aktif ? "Aktif" : "Nonaktif",
                aktif ? new Color(0xD1, 0xFA, 0xE5) : new Color(0xFE, 0xE2, 0xE2),
                aktif ? new Color(0x06, 0x5F, 0x46) : new Color(0x99, 0x1B, 0x1B)
        ));

        identityCol.add(nameAndBadges);
        identityCol.add(Box.createVerticalStrut(6));

        JLabel lblSub = new JLabel(email + "  •  ID: " + nomorId);
        lblSub.setFont(Fonts.sans(13f, Font.PLAIN));
        lblSub.setForeground(Theme.TEXT_SECONDARY);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        identityCol.add(lblSub);

        topRow.add(identityCol, BorderLayout.CENTER);

        // Kanan: Tombol Aksi Profil
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        actionsPanel.setOpaque(false);

        if (controller != null && controller.boleh(HakAkses.LIHAT_KLAIM_SENDIRI)) {
            FlatButton btnKlaim = new FlatButton("Klaim Saya");
            btnKlaim.setFont(Fonts.sans(12f, Font.BOLD));
            btnKlaim.addActionListener(e -> controller.showKlaimSaya());
            actionsPanel.add(btnKlaim);
        }

        if (controller != null) {
            JButton btnEditProfil = createOutlineButton("Edit Profil");
            btnEditProfil.addActionListener(e -> bukaDialogEditProfil());
            actionsPanel.add(btnEditProfil);

            FlatButton btnNotif = new FlatButton("Notifikasi");
            btnNotif.setFont(Fonts.sans(12f, Font.BOLD));
            btnNotif.addActionListener(e -> controller.showNotifikasi());
            actionsPanel.add(btnNotif);

            JButton btnLogout = createOutlineButton("Keluar");
            btnLogout.addActionListener(e -> controller.logout());
            actionsPanel.add(btnLogout);
        }

        topRow.add(actionsPanel, BorderLayout.EAST);
        card.add(topRow, BorderLayout.NORTH);

        // Bawah: Grid Detail Informasi 2x2
        JPanel detailGrid = new JPanel(new GridLayout(2, 2, 16, 12));
        detailGrid.setOpaque(false);
        detailGrid.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.CARD_DIVIDER),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)
        ));
        detailGrid.add(createInfoField("NAMA LENGKAP", nama));
        detailGrid.add(createInfoField("NOMOR IDENTITAS (NIM / NIP)", nomorId));
        detailGrid.add(createInfoField("EMAIL KAMPUS", email));
        detailGrid.add(createInfoField("PERAN PENGGUNA", roleLabel));

        card.add(detailGrid, BorderLayout.CENTER);
        return card;
    }

    /** Menangani aksi buka dialog edit profil. */
    private void bukaDialogEditProfil() {
        User user = appSession != null ? appSession.getUser() : null;
        if (user == null || controller == null || controller.getAuthService() == null) {
            return;
        }
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Edit Profil Saya", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(430, 400);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Perbarui Profil Akun");
        title.setFont(Fonts.sans(16f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        JLabel sub = new JLabel("ID: " + user.getNomorIdentitas() + "  •  " + user.getLabelRole());
        sub.setFont(Fonts.sans(11.5f, Font.PLAIN));
        sub.setForeground(Theme.TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);
        content.add(Box.createVerticalStrut(14));

        JTextField txtNama = new JTextField(user.getNama());
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtEmail = new JTextField(user.getEmail());
        txtEmail.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField txtPassBaru = new JPasswordField();
        txtPassBaru.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtPassBaru.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtPassBaru.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField txtKonfirmasi = new JPasswordField();
        txtKonfirmasi.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtKonfirmasi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtKonfirmasi.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldProfil(content, "Nama Lengkap", txtNama);
        tambahFieldProfil(content, "Email Kampus", txtEmail);
        tambahFieldProfil(content, "Kata Sandi Baru (opsional, min. 6 karakter)", txtPassBaru);
        tambahFieldProfil(content, "Konfirmasi Kata Sandi Baru", txtKonfirmasi);

        content.add(Box.createVerticalStrut(10));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = createOutlineButton("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        FlatButton btnSimpan = new FlatButton("Simpan Perubahan");
        btnSimpan.setFont(Fonts.sans(12f, Font.BOLD));
        btnSimpan.addActionListener(e -> {
            String pass1 = new String(txtPassBaru.getPassword());
            String pass2 = new String(txtKonfirmasi.getPassword());
            if (!pass1.isBlank() && !pass1.equals(pass2)) {
                JOptionPane.showMessageDialog(dialog,
                        "Konfirmasi kata sandi baru tidak cocok.",
                        "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                controller.getAuthService().updateProfilSendiri(
                        txtNama.getText().trim(),
                        txtEmail.getText().trim(),
                        pass1
                );
                dialog.dispose();
                controller.navigateToProfil();
                JOptionPane.showMessageDialog(this,
                        "Profil Anda berhasil diperbarui.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Gagal Memperbarui Profil", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    /** Menambahkan kolom informasi ke formulir profil. */
    private void tambahFieldProfil(JPanel container, String label, Component field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Fonts.sans(11.5f, Font.BOLD));
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(lbl);
        container.add(Box.createVerticalStrut(4));
        container.add(field);
        container.add(Box.createVerticalStrut(10));
    }

    /** Membuat lingkaran avatar dengan inisial pengguna. */
    private JPanel createAvatarCircle(String initials) {
        JPanel circle = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BUTTON_DARK_BG);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.PAGE_BACKGROUND);
                g2.setFont(Fonts.sans(22f, Font.BOLD));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(initials)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initials, x, y);
                g2.dispose();
            }
        };
        circle.setOpaque(false);
        circle.setPreferredSize(new Dimension(64, 64));
        circle.setMinimumSize(new Dimension(64, 64));
        circle.setMaximumSize(new Dimension(64, 64));
        return circle;
    }

    /** Membuat label kecil untuk menampilkan status atau role. */
    private JLabel createBadge(String text, Color bg, Color fg) {
        JLabel badge = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setOpaque(false);
        badge.setFont(Fonts.sans(11f, Font.BOLD));
        badge.setForeground(fg);
        badge.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        return badge;
    }

    /** Membuat baris informasi profil dengan label dan nilai. */
    private JPanel createInfoField(String label, String value) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(Fonts.sans(10.5f, Font.BOLD));
        lbl.setForeground(Theme.TEXT_MUTED);

        JLabel val = new JLabel(value != null && !value.isBlank() ? value : "-");
        val.setFont(Fonts.sans(13.5f, Font.BOLD));
        val.setForeground(Theme.TEXT_PRIMARY);

        p.add(lbl);
        p.add(Box.createVerticalStrut(3));
        p.add(val);
        return p;
    }

    /** Membuat kartu ringkasan statistik profil. */
    private RoundedPanel buildStatCard(String judul, String nilai, String keterangan) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 4),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel lblJudul = new JLabel(judul.toUpperCase());
        lblJudul.setFont(Fonts.sans(10.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_MUTED);

        JLabel lblNilai = new JLabel(nilai);
        lblNilai.setFont(Fonts.sans(28f, Font.BOLD));
        lblNilai.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(keterangan);
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_SECONDARY);

        card.add(lblJudul, BorderLayout.NORTH);
        card.add(lblNilai, BorderLayout.CENTER);
        card.add(lblKet, BorderLayout.SOUTH);
        return card;
    }

    /** Membuat kartu riwayat laporan milik pengguna. */
    private RoundedPanel buildLaporanHistoryCard(List<Item> laporanSaya) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12),
                Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setOpaque(false);

        JLabel lblJudul = new JLabel("Riwayat Laporan Saya");
        lblJudul.setFont(Fonts.sans(15f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel(laporanSaya.isEmpty()
                ? "Anda belum pernah membuat laporan barang hilang atau temuan."
                : "Klik salah satu baris untuk melihat detail & foto barang.");
        lblKet.setFont(Fonts.sans(12f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        titleCol.add(lblJudul);
        titleCol.add(Box.createVerticalStrut(2));
        titleCol.add(lblKet);
        headerPanel.add(titleCol, BorderLayout.WEST);

        if (controller != null && controller.boleh(HakAkses.BUAT_LAPORAN)) {
            FlatButton btnLapor = new FlatButton("+ Buat Laporan");
            btnLapor.setFont(Fonts.sans(11.5f, Font.BOLD));
            btnLapor.addActionListener(e -> controller.navigateToLapor());
            headerPanel.add(btnLapor, BorderLayout.EAST);
        }

        card.add(headerPanel, BorderLayout.NORTH);

        if (laporanSaya.isEmpty()) {
            JLabel emptyLbl = new JLabel("Belum ada laporan tercatat atas akun ini.", SwingConstants.CENTER);
            emptyLbl.setFont(Fonts.sans(13f, Font.PLAIN));
            emptyLbl.setForeground(Theme.TEXT_MUTED);
            emptyLbl.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));
            card.add(emptyLbl, BorderLayout.CENTER);
            return card;
        }

        String[] kolom = {"Kode", "Jenis", "Nama Barang", "Lokasi Kejadian", "Status"};
        Object[][] data = new Object[laporanSaya.size()][5];
        for (int i = 0; i < laporanSaya.size(); i++) {
            Item it = laporanSaya.get(i);
            data[i][0] = it.kode();
            data[i][1] = it.getJenis() == JenisLaporan.HILANG ? "Hilang" : "Temuan";
            data[i][2] = it.getNama();
            data[i][3] = it.getLokasiKejadian();
            data[i][4] = it.getStatus().getLabel();
        }

        JTable tabel = new JTable(new DefaultTableModel(data, kolom) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        tabel.setFont(Fonts.sans(12.5f, Font.PLAIN));
        tabel.setRowHeight(34);
        tabel.setForeground(Theme.TEXT_PRIMARY);
        tabel.setBackground(Theme.INPUT_BACKGROUND);
        tabel.setGridColor(Theme.CARD_DIVIDER);
        tabel.setSelectionBackground(new Color(0xED, 0xE6, 0xDA));
        tabel.setSelectionForeground(Theme.TEXT_PRIMARY);
        tabel.setShowVerticalLines(false);
        tabel.setFillsViewportHeight(true);
        tabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                if (row >= 0 && row < laporanSaya.size()) {
                    tabel.setRowSelectionInterval(row, row);
                    ItemDetailDialog.show(ProfilPage.this, laporanSaya.get(row));
                }
            }
        });

        JTableHeader th = tabel.getTableHeader();
        th.setFont(Fonts.sans(12f, Font.BOLD));
        th.setForeground(Theme.TEXT_SECONDARY);
        th.setBackground(Theme.CARD_BACKGROUND);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER));
        int tinggi = Math.min(260, Math.max(100, laporanSaya.size() * 34 + 36));
        scroll.setPreferredSize(new Dimension(100, tinggi));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    /** Membuat tombol sekunder dengan garis tepi. */
    private JButton createOutlineButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(Fonts.sans(12f, Font.BOLD));
        btn.setForeground(Theme.ERROR_COLOR);
        btn.setBackground(Theme.INPUT_BACKGROUND);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.INPUT_BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    /** Mengambil initials. */
    private static String getInitials(String nama) {
        if (nama == null || nama.isBlank()) return "U";
        String[] parts = nama.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /** Menata ulang tampilan ketika lebar halaman berubah. */
    @Override
    protected void onContentWidthChanged(int contentWidth) {
        header.updateWidth(contentWidth);
        statRow.setMaximumSize(new Dimension(contentWidth, 110));
    }
}
