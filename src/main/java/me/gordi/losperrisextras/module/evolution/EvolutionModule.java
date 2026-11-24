package me.gordi.losperrisextras.module.evolution;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.module.quests.Objective;
import me.gordi.losperrisextras.module.quests.QuestDef;
import me.gordi.losperrisextras.module.quests.QuestEvents;
import me.gordi.losperrisextras.module.quests.QuestMath;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.StatChangedEvent;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.module.stats.StatType;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static me.gordi.mineapi.api.MenuItems.bar;

/**
 * Evolución por rangos (settings/evolution.yml): del inicial al último, subiendo de uno en uno al cumplir los
 * requisitos del siguiente (objetivos como los de las misiones, contados de por vida). Cada rango da sus
 * recompensas una sola vez y, con LuckPerms, mueve al jugador por el track configurado.
 *
 * <p>Sin sondeos para lo que avisa al cambiar (bajas, muertes, criaturas, bloques rotos, eventos): se revisa al
 * entrar y cuando cambia. Las estadísticas que no avisan (horas, distancia...) se revisan cada
 * {@code check-seconds} y solo si algún rango las usa; cada revisión mira únicamente el rango siguiente.</p>
 */
public final class EvolutionModule extends ExtrasModule implements Listener, QuestEvents.Sink {

    public static final String ID = "evolution";
    public static final String DATA_KEY = "evolution";
    /** Estadísticas cuyo cambio publica el núcleo al momento (StatChangedEvent). */
    private static final Set<String> LIVE = Set.of(StatType.PLAYER_KILLS.key, StatType.DEATHS.key,
            StatType.MOB_KILLS.key, StatType.BLOCKS_BROKEN.key);

    /** Avance de un requisito para comando, menú y web. */
    public record Part(QuestDef.Goal goal, double value, String description, String valueText, String goalText) {
        public boolean done() {
            return value >= goal.amount();
        }

        public double ratio() {
            return QuestMath.ratio(goal, value);
        }
    }

    /** Situación de un jugador: rango actual, siguiente (null en el último) y avance hacia él. */
    public record View(RankDef rank, RankDef next, List<Part> parts, double ratio) {
        public int percent() {
            return next == null ? 100 : QuestMath.percent(ratio);
        }
    }

    private EvolutionConfig cfg;
    private StatsModule stats;
    private Set<String> statKeys = Set.of();
    private Map<String, List<Objective>> byEvent = Map.of();
    private boolean luckPerms;
    /** Solo se modifican en el hilo principal; la web y los placeholders leen. */
    private final Map<UUID, EvolutionState> players = new ConcurrentHashMap<>();
    private PlayerDataService.Contributor contributor;

    public EvolutionModule(LosPerrisExtras plugin) {
        super(plugin, ID, StatsModule.ID);
    }

