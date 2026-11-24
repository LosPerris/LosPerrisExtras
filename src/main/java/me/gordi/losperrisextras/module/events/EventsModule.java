package me.gordi.losperrisextras.module.events;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.data.DataDir;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.storage.JsonFiles;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.module.stats.StatType;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Eventos temporales: "más bloques rotos en 1 hora". Un admin lo lanza con {@code /lpa event start}
 * o desde la web; hay tabla en vivo (web, scoreboard y bossbar), fin automático con premios por
 * puesto y anuncio (juego + Discord).
 *
 * <p>Coste: sin evento activo, ninguno (no hay temporizador). Con evento, cada
 * {@code events.update-interval} s se lee el valor en vivo de la estadística de cada conectado
 * (O(conectados)). El estado se guarda en {@code data/events/active.json}: un reinicio no
 * pierde el evento; si terminó con el servidor apagado, se cierra al arrancar.</p>
 */
public final class EventsModule extends ExtrasModule implements Listener {

    public static final String ID = "events";
    static final String FOLDER = DataDir.NAME + "/events";
    private static final Pattern POSITION = Pattern.compile("(\\d{1,3})_(name|value)");

    /** Evento en curso. Solo se modifica en el hilo principal; la web lee campos inmutables. */
    private static final class Active {
        String id;
        String name;
        StatType stat;
        long start;
        long end;
        String preset;
        String by;
        Map<Integer, List<String>> rewards;
        EventBoard board;
    }

    private volatile Active current;
    private BukkitTask task;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private Map<String, EventPreset> presets = Map.of();
    private Map<Integer, List<String>> defaultRewards = Map.of();
    private StatsModule stats;
    private File dir;
    private long intervalTicks;
    private boolean bossbar;
    private BarColor barColor;
    private long maxDuration;
    private int keepHistory;
    private int announceTop;
    private boolean announceInGame;
    private boolean announceDiscord;
    private long lastSave;

    public EventsModule(LosPerrisExtras plugin) {
        super(plugin, ID, StatsModule.ID);
    }

