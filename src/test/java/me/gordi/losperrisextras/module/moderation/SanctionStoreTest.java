package me.gordi.losperrisextras.module.moderation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static me.gordi.losperrisextras.module.moderation.SanctionStore.Type.*;
import static org.junit.jupiter.api.Assertions.*;

class SanctionStoreTest {

    private static final Logger LOG = Logger.getLogger("test");

    @TempDir
    File dir;

    @Test
    void historyIsNewestFirstAndCapped() {
        SanctionStore s = new SanctionStore(dir, 5, LOG);
        UUID u = UUID.randomUUID();
        for (int i = 0; i < 7; i++) s.append(u, "Steve", new SanctionStore.Sanction(WARN, "r" + i, "admin", i, 0));
        s.append(u, "Steve", new SanctionStore.Sanction(BAN, "grief", "web", 100, 5000));
        List<SanctionStore.Sanction> h = s.history(u);
        assertEquals(5, h.size());
        assertEquals(BAN, h.get(0).type());
        assertEquals(5000, h.get(0).until());
        assertEquals("r3", h.get(4).reason());
        assertTrue(s.history(UUID.randomUUID()).isEmpty());
    }

    @Test
    void mutesExpireAndPersist() {
        SanctionStore s = new SanctionStore(dir, 50, LOG);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        long now = System.currentTimeMillis();
        s.setMute(a, 0);              // permanente
        s.setMute(b, now + 60_000);
        s.setMute(c, now - 1);        // ya caducado
        assertEquals(0, s.muteUntil(a, now));
        assertEquals(now + 60_000, s.muteUntil(b, now));
        assertEquals(SanctionStore.NOT_MUTED, s.muteUntil(c, now));
        s.saveMutes();

        SanctionStore again = new SanctionStore(dir, 50, LOG);
        again.loadMutes(now);
        assertEquals(2, again.activeMutes());
        assertEquals(SanctionStore.NOT_MUTED, again.muteUntil(b, now + 120_000), "caduca al consultarlo");
        assertTrue(again.clearMute(a));
        assertFalse(again.clearMute(a));
    }
}
