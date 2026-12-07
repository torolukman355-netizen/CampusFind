package com.campusfind;

import com.campusfind.model.Klaim;
import com.campusfind.model.Mahasiswa;
import com.campusfind.model.SesiLayanan;
import com.campusfind.model.StatusKlaim;
import com.campusfind.repository.FileDataStore;
import com.campusfind.repository.FileRepositories.FileKlaimRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.service.DataRetentionService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pengujian perilaku dan kasus penting pada DataRetentionService. */
@DisplayName("Pengujian Kebijakan Retensi Data")
class DataRetentionServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Berkas bukti klaim selesai yang melewati masa retensi dihapus, yang baru tetap ada")
    void hapusBuktiKedaluwarsa() throws IOException {
        FileDataStore dataStore = new FileDataStore(tempDir.resolve("store"));
        KlaimRepository klaimRepo = new FileKlaimRepository(dataStore);

        Path buktiLama = tempDir.resolve("bukti-lama.jpg");
        Path buktiBaru = tempDir.resolve("bukti-baru.jpg");
        Files.writeString(buktiLama, "dummy-old");
        Files.writeString(buktiBaru, "dummy-new");

        Mahasiswa mhs = new Mahasiswa("Budi", "123456789");
        Klaim klaimLama = new Klaim(
                "CLM-2026-0001", "ARC-0001", mhs, "Ciri",
                buktiLama.toString(), LocalDate.of(2026, 1, 1), SesiLayanan.PAGI,
                "POS-0001", true, true, 80, StatusKlaim.DITOLAK,
                LocalDateTime.of(2026, 1, 1, 10, 0), "Ditolak"
        );
        Klaim klaimBaru = new Klaim(
                "CLM-2026-0002", "ARC-0002", mhs, "Ciri",
                buktiBaru.toString(), LocalDate.of(2026, 11, 25), SesiLayanan.PAGI,
                "POS-0001", true, true, 80, StatusKlaim.DITOLAK,
                LocalDateTime.of(2026, 11, 25, 10, 0), "Ditolak"
        );
        klaimRepo.save(klaimLama);
        klaimRepo.save(klaimBaru);

        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);
        DataRetentionService retentionService = new DataRetentionService(fixedClock);

        int dihapus = retentionService.bersihkanBuktiKedaluwarsa(klaimRepo, 30);

        assertEquals(1, dihapus);
        assertFalse(Files.exists(buktiLama), "Bukti lama harus dihapus");
        assertTrue(Files.exists(buktiBaru), "Bukti baru harus dipertahankan");
    }
}
