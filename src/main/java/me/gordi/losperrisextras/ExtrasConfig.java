package me.gordi.losperrisextras;

import me.gordi.losperrisextras.module.evolution.EvolutionModule;
import me.gordi.losperrisextras.module.portal.PortalModule;
import me.gordi.mineapi.core.config.ConfigLayout;
import me.gordi.mineapi.core.config.ConfigMigrator;
import me.gordi.mineapi.core.config.ConfigService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Archivos de LosPerrisExtras: {@code config.yml} (solo la versión y una guía: los interruptores están en config.yml
 * del núcleo desde la 1.2) y {@code settings/<módulo>.yml}, que se crea al pedirlo un módulo activo. Las claves nuevas
 * del JAR se añaden sin tocar las del usuario. Addon files: config.yml (version only) and settings/&lt;module&gt;.yml.
 */
public final class ExtrasConfig {

    public static final String CONFIG = "config.yml";
    /** Lo deja el núcleo al migrar a v10: idioma e interruptores de los módulos que se mudaron. */
    public static final String IMPORT = "import.yml";
    /** 2 = sin interruptores (están en el núcleo). 2 = switches live in the core config. */
    public static final int VERSION = 2;
    private static final String DEFAULTS = "defaults/";
    /**
     * Listas del usuario en los ajustes de los módulos del addon (el núcleo no las conoce): no se rellenan con las
     * entradas de ejemplo del JAR. User-owned maps of the addon modules, never filled with the bundled examples.
     */
    private static final Map<String, List<String>> USER_MAPS = Map.of(
            EvolutionModule.ID, List.of("ranks"),
            PortalModule.ID, List.of("portals"));

    private final JavaPlugin plugin;
    private final Supplier<String> language;
    private final Map<String, YamlConfiguration> cache = new ConcurrentHashMap<>();
    /** Interruptores de config.yml v1 / import.yml que pasan al núcleo en este arranque. */
    private Map<String, Boolean> legacy = Map.of();
    private String templateLang;
    private boolean rewrite;

    /** @param language idioma de las plantillas (el de config.yml del núcleo) */
    public ExtrasConfig(JavaPlugin plugin, Supplier<String> language) {
        this.plugin = plugin;
        this.language = language;
    }

    private File file(String path) {
        return new File(plugin.getDataFolder(), path);
    }

    private String lang() {
        return ConfigService.templateLang(language.get());
    }

    /**
     * Lee los interruptores que tenía el addon (config.yml v1 y, tras migrar el núcleo a v10, import.yml) para que el
     * núcleo los copie a su config.yml. El archivo se rehace después, con {@link #finishMigration()}.
     */
    public void prepare() {
        File cfg = file(CONFIG);
        File imp = file(IMPORT);
        Map<String, Boolean> found = new LinkedHashMap<>();
        templateLang = lang();
        if (cfg.exists()) {
            YamlConfiguration y = load(cfg);
            // ilegible: no se toca (se avisó al leerlo) / unreadable: left as is
            rewrite = y != null && y.getInt("config-version", 1) < VERSION;
            if (rewrite) switches(y, found);
        } else {
            rewrite = true;
        }
        if (imp.exists()) {
            YamlConfiguration y = load(imp);
            if (y != null) {
                switches(y, found);
                if (y.isString("language")) templateLang = ConfigService.templateLang(y.getString("language"));
                rewrite = true;
            }
        }
        legacy = found;
        cache.clear();
    }

    private static void switches(YamlConfiguration y, Map<String, Boolean> into) {
        ConfigurationSection mods = y.getConfigurationSection("modules");
        if (mods == null) return;
        for (String id : mods.getKeys(false)) {
            if (ExtrasCatalog.INSTANCE.get(id) != null && mods.isBoolean(id)) into.put(id, mods.getBoolean(id));
        }
    }

    /** Valores para los interruptores que aún no estén en config.yml del núcleo. */
    public Map<String, Boolean> legacySwitches() {
        return legacy;
    }

