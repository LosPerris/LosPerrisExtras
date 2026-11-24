package me.gordi.losperrisextras.module.holograms;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.core.data.DataDir;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.storage.JsonFiles;
import me.gordi.mineapi.core.text.Text;
import me.gordi.losperrisextras.module.events.EventBoard;
import me.gordi.losperrisextras.module.events.EventsModule;
import me.gordi.mineapi.module.periods.PeriodKind;
import me.gordi.mineapi.module.periods.PeriodMath;
import me.gordi.mineapi.module.periods.PeriodsModule;
import me.gordi.losperrisextras.module.seasons.SeasonsModule;
import me.gordi.mineapi.module.stats.Leaderboards;
import me.gordi.mineapi.module.stats.StatType;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hologramas con tops (de siempre, semanal, mensual, temporada o evento) en puntos fijos.
 * Usa DecentHolograms o FancyHolograms si están instalados (dependencia suave, por reflexión).
 *
 * <p>Coste: sin plugin de hologramas o sin puntos, ninguno (no hay temporizador). Con puntos,
 * cada {@code holograms.update-interval} s se generan las líneas fuera del hilo principal desde
 * cachés en memoria y solo se tocan en el hilo principal los hologramas cuyo texto cambió.</p>
 */
public final class HologramsModule extends ExtrasModule {

    public static final String ID = "holograms";
    static final String FILE = DataDir.NAME + "/holograms.json";

    private HologramBackend backend;

    /** Activo sin DecentHolograms ni FancyHolograms: no puede mostrar nada. */
    @Override
    public String problem() {
        return isEnabled() && backend == null ? "no-holograms" : null;
    }
    private final Map<String, HologramSpot> spots = new ConcurrentHashMap<>();
    /** Últimas líneas enviadas por holograma (para no reenviar lo mismo). */
    private final Map<String, List<String>> shown = new ConcurrentHashMap<>();
    private StatsModule stats;
    private File file;
    private int defaultSize;
    private long intervalMs;
    private boolean timer;

    public HologramsModule(LosPerrisExtras plugin) {
        super(plugin, ID, StatsModule.ID);
    }

    @Override
    protected void onEnable() {
        stats = plugin.api().stats();
        file = new File(plugin.getDataFolder(), FILE);
        defaultSize = HologramSpot.clampSize(config().getInt("default-size", 10));
        intervalMs = Math.max(2L, Durations.seconds(config(), 10L, 1, "update-interval")) * 1000L;
        backend = detect(config().getString("provider", "auto"));
        command(SubCommand.of("holo").aliases("holograma", "hologram", "holograms").permission(ExtrasPerms.HOLOGRAMS_ADMIN)
                .executes(this::onCommand)
                .completes((s, a) -> {
                    if (a.length == 1) return List.of("create", "remove", "move", "list", "refresh");
                    if (a.length == 2 && !"create".equalsIgnoreCase(a[0]) && !"list".equalsIgnoreCase(a[0])) return new ArrayList<>(spots.keySet());
                    if (a.length == 3 && "create".equalsIgnoreCase(a[0])) {
                        List<String> out = new ArrayList<>();
                        for (StatType t : StatType.ALL) out.add(t.board);
                        out.add("event");
                        return out;
                    }
                    if (a.length == 4 && "create".equalsIgnoreCase(a[0])) return List.of("alltime", "weekly", "monthly", "season");
                    return List.of();
                }).build());
        load();
        if (backend == null) {
            if (!spots.isEmpty()) log().info("Hologramas: no hay DecentHolograms ni FancyHolograms; " + spots.size() + " puntos en espera.");
            return;
        }
        log().info("Hologramas: usando " + backend.name() + " (" + spots.size() + " puntos).");
        // al tick siguiente: los mundos y el otro plugin ya están listos
        scheduler().later(20L, () -> {
            if (!isEnabled()) return;
            for (HologramSpot s : spots.values()) spawn(s);
            ensureTimer();
        });
    }

