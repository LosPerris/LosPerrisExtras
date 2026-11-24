package me.gordi.losperrisextras.module.seasons;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.core.data.DataDir;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.PlayerResetEvent;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.storage.JsonFiles;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Zones;
import me.gordi.mineapi.module.periods.GainTracker;
import me.gordi.mineapi.module.periods.PeriodMath;
import me.gordi.mineapi.module.stats.StatSnapshot;
import me.gordi.mineapi.module.stats.StatType;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Temporadas: competiciones largas (mensual, semanal, cada N días o manual) con salón de la fama.
 *
 * <p>Usa el mismo motor que los tops semanales ({@link GainTracker}): al empezar se guarda una base
 * y la puntuación es {@code actual − base}. Las estadísticas de por vida NO se borran; la temporada
 * empieza de cero para todos sin tocar los datos. Al terminar: anuncio (juego + Discord),
 * recompensas por puesto, entrada en {@code data/seasons/hall_of_fame.json} y temporada
 * nueva. Coste: un recorrido de la caché cada {@code seasons.update-interval} s en un hilo asíncrono.</p>
 */
public final class SeasonsModule extends ExtrasModule {

    public static final String ID = "seasons";
    public static final int BOARD_SIZE = 100;
    static final String FOLDER = DataDir.NAME + "/seasons";
    private static final Pattern POSITION = Pattern.compile("([a-z_]+)_(\\d{1,3})_(name|value)");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final GainTracker gains = new GainTracker();
    private final AtomicBoolean ending = new AtomicBoolean();
    private volatile int number;
    private volatile String name = "";
    private volatile long start;
    private volatile long end;
    private volatile JsonArray hall = new JsonArray();

    private File dir;
    private ZoneId zone;
    private DayOfWeek weekStart;
    private SeasonMath.Schedule schedule;
    private String nameFormat;
    private List<StatType> tracked = List.of();
    private int announceTop;
    private boolean announceInGame;
    private boolean announceDiscord;
    private int keepHall;

    public SeasonsModule(LosPerrisExtras plugin) {
        super(plugin, ID, StatsModule.ID);
    }

    @Override
    protected void onEnable() {
        dir = new File(plugin.getDataFolder(), FOLDER);
        zone = Zones.of(settings().getString("timezone", ""));
        weekStart = PeriodMath.weekStart(settings().getString("week-start", "MONDAY"));
        String rawSchedule = config().getString("schedule", "monthly");
        schedule = SeasonMath.Schedule.parse(rawSchedule);
        if (schedule == null) {
            log().warning("settings/seasons.yml → schedule: valor inválido '" + rawSchedule + "' (use monthly, weekly, <N>d o manual). Se usa manual.");
            schedule = SeasonMath.Schedule.MANUAL;
        }
        nameFormat = config().getString("name-format", "Temporada {number}");
        List<StatType> list = new ArrayList<>();
        for (String s : config().getStringList("stats")) {
            StatType t = StatType.parse(s);
            if (t == null) log().warning("settings/seasons.yml → stats: estadística desconocida '" + s + "'");
            else if (!list.contains(t)) list.add(t);
        }
        if (list.isEmpty()) list.addAll(List.of(StatType.PLAYER_KILLS, StatType.MOB_KILLS, StatType.HOURS_PLAYED, StatType.BLOCKS_BROKEN, StatType.ORES_MINED));
        tracked = List.copyOf(list);
        announceTop = Math.max(1, Math.min(10, config().getInt("announce.top", 3)));
        announceInGame = config().getBoolean("announce.in-game", true);
        announceDiscord = config().getBoolean("announce.discord", true);
        keepHall = Math.max(1, Math.min(1000, config().getInt("hall-of-fame-keep", 50)));

        load();
        if (number == 0) {
            // Primera temporada: cuenta desde ahora
            startSeason(StatSnapshot.take(plugin.data()), System.currentTimeMillis(), null);
        } else if (schedule.kind() != SeasonMath.Kind.MANUAL && end == 0) {
            // Pasó de manual a calendario: fija el fin desde el inicio guardado
            end = SeasonMath.end(schedule, start, zone, weekStart);
            save();
        } else if (schedule.kind() == SeasonMath.Kind.MANUAL && end != 0) {
            end = 0;
            save();
        }

        subscribe(PlayerDataReadyEvent.class, e -> gains.seen(e.player().getUniqueId(),
                plugin.data().read(e.player().getUniqueId(), StatSnapshot::values)));
        subscribe(PlayerResetEvent.class, e -> gains.zero(e.uuid()));
        long period = Math.max(10L, Durations.seconds(config(), 60L, 1, "update-interval")) * 1000L;
        asyncTimer("update", 4_000L, period, this::update);
        placeholder("season_", (p, token) -> resolve(p, token.substring(7)));
        command(SubCommand.of("season").aliases("temporada", "seasons")
                .executes(this::onCommand)
                .completes((sender, args) -> {
                    if (args.length == 1) {
                        List<String> out = new ArrayList<>(List.of("top", "hall"));
                        if (sender.hasPermission(ExtrasPerms.SEASONS_ADMIN)) out.addAll(List.of("end", "rename"));
                        return out;
                    }
                    if (args.length == 2 && "top".equalsIgnoreCase(args[0])) return tracked.stream().map(t -> t.token).toList();
                    return List.of();
                }).build());
        SeasonsHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        synchronized (this) {
            if (gains.isDirty()) save();
        }
    }