    /**
     * El núcleo ya tiene los interruptores: config.yml pasa a v2 (anotando los valores que se movieron) y se borra
     * import.yml. Called once the core config holds the switches.
     */
    public void finishMigration() {
        if (!rewrite) return;
        String text = template(templateLang, CONFIG);
        if (text == null) return;
        if (!legacy.isEmpty()) {
            StringBuilder b = new StringBuilder(text).append("\n# Pasados a / moved to LosPerrisStatsAPI/config.yml:");
            legacy.forEach((id, on) -> b.append(' ').append(id).append('=').append(on));
            text = b.append('\n').toString();
        }
        write(file(CONFIG), text, CONFIG + " v" + VERSION + ": interruptores en LosPerrisStatsAPI/config.yml / switches moved to the core: " + legacy);
        try {
            Files.deleteIfExists(file(IMPORT).toPath());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "No se pudo borrar / could not delete " + IMPORT, e);
        }
        rewrite = false;
        legacy = Map.of();
    }

    /** /lpa reload: olvida los ajustes cacheados (se releen al pedirlos). */
    public void reload() {
        cache.clear();
    }

    public void forget(String id) {
        cache.remove(id);
    }

    /** Ajustes del módulo ({@code settings/<id>.yml}); solo los pide un módulo activo. */
    public YamlConfiguration module(String id) {
        return cache.computeIfAbsent(id, this::loadModule);
    }

    private YamlConfiguration loadModule(String id) {
        String path = ConfigLayout.SETTINGS_DIR + "/" + id + ".yml";
        String tplText = template(lang(), path);
        YamlConfiguration defaults = parse(tplText);
        if (tplText == null) return new YamlConfiguration();
        File f = file(path);
        if (!f.exists()) {
            write(f, tplText, "Creado / created " + path);
            return defaults;
        }
        String current;
        try {
            current = Files.readString(f.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo leer " + path + ": " + e.getMessage());
            return defaults;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(current);
        } catch (InvalidConfigurationException e) {
            plugin.getLogger().severe(path + ": formato inválido; se usan los valores por defecto hasta que se corrija. / invalid YAML, using defaults.");
            plugin.getLogger().severe("Detalle / detail: " + e.getMessage());
            return defaults;
        }
        List<String> added = USER_MAPS.containsKey(id) ? ConfigMigrator.mergeDefaults(yaml, defaults, USER_MAPS.get(id))
                : ConfigMigrator.mergeModule(id, yaml, defaults);
        if (!added.isEmpty()) {
            ConfigLayout.Doc tpl = ConfigLayout.parse(tplText);
            Set<String> tops = new LinkedHashSet<>();
            for (String k : added) tops.add(k.contains(".") ? k.substring(0, k.indexOf('.')) : k);
            String after = current;
            for (String top : tops) after = ConfigLayout.replaceTop(after, top, ConfigMigrator.topYaml(yaml, top), ConfigLayout.lead(tpl, top));
            write(f, after, path + ": claves nuevas / new keys: " + String.join(", ", added));
        }
        return yaml;
    }

    /**
     * Guarda en {@code settings/<id>.yml} solo los bloques de primer nivel indicados con los valores de {@code yaml}.
     * El resto del archivo (comentarios, orden, otras claves) queda tal cual. Saves only the given top-level blocks.
     *
     * @return true si se escribió
     */
    public boolean saveTops(String id, YamlConfiguration yaml, String... tops) {
        String path = ConfigLayout.SETTINGS_DIR + "/" + id + ".yml";
        File f = file(path);
        String tplText = template(lang(), path);
        ConfigLayout.Doc tpl = tplText == null ? null : ConfigLayout.parse(tplText);
        try {
            String text = f.exists() ? Files.readString(f.toPath(), StandardCharsets.UTF_8) : tplText;
            if (text == null) return false;
            for (String top : tops) {
                text = ConfigLayout.replaceTop(text, top, ConfigMigrator.topYaml(yaml, top),
                        tpl == null ? List.of() : ConfigLayout.lead(tpl, top));
            }
            ConfigService.writeAtomic(f, text);
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "No se pudo guardar / could not save " + path, e);
            return false;
        }
    }

    // ------------------------------------------------------------------ utilidades

    /** Plantilla del JAR con {{DOCS_URL}} resuelto (o null). */
    String template(String lang, String path) {
        String t = resource(DEFAULTS + lang + "/" + path);
        if (t == null) t = resource(DEFAULTS + "es/" + path);
        return ExtrasLinks.fill(t);
    }

    private String resource(String path) {
        try (InputStream in = plugin.getResource(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static YamlConfiguration parse(String text) {
        YamlConfiguration y = new YamlConfiguration();
        if (text == null) return y;
        try {
            y.loadFromString(text);
        } catch (InvalidConfigurationException ignored) {
        }
        return y;
    }

    private YamlConfiguration load(File f) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
            return y;
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().severe("No se pudo leer / could not read " + f.getName() + ": " + e.getMessage());
            return null;
        }
    }

    private void write(File f, String text, String log) {
        if (text == null) return;
        try {
            ConfigService.writeAtomic(f, text);
            plugin.getLogger().info(log);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "No se pudo escribir / could not write " + f.getName(), e);
        }
    }
}
