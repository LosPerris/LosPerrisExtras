package me.gordi.losperrisextras.module.titles;

import me.gordi.losperrisextras.ExtrasPerms;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.PlayerResetEvent;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.text.Text;
import me.gordi.losperrisextras.module.seasons.SeasonEndedEvent;
import me.gordi.mineapi.module.stats.StatsModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Títulos por estadísticas (settings/titles.yml): "Minero Legendario" al romper 100 000 bloques, campeón
 * de temporada, títulos por permiso... El jugador elige el activo con {@code /lpa title} o el menú.
 *
 * <p>Datos en el JSON del jugador: {@code titles} (lista de ids conseguidos) y {@code title}
 * (activo). Coste: cada {@code titles.check-interval} s se comparan los valores en vivo de los
 * conectados con los títulos que aún no tienen (O(conectados × títulos pendientes), sin E/S).
 * El prefijo del chat se resuelve de un mapa precalculado: el evento asíncrono no toca Bukkit.</p>
 */
public final class TitlesModule extends ExtrasModule implements Listener {

    public static final String ID = "titles";
    /** Página de /lpa menu. */
    public static final String MENU_PAGE = "titles";
    public static final String OWNED_KEY = "titles";
    public static final String ACTIVE_KEY = "title";

    /** Vista de un título para menú, comando y web. */
    public record View(TitleDef def, String name, boolean owned, boolean active, double progress, String requirement) {
    }

    private Map<String, TitleDef> defs = Map.of();
    private final Map<UUID, Set<String>> owned = new ConcurrentHashMap<>();
    private final Map<UUID, String> active = new ConcurrentHashMap<>();
    /** Prefijo ya coloreado por jugador (para el chat asíncrono y los placeholders). */
    private final Map<UUID, String> prefixes = new ConcurrentHashMap<>();
    private StatsModule stats;
    private String format;
    private boolean chatPrefix;
    private boolean tabPrefix;
    private boolean announce;
    private boolean autoSelect;

    public TitlesModule(LosPerrisExtras plugin) {
        super(plugin, ID, StatsModule.ID);
    }