    @Override
    protected void onEnable() {
        stats = plugin.api().stats();
        dir = new File(plugin.getDataFolder(), FOLDER);
        intervalTicks = Math.max(1, config().getInt("update-interval", 5)) * 20L;
        bossbar = config().getBoolean("bossbar", true);
        try {
            barColor = BarColor.valueOf(config().getString("bossbar-color", "YELLOW").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            log().warning("settings/events.yml → bossbar-color inválido; se usa YELLOW");
            barColor = BarColor.YELLOW;
        }
        try {
            maxDuration = Durations.parse(config().getString("max-duration", "7d"));
        } catch (IllegalArgumentException e) {
            maxDuration = 7 * 86_400_000L;
        }
        keepHistory = Math.max(1, Math.min(500, config().getInt("history-keep", 20)));
        announceTop = Math.max(1, Math.min(10, config().getInt("announce.top", 3)));
        announceInGame = config().getBoolean("announce.in-game", true);
        announceDiscord = config().getBoolean("announce.discord", true);
        defaultRewards = EventPreset.rewards(config().getConfigurationSection("rewards"));
        Map<String, EventPreset> map = new LinkedHashMap<>();
        ConfigurationSection ps = config().getConfigurationSection("presets");
        if (ps != null) {
            for (String id : ps.getKeys(false)) {
                EventPreset p = EventPreset.parse(id, ps.getConfigurationSection(id), log()::warning);
                if (p != null) map.put(p.id(), p);
            }
        }
        presets = Map.copyOf(map);

        listen(this);
        command(SubCommand.of("event").aliases("evento", "events")
                .executes(this::onCommand)
                .completes((s, a) -> {
                    boolean admin = s.hasPermission(ExtrasPerms.EVENTS_ADMIN);
                    if (a.length == 1) return admin ? List.of("start", "stop", "cancel", "list") : List.of("list");
                    if (a.length == 2 && admin && "start".equalsIgnoreCase(a[0])) {
                        List<String> out = new ArrayList<>(presets.keySet());
                        for (StatType t : StatType.ALL) out.add(t.token);
                        return out;
                    }
                    if (a.length == 3 && admin && "start".equalsIgnoreCase(a[0])) return List.of("30m", "1h", "2h", "1d");
                    return List.of();
                }).build());
        placeholder("event_", (p, token) -> resolve(p, token.substring(6)));
        resume();
        EventsHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        Active a = current;
        if (a != null) save(a);
        clearBars();
        task = null;
        current = null;
    }

    // ------------------------------------------------------------------ ciclo de vida

    /** Resultado de {@link #start}. */
    public enum StartResult { OK, RUNNING, BAD_STAT, BAD_DURATION }

    /**
     * Empieza un evento (hilo principal).
     * @param what  estadística o id de preset
     * @param duration  "1h", "30m"... (null = la del preset)
     */
    public StartResult start(String what, String duration, String name, String by) {
        if (current != null) return StartResult.RUNNING;
        EventPreset preset = what == null ? null : presets.get(what.toLowerCase(Locale.ROOT));
        StatType stat = preset != null ? preset.stat() : StatType.parse(what);
        if (stat == null) return StartResult.BAD_STAT;
        long ms;
        try {
            ms = duration == null || duration.isBlank() ? (preset == null ? 0 : preset.duration()) : Durations.parse(duration);
        } catch (IllegalArgumentException e) {
            return StartResult.BAD_DURATION;
        }
        if (ms <= 0 || ms > maxDuration) return StartResult.BAD_DURATION;
        Active a = new Active();
        a.start = System.currentTimeMillis();
        a.id = Long.toString(a.start, 36);
        a.end = a.start + ms;
        a.stat = stat;
        a.preset = preset == null ? null : preset.id();
        String lang = i18n().defaultLanguage();
        a.name = name != null && !name.isBlank() ? name
                : preset != null ? preset.name(lang, lang)
                : i18n().tr(lang, "events.default-name", "stat", i18n().tr(lang, "stats.names." + stat.key));
        a.by = by == null ? "?" : by;
        a.rewards = preset != null && !preset.rewards().isEmpty() ? preset.rewards() : defaultRewards;
        a.board = new EventBoard();
        for (Player p : Bukkit.getOnlinePlayers()) a.board.update(p.getUniqueId(), p.getName(), stats.current(p, stat));
        current = a;
        save(a);
        run(a);
        for (Player p : Bukkit.getOnlinePlayers()) {
            String l = i18n().locale(p);
            p.sendMessage(Text.color(i18n().tr(l, "events.started", "event", a.name,
                    "stat", i18n().tr(l, "stats.names." + stat.key), "time", Durations.format(ms))));
        }
        log().info("Evento '" + Text.strip(Text.color(a.name)) + "' (" + stat.key + ", " + Durations.format(ms) + ") iniciado por " + a.by);
        if (announceDiscord) {
            var discord = plugin.api().discord();
            if (discord.available()) {
                discord.notice(Text.strip(Text.color(i18n().tr(lang, "events.discord.started-title", "event", a.name))),
                        Text.strip(Text.color(i18n().tr(lang, "events.discord.started-body",
                                "stat", i18n().tr(lang, "stats.names." + stat.key), "time", Durations.format(ms)))), null);
            }
        }
        return StartResult.OK;
    }

    /** Termina el evento en curso. {@code cancel}: sin premios ni anuncio de ganadores. */
    public boolean stop(boolean cancel) {
        Active a = current;
        if (a == null) return false;
        finish(a, cancel);
        return true;
    }

    private void run(Active a) {
        if (task != null) task.cancel();
        task = plugin.scheduler().syncTimer(this, ID + ":update", 20L, intervalTicks, () -> tick(a));
        if (bossbar) for (Player p : Bukkit.getOnlinePlayers()) bar(p);
    }

    private void resume() {
        JsonObject root = JsonFiles.read(new File(dir, "active.json"));
        if (root == null || !root.has("stat")) return;
        try {
            Active a = new Active();
            a.id = root.get("id").getAsString();
            a.name = root.get("name").getAsString();
            a.stat = StatType.parse(root.get("stat").getAsString());
            a.start = root.get("start").getAsLong();
            a.end = root.get("end").getAsLong();
            a.preset = root.has("preset") ? root.get("preset").getAsString() : null;
            a.by = root.has("by") ? root.get("by").getAsString() : "?";
            a.rewards = new LinkedHashMap<>();
            if (root.has("rewards")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("rewards").entrySet()) {
                    List<String> lines = new ArrayList<>();
                    for (JsonElement l : e.getValue().getAsJsonArray()) lines.add(l.getAsString());
                    a.rewards.put(Integer.parseInt(e.getKey()), lines);
                }
            }
            a.board = EventBoard.fromJson(root.getAsJsonObject("board"));
            if (a.stat == null) return;
            current = a;
            run(a);
            log().info("Evento '" + Text.strip(Text.color(a.name)) + "' reanudado.");
        } catch (RuntimeException e) {
            log().warning("events/active.json corrupto, se ignora: " + e.getMessage());
        }
    }

