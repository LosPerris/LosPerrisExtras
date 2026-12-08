package me.gordi.losperrisextras;

import me.gordi.losperrisextras.module.evolution.EvolutionModule;
import me.gordi.losperrisextras.module.quests.QuestsModule;
import me.gordi.losperrisextras.module.streaks.StreaksModule;
import me.gordi.losperrisextras.module.titles.TitlesModule;
import me.gordi.losperrisextras.module.usagelimits.UsageLimitsModule;
import me.gordi.mineapi.MineAPI;
import me.gordi.mineapi.api.LosPerrisApi;
import me.gordi.mineapi.core.command.CommandRouter;
import me.gordi.mineapi.core.config.ConfigMigrator;
import me.gordi.mineapi.core.config.DependencyWarnings;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.event.CoreReloadedEvent;
import me.gordi.mineapi.core.event.EventBus;
import me.gordi.mineapi.core.i18n.I18n;
import me.gordi.mineapi.core.module.ModuleHost;
import me.gordi.mineapi.core.module.ModuleManager;
import me.gordi.mineapi.core.module.Perms;
import me.gordi.mineapi.core.placeholder.Placeholders;
import me.gordi.mineapi.core.reward.Rewards;
import me.gordi.mineapi.core.scheduler.TaskScheduler;
import me.gordi.mineapi.core.text.VariableContext;
import me.gordi.mineapi.core.text.Variables;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

/**
 * LosPerrisExtras: módulos opcionales sobre LosPerrisStatsAPI (misiones, evolución, títulos, rachas, tiempo de juego,
 * temporadas, eventos, hologramas, moderación y alertas). Desde la 1.2 sus módulos son parte del núcleo: se usan
 * con /lpa (y /lpx como alias), se ven en /lpa modules y el dashboard y sus interruptores están en config.yml del
 * núcleo ({@link ExtrasAddon}). Optional modules on top of LosPerrisStatsAPI, integrated into /lpa.
 */
public final class LosPerrisExtras extends JavaPlugin implements ModuleHost {

    /** Versión mínima del núcleo: la que tiene comandos y módulos para addons. Minimum core version. */
    static final String CORE_REQUIRED = "1.6";

    /**
     * Placeholders de lang propios del addon (status de rachas/tiempo/alertas). El núcleo solo conoce los suyos;
     * sin esta lista el arranque avisa «variable desconocida» aunque el mensaje funcione.
     */
    static final Set<String> EXTRA_LANG_VARS = Set.of(
            "best", "next", "tps", "memory", "db",
            "action", "remaining", "limit", "used", "time", "reset-time");

    /** Clave de lang → palabra que debe contener su texto actual (si no, el archivo es de una versión anterior). */
    static final java.util.Map<String, String> HELP_MARKERS = java.util.Map.of(
            "portal.usage", "overworld-nether",
            "help.cmd.portal.usage", "overworld-nether",
            "help.cmd.portal.info", "overworld-nether",
            "calendar.usage", "sync",
            "help.cmd.calendar.usage", "sync");

    /** Avisos de ajustes que piden un módulo apagado (mismo formato que los del núcleo). */
    static final List<DependencyWarnings.Rule> RULES = List.of(
            new DependencyWarnings.Rule("seasons", "announce.discord", "discord-webhook", true),
            new DependencyWarnings.Rule("events", "announce.discord", "discord-webhook", true),
            new DependencyWarnings.Rule("alerts", "notify.discord", "discord-webhook", true),
            new DependencyWarnings.Rule("moderation", "discord", "discord-webhook", false),
            new DependencyWarnings.Rule("playtime", "exclude-afk", "afk", true));

    /** Claves que estos módulos guardan en el JSON del jugador y la web no debe mostrar en bruto. */
    private static final String[] DATA_KEYS = {
            QuestsModule.DATA_KEY, EvolutionModule.DATA_KEY, StreaksModule.LAST_DAY, TitlesModule.OWNED_KEY, TitlesModule.ACTIVE_KEY,
            UsageLimitsModule.DATA_KEY};