    @Override
    protected void onDisable() {
        if (backend != null) {
            for (HologramSpot s : spots.values()) {
                try {
                    backend.remove(s.backendName());
                } catch (RuntimeException e) {
                    // el otro plugin puede estar apagándose ya
                }
            }
        }
        spots.clear();
        shown.clear();
        backend = null;
        timer = false;
    }

    private HologramBackend detect(String provider) {
        String p = provider == null ? "auto" : provider.toLowerCase(Locale.ROOT);
        if (p.equals("none") || p.equals("off")) return null;
        boolean dh = Bukkit.getPluginManager().isPluginEnabled("DecentHolograms");
        boolean fh = Bukkit.getPluginManager().isPluginEnabled("FancyHolograms");
        try {
            if ((p.equals("auto") || p.startsWith("decent")) && dh) return new DecentBackend();
            if ((p.equals("auto") || p.startsWith("fancy")) && fh) return new FancyBackend();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            log().warning("Hologramas: versión del plugin de hologramas no compatible: " + e);
        }
        return null;
    }

    /** El temporizador solo existe si hay al menos un holograma. */
    private void ensureTimer() {
        if (timer || backend == null || spots.isEmpty()) return;
        timer = true;
        asyncTimer("update", intervalMs, intervalMs, this::refreshAll);
    }

    // ------------------------------------------------------------------ contenido

    private void refreshAll() {
        for (HologramSpot s : spots.values()) {
            List<String> lines = lines(s);
            if (lines.equals(shown.get(s.id()))) continue;
            shown.put(s.id(), lines);
            scheduler().sync(() -> {
                HologramBackend b = backend;
                if (b == null || !spots.containsKey(s.id())) return;
                try {
                    b.update(s.backendName(), lines);
                } catch (RuntimeException e) {
                    log().warning("Hologramas: " + e.getMessage());
                }
            });
        }
    }

    /** Líneas del holograma en el idioma por defecto (seguro fuera del hilo principal). */
    List<String> lines(HologramSpot s) {
        String lang = i18n().defaultLanguage();
        StatType t = StatType.parse(s.stat());
        List<HologramLines.Entry> rows = new ArrayList<>();
        String title;
        if (s.source() == HologramSpot.Source.EVENT) {
            EventsModule em = plugin.modules().get(EventsModule.class);
            EventsModule.Live live = em == null ? null : em.live();
            if (live == null) {
                return List.of(i18n().tr(lang, "holograms.header", "title", i18n().tr(lang, "holograms.sources.event")),
                        i18n().tr(lang, "holograms.no-event"));
            }
            title = live.name();
            for (EventBoard.Row r : live.ranking()) {
                if (rows.size() >= s.size()) break;
                rows.add(new HologramLines.Entry(r.name(), live.stat().format(r.score())));
            }
        } else {
            if (t == null) return List.of("&cstat?: " + s.stat());
            String statName = i18n().tr(lang, "stats.names." + t.key);
            title = i18n().tr(lang, "holograms.title", "stat", statName, "source", i18n().tr(lang, "holograms.sources." + s.source().id));
            switch (s.source()) {
                case ALLTIME -> {
                    for (Leaderboards.Entry e : stats.leaderboards().top(t)) {
                        if (rows.size() >= s.size()) break;
                        rows.add(new HologramLines.Entry(e.name, e.formatted(t)));
                    }
                }
                case WEEKLY, MONTHLY -> {
                    PeriodsModule pm = plugin.core().modules().get(PeriodsModule.class);
                    if (pm != null) add(rows, pm.top(s.source() == HologramSpot.Source.WEEKLY ? PeriodKind.WEEKLY : PeriodKind.MONTHLY, t), t, s.size());
                }
                case SEASON -> {
                    SeasonsModule sm = plugin.modules().get(SeasonsModule.class);
                    if (sm != null) add(rows, sm.top(t), t, s.size());
                }
                default -> { }
            }
        }
        return HologramLines.build(i18n().tr(lang, "holograms.header"), title, i18n().tr(lang, "holograms.line"),
                i18n().tr(lang, "holograms.empty"), i18n().tr(lang, "holograms.footer"), rows, s.size());
    }

