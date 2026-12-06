package com.campusfind.ui.components;

import com.campusfind.ui.theme.Fonts;
import com.campusfind.ui.theme.Theme;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Kolom aksi inline per baris pada JTable (Detail / Edit / Hapus, dll).
 */
public final class RowActionColumn {

    public record ActionSpec(String label, Color fg, IntConsumer onClick) {
        /** Membuat instance ActionSpec. */
        public ActionSpec(String label, IntConsumer onClick) {
            this(label, Theme.TEXT_PRIMARY, onClick);
        }
    }

    /** Membuat instance RowActionColumn. */
    private RowActionColumn() {}

    /** Menjalankan fungsi install. */
    public static void install(JTable table, int columnIndex, int width, List<ActionSpec> actions) {
        TableColumn col = table.getColumnModel().getColumn(columnIndex);
        col.setMinWidth(width);
        col.setPreferredWidth(width);
        col.setCellRenderer(new CellRenderer(actions));
        col.setCellEditor(new CellEditor(table, actions));
    }

    /** Membangun atau menyiapkan build button row. */
    private static JPanel buildButtonRow(List<ActionSpec> actions, IntConsumer clickHandler, boolean selected, JTable table) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        panel.setOpaque(true);
        panel.setBackground(selected ? table.getSelectionBackground() : table.getBackground());
        for (int i = 0; i < actions.size(); i++) {
            ActionSpec spec = actions.get(i);
            JButton btn = new JButton(spec.label());
            btn.setFont(Fonts.sans(11f, Font.BOLD));
            btn.setForeground(spec.fg());
            btn.setBackground(Theme.CARD_BACKGROUND);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setMargin(new Insets(2, 7, 2, 7));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.CARD_BORDER, 1),
                    BorderFactory.createEmptyBorder(2, 6, 2, 6)
            ));
            if (clickHandler != null) {
                final int idx = i;
                btn.addActionListener(e -> clickHandler.accept(idx));
            }
            panel.add(btn);
        }
        return panel;
    }

    private static final class CellRenderer implements TableCellRenderer {
        private final List<ActionSpec> actions;

        /** Membuat instance CellRenderer. */
        CellRenderer(List<ActionSpec> actions) {
            this.actions = actions;
        }

        /** Menyiapkan komponen tampilan sel pada tabel. */
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return buildButtonRow(actions, null, isSelected, table);
        }
    }

    private static final class CellEditor extends AbstractCellEditor implements TableCellEditor {
        private final JTable table;
        private final List<ActionSpec> actions;
        private int editingRow = -1;

        /** Membuat instance CellEditor. */
        CellEditor(JTable table, List<ActionSpec> actions) {
            this.table = table;
            this.actions = actions;
        }

        /** Mengambil nilai hasil pengeditan sel. */
        @Override
        public Object getCellEditorValue() {
            return "";
        }

        /** Menyiapkan komponen editor sel pada tabel. */
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.editingRow = row;
            return buildButtonRow(actions, idx -> {
                int targetRow = editingRow;
                fireEditingStopped();
                if (targetRow >= 0) {
                    int modelRow = this.table.convertRowIndexToModel(targetRow);
                    SwingUtilities.invokeLater(() -> actions.get(idx).onClick().accept(modelRow));
                }
            }, true, table);
        }
    }
}
