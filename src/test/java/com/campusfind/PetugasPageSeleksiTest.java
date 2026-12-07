package com.campusfind;

import com.campusfind.model.BarangNonElektronik;
import com.campusfind.model.Item;
import com.campusfind.model.JenisLaporan;
import com.campusfind.model.KategoriBarang;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.Petugas;
import com.campusfind.model.StatusItem;
import com.campusfind.repository.InMemoryRepositories.InMemoryItemRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryKlaimRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryNotificationRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryPetugasAuditRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryPosRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.service.KandidatService;
import com.campusfind.service.KlaimService;
import com.campusfind.service.Matching.TokenOverlapStrategy;
import com.campusfind.service.Matching.WeightedAttributeStrategy;
import com.campusfind.service.NotificationService;
import com.campusfind.service.PetugasService;
import com.campusfind.ui.pages.PetugasPage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada PetugasPageSeleksi. */
@DisplayName("Pemilihan baris tabel Panel Petugas")
class PetugasPageSeleksiTest {

    @Test
    @DisplayName("Setelah pencarian, rincian mengikuti baris yang tampil, bukan urutan asli")
    void seleksiMengikutiHasilPencarian() throws Exception {
        InMemoryItemRepository items = new InMemoryItemRepository();
        InMemoryPosRepository pos = new InMemoryPosRepository();
        InMemoryKlaimRepository klaim = new InMemoryKlaimRepository();
        InMemoryNotificationRepository notifikasi = new InMemoryNotificationRepository();
        items.save(laporan("ARC-0001", "Botol Minum"));
        items.save(laporan("ARC-0002", "Payung Zebra"));

        Clock clock = Clock.systemDefaultZone();
        AppSession session = new AppSession();
        session.login(new Petugas("Rina Wulandari", "198501012010122001"));

        SwingUtilities.invokeAndWait(() -> {
            PetugasPage page = new PetugasPage(
                    new ItemService(items, pos, clock),
                    new KlaimService(klaim, items, pos, notifikasi, new TokenOverlapStrategy(), clock),
                    klaim,
                    new KandidatService(items, new WeightedAttributeStrategy()),
                    new PetugasService(items, pos, new NotificationService(notifikasi, clock),
                            new InMemoryPetugasAuditRepository(), klaim),
                    session);
            page.refreshAllQueues();

            JTable tabel = field(page, "tblVerifikasi");
            JTextField cari = field(page, "txtGlobalSearch");
            cari.setText("Zebra");
            assertEquals(1, tabel.getRowCount());
            tabel.setRowSelectionInterval(0, 0);

            JTextArea rincian = field(page, "txtDetailItem");
            assertTrue(rincian.getText().contains("Payung Zebra"), rincian.getText());
        });
    }

    private static Item laporan(String id, String nama) {
        return new BarangNonElektronik(
                id, JenisLaporan.TEMUAN, nama, KategoriBarang.NON_ELEKTRONIK,
                "Tertinggal di perpustakaan", "Perpustakaan", LocalDate.now(), "POS-0001", null,
                "Ada stiker", StatusItem.DILAPORKAN, LocalDateTime.now(),
                new Mahasiswa("Dewi", "987654321"), "Biru", "Kulit");
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object target, String nama) {
        try {
            Field f = target.getClass().getDeclaredField(nama);
            f.setAccessible(true);
            return (T) f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
