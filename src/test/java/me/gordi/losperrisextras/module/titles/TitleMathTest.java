package me.gordi.losperrisextras.module.titles;

import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TitleMathTest {

    private static Map<String, TitleDef> load(String yaml, List<String> warnings) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(yaml);
        Map<String, TitleDef> out = new LinkedHashMap<>();
        for (String k : y.getConfigurationSection("titles").getKeys(false)) {
            TitleDef d = TitleDef.parse(k, y.getConfigurationSection("titles." + k), warnings::add);
            if (d != null) out.put(d.id(), d);
        }
        return out;
    }

    @Test
    void parsesKindsAndRejectsInvalid() throws Exception {
        List<String> warn = new ArrayList<>();
        Map<String, TitleDef> defs = load("""
                titles:
                  minero: {stat: blocks_broken, value: 1000, name: {es: "&7Minero", en: "&7Miner"}}
                  campeon: {season-top: 1, name: Champion}
                  staff: {permission: x.staff, name: Staff}
                  roto: {stat: nope, value: 5}
                  "mal id!": {season-top: 1}
                  nada: {name: x}
                """, warn);
        assertEquals(Set.of("minero", "campeon", "staff"), defs.keySet());
        assertEquals(3, warn.size(), warn.toString());
        assertEquals(TitleDef.Kind.STAT, defs.get("minero").kind());
        assertEquals(StatType.BLOCKS_BROKEN, defs.get("minero").stat());
        assertEquals(TitleDef.Kind.SEASON, defs.get("campeon").kind());
        assertEquals(TitleDef.Kind.PERMISSION, defs.get("staff").kind());
        assertFalse(defs.get("staff").stored());
        assertEquals("&7Miner", defs.get("minero").name("en", "es"));
        assertEquals("&7Minero", defs.get("minero").name("fr", "es"));
        assertEquals("NETHER_STAR", defs.get("campeon").icon());
    }

    @Test
    void unlockingAndSeasonTitles() throws Exception {
        Map<String, TitleDef> defs = load("""
                titles:
                  a: {stat: kills, value: 10}
                  b: {stat: kills, value: 100}
                  c: {stat: blocks_broken, value: 5}
                  top1: {season-top: 1}
                  top3: {season-top: 3}
                """, new ArrayList<>());
        double[] v = new double[StatType.ALL.length];
        v[StatType.PLAYER_KILLS.ordinal()] = 50;
        v[StatType.BLOCKS_BROKEN.ordinal()] = 5;
        List<TitleDef> got = TitleMath.newlyUnlocked(defs.values(), Set.of("c"), d -> v[d.stat().ordinal()]);
        assertEquals(List.of("a"), got.stream().map(TitleDef::id).toList());
        assertEquals(List.of("top1", "top3"), TitleMath.seasonTitles(defs.values(), 1).stream().map(TitleDef::id).toList());
        assertEquals(List.of("top3"), TitleMath.seasonTitles(defs.values(), 2).stream().map(TitleDef::id).toList());
        assertTrue(TitleMath.seasonTitles(defs.values(), 0).isEmpty());
        assertEquals(0.5, TitleMath.progress(defs.get("b"), 50), 1e-9);
        assertEquals(1.0, TitleMath.progress(defs.get("a"), 50), 1e-9);
        assertEquals(0.0, TitleMath.progress(defs.get("top1"), 50), 1e-9);
    }

    @Test
    void format() {
        assertEquals("[Rey] ", TitleMath.format("[{title}] ", "Rey"));
        assertEquals("", TitleMath.format("[{title}] ", null));
        assertEquals("Rey", TitleMath.format("", "Rey"));
    }

    @Test
    void bundledTitlesFileIsValidAndBilingual() throws Exception {
        for (String lang : new String[]{"es", "en"}) {
            YamlConfiguration y = new YamlConfiguration();
            try (var in = getClass().getClassLoader().getResourceAsStream("defaults/" + lang + "/settings/titles.yml")) {
                assertNotNull(in, lang);
                y.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            List<String> warn = new ArrayList<>();
            int n = 0;
            for (String k : y.getConfigurationSection("titles").getKeys(false)) {
                TitleDef d = TitleDef.parse(k, y.getConfigurationSection("titles." + k), warn::add);
                assertNotNull(d, k);
                assertTrue(d.names().containsKey("es") && d.names().containsKey("en"), "título sin es/en: " + k);
                n++;
            }
            assertTrue(warn.isEmpty(), warn.toString());
            assertTrue(n >= 10);
        }
    }
}
