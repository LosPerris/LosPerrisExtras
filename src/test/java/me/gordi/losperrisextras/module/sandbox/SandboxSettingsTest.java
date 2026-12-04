package me.gordi.losperrisextras.module.sandbox;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SandboxSettingsTest {

    @Test
    void globsMatchWholeNamesWithoutCatchingArmor() {
        var p = Globs.compile(List.of("CHEST", "*_CHEST", "CHEST_*", "*BACKPACK*", "mymod:*"));
        assertTrue(Globs.any(p, "CHEST"));
        assertTrue(Globs.any(p, "ENDER_CHEST"));
        assertTrue(Globs.any(p, "CHEST_MINECART"));
        assertTrue(Globs.any(p, "SOPHISTICATEDBACKPACKS_BACKPACK", "sophisticatedbackpacks:backpack"));
        assertTrue(Globs.any(p, "X", "MyMod:thing"));
        assertFalse(Globs.any(p, "IRON_CHESTPLATE", "minecraft:iron_chestplate"));
        assertFalse(Globs.any(p, "STONE"));
    }

    @Test
    void namespaceIsReadFromTheKey() {
        assertEquals("minecraft", SandboxPolicy.namespace("minecraft:stone"));
        assertEquals("create", SandboxPolicy.namespace("create:cogwheel"));
        assertEquals("minecraft", SandboxPolicy.namespace("stone"));
    }

    @Test
    void bundledDefaultsAreSafeByDefaultInBothLanguages() throws Exception {
        for (String lang : List.of("es", "en")) {
            YamlConfiguration y = new YamlConfiguration();
            try (InputStream in = getClass().getClassLoader().getResourceAsStream("defaults/" + lang + "/settings/sandbox.yml")) {
                y.loadFromString(new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("{{DOCS_URL}}", "https://x"));
            }
            SandboxSettings s = new SandboxSettings();
            s.load(y);
            assertTrue(s.requireModerator, lang);
            assertTrue(s.containers, lang);
            assertTrue(s.moddedItems, lang);
            assertEquals(java.util.Set.of("PLAYER", "CRAFTING", "CREATIVE"), s.allowedInventories, lang);
            assertTrue(Globs.any(s.denyItems, "ENDER_CHEST"), lang);
            assertTrue(Globs.any(s.denyItems, "SOMEMOD_TRAVELERS_BACKPACK"), lang);
            assertFalse(Globs.any(s.denyItems, "DIAMOND_CHESTPLATE"), lang);
            assertTrue(s.dropItems && s.pickupItems && s.pvp && s.spawnEggs, lang);
            assertFalse(s.probe, lang);
        }
    }
}
