package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.module.portal.Gate.Verdict;
import me.gordi.mineapi.core.config.ConfigLayout;
import me.gordi.mineapi.core.config.ConfigMigrator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalAccessTest {

    /** Tabla de reglas: abierto / ticket exigido / jugador con permiso. */
    @Test
    void accessRulesTable() {
        assertEquals(Verdict.ALLOW, Gate.verdict(true, true, true));
        assertEquals(Verdict.NO_TICKET, Gate.verdict(true, true, false));
        assertEquals(Verdict.ALLOW, Gate.verdict(true, false, true));
        assertEquals(Verdict.ALLOW, Gate.verdict(true, false, false));
        assertEquals(Verdict.CLOSED, Gate.verdict(false, true, true));
        assertEquals(Verdict.CLOSED, Gate.verdict(false, true, false));
        assertEquals(Verdict.CLOSED, Gate.verdict(false, false, true));
        assertEquals(Verdict.CLOSED, Gate.verdict(false, false, false));
    }

    @Test
    void gatesAreFoundByCommandWord() {
        PortalGates g = new PortalGates();
        assertEquals("nether", g.byArg("NETHER").key);
        assertEquals("end", g.byArg("end").key);
        assertEquals("overworld-from-nether", g.byArg("overworld-nether").key);
        assertEquals("overworld-from-end", g.byArg("overworld-end").key);
        assertEquals("overworld-from-end", g.byArg("overworld-from-end").key);
        assertEquals(null, g.byArg("bypass"));
    }

    @Test
    void bundledDefaultsLoadIntoGates() throws Exception {
        for (String lang : new String[]{"es", "en"}) {
            PortalGates g = new PortalGates();
            g.load(bundled(lang));
            assertTrue(g.nether.enabled && g.end.enabled, lang);
            assertTrue(g.nether.ticket && g.end.ticket, lang + ": nether y end exigen ticket");
            assertFalse(g.backNether.ticket || g.backEnd.ticket, lang + ": los retornos son públicos");
            assertEquals("losperris.extras.portal.nether", g.nether.perm, lang);
            assertEquals("losperris.extras.portal.overworld", g.backEnd.perm, lang);
        }
    }

    @Test
    void oldConfigWithoutTicketKeepsTicketOff() {
        YamlConfiguration old = new YamlConfiguration();
        old.set("nether.enabled", true);
        old.set("nether.bypass-permission", "mi.permiso");
        Gate g = new PortalGates().nether;
        g.load(old);
        assertFalse(g.ticket, "sin sección bypass el ticket no se exige (compatibilidad)");
        assertEquals("mi.permiso", g.perm, "se respeta la clave antigua bypass-permission");
    }

    /** Guardar un cambio de puerta solo reescribe su bloque: comentarios y portales registrados quedan intactos. */
    @Test
    void savingAGateKeepsCommentsAndPortals() throws Exception {
        String text = resource("es");
        text = text.replace("portals: {}", "portals:\n  spawn:\n    world: world\n    x: 1.5\n    destination: nether_hub");
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        y.set("nether.enabled", false);

        String after = ConfigLayout.replaceTop(text, "nether", ConfigMigrator.topYaml(y, "nether"), List.of());

        YamlConfiguration reread = new YamlConfiguration();
        reread.loadFromString(after);
        assertFalse(reread.getBoolean("nether.enabled"), "el cambio se guarda");
        assertTrue(reread.getBoolean("end.enabled"), "solo cambia su propia puerta");
        assertEquals("nether_hub", reread.getString("portals.spawn.destination"), "los portales no se tocan");
        assertTrue(after.contains("# Acceso por dimensión") || after.contains("Acceso por dimensión"), "comentarios conservados");
        assertTrue(after.contains("# Radio por defecto al registrar un portal"), "comentarios de otras claves conservados");
    }

    private static YamlConfiguration bundled(String lang) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(resource(lang));
        return y;
    }

    private static String resource(String lang) throws Exception {
        try (InputStream in = PortalAccessTest.class.getClassLoader().getResourceAsStream("defaults/" + lang + "/settings/portal.yml")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("{{DOCS_URL}}", "https://x");
        }
    }
}