    // ------------------------------------------------------------------ estado

    private File stateFile() {
        return new File(dir, "current.json");
    }

    private File hallFile() {
        return new File(dir, "hall_of_fame.json");
    }

    private void load() {
        JsonObject root = JsonFiles.read(stateFile());
        if (root != null && root.has("number")) {
            number = root.get("number").getAsInt();
            name = root.has("name") ? root.get("name").getAsString() : "#" + number;
            start = root.has("start") ? root.get("start").getAsLong() : System.currentTimeMillis();
            end = root.has("end") ? root.get("end").getAsLong() : 0;
            gains.read(root);
        }
        JsonObject h = JsonFiles.read(hallFile());
        if (h != null && h.has("entries") && h.get("entries").isJsonArray()) hall = h.getAsJsonArray("entries");
    }

    private void save() {
        JsonObject root = new JsonObject();
        root.addProperty("number", number);
        root.addProperty("name", name);
        root.addProperty("start", start);
        root.addProperty("end", end);
        root.addProperty("schedule", schedule.id());
        gains.write(root);
        try {
            JsonFiles.write(stateFile(), root, false);
            gains.markSaved();
        } catch (IOException e) {
            log().warning("Temporadas: no se pudo guardar: " + e.getMessage());
        }
    }

    private void startSeason(StatSnapshot snap, long now, String customName) {
        number = number + 1;
        start = now;
        end = SeasonMath.end(schedule, now, zone, weekStart);
        LocalDate day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        name = customName != null && !customName.isBlank() ? customName : SeasonMath.name(nameFormat, number, day);
        gains.restart(snap);
        save();
    }

    // ------------------------------------------------------------------ cálculo

    private synchronized void update() {
        if (SeasonMath.due(end, System.currentTimeMillis())) {
            endSeason(false, null);
            return;
        }
        gains.compute(StatSnapshot.take(plugin.data()), tracked, BOARD_SIZE);
        if (gains.isDirty()) save();
    }

    /**
     * Cierra la temporada y empieza la siguiente: vuelca a los conectados (hilo principal) y luego
     * calcula y archiva en un hilo de trabajo.
     * @return false si ya se está cerrando
     */
    public boolean endSeason(boolean forced, CommandSender notify) {
        if (!ending.compareAndSet(false, true)) return false;
        plugin.scheduler().sync(() -> {
            for (Player p : Bukkit.getOnlinePlayers()) plugin.data().sync(p);
            plugin.scheduler().async(() -> {
                try {
                    finish(forced);
                    if (notify != null) plugin.scheduler().sync(() -> i18n().send(notify, "seasons.ended-forced", "season", name));
                } finally {
                    ending.set(false);
                }
            });
        });
        return true;
    }