    private static void add(List<HologramLines.Entry> rows, List<PeriodMath.Row> top, StatType t, int size) {
        for (PeriodMath.Row r : top) {
            if (rows.size() >= size) break;
            rows.add(new HologramLines.Entry(r.name(), t.format(r.value())));
        }
    }

    private boolean spawn(HologramSpot s) {
        Location loc = location(s);
        if (loc == null) {
            log().warning("Hologramas: el mundo '" + s.world() + "' de '" + s.id() + "' no existe; se omite.");
            return false;
        }
        List<String> lines = lines(s);
        try {
            backend.create(s.backendName(), loc, lines);
            shown.put(s.id(), lines);
            return true;
        } catch (RuntimeException e) {
            log().warning("Hologramas: no se pudo crear '" + s.id() + "': " + e.getMessage());
            return false;
        }
    }

    private static Location location(HologramSpot s) {
        World w = Bukkit.getWorld(s.world());
        return w == null ? null : new Location(w, s.x(), s.y(), s.z());
    }

    // ------------------------------------------------------------------ comando

    private void onCommand(CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "list" : args[0].toLowerCase(Locale.ROOT);
        if (backend == null && !sub.equals("list") && !sub.equals("remove")) {
            i18n().send(sender, "holograms.no-backend");
            return;
        }
        switch (sub) {
            case "create", "crear" -> create(sender, args);
            case "remove", "delete", "borrar" -> {
                HologramSpot s = args.length < 2 ? null : spots.remove(args[1].toLowerCase(Locale.ROOT));
                if (s == null) {
                    i18n().send(sender, "holograms.unknown", "value", args.length < 2 ? "?" : args[1]);
                    return;
                }
                if (backend != null) backend.remove(s.backendName());
                shown.remove(s.id());
                save();
                i18n().send(sender, "holograms.removed", "value", s.id());
            }
            case "move", "mover" -> {
                if (!(sender instanceof Player p)) {
                    i18n().send(sender, "general.players-only");
                    return;
                }
                HologramSpot s = args.length < 2 ? null : spots.get(args[1].toLowerCase(Locale.ROOT));
                if (s == null) {
                    i18n().send(sender, "holograms.unknown", "value", args.length < 2 ? "?" : args[1]);
                    return;
                }
                Location l = p.getLocation().add(0, 2.5, 0);
                HologramSpot moved = s.at(l.getWorld().getName(), round(l.getX()), round(l.getY()), round(l.getZ()));
                spots.put(s.id(), moved);
                backend.move(s.backendName(), location(moved));
                save();
                i18n().send(sender, "holograms.moved", "value", s.id());
            }
            case "refresh", "actualizar" -> {
                shown.clear();
                scheduler().async(this::refreshAll);
                i18n().send(sender, "holograms.refreshed", "number", spots.size());
            }
            default -> list(sender);
        }
    }