    @Override
    protected void onEnable() {
        stats = plugin.api().stats();
        format = config().getString("format", "&8[&r{title}&8] ");
        chatPrefix = config().getBoolean("chat-prefix", false);
        tabPrefix = config().getBoolean("tab-prefix", false);
        announce = config().getBoolean("announce", true);
        autoSelect = config().getBoolean("auto-select", true);
        Map<String, TitleDef> map = new LinkedHashMap<>();
        ConfigurationSection root = config().getConfigurationSection("titles");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                TitleDef d = TitleDef.parse(id, root.getConfigurationSection(id), log()::warning);
                if (d != null) map.put(d.id(), d);
            }
        }
        defs = Collections.unmodifiableMap(map);
        if (defs.isEmpty()) {
            log().info("settings/titles.yml no tiene títulos válidos: módulo inactivo.");
            return;
        }
        listen(this);
        subscribe(PlayerDataReadyEvent.class, e -> load(e.player()));
        subscribe(PlayerResetEvent.class, e -> {
            owned.remove(e.uuid());
            active.remove(e.uuid());
            prefixes.remove(e.uuid());
        });
        if (defs.values().stream().anyMatch(d -> d.kind() == TitleDef.Kind.SEASON)) {
            subscribe(SeasonEndedEvent.class, e -> plugin.scheduler().sync(() -> onSeasonEnded(e.result())));
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.data().isLoaded(p.getUniqueId())) load(p);
        }
        if (defs.values().stream().anyMatch(d -> d.kind() == TitleDef.Kind.STAT)) {
            long period = Math.max(5, config().getInt("check-interval", 60)) * 20L;
            syncTimer("titles", 100L, period, this::check);
        }
        placeholder("title", (p, token) -> resolve(p, token));
        command(SubCommand.of("title").aliases("titulo", "titles", "titulos")
                .executes(this::onCommand)
                .completes((s, a) -> {
                    if (a.length == 1) {
                        List<String> out = new ArrayList<>(List.of("list", "set", "clear"));
                        if (s.hasPermission(ExtrasPerms.TITLES_ADMIN)) out.addAll(List.of("give", "take"));
                        return out;
                    }
                    if (a.length == 2 && "set".equalsIgnoreCase(a[0]) && s instanceof Player p) return List.copyOf(available(p));
                    if (a.length == 2 && ("give".equalsIgnoreCase(a[0]) || "take".equalsIgnoreCase(a[0]))) return null;
                    if (a.length == 3) return List.copyOf(defs.keySet());
                    return List.of();
                }).build());
        TitlesHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        if (tabPrefix) for (Player p : Bukkit.getOnlinePlayers()) p.setPlayerListName(null);
        owned.clear();
        active.clear();
        prefixes.clear();
        defs = Map.of();
    }

    // ------------------------------------------------------------------ datos

    @SuppressWarnings("unchecked")
    private void load(Player p) {
        UUID uuid = p.getUniqueId();
        Object[] data = plugin.data().read(uuid, json -> new Object[]{ownedOf(json), PlayerDataService.str(json, ACTIVE_KEY)});
        Set<String> set = ConcurrentHashMap.newKeySet();
        set.addAll((Set<String>) data[0]);
        owned.put(uuid, set);
        String a = (String) data[1];
        if (a != null && defs.containsKey(a)) active.put(uuid, a);
        else active.remove(uuid);
        check(p);
        refresh(p);
    }

    private static Set<String> ownedOf(JsonObject json) {
        Set<String> out = new LinkedHashSet<>();
        if (json != null && json.has(OWNED_KEY) && json.get(OWNED_KEY).isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray(OWNED_KEY)) out.add(e.getAsString());
        }
        return out;
    }

    private void store(UUID uuid, Set<String> ids, String act) {
        plugin.data().mutate(uuid, json -> {
            JsonArray arr = new JsonArray();
            for (String id : ids) arr.add(id);
            json.add(OWNED_KEY, arr);
            if (act == null) json.remove(ACTIVE_KEY);
            else json.addProperty(ACTIVE_KEY, act);
        });
    }

    /** Ids que el jugador puede usar (guardados + los de permiso que tenga). */
    public Set<String> available(Player p) {
        Set<String> out = new LinkedHashSet<>();
        Set<String> mine = owned.getOrDefault(p.getUniqueId(), Set.of());
        for (TitleDef d : defs.values()) {
            if (mine.contains(d.id()) || (d.kind() == TitleDef.Kind.PERMISSION && p.hasPermission(d.permission()))) out.add(d.id());
        }
        return out;
    }

    /** Recalcula el prefijo del jugador (y la tabla si está activada). Hilo principal. */
    private void refresh(Player p) {
        String id = active.get(p.getUniqueId());
        TitleDef d = id == null ? null : defs.get(id);
        if (d != null && d.kind() == TitleDef.Kind.PERMISSION && !p.hasPermission(d.permission())) d = null;
        String prefix = d == null ? "" : Text.color(TitleMath.format(format, d.name(i18n().defaultLanguage(), i18n().defaultLanguage())));
        if (prefix.isEmpty()) prefixes.remove(p.getUniqueId());
        else prefixes.put(p.getUniqueId(), prefix);
        if (tabPrefix) p.setPlayerListName(prefix.isEmpty() ? null : prefix + p.getName());
    }

    // ------------------------------------------------------------------ desbloqueo

    private void check() {
        for (Player p : Bukkit.getOnlinePlayers()) check(p);
    }

    private void check(Player p) {
        Set<String> mine = owned.get(p.getUniqueId());
        if (mine == null) return;
        List<TitleDef> fresh = TitleMath.newlyUnlocked(defs.values(), mine, d -> stats.current(p, d.stat()));
        for (TitleDef d : fresh) unlock(p.getUniqueId(), p.getName(), d);
    }

    /** Da un título (hilo principal). @return false si ya lo tenía */
    public boolean unlock(UUID uuid, String name, TitleDef d) {
        Set<String> mine = owned.get(uuid);
        Player online = Bukkit.getPlayer(uuid);
        if (mine == null) {
            // desconectado: se escribe directamente en su JSON
            Set<String> ids = plugin.data().read(uuid, TitlesModule::ownedOf);
            if (ids == null || !ids.add(d.id())) return false;
            String act = plugin.data().read(uuid, j -> PlayerDataService.str(j, ACTIVE_KEY));
            store(uuid, ids, act);
            events().post(new TitleUnlockedEvent(uuid, name, d));
            return true;
        }
        if (!mine.add(d.id())) return false;
        String act = active.get(uuid);
        if (act == null && autoSelect) {
            act = d.id();
            active.put(uuid, act);
        }
        store(uuid, mine, act);
        if (online != null) {
            refresh(online);
            i18n().send(online, "titles.unlocked", "title", d.name(i18n().locale(online), i18n().defaultLanguage()));
        }
        if (announce) {
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.getUniqueId().equals(uuid)) continue;
                i18n().send(other, "titles.broadcast", "player", name, "title", d.name(i18n().locale(other), i18n().defaultLanguage()));
            }
        }
        events().post(new TitleUnlockedEvent(uuid, name, d));
        return true;
    }

    private void onSeasonEnded(JsonObject result) {
        if (!result.has("winners")) return;
        Map<UUID, Integer> best = new HashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : result.getAsJsonObject("winners").entrySet()) {
            JsonArray arr = e.getValue().getAsJsonArray();
            for (int i = 0; i < arr.size(); i++) {
                JsonObject o = arr.get(i).getAsJsonObject();
                if (!o.has("uuid")) continue;
                UUID u = UUID.fromString(o.get("uuid").getAsString());
                best.merge(u, i + 1, Math::min);
                names.put(u, o.get("name").getAsString());
            }
        }
        for (Map.Entry<UUID, Integer> e : best.entrySet()) {
            for (TitleDef d : TitleMath.seasonTitles(defs.values(), e.getValue())) unlock(e.getKey(), names.get(e.getKey()), d);
        }
    }

    // ------------------------------------------------------------------ selección

    /** Activa un título (o lo quita con null). @return false si no lo puede usar */
    public boolean select(Player p, String id) {
        if (id != null && !available(p).contains(id)) return false;
        if (id == null) active.remove(p.getUniqueId());
        else active.put(p.getUniqueId(), id);
        Set<String> mine = owned.getOrDefault(p.getUniqueId(), Set.of());
        store(p.getUniqueId(), mine, id);
        refresh(p);
        return true;
    }

    /** Lista para el menú y el comando (en el idioma del jugador). */
    public List<View> views(Player p) {
        String lang = i18n().locale(p);
        Set<String> avail = available(p);
        String act = active.get(p.getUniqueId());
        List<View> out = new ArrayList<>();
        for (TitleDef d : defs.values()) {
            double cur = d.kind() == TitleDef.Kind.STAT ? stats.current(p, d.stat()) : 0;
            out.add(new View(d, d.name(lang, i18n().defaultLanguage()), avail.contains(d.id()), d.id().equals(act),
                    avail.contains(d.id()) ? 1 : TitleMath.progress(d, cur), requirement(lang, d, cur)));
        }
        return out;
    }

    private String requirement(String lang, TitleDef d, double current) {
        return switch (d.kind()) {
            case STAT -> i18n().tr(lang, "titles.requirement.stat", "stat", i18n().tr(lang, "stats.names." + d.stat().key),
                    "progress", d.stat().format(Math.min(current, d.value())), "goal", d.stat().format(d.value()));
            case SEASON -> i18n().tr(lang, "titles.requirement.season", "position", d.seasonTop());
            case PERMISSION -> i18n().tr(lang, "titles.requirement.permission");
        };
    }

    // ------------------------------------------------------------------ chat

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        if (!chatPrefix) return;
        String prefix = prefixes.get(e.getPlayer().getUniqueId());
        if (prefix != null) e.setFormat(prefix.replace("%", "%%") + e.getFormat());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        owned.remove(u);
        active.remove(u);
        prefixes.remove(u);
    }

    // ------------------------------------------------------------------ comando

    private void onCommand(CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "give", "take" -> admin(sender, sub, args);
            case "set", "usar" -> {
                if (!(sender instanceof Player p)) {
                    i18n().send(sender, "general.players-only");
                    return;
                }
                if (args.length < 2) {
                    i18n().send(sender, "general.usage", "usage", "/lpa title set <id>");
                    return;
                }
                String id = args[1].toLowerCase(Locale.ROOT);
                if (select(p, id)) i18n().send(p, "titles.selected", "title", defs.get(id).name(i18n().locale(p), i18n().defaultLanguage()));
                else i18n().send(p, "titles.not-owned");
            }
            case "clear", "quitar" -> {
                if (sender instanceof Player p) {
                    select(p, null);
                    i18n().send(p, "titles.cleared");
                } else {
                    i18n().send(sender, "general.players-only");
                }
            }
            case "" -> {
                if (!(sender instanceof Player p) || !plugin.api().menus().open(p, p, MENU_PAGE, 0)) list(sender);
            }
            default -> list(sender);
        }
    }

    private void list(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.color(i18n().tr(sender, "titles.header", "obtained", "-", "total", defs.size())));
            for (TitleDef d : defs.values()) sender.sendMessage(Text.color("&7 • &f" + d.id() + " &8- " + d.name(i18n().locale(sender), i18n().defaultLanguage())));
            return;
        }
        List<View> views = views(p);
        long got = views.stream().filter(View::owned).count();
        p.sendMessage(Text.color(i18n().tr(p, "titles.header", "obtained", got, "total", views.size())));
        for (View v : views) {
            String key = v.active() ? "titles.line-active" : v.owned() ? "titles.line-owned" : "titles.line-locked";
            p.sendMessage(Text.color(i18n().tr(p, key, "title", v.name(), "value", v.def().id(), "progress", v.requirement())));
        }
    }

    private void admin(CommandSender sender, String sub, String[] args) {
        if (!sender.hasPermission(ExtrasPerms.TITLES_ADMIN)) {
            i18n().send(sender, "general.no-permission");
            return;
        }
        if (args.length < 3 || !defs.containsKey(args[2].toLowerCase(Locale.ROOT))) {
            i18n().send(sender, "general.usage", "usage", "/lpa title " + sub + " <jugador> <id>");
            return;
        }
        UUID uuid = plugin.data().resolve(args[1]);
        if (uuid == null) {
            i18n().send(sender, "general.player-offline", "player", args[1]);
            return;
        }
        TitleDef d = defs.get(args[2].toLowerCase(Locale.ROOT));
        String name = plugin.data().realName(args[1]);
        if ("give".equals(sub)) {
            unlock(uuid, name, d);
        } else {
            Set<String> mine = owned.get(uuid);
            Set<String> ids = mine != null ? mine : plugin.data().read(uuid, TitlesModule::ownedOf);
            if (ids != null) {
                ids.remove(d.id());
                String act = mine != null ? active.get(uuid) : plugin.data().read(uuid, j -> PlayerDataService.str(j, ACTIVE_KEY));
                if (d.id().equals(act)) {
                    act = null;
                    active.remove(uuid);
                }
                store(uuid, ids, act);
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) refresh(online);
            }
        }
        i18n().send(sender, "titles.admin-done", "player", name, "title", d.id());
    }

    // ------------------------------------------------------------------ placeholders y API

    /** title (con formato), title_name, title_id, titles_unlocked, titles_total. */
    private String resolve(OfflinePlayer p, String token) {
        UUID uuid = p == null ? null : p.getUniqueId();
        switch (token) {
            case "titles_total": return String.valueOf(defs.size());
            case "title": return uuid == null ? "" : prefixes.getOrDefault(uuid, "");
            case "title_id": {
                if (uuid == null) return "";
                String a = active.get(uuid);
                return a == null ? "" : a;
            }
            case "title_name": {
                if (uuid == null) return "";
                String a = active.get(uuid);
                TitleDef d = a == null ? null : defs.get(a);
                return d == null ? "" : Text.color(d.name(i18n().defaultLanguage(), i18n().defaultLanguage()));
            }
            case "titles_unlocked": {
                if (uuid == null) return "0";
                Set<String> mine = owned.get(uuid);
                if (mine != null) return String.valueOf(mine.size());
                Set<String> ids = plugin.data().read(uuid, TitlesModule::ownedOf);
                return String.valueOf(ids == null ? 0 : ids.size());
            }
            default: return null;
        }
    }

    public Map<String, TitleDef> definitions() {
        return defs;
    }

    /** JSON para la web: catálogo y, si hay jugador, los suyos y el activo. */
    public JsonObject json(String player, String lang) {
        JsonObject out = new JsonObject();
        UUID uuid = player == null ? null : plugin.data().resolve(player);
        Set<String> mine = uuid == null ? Set.of() : plugin.data().read(uuid, TitlesModule::ownedOf);
        String act = uuid == null ? null : plugin.data().read(uuid, j -> PlayerDataService.str(j, ACTIVE_KEY));
        JsonArray arr = new JsonArray();
        for (TitleDef d : defs.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", d.id());
            o.addProperty("name", Text.strip(Text.color(d.name(lang, i18n().defaultLanguage()))));
            o.addProperty("kind", d.kind().name().toLowerCase(Locale.ROOT));
            if (d.stat() != null) {
                o.addProperty("stat", d.stat().key);
                o.addProperty("value", d.value());
            }
            if (d.seasonTop() > 0) o.addProperty("season_top", d.seasonTop());
            o.addProperty("icon", d.icon());
            o.addProperty("owned", mine != null && mine.contains(d.id()));
            arr.add(o);
        }
        out.add("titles", arr);
        if (act != null && defs.containsKey(act)) {
            out.addProperty("active", act);
            out.addProperty("active_name", Text.strip(Text.color(defs.get(act).name(lang, i18n().defaultLanguage()))));
        }
        return out;
    }
}
