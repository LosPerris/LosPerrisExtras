package me.gordi.losperrisextras.module.alerts;

import org.junit.jupiter.api.Test;

import static me.gordi.losperrisextras.module.alerts.AlertGate.Signal.*;
import static org.junit.jupiter.api.Assertions.*;

class AlertGateTest {

    @Test
    void firesAfterSustainRespectsCooldownAndResolves() {
        AlertGate g = new AlertGate(60_000, 600_000);
        assertEquals(NONE, g.update(true, 0));
        assertEquals(NONE, g.update(true, 30_000), "aún no se sostuvo");
        assertEquals(FIRE, g.update(true, 60_000));
        assertTrue(g.active());
        assertEquals(NONE, g.update(true, 120_000), "cooldown");
        assertEquals(FIRE, g.update(true, 660_000), "recordatorio tras el cooldown");
        assertEquals(RESOLVED, g.update(false, 700_000));
        assertFalse(g.active());
        assertEquals(NONE, g.update(false, 710_000));
    }

    @Test
    void blipsDoNotFire() {
        AlertGate g = new AlertGate(60_000, 0);
        assertEquals(NONE, g.update(true, 0));
        assertEquals(NONE, g.update(false, 50_000));
        assertEquals(NONE, g.update(true, 55_000));
        assertEquals(NONE, g.update(true, 100_000), "el contador se reinició");
        assertEquals(FIRE, g.update(true, 115_000));
    }
}