    private void tick(Active a) {
        if (current != a) return;
        for (Player p : Bukkit.getOnlinePlayers()) a.board.update(p.getUniqueId(), p.getName(), stats.current(p, a.stat));
        a.board.rank();
        long now = System.currentTimeMillis();
        if (now >= a.end) {
            finish(a, false);
            return;
        }
        if (bossbar) for (Player p : Bukkit.getOnlinePlayers()) bar(p);
        if (now - lastSave > 60_000L) save(a);
    }

    private void finish(Active a, boolean cancelled) {
        if (current != a) return;
        if (!cancelled) {
            for (Player p : Bukkit.getOnlinePlayers()) a.board.update(p.getUniqueId(), p.getName(), stats.current(p, a.stat));
        }
        List<EventBoard.Row> rows = a.board.rank();
        current = null;
        if (task != null) {
            task.cancel();
            task = null;
        }
        clearBars();
        long now = System.currentTimeMillis();
        JsonObject result = new JsonObject();
        result.addProperty("id", a.id);
        result.addProperty("name", Text.strip(Text.color(a.name)));
        result.addProperty("stat", a.stat.key);
        result.addProperty("start", a.start);
        result.addProperty("end", Math.min(now, a.end));
        result.addProperty("cancelled", cancelled);
        result.addProperty("participants", a.board.participants());
        result.addProperty("by", a.by);
        result.add("top", top(rows, 10));
        appendHistory(result);
        new File(dir, "active.json").delete();
        if (cancelled) {
            for (Player p : Bukkit.getOnlinePlayers()) i18n().send(p, "events.cancelled", "event", a.name);
            log().info("Evento '" + Text.strip(Text.color(a.name)) + "' cancelado.");
        } else {
            announce(a, rows);
            give(a, rows);
        }
        events().post(new EventEndedEvent(result.deepCopy()));
    }

    // ------------------------------------------------------------------ bossbar

    private void bar(Player p) {
        Active a = current;
        if (a == null) return;
        BossBar b = bars.computeIfAbsent(p.getUniqueId(), k -> {
            BossBar nb = Bukkit.createBossBar("", barColor, BarStyle.SEGMENTED_10);
            nb.addPlayer(p);
            return nb;
        });
        String lang = i18n().locale(p);
        List<EventBoard.Row> r = a.board.ranking();
        int rank = a.board.rankOf(p.getUniqueId());
        long left = Math.max(0, a.end - System.currentTimeMillis());
        b.setTitle(Text.color(i18n().tr(lang, "events.bossbar", "event", a.name,
                "rank", rank == 0 ? "-" : String.valueOf(rank),
                "score", a.stat.format(a.board.scoreOf(p.getUniqueId())),
                "player", r.isEmpty() ? "-" : r.get(0).name(),
                "value", r.isEmpty() ? "0" : a.stat.format(r.get(0).score()),
                "time", Durations.format(left))));
        double total = a.end - a.start;
        b.setProgress(total <= 0 ? 0 : Math.max(0, Math.min(1, left / total)));
    }

