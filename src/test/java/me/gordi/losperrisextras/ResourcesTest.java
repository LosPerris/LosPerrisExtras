package me.gordi.losperrisextras;

import me.gordi.mineapi.core.command.HelpCatalog;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plantillas y traducciones completas en los dos idiomas. Templates and lang files are complete. */
class ResourcesTest {

    private static YamlConfiguration yaml(String path) throws Exception {
        try (InputStream in = ResourcesTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "falta " + path);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private static Set<String> leaves(YamlConfiguration y) {
        Set<String> out = new TreeSet<>();
        for (String k : y.getKeys(true)) if (!y.isConfigurationSection(k)) out.add(k);
        return out;
    }

    @Test
    void langFilesHaveSameKeys() throws Exception {
        assertEquals(leaves(yaml("lang/es.yml")), leaves(yaml("lang/en.yml")));
    }

    @Test
    void everyModuleHasSettingsAndTexts() throws Exception {
        for (String lang : new String[]{"es", "en"}) {
            YamlConfiguration texts = yaml("lang/" + lang + ".yml");
            for (String id : ExtrasCatalog.ids()) {
                YamlConfiguration settings = yaml("defaults/" + lang + "/settings/" + id + ".yml");
                assertEquals(leaves(yaml("defaults/es/settings/" + id + ".yml")), leaves(settings), lang + ": " + id);
                assertTrue(texts.isString("module-info." + id + ".name"), lang + ": module-info." + id + ".name");
                assertTrue(texts.isString("module-info." + id + ".desc"), lang + ": module-info." + id + ".desc");
            }
            for (String c : ExtrasCatalog.INSTANCE.categories()) assertTrue(texts.isString("module-info.category." + c), lang + ": " + c);
            for (HelpCatalog.Entry e : ExtrasCatalog.INSTANCE.help()) {
                for (String k : new String[]{"usage", "desc", "info"}) assertTrue(texts.isString("help.cmd." + e.key() + "." + k), lang + ": " + e.key());
                assertTrue(e.suggest().startsWith("/lpa "), e.suggest());
            }
        }
    }

    @Test
    void switchesLiveInTheCoreConfig() throws Exception {
        for (String lang : new String[]{"es", "en"}) {
            YamlConfiguration config = yaml("defaults/" + lang + "/config.yml");
            assertEquals(ExtrasConfig.VERSION, config.getInt("config-version"), lang);
            assertFalse(config.contains("modules"), lang + ": los interruptores están en el núcleo");
        }
    }

    @Test
    void needsCore15OrNewer() {
        for (String v : new String[]{"1.5", "1.5.1", "1.6", "1.10-SNAPSHOT", "2.0"}) assertTrue(LosPerrisExtras.supports(v), v);
        for (String v : new String[]{"1.4", "1.4.9", "0.9", "", "dev", null}) assertFalse(LosPerrisExtras.supports(v), v);
    }
}