    private MineAPI core;
    private LosPerrisApi api;
    private ExtrasConfig configs;
    private I18n i18n;
    private TaskScheduler scheduler;

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();
        api = LosPerrisApi.get();
        if (api == null || api.core() == null || api.modules() == null) {
            getLogger().severe("LosPerrisStatsAPI no está activo: LosPerrisExtras se desactiva. / The core is not running.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        String coreVersion = api.core().getDescription().getVersion();
        if (!supports(coreVersion)) {
            getLogger().severe("LosPerrisExtras " + getDescription().getVersion() + " necesita LosPerrisStatsAPI " + CORE_REQUIRED
                    + " o superior (instalado: " + coreVersion + "). Actualice el núcleo; el addon se desactiva. / Needs core "
                    + CORE_REQUIRED + "+ (installed: " + coreVersion + "); update it.");
            api = null;
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        core = api.core();
        configs = new ExtrasConfig(this, () -> core.settings().getString("language", "es"));
        configs.prepare();
        i18n = new I18n(this, new LangSource(), core.i18n(),
                v -> Variables.isKnown(VariableContext.LANG, v) || EXTRA_LANG_VARS.contains(v));
        i18n.load();
        scheduler = new TaskScheduler(this);

        linkPermissions();
        api.web().hideDataKeys(this, DATA_KEYS);
        ExtrasCommands.linkAlias(this);
        // tras /lpa reload (el núcleo ya recargó estos módulos) se repiten los avisos de ajustes
        core.events().subscribe(this, CoreReloadedEvent.class, e -> {
            if (e.ok()) warnDependencies();
        });
        ExtrasAddon.register(this);
        warnDependencies();
        getLogger().info("LosPerrisExtras listo en " + (System.currentTimeMillis() - start) + " ms.");
    }

    @Override
    public void onDisable() {
        if (core != null) core.events().unsubscribeAll(this);
        // apaga y retira sus módulos, sus textos y sus comandos de /lpa
        if (api != null) api.unregisterAll(this);
        if (scheduler != null) scheduler.shutdown();
    }

    /** true si la versión del núcleo es {@link #CORE_REQUIRED} o superior ("1.5", "1.5.2", "1.10-SNAPSHOT"...). */
    static boolean supports(String version) {
        String[] need = CORE_REQUIRED.split("\\.");
        String[] have = version == null ? new String[0] : version.split("[.-]");
        for (int i = 0; i < need.length; i++) {
            int n = Integer.parseInt(need[i]);
            int h;
            try {
                h = i < have.length ? Integer.parseInt(have[i]) : 0;
            } catch (NumberFormatException e) {
                return false;
            }
            if (h != n) return h > n;
        }
        return true;
    }

    /** Los permisos del addon cuelgan de losperris.admin (quien es admin del núcleo también lo es aquí). */
    private void linkPermissions() {
        var pm = getServer().getPluginManager();
        Permission parent = pm.getPermission(Perms.ADMIN);
        if (parent == null) return;
        parent.getChildren().put(ExtrasPerms.ADMIN, true);
        parent.recalculatePermissibles();
    }

    private void warnDependencies() {
        ModuleManager mm = core.modules();
        for (String w : DependencyWarnings.check(RULES, mm::isEnabled, id -> mm.isEnabled(id) ? configs.module(id) : null)) {
            getLogger().warning(w);
        }
    }

    // ------------------------------------------------------------------ ModuleHost

    @Override public JavaPlugin bukkit() { return this; }
    @Override public TaskScheduler scheduler() { return scheduler; }
    /** El bus del núcleo: los módulos escuchan los mismos eventos que los del núcleo. */
    @Override public EventBus events() { return core.events(); }
    /** Los subcomandos van a /lpa (el router del núcleo); los textos salen también de los idiomas del addon. */
    @Override public CommandRouter commands() { return core.commands(); }
    /** Los placeholders van al registro del núcleo (scoreboard y PlaceholderAPI los ven). */
    @Override public Placeholders placeholders() { return core.placeholders(); }
    @Override public I18n i18n() { return i18n; }
    @Override public FileConfiguration moduleConfig(String id) { return configs.module(id); }
    @Override public ConfigurationSection settings() { return core.settings(); }
    @Override public LosPerrisApi api() { return api; }

    // ------------------------------------------------------------------ acceso

    public MineAPI core() { return core; }
    public ExtrasConfig configs() { return configs; }
    /** Los módulos del núcleo, donde también están los del addon. Core modules, the addon's included. */
    public ModuleManager modules() { return core.modules(); }
    public PlayerDataService data() { return core.data(); }
    public Rewards rewards() { return core.rewards(); }

    /** lang/&lt;código&gt;.yml del addon: se copia del JAR si falta y se le añaden las claves nuevas. */
    private final class LangSource implements I18n.Source {
        @Override
        public YamlConfiguration load(String path) {
            File file = new File(getDataFolder(), path);
            if (!file.exists()) {
                if (getResource(path) != null) saveResource(path, false);
                return YamlConfiguration.loadConfiguration(file);
            }
            YamlConfiguration yaml = new YamlConfiguration();
            try {
                yaml.load(file);
            } catch (IOException | InvalidConfigurationException e) {
                getLogger().severe(path + ": no se pudo leer, se usa el del JAR / unreadable, using the bundled one: " + e.getMessage());
                return resource(path);
            }
            YamlConfiguration defaults = resource(path);
            List<String> added = ConfigMigrator.mergeDefaults(yaml, defaults, List.of());
            List<String> refreshed = refreshHelp(yaml, defaults);
            if (!added.isEmpty() || !refreshed.isEmpty()) {
                try {
                    yaml.save(file);
                    if (!added.isEmpty()) getLogger().info(path + ": claves nuevas añadidas / new keys: " + String.join(", ", added));
                    if (!refreshed.isEmpty()) getLogger().info(path + ": textos de ayuda actualizados a los comandos actuales / help texts refreshed: " + String.join(", ", refreshed));
                } catch (IOException e) {
                    getLogger().warning("No se pudo guardar " + path + ": " + e.getMessage());
                }
            }
            return yaml;
        }

        /**
         * Los textos de uso/ayuda de portal y calendar deben listar los comandos reales. Si el archivo del servidor
         * trae una versión anterior (sin la palabra que identifica la actual), se repone el texto del JAR.
         */
        private List<String> refreshHelp(YamlConfiguration yaml, YamlConfiguration defaults) {
            List<String> done = new java.util.ArrayList<>();
            for (var e : HELP_MARKERS.entrySet()) {
                String key = e.getKey();
                if (!yaml.isString(key) || !defaults.isString(key)) continue;
                if (!yaml.getString(key).contains(e.getValue())) {
                    yaml.set(key, defaults.getString(key));
                    done.add(key);
                }
            }
            return done;
        }

        @Override
        public YamlConfiguration resource(String path) {
            try (InputStream in = getResource(path)) {
                if (in == null) return new YamlConfiguration();
                return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                return new YamlConfiguration();
            }
        }
    }
}