    @Override
    protected void onEnable() {
        cfg = new EvolutionConfig(config(), log(), plugin.rewards().moneyAvailable());
        stats = plugin.api().stats();
        if (cfg.isEmpty()) {
            log().info("settings/evolution.yml no tiene rangos válidos: módulo inactivo.");
            return;
        }
        statKeys = cfg.stats();
        byEvent = cfg.events();
        for (String key : statKeys) {
            StatType t = StatType.parse(key);
            if (stats != null && t != null && !stats.isTracked(t)) {
                log().warning("settings/evolution.yml usa " + key + ", pero el núcleo no la registra (stats.tracked): ese requisito no avanzará.");
            }
        }
        linkLuckPerms();
        if (!byEvent.isEmpty()) listen(new QuestEvents(this));
        listen(this);
        subscribe(PlayerDataReadyEvent.class, e -> load(e.player()));
        subscribe(StatChangedEvent.class, e -> {
            if (statKeys.contains(e.stat())) check(e.player());
        });
        contributor = (p, json) -> {
            EvolutionState st = players.get(p.getUniqueId());
            if (st != null) json.add(DATA_KEY, st.toJson(cfg.ranks));
        };
        plugin.data().addContributor(contributor);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.data().isLoaded(p.getUniqueId())) load(p);
        }
        if (!LIVE.containsAll(statKeys)) {
            long period = cfg.checkSeconds * 20L;
            syncTimer("check", period, period, () -> {
                for (Player p : Bukkit.getOnlinePlayers()) check(p);
            });
        }
        command(SubCommand.of("evolucion").aliases("evolution", "evo")
                .executes(this::onCommand)
                .completes(this::complete).build());
        placeholder("evolution_", this::placeholder);
        EvolutionHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        if (contributor != null) {
            // vuelca el estado al JSON antes de soltarlo (recarga o apagado)
            for (Player p : Bukkit.getOnlinePlayers()) {
                EvolutionState st = players.get(p.getUniqueId());
                if (st != null) save(p.getUniqueId(), st);
            }
            plugin.data().removeContributor(contributor);
            contributor = null;
        }
        players.clear();
        byEvent = Map.of();
        statKeys = Set.of();
    }

    private void linkLuckPerms() {
        luckPerms = false;
        if (cfg.track.isEmpty() || cfg.command.isEmpty()) {
            log().info("Evolución sin track de LuckPerms (luckperms.track vacío): se guardan los rangos y se dan las recompensas.");
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            log().info("LuckPerms no está instalado: la evolución guarda los rangos y da las recompensas, pero no cambia grupos"
                    + " (track " + cfg.track + "). / LuckPerms missing: ranks and rewards only.");
            return;
        }
        luckPerms = true;
    }

    // ------------------------------------------------------------------ estado por jugador

    private void load(Player p) {
        JsonElement saved = plugin.data().read(p.getUniqueId(), json -> json == null ? null : json.get(DATA_KEY));
        EvolutionState st = EvolutionState.fromJson(saved, cfg.ranks);
        players.put(p.getUniqueId(), st);
        if (st.fresh) {
            save(p.getUniqueId(), st);
            if (cfg.assignStart) applyGroup(p.getUniqueId(), p.getName(), cfg.ranks.get(0));
        }
        check(p);
    }

    /** Estado de un jugador conectado o, si no, el guardado (copia de solo lectura). */
    private EvolutionState state(UUID uuid) {
        EvolutionState st = players.get(uuid);
        if (st != null) return st;
        JsonElement saved = plugin.data().read(uuid, json -> json == null || !json.has(DATA_KEY) ? null : json.get(DATA_KEY).deepCopy());
        return EvolutionState.fromJson(saved, cfg.ranks);
    }

    private void save(UUID uuid, EvolutionState st) {
        JsonObject json = st.toJson(cfg.ranks);
        plugin.data().mutate(uuid, j -> j.add(DATA_KEY, json));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        // el núcleo guarda en MONITOR después de llamar a los contributors; se suelta un tick después
        UUID uuid = e.getPlayer().getUniqueId();
        scheduler().later(2L, () -> {
            if (Bukkit.getPlayer(uuid) == null) players.remove(uuid);
        });
    }

    // ------------------------------------------------------------------ requisitos y ascensos

    /**
     * Valor de un requisito: el contador del evento o la estadística (en vivo si está conectado y es el hilo
     * principal; si no, la guardada, para no tocar Bukkit desde la web o un placeholder asíncrono).
     */
    private double value(UUID uuid, EvolutionState st, Objective o) {
        if (o.type() == Objective.Type.EVENT) return st.count(o.toString());
        StatType t = StatType.parse(o.key());
        if (stats == null || t == null) return 0;
        Player online = Bukkit.isPrimaryThread() ? Bukkit.getPlayer(uuid) : null;
        double v = online != null ? stats.current(online, t) : stats.cached(uuid, t);
        return Double.isNaN(v) ? 0 : v;
    }

    /** Sube al jugador los rangos que ya cumple, de uno en uno. Hilo principal. */
    private void check(Player p) {
        UUID uuid = p.getUniqueId();
        EvolutionState st = players.get(uuid);
        if (st == null) return;
        int from = st.rank;
        int to = EvolutionMath.reachable(cfg.ranks, from, o -> value(uuid, st, o));
        if (to == from) return;
        for (int i = from + 1; i <= to; i++) rankUp(p, st, cfg.ranks.get(i - 1), cfg.ranks.get(i));
        save(uuid, st);
        applyGroup(uuid, p.getName(), cfg.ranks.get(to));
    }

    private void rankUp(Player p, EvolutionState st, RankDef from, RankDef to) {
        st.rank = to.position();
        boolean reward = to.position() > st.rewarded;
        String given = null;
        if (reward) {
            st.rewarded = to.position();
            if (!to.rewards().isEmpty()) given = plugin.rewards().giveLines(p, p.getName(), to.rewards(), "settings/evolution.yml ranks." + to.id());
        }
        String rewardText = !reward ? "" : !to.rewardText().isEmpty() ? to.rewardText() : given == null ? "" : given;
        String fallback = i18n().defaultLanguage();
        i18n().send(p, "evolution.rank-up", "rank", to.name(i18n().locale(p), fallback), "reward", rewardText.isEmpty() ? "-" : rewardText);
        if (cfg.announce) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (o != p) i18n().send(o, "evolution.broadcast", "player", p.getName(), "rank", to.name(i18n().locale(o), fallback));
            }
        }
        if (cfg.webToast) {
            plugin.api().web().notify("evolution", p.getName(), Text.strip(Text.color(i18n().trDefault("evolution.broadcast",
                    "player", p.getName(), "rank", to.name(fallback, fallback)))), "ok");
        }
        events().post(new EvolutionRankUpEvent(p.getUniqueId(), p.getName(), from, to, reward));
    }

    /** Pone al jugador en el grupo del rango dentro del track (comando de consola de LuckPerms). */
    private void applyGroup(UUID uuid, String name, RankDef rank) {
        if (!luckPerms) return;
        String cmd = cfg.command.replace("{uuid}", uuid.toString()).replace("{player}", name == null ? uuid.toString() : name)
                .replace("{track}", cfg.track).replace("{group}", rank.group());
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    // ------------------------------------------------------------------ eventos (QuestEvents)

    @Override
    public boolean listens(String event) {
        return byEvent.containsKey(event);
    }

    @Override
    public void count(Player p, String event, String what, int amount) {
        List<Objective> list = byEvent.get(event);
        EvolutionState st = players.get(p.getUniqueId());
        if (list == null || st == null || amount <= 0) return;
        boolean changed = false;
        for (Objective o : list) {
            if (!o.matches(event, what)) continue;
            st.add(o.toString(), amount);
            changed = true;
        }
        if (changed) check(p);
    }

    @Override
    public void scheduleSync(Runnable task) {
        scheduler().sync(task);
    }

    // ------------------------------------------------------------------ vistas (comando, menú, web)

    public List<RankDef> ranks() {
        return cfg.ranks;
    }

    /** Situación del jugador (conectado o no) con los textos en {@code lang}. */
    public View view(UUID uuid, String lang) {
        EvolutionState st = state(uuid);
        RankDef rank = cfg.ranks.get(Math.min(st.rank, cfg.ranks.size() - 1));
        RankDef next = EvolutionMath.next(cfg.ranks, rank.position());
        if (next == null) return new View(rank, null, List.of(), 1);
        double[] values = EvolutionMath.values(next, o -> value(uuid, st, o));
        return new View(rank, next, parts(next, values, lang), EvolutionMath.ratio(next, values));
    }

    /** Requisitos de un rango; {@code values} null = sin progreso (solo la meta). */
    public List<Part> parts(RankDef rank, double[] values, String lang) {
        List<Part> out = new ArrayList<>(rank.goals().size());
        for (int i = 0; i < rank.goals().size(); i++) {
            QuestDef.Goal g = rank.goals().get(i);
            StatType t = g.objective().type() == Objective.Type.STAT ? StatType.parse(g.objective().key()) : null;
            double v = values == null ? 0 : Math.min(values[i], g.amount());
            out.add(new Part(g, v, description(lang, g.objective(), t, format(t, g.amount())), format(t, v), format(t, g.amount())));
        }
        return out;
    }

    private static String format(StatType t, double v) {
        return t != null ? t.format(v) : String.valueOf((long) v);
    }

    private String description(String lang, Objective o, StatType t, String goal) {
        if (o.type() == Objective.Type.STAT) {
            return i18n().tr(lang, "evolution.objective.stat", "stat", t == null ? o.key() : i18n().tr(lang, "stats.names." + t.key), "goal", goal);
        }
        if (o.filter() == null) {
            String key = "quests.objective." + o.key() + (o.key().equals("chat") || o.key().equals("fish") || o.key().equals("enchant") ? "" : "-any");
            return i18n().tr(lang, key, "goal", goal);
        }
        return i18n().tr(lang, "quests.objective." + o.key(), "goal", goal, "target", o.filter().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    /** JSON para /api/evolution y el perfil: la lista de rangos y, con jugador, su situación. */
    public JsonObject toApi(UUID uuid, String lang) {
        if (lang == null || !i18n().isAvailable(lang)) lang = i18n().defaultLanguage();
        String fallback = i18n().defaultLanguage();
        JsonObject out = new JsonObject();
        JsonArray arr = new JsonArray();
        for (RankDef r : cfg.ranks) {
            JsonObject o = rankJson(r, lang, fallback);
            o.add("objectives", partsJson(parts(r, null, lang), false));
            arr.add(o);
        }
        out.add("ranks", arr);
        out.addProperty("total", cfg.ranks.size());
        if (uuid == null) return out;
        View v = view(uuid, lang);
        out.addProperty("rank", v.rank().id());
        out.addProperty("rank_name", plain(v.rank().name(lang, fallback)));
        out.addProperty("position", v.rank().position() + 1);
        out.addProperty("max", v.next() == null);
        out.addProperty("percent", v.percent());
        if (v.next() != null) {
            JsonObject n = rankJson(v.next(), lang, fallback);
            n.add("objectives", partsJson(v.parts(), true));
            out.add("next", n);
        }
        return out;
    }

    private static JsonObject rankJson(RankDef r, String lang, String fallback) {
        JsonObject o = new JsonObject();
        o.addProperty("id", r.id());
        o.addProperty("name", plain(r.name(lang, fallback)));
        o.addProperty("position", r.position() + 1);
        o.addProperty("icon", r.icon());
        o.addProperty("rewards", r.rewardText());
        return o;
    }

    private static JsonArray partsJson(List<Part> parts, boolean progress) {
        JsonArray arr = new JsonArray();
        for (Part p : parts) {
            JsonObject x = new JsonObject();
            x.addProperty("objective", p.goal().objective().toString());
            x.addProperty("description", plain(p.description()));
            x.addProperty("goal", p.goal().amount());
            x.addProperty("goal_text", p.goalText());
            if (progress) {
                x.addProperty("progress", p.value());
                x.addProperty("progress_text", p.valueText());
                x.addProperty("percent", QuestMath.percent(p.ratio()));
                x.addProperty("done", p.done());
            }
            arr.add(x);
        }
        return arr;
    }

    private static String plain(String s) {
        return Text.strip(Text.color(s));
    }

    // ------------------------------------------------------------------ comando

    private void onCommand(CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "" -> {
                if (sender instanceof Player p) show(sender, p.getUniqueId(), p.getName());
                else i18n().send(sender, "general.players-only");
            }
            case "ranks", "rangos" -> listRanks(sender);
            case "set", "reset" -> admin(sender, sub, args);
            default -> {
                if (!sender.hasPermission(ExtrasPerms.EVOLUTION_ADMIN)) {
                    i18n().send(sender, "general.no-permission");
                    return;
                }
                UUID uuid = plugin.data().resolve(args[0]);
                if (uuid == null) i18n().send(sender, "general.player-offline", "player", args[0]);
                else show(sender, uuid, plugin.data().realName(args[0]));
            }
        }
    }

    private List<String> complete(CommandSender s, String[] a) {
        boolean admin = s.hasPermission(ExtrasPerms.EVOLUTION_ADMIN);
        if (a.length == 1) {
            List<String> out = new ArrayList<>(List.of("ranks"));
            if (admin) {
                out.addAll(List.of("set", "reset"));
                for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            }
            return out;
        }
        if (!admin) return List.of();
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (a.length == 2 && (sub.equals("set") || sub.equals("reset"))) return null;
        if (a.length == 3 && sub.equals("set")) return cfg.ranks.stream().map(RankDef::id).toList();
        return List.of();
    }

    private void show(CommandSender sender, UUID uuid, String name) {
        String lang = i18n().locale(sender);
        String fallback = i18n().defaultLanguage();
        View v = view(uuid, lang);
        i18n().send(sender, "evolution.header", "player", name);
        i18n().send(sender, "evolution.current", "rank", v.rank().name(lang, fallback),
                "position", v.rank().position() + 1, "total", cfg.ranks.size());
        if (v.next() == null) {
            i18n().send(sender, "evolution.max");
            return;
        }
        i18n().send(sender, "evolution.next", "rank", v.next().name(lang, fallback), "progress", v.percent());
        for (Part part : v.parts()) {
            i18n().send(sender, part.done() ? "evolution.line-done" : "evolution.line",
                    "progress", part.valueText(), "goal", part.goalText(), "value", part.description());
        }
        if (!v.next().rewardText().isEmpty()) i18n().send(sender, "evolution.reward", "reward", v.next().rewardText());
    }

    private void listRanks(CommandSender sender) {
        String lang = i18n().locale(sender);
        String fallback = i18n().defaultLanguage();
        int mine = sender instanceof Player p ? state(p.getUniqueId()).rank : -1;
        i18n().send(sender, "evolution.ranks-header", "total", cfg.ranks.size());
        for (RankDef r : cfg.ranks) {
            String req = r.position() == 0 ? i18n().tr(lang, "evolution.start")
                    : String.join(", ", parts(r, null, lang).stream().map(Part::description).toList());
            i18n().send(sender, r.position() <= mine ? "evolution.ranks-line-done" : "evolution.ranks-line",
                    "position", r.position() + 1, "rank", r.name(lang, fallback), "value", req);
        }
    }

    private void admin(CommandSender sender, String sub, String[] args) {
        if (!sender.hasPermission(ExtrasPerms.EVOLUTION_ADMIN)) {
            i18n().send(sender, "general.no-permission");
            return;
        }
        boolean set = sub.equals("set");
        RankDef target = set ? (args.length < 3 ? null : cfg.rank(args[2])) : cfg.ranks.get(0);
        if (args.length < 2 || target == null) {
            i18n().send(sender, "general.usage", "usage", set ? "/lpa evolucion set <jugador> <rango>" : "/lpa evolucion reset <jugador>");
            return;
        }
        UUID uuid = plugin.data().resolve(args[1]);
        if (uuid == null) {
            i18n().send(sender, "general.player-offline", "player", args[1]);
            return;
        }
        String name = plugin.data().realName(args[1]);
        EvolutionState st = state(uuid);
        st.rank = target.position();
        // lo puesto a mano no se premia, ni tampoco después: las recompensas nunca se repiten ni se regalan
        st.rewarded = Math.max(st.rewarded, target.position());
        if (!set) st.clearCounters();
        save(uuid, st);
        applyGroup(uuid, name, target);
        String lang = i18n().locale(sender);
        i18n().send(sender, set ? "evolution.set" : "evolution.reset", "player", name, "rank", target.name(lang, i18n().defaultLanguage()));
    }

    // ------------------------------------------------------------------ placeholders

    /** evolution_rank, _rank_id, _next, _next_id, _progress, _percent, _position, _total. */
    private String placeholder(OfflinePlayer p, String token) {
        String t = token.substring("evolution_".length());
        if (t.equals("total")) return String.valueOf(cfg.ranks.size());
        if (p == null) return "";
        Player online = p.getPlayer();
        String lang = online != null ? i18n().locale(online) : i18n().defaultLanguage();
        String fallback = i18n().defaultLanguage();
        View v = view(p.getUniqueId(), lang);
        return switch (t) {
            case "rank" -> Text.color(v.rank().name(lang, fallback));
            case "rank_id" -> v.rank().id();
            case "position" -> String.valueOf(v.rank().position() + 1);
            case "next" -> Text.color(v.next() == null ? i18n().tr(lang, "evolution.max-name") : v.next().name(lang, fallback));
            case "next_id" -> v.next() == null ? "" : v.next().id();
            case "percent" -> String.valueOf(v.percent());
            case "progress" -> Text.color(bar(v.next() == null ? 1 : v.ratio()));
            default -> null;
        };
    }
}