    private synchronized void finish(boolean forced) {
        StatSnapshot snap = StatSnapshot.take(plugin.data());
        GainTracker.Board b = gains.compute(snap, tracked, BOARD_SIZE);
        long now = System.currentTimeMillis();
        JsonObject result = new JsonObject();
        result.addProperty("number", number);
        result.addProperty("name", name);
        result.addProperty("start", start);
        result.addProperty("end", forced || end == 0 ? now : end);
        result.addProperty("ended_at", now);
        result.addProperty("forced", forced);
        result.add("winners", GainTracker.winners(b, tracked, 10));
        Map<StatType, List<PeriodMath.Row>> podium = new LinkedHashMap<>();
        for (StatType t : tracked) {
            List<PeriodMath.Row> rows = b.top(t);
            podium.put(t, List.copyOf(rows.subList(0, Math.min(announceTop, rows.size()))));
        }
        JsonArray next = new JsonArray();
        next.add(result);
        for (JsonElement e : hall) {
            if (next.size() >= keepHall) break;
            next.add(e);
        }
        hall = next;
        JsonObject h = new JsonObject();
        h.add("entries", next);
        try {
            JsonFiles.write(hallFile(), h, true);
        } catch (IOException e) {
            log().warning("Temporadas: no se pudo guardar el salón de la fama: " + e.getMessage());
        }
        String endedName = name;
        startSeason(snap, now, null);
        log().info("Temporada '" + endedName + "' terminada" + (forced ? " (forzada)" : "") + ". Nueva: '" + name + "'");
        events().post(new SeasonEndedEvent(result.deepCopy()));
        String newName = name;
        plugin.scheduler().sync(() -> announce(endedName, newName, podium));
    }

    /** Cambia el nombre de la temporada actual. */
    public synchronized void rename(String newName) {
        name = newName;
        save();
    }

    // ------------------------------------------------------------------ anuncios y premios

    private String statName(String lang, StatType t) {
        return i18n().tr(lang, "stats.names." + t.key);
    }

    private void announce(String ended, String next, Map<StatType, List<PeriodMath.Row>> podium) {
        boolean any = podium.values().stream().anyMatch(l -> !l.isEmpty());
        if (announceInGame) {
            List<CommandSender> targets = new ArrayList<>(Bukkit.getOnlinePlayers());
            targets.add(Bukkit.getConsoleSender());
            for (CommandSender to : targets) {
                String lang = i18n().locale(to);
                for (String line : lines(lang, ended, podium, any)) to.sendMessage(Text.color(line));
                to.sendMessage(Text.color(i18n().tr(lang, "seasons.started", "season", next)));
            }
        }
        if (announceDiscord) {
            var discord = plugin.api().discord();
            if (discord.available()) {
                String lang = i18n().defaultLanguage();
                List<String> lines = lines(lang, ended, podium, any);
                StringBuilder body = new StringBuilder();
                for (int i = 1; i < lines.size(); i++) body.append(Text.strip(Text.color(lines.get(i)))).append('\n');
                body.append('\n').append(Text.strip(Text.color(i18n().tr(lang, "seasons.started", "season", next))));
                String first = podium.values().stream().filter(l -> !l.isEmpty()).map(l -> l.get(0).name()).findFirst().orElse("MHF_Question");
                discord.send(Text.strip(Text.color(lines.get(0))), body.toString().trim(), first);
            }
        }
        ConfigurationSection sec = config().getConfigurationSection("rewards");
        if (sec == null) return;
        for (List<PeriodMath.Row> rows : podium.values()) {
            for (int i = 0; i < rows.size(); i++) {
                List<String> commands = sec.getStringList(String.valueOf(i + 1));
                PeriodMath.Row r = rows.get(i);
                if (!commands.isEmpty()) plugin.rewards().giveLines(Bukkit.getPlayer(r.uuid()), r.name(), commands, "seasons.rewards");
            }
        }
    }

