package me.gordi.losperrisextras.module.quests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.PlayerResetEvent;
import me.gordi.mineapi.core.event.StatChangedEvent;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.module.periods.PeriodMath;
import me.gordi.mineapi.core.time.Zones;
import me.gordi.mineapi.core.module.Perms;
import me.gordi.mineapi.module.stats.StatType;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Misiones diarias y semanales (settings/quests.yml). Las activas del periodo son las mismas para todo el
 * servidor. Objetivos por estadística (lo que sube desde que empezó el periodo) o por eventos.
 * Progreso guardado en el JSON del jugador (clave {@code quests}); recompensas automáticas.
 */
public final class QuestsModule extends ExtrasModule implements Listener, QuestEvents.Sink {

    public static final String ID = "quests";
    public static final String DATA_KEY = "quests";
    public static final String COMPLETED_KEY = "quests_completed";

    /**
     * Vista de una misión para menús, comandos y API. {@code ratio}: avance total 0..1 (media de los objetivos).
     * {@code progressText}/{@code goalText}: los del objetivo si hay uno solo; con varios, el porcentaje total.
     * {@code customDescription}: false si la descripción se generó desde los objetivos.
     */
    public record View(QuestDef def, List<Part> parts, double ratio, boolean done, String name, String description,
                       boolean customDescription, String progressText, String goalText, String rewards) {
        public int percent() {
            return QuestMath.percent(ratio);
        }
    }

    /** Progreso de un objetivo de la misión. */
    public record Part(QuestDef.Goal goal, double progress, boolean done, String description,
                       String progressText, String goalText) {
        public double ratio() {
            return QuestMath.ratio(goal, progress);
        }
    }

    private QuestsConfig cfg;
    private ZoneId zone;
    private DayOfWeek weekStart;
    private final Map<QuestKind, String> periodIds = new EnumMap<>(QuestKind.class);
    private final Map<QuestKind, List<QuestDef>> active = new EnumMap<>(QuestKind.class);
    /** evento -> misiones activas con ese evento (consulta O(1) en los listeners). */
    private volatile Map<String, List<QuestDef>> byEvent = Map.of();
    private volatile boolean hasStatQuests;
    /** Solo se modifican en el hilo principal; la web lee (valores simples). */
    private final Map<UUID, Map<QuestKind, QuestProgress>> players = new ConcurrentHashMap<>();
    private StatsModule stats;
    private PlayerDataService.Contributor contributor;