    private void clearBars() {
        for (BossBar b : bars.values()) b.removeAll();
        bars.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Active a = current;
        if (a == null) return;
        // la base se toma cuando sus datos estén cargados (siguiente tick del evento)
        if (bossbar) bar(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Active a = current;
        if (a == null) return;
        a.board.update(e.getPlayer().getUniqueId(), e.getPlayer().getName(), stats.current(e.getPlayer(), a.stat));
        BossBar b = bars.remove(e.getPlayer().getUniqueId());
        if (b != null) b.removeAll();
    }

    // ------------------------------------------------------------------ anuncio y premios

    private void announce(Active a, List<EventBoard.Row> rows) {
        List<EventBoard.Row> podium = rows.subList(0, Math.min(announceTop, rows.size()));
        if (announceInGame) {
            List<CommandSender> targets = new ArrayList<>(Bukkit.getOnlinePlayers());
            targets.add(Bukkit.getConsoleSender());
            for (CommandSender to : targets) for (String line : lines(i18n().locale(to), a, podium)) to.sendMessage(Text.color(line));
        }
        if (announceDiscord) {
            var discord = plugin.api().discord();
            if (discord.available()) {
                List<String> lines = lines(i18n().defaultLanguage(), a, podium);
                StringBuilder body = new StringBuilder();
                for (int i = 1; i < lines.size(); i++) body.append(Text.strip(Text.color(lines.get(i)))).append('\n');
                discord.send(Text.strip(Text.color(lines.get(0))), body.toString().trim(), podium.isEmpty() ? "MHF_Question" : podium.get(0).name());
            }
        }
    }

    private List<String> lines(String lang, Active a, List<EventBoard.Row> podium) {
        List<String> out = new ArrayList<>();
        out.add(i18n().tr(lang, "events.ended.header", "event", a.name));
        if (podium.isEmpty()) {
            out.add(i18n().tr(lang, "events.ended.empty"));
            return out;
        }
        int pos = 1;
        for (EventBoard.Row r : podium) {
            out.add(i18n().tr(lang, "events.ended.line", "position", pos++, "player", r.name(), "value", a.stat.format(r.score())));
        }
        return out;
    }

    private void give(Active a, List<EventBoard.Row> rows) {
        for (Map.Entry<Integer, List<String>> e : a.rewards.entrySet()) {
            int pos = e.getKey();
            if (pos > rows.size()) continue;
            EventBoard.Row r = rows.get(pos - 1);
            plugin.rewards().giveLines(Bukkit.getPlayer(r.uuid()), r.name(), e.getValue(), "events.rewards");
        }
    }

    // ------------------------------------------------------------------ archivos

    private void save(Active a) {
        JsonObject root = new JsonObject();
        root.addProperty("id", a.id);
        root.addProperty("name", a.name);
        root.addProperty("stat", a.stat.key);
        root.addProperty("start", a.start);
        root.addProperty("end", a.end);
        if (a.preset != null) root.addProperty("preset", a.preset);
        root.addProperty("by", a.by);
        JsonObject rw = new JsonObject();
        for (Map.Entry<Integer, List<String>> e : a.rewards.entrySet()) {
            JsonArray arr = new JsonArray();
            e.getValue().forEach(arr::add);
            rw.add(String.valueOf(e.getKey()), arr);
        }
        root.add("rewards", rw);
        root.add("board", a.board.toJson());
        try {
            JsonFiles.write(new File(dir, "active.json"), root, false);
            lastSave = System.currentTimeMillis();
        } catch (IOException e) {
            log().warning("Eventos: no se pudo guardar: " + e.getMessage());
        }
    }

    /** Historial en memoria (se lee del disco una sola vez; la web lo pide a menudo). */
    private volatile JsonArray historyCache;

    private JsonArray history() {
        JsonArray c = historyCache;
        if (c == null) {
            JsonObject h = JsonFiles.read(new File(dir, "history.json"));
            c = h != null && h.has("entries") && h.get("entries").isJsonArray() ? h.getAsJsonArray("entries") : new JsonArray();
            historyCache = c;
        }
        return c;
    }

    private void appendHistory(JsonObject result) {
        JsonArray old = history();
        JsonArray next = new JsonArray();
        next.add(result);
        for (JsonElement e : old) {
            if (next.size() >= keepHistory) break;
            next.add(e);
        }
        historyCache = next;
        JsonObject h = new JsonObject();
        h.add("entries", next);
        try {
            JsonFiles.write(new File(dir, "history.json"), h, true);
        } catch (IOException e) {
            log().warning("Eventos: no se pudo guardar el historial: " + e.getMessage());
        }
    }

    private static JsonArray top(List<EventBoard.Row> rows, int limit) {
        JsonArray arr = new JsonArray();
        for (EventBoard.Row r : rows.subList(0, Math.min(limit, rows.size()))) {
            JsonObject o = new JsonObject();
            o.addProperty("name", r.name());
            o.addProperty("uuid", r.uuid().toString());
            o.addProperty("value", r.score());
            arr.add(o);
        }
        return arr;
    }

    // ------------------------------------------------------------------ comando

    private void onCommand(CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "start", "iniciar" -> {
                if (!admin(sender)) return;
                if (args.length < 2) {
                    i18n().send(sender, "general.usage", "usage", i18n().tr(sender, "commands.event.usage"));
                    return;
                }
                String duration = args.length >= 3 ? args[2] : null;
                String name = args.length >= 4 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : null;
                switch (start(args[1], duration, name, sender.getName())) {
                    case OK -> { }
                    case RUNNING -> i18n().send(sender, "events.already-running");
                    case BAD_STAT -> i18n().send(sender, "events.bad-stat", "value", String.join(", ", presets.keySet()));
                    case BAD_DURATION -> i18n().send(sender, "events.bad-duration", "duration", Durations.format(maxDuration));
                }
            }
            case "stop", "end", "fin" -> {
                if (!admin(sender)) return;
                if (!stop(false)) i18n().send(sender, "events.none");
            }
            case "cancel", "cancelar" -> {
                if (!admin(sender)) return;
                if (!stop(true)) i18n().send(sender, "events.none");
            }
            case "list", "presets" -> {
                String lang = i18n().locale(sender);
                sender.sendMessage(Text.color(i18n().tr(lang, "events.presets-header")));
                for (EventPreset p : presets.values()) {
                    sender.sendMessage(Text.color(i18n().tr(lang, "events.preset-line", "value", p.id(), "event", p.name(lang, i18n().defaultLanguage()),
                            "stat", i18n().tr(lang, "stats.names." + p.stat().key), "time", Durations.format(p.duration()))));
                }
            }
            default -> show(sender);
        }
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission(ExtrasPerms.EVENTS_ADMIN)) return true;
        i18n().send(sender, "general.no-permission");
        return false;
    }

    private void show(CommandSender sender) {
        Active a = current;
        if (a == null) {
            i18n().send(sender, "events.none");
            return;
        }
        String lang = i18n().locale(sender);
        sender.sendMessage(Text.color(i18n().tr(lang, "events.show.header", "event", a.name,
                "stat", i18n().tr(lang, "stats.names." + a.stat.key), "time", Durations.format(a.end - System.currentTimeMillis()))));
        List<EventBoard.Row> rows = a.board.ranking();
        if (rows.isEmpty()) i18n().send(sender, "events.ended.empty");
        for (int i = 0; i < Math.min(5, rows.size()); i++) {
            sender.sendMessage(Text.color(i18n().tr(lang, "events.ended.line", "position", i + 1, "player", rows.get(i).name(),
                    "value", a.stat.format(rows.get(i).score()))));
        }
        if (sender instanceof Player p) {
            int r = a.board.rankOf(p.getUniqueId());
            sender.sendMessage(Text.color(i18n().tr(lang, "events.show.you", "position", r == 0 ? "-" : r,
                    "value", a.stat.format(a.board.scoreOf(p.getUniqueId())))));
        }
    }

    // ------------------------------------------------------------------ placeholders y API

    /** active, name, stat, time, score, rank, {@code <pos>_<name|value>}. Sin evento: vacío / 0. */
    private String resolve(OfflinePlayer player, String rest) {
        Active a = current;
        if ("active".equals(rest)) return a == null ? "false" : "true";
        if (a == null) {
            return switch (rest) {
                case "name", "stat", "time" -> "";
                case "score" -> "0";
                case "rank" -> "-";
                default -> POSITION.matcher(rest).matches() ? (rest.endsWith("name") ? "---" : "0") : null;
            };
        }
        switch (rest) {
            case "name": return a.name;
            case "stat": return i18n().tr(i18n().defaultLanguage(), "stats.names." + a.stat.key);
            case "time": return Durations.format(Math.max(1000, a.end - System.currentTimeMillis()));
            case "score": return player == null ? "0" : a.stat.format(scoreOf(a, player.getUniqueId()));
            case "rank": {
                if (player == null) return "-";
                int r = a.board.rankOf(player.getUniqueId());
                return r == 0 ? "-" : String.valueOf(r);
            }
            default: break;
        }
        Matcher m = POSITION.matcher(rest);
        if (!m.matches()) return null;
        int pos = Integer.parseInt(m.group(1));
        List<EventBoard.Row> rows = a.board.ranking();
        if (pos < 1 || pos > rows.size()) return "name".equals(m.group(2)) ? "---" : "0";
        EventBoard.Row r = rows.get(pos - 1);
        return "name".equals(m.group(2)) ? r.name() : a.stat.format(r.score());
    }

    /** Puntuación desde la última clasificación (segura fuera del hilo principal). */
    private static double scoreOf(Active a, UUID uuid) {
        for (EventBoard.Row r : a.board.ranking()) if (r.uuid().equals(uuid)) return r.score();
        return 0;
    }

    public boolean isRunning() {
        return current != null;
    }

    /** Foto del evento en curso (segura desde cualquier hilo). */
    public record Live(String name, StatType stat, long start, long end, List<EventBoard.Row> ranking) {
    }

    /** Evento en curso o null. */
    public Live live() {
        Active a = current;
        return a == null ? null : new Live(a.name, a.stat, a.start, a.end, a.board.ranking());
    }

    public Map<String, EventPreset> presets() {
        return presets;
    }

    /** JSON para la web: evento activo (tabla de {@code limit}), presets e historial. */
    public JsonObject json(String player, int limit, String lang) {
        JsonObject out = new JsonObject();
        Active a = current;
        if (a != null) {
            JsonObject cur = new JsonObject();
            cur.addProperty("id", a.id);
            cur.addProperty("name", Text.strip(Text.color(a.name)));
            cur.addProperty("stat", a.stat.key);
            cur.addProperty("start", a.start);
            cur.addProperty("end", a.end);
            List<EventBoard.Row> rows = a.board.ranking();
            cur.addProperty("participants", rows.size());
            cur.add("top", top(rows, limit));
            if (player != null) {
                UUID u = plugin.data().resolve(player);
                if (u != null) {
                    JsonObject me = new JsonObject();
                    me.addProperty("rank", a.board.rankOf(u));
                    me.addProperty("value", scoreOf(a, u));
                    cur.add("player", me);
                }
            }
            out.add("active", cur);
        }
        JsonArray ps = new JsonArray();
        for (EventPreset p : presets.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", p.id());
            o.addProperty("name", Text.strip(Text.color(p.name(lang, i18n().defaultLanguage()))));
            o.addProperty("stat", p.stat().key);
            o.addProperty("duration", p.duration() / 1000L);
            ps.add(o);
        }
        out.add("presets", ps);
        out.add("history", history().deepCopy());
        out.addProperty("now", System.currentTimeMillis());
        out.addProperty("max_duration", maxDuration / 1000L);
        return out;
    }
}
