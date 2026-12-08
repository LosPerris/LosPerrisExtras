package me.gordi.losperrisextras;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Páginas docs/{lang}/modules/<id>.md en ES y EN con qué sí / qué no, permisos y usages de help. */
class ModuleDocsTest {

    @Test
    void everyExtrasModuleHasDetailedPagesInBothLanguages() throws IOException {
        for (String lang : new String[]{"es", "en"}) {
            YamlConfiguration l = YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + lang + ".yml"));
            boolean es = "es".equals(lang);
            String can = es ? "## Qué sí hace" : "## What it does";
            String cannot = es ? "## Qué no hace" : "## What it does not";
            Path guide = Path.of(es ? "docs/es/GUIA.md" : "docs/en/GUIDE.md");
            String guideText = Files.readString(guide, StandardCharsets.UTF_8);
            for (var mod : ExtrasCatalog.INSTANCE.all()) {
                Path page = Path.of("docs/" + lang + "/modules/" + mod.id() + ".md");
                assertTrue(Files.isRegularFile(page), "falta " + page);
                String text = Files.readString(page, StandardCharsets.UTF_8);
                assertTrue(text.contains("<a id=\"" + mod.id() + "\"></a>"), page + ": ancla");
                assertTrue(text.contains("(`" + mod.id() + "`)"), page + ": id");
                assertTrue(text.contains("`modules." + mod.id() + ": true`"), page + ": activar");
                assertTrue(text.contains("`" + mod.where() + "`") || text.contains("`settings/" + mod.id() + ".yml`"),
                        page + ": ajustes");
                assertTrue(text.contains(can), page + ": " + can);
                assertTrue(text.contains(cannot), page + ": " + cannot);
                for (String p : mod.permissions()) {
                    assertTrue(text.contains("`" + p + "`"), page + ": permiso " + p);
                }
                assertTrue(guideText.contains("modules/" + mod.id() + ".md"), guide + ": enlace " + mod.id());
            }
            for (var e : ExtrasCatalog.INSTANCE.help()) {
                Path page = Path.of("docs/" + lang + "/modules/" + e.module() + ".md");
                String text = Files.readString(page, StandardCharsets.UTF_8);
                String usage = l.getString("help.cmd." + e.key() + ".usage");
                assertNotNull(usage, lang + " help.cmd." + e.key() + ".usage");
                assertTrue(text.contains("`" + usage + "`"), page + ": falta " + usage);
                if (e.permission() != null) {
                    assertTrue(guideText.contains("| `" + e.permission() + "` |"),
                            guide + ": falta permiso " + e.permission());
                }
            }
        }
    }

    @Test
    void modulePagesArePairedAcrossLanguages() throws IOException {
        Set<String> es = files("docs/es/modules");
        Set<String> en = files("docs/en/modules");
        assertEquals(es, en, "modules/ ES y EN deben tener los mismos archivos");
        assertFalse(es.isEmpty());
    }

    private static Set<String> files(String dir) throws IOException {
        try (var stream = Files.list(Path.of(dir))) {
            return stream.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".md"))
                    .collect(Collectors.toCollection(HashSet::new));
        }
    }
}
