package com.campusfind.ui.components;

import com.campusfind.model.PosPenyimpanan;
import com.campusfind.ui.components.StyledInputs.StyledComboBox;

import javax.swing.JLabel;
import javax.swing.ListCellRenderer;
import java.awt.Component;
import java.util.List;

/** Pilihan pos penyimpanan yang menampilkan nama pos kepada pengguna. */
public class PosComboBox extends StyledComboBox<PosPenyimpanan> {

    /** Membuat instance PosComboBox. */
    public PosComboBox(List<PosPenyimpanan> daftarPos) {
        super(daftarPos.toArray(PosPenyimpanan[]::new));
        ListCellRenderer<? super PosPenyimpanan> renderer = getRenderer();
        setRenderer((list, pos, index, selected, focused) -> {
            Component cell = renderer.getListCellRendererComponent(list, pos, index, selected, focused);
            if (cell instanceof JLabel label) {
                label.setText(pos == null ? "Pilih pos penyimpanan" : pos.getNama());
            }
            return cell;
        });
        setSelectedIndex(-1);
    }

    /** Menangani aksi pilih pos. */
    public void pilihPos(String posId) {
        for (int index = 0; index < getItemCount(); index++) {
            if (getItemAt(index).getId().equals(posId)) {
                setSelectedIndex(index);
                return;
            }
        }
        setSelectedIndex(-1);
    }

    /** Mengambil pos terpilih. */
    public PosPenyimpanan getPosTerpilih() {
        return (PosPenyimpanan) getSelectedItem();
    }
}