    private List<String> lines(String lang, String season, Map<StatType, List<PeriodMath.Row>> podium, boolean any) {
        List<String> out = new ArrayList<>();
        out.add(i18n().tr(lang, "seasons.ended.header", "season", season));
        if (!any) {
            out.add(i18n().tr(lang, "seasons.ended.empty"));
            return out;
        }
        for (Map.Entry<StatType, List<PeriodMath.Row>> e : podium.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            out.add(i18n().tr(lang, "seasons.ended.stat", "stat", statName(lang, e.getKey())));
            int pos = 1;
            for (PeriodMath.Row r : e.getValue()) {
                out.add(i18n().tr(lang, "seasons.ended.line", "position", pos++, "player", r.name(), "value", e.getKey().format(r.value())));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ comando

    private void onCommand(CommandSender sender, String[] args) {
        String lang = i18n().locale(sender);
        String sub = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "end", "fin" -> {
                if (!admin(sender)) return;
                if (endSeason(true, sender)) i18n().send(sender, "seasons.ending", "season", name);
            }
            case "rename", "renombrar" -> {
                if (!admin(sender)) return;
                if (args.length < 2) {
                    i18n().send(sender, "general.usage", "usage", "/lpa season rename <nombre>");
                    return;
                }
                rename(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                i18n().send(sender, "seasons.renamed", "season", name);
            }
            case "top" -> {
                StatType t = args.length >= 2 ? StatType.parse(args[1]) : null;
                if (t == null || !tracked.contains(t)) {
                    i18n().send(sender, "seasons.usage");
                    return;
                }
                sender.sendMessage(Text.color(i18n().tr(lang, "seasons.top.header", "stat", statName(lang, t), "season", name)));
                List<PeriodMath.Row> rows = gains.board().top(t);
                if (rows.isEmpty()) i18n().send(sender, "seasons.top.empty");
                for (int i = 0; i < Math.min(10, rows.size()); i++) {
                    sender.sendMessage(Text.color(i18n().tr(lang, "seasons.top.line", "position", i + 1,
                            "player", rows.get(i).name(), "value", t.format(rows.get(i).value()))));
                }
            }
            case "hall", "fama", "salon" -> {
                sender.sendMessage(Text.color(i18n().tr(lang, "seasons.hall.header")));
                JsonArray h = hall;
                if (h.isEmpty()) i18n().send(sender, "seasons.hall.empty");
                for (int i = 0; i < Math.min(5, h.size()); i++) {
                    JsonObject e = h.get(i).getAsJsonObject();
                    sender.sendMessage(Text.color(i18n().tr(lang, "seasons.hall.entry", "season", e.get("name").getAsString(),
                            "date", date(e.get("start").getAsLong()) + " → " + date(e.get("end").getAsLong()))));
                    JsonObject w = e.getAsJsonObject("winners");
                    for (StatType t : StatType.ALL) {
                        if (w == null || !w.has(t.key) || w.getAsJsonArray(t.key).isEmpty()) continue;
                        JsonObject first = w.getAsJsonArray(t.key).get(0).getAsJsonObject();
                        sender.sendMessage(Text.color(i18n().tr(lang, "seasons.hall.champion", "stat", statName(lang, t),
                                "player", first.get("name").getAsString(), "value", t.format(first.get("value").getAsDouble()))));
                    }
                }
            }
            case "" -> show(sender, lang);
            default -> i18n().send(sender, "seasons.usage");
        }
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission(ExtrasPerms.SEASONS_ADMIN)) return true;
        i18n().send(sender, "general.no-permission");
        return false;
    }

    private void show(CommandSender sender, String lang) {
        if (end > 0) {
            sender.sendMessage(Text.color(i18n().tr(lang, "seasons.show.header", "season", name, "time", remaining(lang))));
        } else {
            sender.sendMessage(Text.color(i18n().tr(lang, "seasons.show.header-manual", "season", name)));
        }
        UUID self = sender instanceof Player p ? p.getUniqueId() : null;
        GainTracker.Board b = gains.board();
        for (StatType t : tracked) {
            List<PeriodMath.Row> rows = b.top(t);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(3, rows.size()); i++) {
                if (i > 0) sb.append("&8, ");
                sb.append("&f").append(rows.get(i).name()).append(" &7(").append(t.format(rows.get(i).value())).append(")");
            }
            String own = "";
            if (self != null) {
                int[] r = b.ranks().get(self);
                double[] g = b.gains().get(self);
                if (r != null && r[t.ordinal()] > 0) own = i18n().tr(lang, "seasons.show.you", "position", r[t.ordinal()], "value", t.format(g[t.ordinal()]));
            }
            sender.sendMessage(Text.color(i18n().tr(lang, "seasons.show.line", "stat", statName(lang, t),
                    "player", rows.isEmpty() ? "-" : sb.toString()) + own));
        }
    }

    private String date(long ms) {
        return Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().format(DATE);
    }

    /** Tiempo restante en el idioma dado ("3d 4h"); "∞" si es manual. */
    public String remaining(String lang) {
        if (end <= 0) return "∞";
        long m = Math.max(0, end - System.currentTimeMillis()) / 60_000L;
        long d = m / 1440, h = (m % 1440) / 60, min = m % 60;
        return d > 0 ? i18n().tr(lang, "periods.time.dh", "days", d, "hours", h)
                : i18n().tr(lang, "periods.time.hm", "hours", h, "minutes", min);
    }

    // ------------------------------------------------------------------ placeholders y API

    /** name, number, time_left, days_left, {@code <stat>}, {@code rank_<stat>}, {@code <stat>_<pos>_<name|value>}. */
    private String resolve(OfflinePlayer player, String rest) {
        switch (rest) {
            case "name": return name;
            case "number": return String.valueOf(number);
            case "time_left": return remaining(i18n().defaultLanguage());
            case "days_left": {
                long d = SeasonMath.daysLeft(end, System.currentTimeMillis());
                return d < 0 ? "∞" : String.valueOf(d);
            }
            default: break;
        }
        Matcher m = POSITION.matcher(rest);
        if (m.matches()) {
            StatType t = StatType.parse(m.group(1));
            if (t == null) return null;
            int pos = Integer.parseInt(m.group(2));
            List<PeriodMath.Row> rows = gains.board().top(t);
            if (pos < 1 || pos > rows.size()) return "name".equals(m.group(3)) ? "---" : "0";
            PeriodMath.Row r = rows.get(pos - 1);
            return "name".equals(m.group(3)) ? r.name() : t.format(r.value());
        }
        if (rest.startsWith("rank_")) {
            StatType t = StatType.parse(rest.substring(5));
            if (t == null || player == null) return null;
            int r = gains.ranks(player.getUniqueId())[t.ordinal()];
            return r == 0 ? "-" : String.valueOf(r);
        }
        StatType t = StatType.parse(rest);
        if (t == null || player == null) return null;
        return t.format(gains.gains(player.getUniqueId())[t.ordinal()]);
    }

    public String name() {
        return name;
    }

    public int number() {
        return number;
    }

    public long endsAt() {
        return end;
    }

    public List<StatType> tracked() {
        return tracked;
    }

    /** Top actual (para hologramas y GUI). */
    public List<PeriodMath.Row> top(StatType t) {
        return gains.board().top(t);
    }

    /** Puntos del jugador en la temporada (copia, por ordinal de {@link StatType}). */
    public double[] gains(UUID uuid) {
        return gains.gains(uuid);
    }

    /** Puestos del jugador en la temporada (copia; 0 = sin puesto). */
    public int[] ranks(UUID uuid) {
        return gains.ranks(uuid);
    }

    /** Salón de la fama (copia; más reciente primero). */
    public JsonArray hall() {
        return hall.deepCopy();
    }

    /** JSON para la web: temporada actual (tops de {@code limit}), datos del jugador y salón de la fama. */
    public JsonObject json(UUID player, int limit) {
        JsonObject out = new JsonObject();
        JsonObject cur = new JsonObject();
        cur.addProperty("number", number);
        cur.addProperty("name", name);
        cur.addProperty("start", start);
        cur.addProperty("end", end);
        cur.addProperty("schedule", schedule.id());
        JsonArray stats = new JsonArray();
        JsonObject boards = new JsonObject();
        GainTracker.Board b = gains.board();
        for (StatType t : tracked) {
            stats.add(t.key);
            JsonArray arr = new JsonArray();
            List<PeriodMath.Row> rows = b.top(t);
            for (PeriodMath.Row r : rows.subList(0, Math.min(limit, rows.size()))) {
                JsonObject o = new JsonObject();
                o.addProperty("name", r.name());
                o.addProperty("value", r.value());
                arr.add(o);
            }
            boards.add(t.key, arr);
        }
        cur.add("stats", stats);
        cur.add("boards", boards);
        if (player != null) {
            JsonObject me = new JsonObject();
            double[] g = gains.gains(player);
            int[] r = gains.ranks(player);
            for (StatType t : tracked) {
                JsonObject o = new JsonObject();
                o.addProperty("value", g[t.ordinal()]);
                o.addProperty("rank", r[t.ordinal()]);
                me.add(t.key, o);
            }
            cur.add("player", me);
        }
        out.add("current", cur);
        out.add("hall", hall());
        out.addProperty("now", System.currentTimeMillis());
        return out;
    }
}
