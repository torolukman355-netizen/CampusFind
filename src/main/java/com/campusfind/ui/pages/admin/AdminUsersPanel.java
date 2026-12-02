package com.campusfind.ui.pages.admin;

import com.campusfind.model.Role;
import com.campusfind.model.User;
import com.campusfind.ui.components.RoundedPanel;
import com.campusfind.ui.pages.NavigationController;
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
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/**
 * Panel manajemen pengguna & akses petugas pada halaman Admin (S6).
 */
public class AdminUsersPanel extends RoundedPanel {

    private final NavigationController controller;
    private final DefaultTableModel userTableModel;
    private final JTable tabelPengguna;

    public AdminUsersPanel(NavigationController controller) {
        super(new BorderLayout(0, 10), Theme.CARD_BACKGROUND, Theme.CARD_BORDER, Theme.CARD_RADIUS);
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel("Kelola Pengguna & Akses Petugas");
        lblJudul.setFont(Fonts.sans(14.5f, Font.BOLD));
        lblJudul.setForeground(Theme.TEXT_PRIMARY);

        JLabel lblKet = new JLabel("Tambah petugas baru, ubah role, atau aktifkan/nonaktifkan akun pengguna (US-030)");
        lblKet.setFont(Fonts.sans(11.5f, Font.PLAIN));
        lblKet.setForeground(Theme.TEXT_MUTED);

        headerPanel.add(lblJudul);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(lblKet);

        topRow.add(headerPanel, BorderLayout.CENTER);

        String[] kolom = {"Identitas (NIM/NIP)", "Nama", "Email", "Role", "Status"};
        userTableModel = new DefaultTableModel(dataPengguna(), kolom) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        tabelPengguna = new JTable(userTableModel);
        tabelPengguna.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelPengguna.setFont(Fonts.sans(12f, Font.PLAIN));
        tabelPengguna.setRowHeight(34);
        tabelPengguna.setForeground(Theme.TEXT_PRIMARY);
        tabelPengguna.setBackground(Theme.INPUT_BACKGROUND);
        tabelPengguna.setGridColor(Theme.CARD_DIVIDER);
        tabelPengguna.setSelectionBackground(new Color(0xED, 0xE6, 0xDA));
        tabelPengguna.setSelectionForeground(Theme.TEXT_PRIMARY);
        tabelPengguna.setShowVerticalLines(false);
        tabelPengguna.setFillsViewportHeight(true);

        JTableHeader th = tabelPengguna.getTableHeader();
        th.setFont(Fonts.sans(11.5f, Font.BOLD));
        th.setForeground(Theme.TEXT_SECONDARY);
        th.setBackground(Theme.CARD_BACKGROUND);

        JLabel lblSelectedInfo = new JLabel("Pilih baris pada tabel");
        lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.ITALIC));
        lblSelectedInfo.setForeground(Theme.TEXT_MUTED);
        lblSelectedInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        tabelPengguna.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int r = tabelPengguna.getSelectedRow();
                if (r >= 0 && r < userTableModel.getRowCount()) {
                    Object nama = userTableModel.getValueAt(r, 1);
                    Object role = userTableModel.getValueAt(r, 3);
                    lblSelectedInfo.setText(nama + " · " + role);
                    lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.BOLD));
                    lblSelectedInfo.setForeground(Theme.TEXT_PRIMARY);
                } else {
                    lblSelectedInfo.setText("Pilih baris pada tabel");
                    lblSelectedInfo.setFont(Fonts.sans(11.5f, Font.ITALIC));
                    lblSelectedInfo.setForeground(Theme.TEXT_MUTED);
                }
            }
        });

        JButton btnEditData = buatTombolSekunder("Edit Data");
        btnEditData.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnEditData.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnEditData.addActionListener(e -> aksiEditPengguna());

        JButton btnUbahRole = buatTombolSekunder("Ubah Role");
        btnUbahRole.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnUbahRole.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnUbahRole.addActionListener(e -> aksiUbahRolePengguna());

        JButton btnToggleAktif = buatTombolSekunder("Aktifkan / Nonaktifkan");
        btnToggleAktif.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnToggleAktif.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnToggleAktif.addActionListener(e -> aksiToggleAktifPengguna());

        JButton btnHapusAkun = buatTombolSekunder("Hapus Akun");
        btnHapusAkun.setForeground(new Color(0x99, 0x1B, 0x1B));
        btnHapusAkun.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnHapusAkun.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnHapusAkun.addActionListener(e -> aksiHapusPengguna());

        JButton btnTambahPetugas = buatTombolUtama("+ Beri Akses Petugas");
        btnTambahPetugas.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnTambahPetugas.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnTambahPetugas.addActionListener(e -> bukaDialogTambahPetugas());

        JPanel rightCrudPanel = new JPanel();
        rightCrudPanel.setLayout(new BoxLayout(rightCrudPanel, BoxLayout.Y_AXIS));
        rightCrudPanel.setOpaque(false);
        rightCrudPanel.setPreferredSize(new Dimension(210, 0));
        rightCrudPanel.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 1, 0, 0, new Color(0xE8E1D5)),
                new EmptyBorder(4, 16, 4, 0)
        ));

        JLabel crudHeader = new JLabel("AKSI PENGGUNA");
        crudHeader.setFont(Fonts.sans(11f, Font.BOLD));
        crudHeader.setForeground(Theme.TEXT_SECONDARY);
        crudHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        rightCrudPanel.add(crudHeader);
        rightCrudPanel.add(Box.createVerticalStrut(4));
        rightCrudPanel.add(lblSelectedInfo);
        rightCrudPanel.add(Box.createVerticalStrut(12));
        rightCrudPanel.add(btnTambahPetugas);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnEditData);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnUbahRole);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnToggleAktif);
        rightCrudPanel.add(Box.createVerticalStrut(8));
        rightCrudPanel.add(btnHapusAkun);
        rightCrudPanel.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(tabelPengguna);
        scroll.setPreferredSize(new Dimension(100, Math.max(240, Math.min(360, 42 + (userTableModel.getRowCount() * 34)))));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.INPUT_BACKGROUND);

        JPanel bodySplit = new JPanel(new BorderLayout(16, 0));
        bodySplit.setOpaque(false);
        bodySplit.add(scroll, BorderLayout.CENTER);
        bodySplit.add(rightCrudPanel, BorderLayout.EAST);

        add(topRow, BorderLayout.NORTH);
        add(bodySplit, BorderLayout.CENTER);
    }

    public void refreshTabelPengguna() {
        userTableModel.setDataVector(dataPengguna(), new String[]{"Identitas (NIM/NIP)", "Nama", "Email", "Role", "Status"});
    }

    private void aksiToggleAktifPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));
        String statusSaatIni = String.valueOf(userTableModel.getValueAt(row, 4));
        boolean targetAktif = !"Aktif".equalsIgnoreCase(statusSaatIni);
        String aksiLabel = targetAktif ? "mengaktifkan" : "menonaktifkan";

        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin " + aksiLabel + " akun " + nama + " (" + id + ")?",
                "Konfirmasi Status Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().ubahStatusAktifUser(id, targetAktif);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Status akun " + nama + " berhasil diperbarui menjadi " + (targetAktif ? "Aktif" : "Nonaktif") + ".",
                    "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Mengubah Status Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiUbahRolePengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));

        Role[] pilihan = Role.values();
        Role roleDipilih = (Role) JOptionPane.showInputDialog(
                this,
                "Pilih role baru untuk " + nama + " (" + id + "):",
                "Ubah Role Pengguna",
                JOptionPane.QUESTION_MESSAGE,
                null,
                pilihan,
                pilihan[0]
        );
        if (roleDipilih == null) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().ubahRoleUser(id, roleDipilih);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Role " + nama + " berhasil diubah menjadi " + roleDipilih.getLabel() + ".",
                    "Role Diperbarui",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Mengubah Role", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiEditPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String namaLama = String.valueOf(userTableModel.getValueAt(row, 1));
        String emailLama = String.valueOf(userTableModel.getValueAt(row, 2));

        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Edit Data Pengguna", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(400, 290);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("Edit Pengguna (" + id + ")");
        title.setFont(Fonts.sans(15.5f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(14));

        JTextField txtNama = new JTextField(namaLama);
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtEmail = new JTextField(emailLama);
        txtEmail.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldDialog(content, "Nama Lengkap", txtNama);
        tambahFieldDialog(content, "Email", txtEmail);

        content.add(Box.createVerticalStrut(10));
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = buatTombolSekunder("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = buatTombolUtama("Simpan Perubahan");
        btnSimpan.addActionListener(e -> {
            try {
                if (controller != null && controller.getAuthService() != null) {
                    controller.getAuthService().ubahDataUser(id, txtNama.getText().trim(), txtEmail.getText().trim());
                }
                refreshTabelPengguna();
                dialog.dispose();
                JOptionPane.showMessageDialog(this,
                        "Data pengguna " + id + " berhasil diperbarui.",
                        "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Gagal Memperbarui Data", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void aksiHapusPengguna() {
        int row = tabelPengguna.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String id = String.valueOf(userTableModel.getValueAt(row, 0));
        String nama = String.valueOf(userTableModel.getValueAt(row, 1));

        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus akun " + nama + " (" + id + ")?\n"
                        + "Tindakan ini tidak dapat dibatalkan.",
                "Konfirmasi Hapus Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller != null && controller.getAuthService() != null) {
                controller.getAuthService().hapusUser(id);
            }
            refreshTabelPengguna();
            JOptionPane.showMessageDialog(this,
                    "Akun " + nama + " (" + id + ") berhasil dihapus.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Gagal Menghapus Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Object[][] dataPengguna() {
        if (controller == null || controller.getUserRepository() == null) {
            return new Object[0][5];
        }
        List<User> users = controller.getUserRepository().findAll();
        Object[][] data = new Object[users.size()][5];
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            data[i][0] = u.getNomorIdentitas();
            data[i][1] = u.getNama();
            data[i][2] = u.getEmail();
            data[i][3] = u.getLabelRole();
            data[i][4] = u.isAktif() ? "Aktif" : "Nonaktif";
        }
        return data;
    }

    private void bukaDialogTambahPetugas() {
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Beri Akses Akun Petugas Baru", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(440, 460);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.PAGE_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel title = new JLabel("Beri Akses Akun Petugas Baru");
        title.setFont(Fonts.sans(16f, Font.BOLD));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        content.add(Box.createVerticalStrut(4));

        JLabel sub = new JLabel("<html><body style='width: 340px; color: #6E655E; font-size: 11px;'>"
                + "Petugas pos keamanan/satpam yang berwenang memverifikasi barang temuan dan serah terima. "
                + "Petugas mendapatkan akses resmi dari Admin.</body></html>");
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);

        content.add(Box.createVerticalStrut(16));

        JTextField txtNama = new JTextField();
        txtNama.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNama.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtNip = new JTextField();
        txtNip.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtNip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtNip.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtEmail = new JTextField();
        txtEmail.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField txtPass = new JPasswordField();
        txtPass.setFont(Fonts.sans(12.5f, Font.PLAIN));
        txtPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        tambahFieldDialog(content, "Nama Lengkap Petugas", txtNama);
        tambahFieldDialog(content, "Nomor Induk Pegawai (NIP 18 Digit)", txtNip);
        tambahFieldDialog(content, "Email Dinas Petugas", txtEmail);
        tambahFieldDialog(content, "Kata Sandi Akun (min. 10 karakter)", txtPass);

        content.add(Box.createVerticalStrut(8));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnBatal = buatTombolSekunder("Batal");
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = buatTombolUtama("Simpan & Beri Akses");
        btnSimpan.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            String nip = txtNip.getText().trim();
            String email = txtEmail.getText().trim();
            String pass = new String(txtPass.getPassword());

            try {
                if (controller != null && controller.getAuthService() != null) {
                    controller.getAuthService().tambahPetugasOlehAdmin(nama, nip, email, pass);
                }
                refreshTabelPengguna();
                dialog.dispose();
                JOptionPane.showMessageDialog(this,
                        "Akun Petugas " + nama + " (NIP: " + nip + ") berhasil dibuat.\nPetugas sekarang dapat masuk ke sistem.",
                        "Akses Petugas Berhasil Diberikan",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog,
                        ex.getMessage(),
                        "Gagal Membuat Akun Petugas",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRow.add(btnBatal);
        btnRow.add(btnSimpan);
        content.add(btnRow);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private static JButton buatTombolSekunder(String teks) {
        JButton btn = new JButton(teks);
        btn.setFont(Fonts.sans(11.5f, Font.BOLD));
        btn.setForeground(Theme.TEXT_PRIMARY);
        btn.setBackground(Theme.INPUT_BACKGROUND);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
        return btn;
    }

    private static JButton buatTombolUtama(String teks) {
        JButton btn = new JButton(teks) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.BUTTON_DARK_HOVER : Theme.BUTTON_DARK_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Fonts.sans(11.5f, Font.BOLD));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private static void tambahFieldDialog(JPanel container, String label, Component field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Fonts.sans(11.5f, Font.BOLD));
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(lbl);
        container.add(Box.createVerticalStrut(4));
        container.add(field);
        container.add(Box.createVerticalStrut(10));
    }
}
