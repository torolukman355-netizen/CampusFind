package com.campusfind;

import com.campusfind.model.Admin;
import com.campusfind.repository.InMemoryRepositories.InMemoryItemRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryKlaimRepository;
import com.campusfind.repository.InMemoryRepositories.InMemoryPosRepository;
import com.campusfind.repository.Repositories.KlaimRepository;
import com.campusfind.service.AppSession;
import com.campusfind.service.ItemService;
import com.campusfind.ui.pages.AdminPage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pengujian perilaku dan kasus penting pada AdminPageSmoke. */
@DisplayName("Smoke Test Dashboard Admin")
class AdminPageSmokeTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Dashboard Admin dapat dibangun dengan data kosong")
    void dashboardAdminDapatDibangun() {
        ItemService itemService = new ItemService(
                new InMemoryItemRepository(),
                new InMemoryPosRepository(),
                Clock.systemDefaultZone());
        KlaimRepository klaimRepository = new InMemoryKlaimRepository();

        AppSession session = new AppSession();
        session.login(new Admin("Lukman", "admin01"));

        AdminPage page = new AdminPage(null, itemService, klaimRepository, session);

        assertEquals(2, page.getComponentCount(), "Halaman admin harus memiliki sidebar dan area konten");
    }
}