    /** create <id> <stat|event> [alltime|weekly|monthly|season] [tamaño] — en la posición del jugador. */
    private void create(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) {
            i18n().send(sender, "general.players-only");
            return;
        }
        if (args.length < 3) {
            i18n().send(sender, "general.usage", "usage", i18n().tr(sender, "commands.holo.usage"));
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        if (!HologramSpot.validId(id)) {
            i18n().send(sender, "holograms.bad-id");
            return;
        }
        if (spots.containsKey(id)) {
            i18n().send(sender, "holograms.exists", "value", id);
            return;
        }
        HologramSpot.Source source;
        String stat;
        int sizeArg;
        if (HologramSpot.Source.parse(args[2]) == HologramSpot.Source.EVENT) {
            source = HologramSpot.Source.EVENT;
            stat = "";
            sizeArg = 3;
        } else {
            StatType t = StatType.parse(args[2]);
            if (t == null) {
                i18n().send(sender, "holograms.bad-stat", "value", args[2]);
                return;
            }
            stat = t.key;
            source = args.length >= 4 && HologramSpot.Source.parse(args[3]) != null ? HologramSpot.Source.parse(args[3]) : HologramSpot.Source.ALLTIME;
            sizeArg = args.length >= 4 && HologramSpot.Source.parse(args[3]) != null ? 4 : 3;
        }
        int size = defaultSize;
        if (args.length > sizeArg) {
            try {
                size = HologramSpot.clampSize(Integer.parseInt(args[sizeArg]));
            } catch (NumberFormatException e) {
                i18n().send(sender, "general.usage", "usage", i18n().tr(sender, "commands.holo.usage"));
                return;
            }
        }
        Location l = p.getLocation().add(0, 2.5, 0);
        HologramSpot s = new HologramSpot(id, source, stat, size, l.getWorld().getName(), round(l.getX()), round(l.getY()), round(l.getZ()));
        spots.put(id, s);
        if (!spawn(s)) {
            spots.remove(id);
            i18n().send(sender, "holograms.failed");
            return;
        }
        save();
        ensureTimer();
        i18n().send(sender, "holograms.created", "value", id);
    }

    private void list(CommandSender sender) {
        String lang = i18n().locale(sender);
        sender.sendMessage(Text.color(i18n().tr(lang, "holograms.list-header", "number", spots.size(),
                "value", backend == null ? "-" : backend.name())));
        for (HologramSpot s : spots.values()) {
            String what = s.source() == HologramSpot.Source.EVENT ? i18n().tr(lang, "holograms.sources.event")
                    : s.stat() + " (" + i18n().tr(lang, "holograms.sources." + s.source().id) + ")";
            sender.sendMessage(Text.color(i18n().tr(lang, "holograms.list-line", "value", s.id(), "stat", what,
                    "world", s.world(), "x", (int) s.x(), "y", (int) s.y(), "z", (int) s.z())));
        }
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // ------------------------------------------------------------------ archivo

    private void load() {
        spots.clear();
        JsonObject root = JsonFiles.read(file);
        if (root == null || !root.has("holograms") || !root.get("holograms").isJsonArray()) return;
        for (JsonElement e : root.getAsJsonArray("holograms")) {
            try {
                JsonObject o = e.getAsJsonObject();
                HologramSpot.Source src = HologramSpot.Source.parse(o.get("source").getAsString());
                String id = o.get("id").getAsString();
                if (src == null || !HologramSpot.validId(id)) continue;
                spots.put(id, new HologramSpot(id, src, o.has("stat") ? o.get("stat").getAsString() : "",
                        HologramSpot.clampSize(o.has("size") ? o.get("size").getAsInt() : defaultSize),
                        o.get("world").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble()));
            } catch (RuntimeException ex) {
                log().warning("holograms.json: entrada inválida omitida");
            }
        }
    }

    private void save() {
        JsonArray arr = new JsonArray();
        for (HologramSpot s : spots.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", s.id());
            o.addProperty("source", s.source().id);
            o.addProperty("stat", s.stat());
            o.addProperty("size", s.size());
            o.addProperty("world", s.world());
            o.addProperty("x", s.x());
            o.addProperty("y", s.y());
            o.addProperty("z", s.z());
            arr.add(o);
        }
        JsonObject root = new JsonObject();
        root.add("holograms", arr);
        try {
            JsonFiles.write(file, root, true);
        } catch (IOException e) {
            log().warning("Hologramas: no se pudo guardar: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ API

    /** Plugin de hologramas en uso o null. */
    public String backendName() {
        return backend == null ? null : backend.name();
    }

    public int count() {
        return spots.size();
    }
}