    public QuestsModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        cfg = new QuestsConfig(config(), log(), plugin.rewards().moneyAvailable());
        zone = Zones.of(settings().getString("timezone", ""));
        weekStart = PeriodMath.weekStart(settings().getString("week-start", "MONDAY"));
        stats = plugin.api().stats();
        if (cfg.isEmpty()) {
            log().info("settings/quests.yml no tiene misiones válidas: módulo inactivo.");
            return;
        }
        rollover(false);
        boolean events = false;
        for (Map<String, QuestDef> m : cfg.pool.values()) {
            for (QuestDef d : m.values()) if (d.has(Objective.Type.EVENT)) events = true;
        }
        if (events) listen(new QuestEvents(this));
        listen(this);
        subscribe(PlayerDataReadyEvent.class, e -> load(e.player()));
        subscribe(PlayerResetEvent.class, e -> players.remove(e.uuid()));
        subscribe(StatChangedEvent.class, e -> {
            if (hasStatQuests) updateStats(e.player(), e.stat());
        });
        contributor = (p, json) -> {
            Map<QuestKind, QuestProgress> st = players.get(p.getUniqueId());
            if (st != null) json.add(DATA_KEY, toJson(st));
        };
        plugin.data().addContributor(contributor);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.data().isLoaded(p.getUniqueId())) load(p);
        }
        long period = cfg.updateSeconds * 20L;
        syncTimer("quests", period, period, this::tick);
        command(SubCommand.of("quests").aliases("misiones")
                .executes(this::onCommand)
                .completes((s, a) -> a.length == 1 && s.hasPermission(Perms.INSPECT) ? null : List.of()).build());
        placeholder("quests_", this::placeholder);
        QuestsHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        if (contributor != null) {
            // vuelca el estado al JSON antes de soltarlo (recarga o apagado)
            for (Player p : Bukkit.getOnlinePlayers()) {
                Map<QuestKind, QuestProgress> st = players.get(p.getUniqueId());
                if (st != null) plugin.data().mutate(p, json -> json.add(DATA_KEY, toJson(st)));
            }
            plugin.data().removeContributor(contributor);
            contributor = null;
        }
        players.clear();
        byEvent = Map.of();
        active.clear();
        periodIds.clear();
    }

    // ------------------------------------------------------------------ periodos

    private String currentId(QuestKind kind) {
        return QuestMath.periodId(kind, LocalDate.now(zone), weekStart);
    }

    public long resetsAt(QuestKind kind) {
        return QuestMath.endMillis(kind, LocalDate.now(zone), weekStart, zone);
    }

    /** Recalcula las misiones activas si cambió el periodo. @return true si cambió alguno */
    private boolean rollover(boolean resetPlayers) {
        boolean changed = false;
        for (QuestKind kind : QuestKind.values()) {
            String id = currentId(kind);
            if (id.equals(periodIds.get(kind))) continue;
            changed = true;
            periodIds.put(kind, id);
            Map<String, QuestDef> pool = cfg.pool.get(kind);
            List<QuestDef> list = new ArrayList<>();
            for (String q : QuestMath.select(new ArrayList<>(pool.keySet()), cfg.counts.get(kind), id)) list.add(pool.get(q));
            active.put(kind, Collections.unmodifiableList(list));
            if (resetPlayers) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    Map<QuestKind, QuestProgress> st = players.get(p.getUniqueId());
                    if (st != null) st.put(kind, fresh(p, kind));
                }
            }
        }
        if (changed) {
            Map<String, List<QuestDef>> ev = new HashMap<>();
            boolean statQ = false;
            for (List<QuestDef> l : active.values()) {
                for (QuestDef d : l) {
                    for (QuestDef.Goal g : d.goals()) {
                        if (g.objective().type() == Objective.Type.STAT) {
                            statQ = true;
                            continue;
                        }
                        List<QuestDef> byKey = ev.computeIfAbsent(g.objective().key(), k -> new ArrayList<>());
                        if (!byKey.contains(d)) byKey.add(d);
                    }
                }
            }
            byEvent = ev;
            hasStatQuests = statQ && stats != null;
        }
        return changed;
    }

    public List<QuestDef> active(QuestKind kind) {
        return active.getOrDefault(kind, List.of());
    }

    // ------------------------------------------------------------------ estado por jugador

    private void load(Player p) {
        JsonElement saved = plugin.data().read(p.getUniqueId(), json -> json == null ? null : json.get(DATA_KEY));
        Map<QuestKind, QuestProgress> st = new EnumMap<>(QuestKind.class);
        for (QuestKind kind : QuestKind.values()) {
            QuestProgress qp = saved != null && saved.isJsonObject()
                    ? QuestProgress.fromJson(saved.getAsJsonObject().get(kind.id), periodIds.get(kind)) : null;
            if (qp == null) qp = fresh(p, kind);
            else ensure(p, kind, qp);
            st.put(kind, qp);
        }
        players.put(p.getUniqueId(), st);
    }

    private QuestProgress fresh(Player p, QuestKind kind) {
        QuestProgress qp = new QuestProgress(periodIds.get(kind));
        ensure(p, kind, qp);
        return qp;
    }

    /**
     * Crea las entradas que falten (misión nueva tras recargar) y ajusta las que cambiaron de número de
     * objetivos (p. ej. progreso de 1.0 con un objetivo): los objetivos nuevos empiezan con la base actual.
     */
    private void ensure(Player p, QuestKind kind, QuestProgress qp) {
        for (QuestDef d : active(kind)) {
            int goals = d.goals().size();
            QuestProgress.Entry e = qp.get(d.id());
            int from = e == null ? 0 : e.size();
            if (from == goals) continue;
            if (e == null) e = qp.start(d.id(), goals);
            else e.resize(goals);
            for (int i = from; i < goals; i++) {
                Objective o = d.goals().get(i).objective();
                if (o.type() == Objective.Type.STAT) e.base[i] = statValue(p, o);
            }
        }
    }

    private double statValue(Player p, Objective o) {
        StatType t = StatType.parse(o.key());
        if (stats == null || t == null) return 0;
        double v = stats.current(p, t);
        return Double.isNaN(v) ? 0 : v;
    }

    private static JsonObject toJson(Map<QuestKind, QuestProgress> st) {
        JsonObject o = new JsonObject();
        for (Map.Entry<QuestKind, QuestProgress> e : st.entrySet()) o.add(e.getKey().id, e.getValue().toJson());
        return o;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        // el núcleo guarda en MONITOR después de llamar a los contributors; se suelta un tick después
        UUID uuid = e.getPlayer().getUniqueId();
        scheduler().later(2L, () -> {
            if (Bukkit.getPlayer(uuid) == null) players.remove(uuid);
        });
    }

    // ------------------------------------------------------------------ progreso

    private void tick() {
        rollover(true);
        if (!hasStatQuests) return;
        for (Player p : Bukkit.getOnlinePlayers()) updateStats(p, null);
    }

    /** Recalcula los objetivos de estadística (todos o solo {@code statKey}). */
    private void updateStats(Player p, String statKey) {
        Map<QuestKind, QuestProgress> st = players.get(p.getUniqueId());
        if (st == null) return;
        for (QuestKind kind : QuestKind.values()) {
            QuestProgress qp = st.get(kind);
            if (qp == null) continue;
            for (QuestDef d : active(kind)) {
                QuestProgress.Entry e = qp.get(d.id());
                if (e == null || e.done) continue;
                boolean changed = false;
                for (int i = 0; i < e.size(); i++) {
                    QuestDef.Goal g = d.goals().get(i);
                    Objective o = g.objective();
                    if (o.type() != Objective.Type.STAT || e.progress[i] >= g.amount()) continue;
                    if (statKey != null && !statKey.equals(o.key())) continue;
                    double now = statValue(p, o);
                    if (now < e.base[i]) e.base[i] = now; // reset de stats: no se pierde ni se regala progreso
                    e.progress[i] = Math.min(now - e.base[i], g.amount());
                    changed = true;
                }
                if (changed && QuestMath.met(d.goals(), e.progress)) complete(p, d, e);
            }
        }
    }

    /** Llamado por {@link QuestEvents} en el hilo principal. */
    @Override
    public void count(Player p, String event, String what, int amount) {
        List<QuestDef> list = byEvent.get(event);
        if (list == null || amount <= 0) return;
        Map<QuestKind, QuestProgress> st = players.get(p.getUniqueId());
        if (st == null) return;
        for (QuestDef d : list) {
            QuestProgress qp = st.get(d.kind());
            QuestProgress.Entry e = qp == null ? null : qp.get(d.id());
            if (e == null || e.done) continue;
            boolean changed = false;
            for (int i = 0; i < e.size(); i++) {
                QuestDef.Goal g = d.goals().get(i);
                if (e.progress[i] >= g.amount() || !g.objective().matches(event, what)) continue;
                e.progress[i] = Math.min(e.progress[i] + amount, g.amount());
                changed = true;
            }
            if (changed && QuestMath.met(d.goals(), e.progress)) complete(p, d, e);
        }
    }

    @Override
    public void scheduleSync(Runnable task) {
        scheduler().sync(task);
    }

    @Override
    public boolean listens(String event) {
        return byEvent.containsKey(event);
    }

    private void complete(Player p, QuestDef d, QuestProgress.Entry e) {
        e.done = true;
        for (int i = 0; i < e.size(); i++) e.progress[i] = d.goals().get(i).amount();
        plugin.data().mutate(p, json -> json.addProperty(COMPLETED_KEY, (long) PlayerDataService.num(json, COMPLETED_KEY) + 1));
        String given = d.rewards().isEmpty() ? "" : plugin.rewards().giveLines(p, p.getName(), d.rewards(), "settings/quests.yml " + d.kind().id + "." + d.id());
        String reward = d.rewardText();
        if (reward.isEmpty() && given != null) reward = given;
        String lang = i18n().locale(p);
        i18n().send(p, "quests.completed", "quest", d.name(lang, i18n().defaultLanguage()), "reward", reward.isEmpty() ? "-" : reward);
        if (cfg.broadcast) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (o != p) i18n().send(o, "quests.broadcast", "player", p.getName(), "quest", d.name(i18n().locale(o), i18n().defaultLanguage()));
            }
        }
        if (cfg.webToast) {
            {
                String def = i18n().defaultLanguage();
                plugin.api().web().notify("quest", p.getName(), Text.strip(Text.color(i18n().trDefault("quests.broadcast",
                        "player", p.getName(), "quest", d.name(def, def)))), "ok");
            }
        }
    }

    // ------------------------------------------------------------------ vistas (GUI, comando, API)

    /** Misiones activas con el progreso del jugador (conectado o no). */
    public List<View> views(UUID uuid, QuestKind kind, String lang) {
        Map<QuestKind, QuestProgress> st = uuid == null ? null : players.get(uuid);
        QuestProgress qp = st != null ? st.get(kind) : null;
        if (qp == null && uuid != null) {
            JsonElement saved = plugin.data().read(uuid, json -> json == null || !json.has(DATA_KEY) ? null : json.get(DATA_KEY).deepCopy());
            if (saved != null && saved.isJsonObject()) qp = QuestProgress.fromJson(saved.getAsJsonObject().get(kind.id), periodIds.get(kind));
        }
        String fallback = i18n().defaultLanguage();
        List<View> out = new ArrayList<>();
        for (QuestDef d : active(kind)) {
            QuestProgress.Entry e = qp == null ? null : qp.get(d.id());
            boolean done = e != null && e.done;
            List<QuestDef.Goal> goals = d.goals();
            double[] progress = new double[goals.size()];
            List<Part> parts = new ArrayList<>(goals.size());
            for (int i = 0; i < goals.size(); i++) {
                QuestDef.Goal g = goals.get(i);
                double pr = done ? g.amount() : e != null && i < e.size() ? Math.min(e.progress[i], g.amount()) : 0;
                progress[i] = pr;
                StatType t = g.objective().type() == Objective.Type.STAT ? StatType.parse(g.objective().key()) : null;
                String gText = t != null ? t.format(g.amount()) : String.valueOf((long) g.amount());
                parts.add(new Part(g, pr, pr >= g.amount(), autoDescription(lang, g.objective(), t, gText),
                        t != null ? t.format(pr) : String.valueOf((long) pr), gText));
            }
            double ratio = QuestMath.ratio(goals, progress);
            Part first = parts.get(0);
            boolean single = parts.size() == 1;
            String desc = d.description(lang, fallback);
            boolean custom = desc != null;
            if (custom) {
                // {goal} = cantidad del primer objetivo; {goal1}, {goal2}... = la de cada uno
                for (int i = 0; i < parts.size(); i++) desc = desc.replace("{goal" + (i + 1) + "}", parts.get(i).goalText());
                desc = desc.replace("{goal}", first.goalText());
            } else {
                desc = single ? first.description() : String.join(" + ", parts.stream().map(Part::description).toList());
            }
            out.add(new View(d, List.copyOf(parts), ratio, done, d.name(lang, fallback), desc, custom,
                    single ? first.progressText() : QuestMath.percent(ratio) + "%",
                    single ? first.goalText() : "100%", d.rewardText()));
        }
        return out;
    }

    private String autoDescription(String lang, Objective o, StatType t, String goal) {
        if (o.type() == Objective.Type.STAT) {
            String stat = t == null ? o.key() : i18n().tr(lang, "stats.names." + t.key);
            return i18n().tr(lang, "quests.objective.stat", "stat", stat, "goal", goal);
        }
        if (o.filter() == null) {
            String key = "quests.objective." + o.key() + (o.key().equals("chat") || o.key().equals("fish") || o.key().equals("enchant") ? "" : "-any");
            return i18n().tr(lang, key, "goal", goal);
        }
        return i18n().tr(lang, "quests.objective." + o.key(), "goal", goal,
                "target", o.filter().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    public int completed(UUID uuid, QuestKind kind) {
        int n = 0;
        for (View v : views(uuid, kind, i18n().defaultLanguage())) if (v.done()) n++;
        return n;
    }

    /** JSON para /api/quests y el perfil. */
    public JsonObject toApi(UUID uuid, String lang) {
        if (lang == null || !i18n().isAvailable(lang)) lang = i18n().defaultLanguage();
        JsonObject o = new JsonObject();
        for (QuestKind kind : QuestKind.values()) {
            JsonObject k = new JsonObject();
            k.addProperty("period", periodIds.get(kind));
            k.addProperty("resets_at", resetsAt(kind));
            JsonArray arr = new JsonArray();
            int done = 0;
            for (View v : views(uuid, kind, lang)) {
                JsonObject q = new JsonObject();
                q.addProperty("id", v.def().id());
                q.addProperty("name", Text.strip(Text.color(v.name())));
                q.addProperty("description", Text.strip(Text.color(v.description())));
                boolean single = v.parts().size() == 1;
                JsonArray objectives = new JsonArray();
                StringBuilder joined = new StringBuilder();
                for (Part part : v.parts()) {
                    JsonObject x = new JsonObject();
                    x.addProperty("objective", part.goal().objective().toString());
                    x.addProperty("description", Text.strip(Text.color(part.description())));
                    x.addProperty("progress", part.progress());
                    x.addProperty("goal", part.goal().amount());
                    x.addProperty("progress_text", part.progressText());
                    x.addProperty("goal_text", part.goalText());
                    x.addProperty("percent", QuestMath.percent(part.ratio()));
                    x.addProperty("done", part.done());
                    objectives.add(x);
                    if (joined.length() > 0) joined.append(", ");
                    joined.append(part.goal().objective());
                }
                // con varios objetivos progress/goal = avance total (0..1) para que progress / goal siga siendo la barra
                q.addProperty("objective", joined.toString());
                q.addProperty("progress", single ? v.parts().get(0).progress() : Math.round(v.ratio() * 1000) / 1000.0);
                q.addProperty("goal", single ? v.parts().get(0).goal().amount() : 1);
                q.addProperty("progress_text", v.progressText());
                q.addProperty("goal_text", v.goalText());
                q.addProperty("percent", v.percent());
                q.add("objectives", objectives);
                q.addProperty("done", v.done());
                q.addProperty("rewards", v.rewards());
                q.addProperty("icon", v.def().icon());
                arr.add(q);
                if (v.done()) done++;
            }
            k.add("quests", arr);
            k.addProperty("done", done);
            k.addProperty("total", arr.size());
            o.add(kind.id, k);
        }
        if (uuid != null) {
            Double total = plugin.data().read(uuid, json -> json == null ? 0d : PlayerDataService.num(json, COMPLETED_KEY));
            o.addProperty("completed_total", total == null ? 0 : total.longValue());
        }
        return o;
    }

    // ------------------------------------------------------------------ comando y placeholders

    private void onCommand(CommandSender sender, String[] args) {
        UUID uuid;
        String name;
        if (args.length > 0) {
            if (!sender.hasPermission(Perms.INSPECT)) {
                i18n().send(sender, "general.no-permission");
                return;
            }
            uuid = plugin.data().resolve(args[0]);
            name = plugin.data().realName(args[0]);
            if (uuid == null) {
                i18n().send(sender, "general.player-offline", "player", args[0]);
                return;
            }
        } else if (sender instanceof Player p) {
            uuid = p.getUniqueId();
            name = p.getName();
        } else {
            i18n().send(sender, "general.players-only");
            return;
        }
        String lang = i18n().locale(sender);
        i18n().send(sender, "quests.header", "player", name);
        for (QuestKind kind : QuestKind.values()) {
            List<View> list = views(uuid, kind, lang);
            if (list.isEmpty()) continue;
            String left = Durations.format(Math.max(1000, resetsAt(kind) - System.currentTimeMillis()));
            i18n().send(sender, "quests." + kind.id + "-title", "value", left);
            for (View v : list) {
                if (v.parts().size() == 1) {
                    i18n().send(sender, v.done() ? "quests.line-done" : "quests.line", "quest", v.name(),
                            "progress", v.progressText(), "goal", v.goalText(), "value", v.description());
                    continue;
                }
                i18n().send(sender, v.done() ? "quests.line-multi-done" : "quests.line-multi", "quest", v.name(),
                        "progress", v.progressText(), "value", v.customDescription() ? v.description() : "");
                if (v.done()) continue;
                for (Part part : v.parts()) {
                    i18n().send(sender, part.done() ? "quests.line-objective-done" : "quests.line-objective",
                            "progress", part.progressText(), "goal", part.goalText(), "value", part.description());
                }
            }
        }
    }

    private String placeholder(OfflinePlayer p, String token) {
        String t = token.substring("quests_".length());
        switch (t) {
            case "completed":
                Double d = plugin.data().read(p.getUniqueId(), json -> json == null ? 0d : PlayerDataService.num(json, COMPLETED_KEY));
                return String.valueOf(d == null ? 0 : d.longValue());
            case "daily_done": return String.valueOf(completed(p.getUniqueId(), QuestKind.DAILY));
            case "weekly_done": return String.valueOf(completed(p.getUniqueId(), QuestKind.WEEKLY));
            case "daily_total": return String.valueOf(active(QuestKind.DAILY).size());
            case "weekly_total": return String.valueOf(active(QuestKind.WEEKLY).size());
            case "daily_reset": return Durations.format(Math.max(1000, resetsAt(QuestKind.DAILY) - System.currentTimeMillis()));
            case "weekly_reset": return Durations.format(Math.max(1000, resetsAt(QuestKind.WEEKLY) - System.currentTimeMillis()));
            default: return null;
        }
    }
}
