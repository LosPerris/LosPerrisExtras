package me.gordi.losperrisextras.module.moderation;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.data.DataDir;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.losperrisextras.module.moderation.SanctionStore.Sanction;
import me.gordi.losperrisextras.module.moderation.SanctionStore.Type;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.ban.ProfileBanList;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Moderación desde el perfil del dashboard o con /lpa mod: expulsar, silenciar (con duración),
 * banear (permanente o temporal), advertir, y su historial. Los baneos usan la lista de baneos
 * del servidor (compatibles con /pardon); los silencios viven en memoria con copia en disco.
 */
public final class ModerationModule extends ExtrasModule implements Listener {

    public static final String ID = "moderation";
    public static final List<String> ACTIONS = List.of("kick", "warn", "mute", "unmute", "ban", "unban");

    private SanctionStore store;
    private Set<String> mutedCommands = Set.of();

    /** Resultado de una acción: code HTTP (200, 400, 404, 409). */
    public record Outcome(int code, String error, String player, Sanction sanction) {
        static Outcome fail(int code, String error) {
            return new Outcome(code, error, null, null);
        }
    }

    public ModerationModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        store = new SanctionStore(new File(plugin.getDataFolder(), DataDir.NAME + "/sanctions"),
                config().getInt("history-max", 100), log());
        store.loadMutes(System.currentTimeMillis());
        Set<String> cmds = new HashSet<>();
        for (String s : config().getStringList("muted-blocked-commands")) cmds.add(s.toLowerCase(Locale.ROOT).replace("/", "").trim());
        mutedCommands = cmds;
        listen(this);
        command(SubCommand.of("mod").aliases("moderation", "sanction")
                .permission(ExtrasPerms.MODERATION)
                .minArgs(2)
                .executes(this::onCommand)
                .completes((sender, args) -> {
                    if (args.length == 1) {
                        List<String> l = new ArrayList<>(ACTIONS);
                        l.add("history");
                        return l;
                    }
                    if (args.length == 2) return null; // nombres de jugadores
                    if (args.length == 3 && List.of("mute", "ban").contains(args[0].toLowerCase(Locale.ROOT))) return List.of("10m", "1h", "1d", "7d", "perm");
                    return List.of();
                }).build());
        ModerationHooks.register(this, plugin);
    }

    @Override
    protected void onDisable() {
        SanctionStore s = store;
        if (s != null) s.saveMutes();
        store = null;
    }

    // ------------------------------------------------------------------ cumplimiento

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        long until = store.muteUntil(e.getPlayer().getUniqueId(), System.currentTimeMillis());
        if (until == SanctionStore.NOT_MUTED) return;
        e.setCancelled(true);
        i18n().send(e.getPlayer(), "moderation.muted-chat", "duration", remaining(until));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        if (mutedCommands.isEmpty()) return;
        long until = store.muteUntil(e.getPlayer().getUniqueId(), System.currentTimeMillis());
        if (until == SanctionStore.NOT_MUTED) return;
        String msg = e.getMessage();
        int space = msg.indexOf(' ');
        String root = (space < 0 ? msg.substring(1) : msg.substring(1, space)).toLowerCase(Locale.ROOT);
        int colon = root.indexOf(':');
        if (colon >= 0) root = root.substring(colon + 1);
        if (!mutedCommands.contains(root)) return;
        e.setCancelled(true);
        i18n().send(e.getPlayer(), "moderation.muted-chat", "duration", remaining(until));
    }

    private static String remaining(long until) {
        return until == 0 ? "∞" : Durations.format(until - System.currentTimeMillis());
    }

    // ------------------------------------------------------------------ acciones (hilo principal)

    /**
     * Aplica una sanción.
     *
     * @param duration texto como "1h30m"; vacío = permanente (mute/ban)
     */
    public Outcome apply(String action, String target, String reason, String duration, String by) {
        String act = action == null ? "" : action.toLowerCase(Locale.ROOT);
        if (!ACTIONS.contains(act)) return Outcome.fail(400, "Invalid 'action'. Allowed: " + String.join(", ", ACTIONS));
        long millis;
        try {
            millis = Durations.parse(duration);
        } catch (IllegalArgumentException e) {
            return Outcome.fail(400, "Invalid 'duration' (examples: 30m, 2h, 7d, perm)");
        }
        Player online = target == null ? null : Bukkit.getPlayerExact(target);
        UUID uuid = online != null ? online.getUniqueId() : plugin.data().resolve(target);
        if (uuid == null) return Outcome.fail(404, "Player not found");
        String name = online != null ? online.getName() : nameOf(target);
        String why = reason == null || reason.isBlank() ? i18n().trDefault("moderation.no-reason") : clip(reason);
        long now = System.currentTimeMillis();
        long until = millis == Durations.PERMANENT ? 0 : now + millis;
        Sanction s;
        switch (act) {
            case "kick" -> {
                if (online == null) return Outcome.fail(409, "Player is not online");
                online.kickPlayer(Text.color(i18n().tr(online, "moderation.kick-screen", "reason", why)));
                s = new Sanction(Type.KICK, why, by, now, 0);
            }
            case "warn" -> {
                if (online != null) i18n().send(online, "moderation.warned", "reason", why);
                s = new Sanction(Type.WARN, why, by, now, 0);
            }
            case "mute" -> {
                store.setMute(uuid, until);
                if (online != null) i18n().send(online, "moderation.muted", "duration", remaining(until), "reason", why);
                s = new Sanction(Type.MUTE, why, by, now, until);
            }
            case "unmute" -> {
                if (!store.clearMute(uuid)) return Outcome.fail(409, "Player is not muted");
                if (online != null) i18n().send(online, "moderation.unmuted");
                s = new Sanction(Type.UNMUTE, why, by, now, 0);
            }
            case "ban" -> {
                Date expires = until == 0 ? null : new Date(until);
                if (online != null) {
                    online.ban(why, expires, by, false);
                    online.kickPlayer(Text.color(i18n().tr(online, "moderation.ban-screen", "reason", why, "duration", remaining(until))));
                } else {
                    Bukkit.getOfflinePlayer(uuid).ban(why, expires, by);
                }
                s = new Sanction(Type.BAN, why, by, now, until);
            }
            default -> { // unban
                OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
                if (!op.isBanned()) return Outcome.fail(409, "Player is not banned");
                ProfileBanList list = Bukkit.getBanList(BanList.Type.PROFILE);
                list.pardon(op.getPlayerProfile());
                s = new Sanction(Type.UNBAN, why, by, now, 0);
            }
        }
        SanctionStore st = store;
        boolean muteChanged = s.type() == Type.MUTE || s.type() == Type.UNMUTE;
        scheduler().async(() -> {
            st.append(uuid, name, s);
            if (muteChanged) st.saveMutes();
        });
        notifyStaff(name, act, why, until, s.type());
        return new Outcome(200, null, name, s);
    }

    private void notifyStaff(String name, String action, String reason, long until, Type type) {
        boolean timed = type == Type.MUTE || type == Type.BAN;
        String dur = timed ? remaining(until) : "-";
        log().info("[Moderación] " + name + " " + action + " (" + dur + "): " + reason);
        if (config().getBoolean("notify-staff", true)) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.hasPermission(ExtrasPerms.MODERATION)) {
                    i18n().send(p, "moderation.staff", "player", name, "action", action, "duration", dur, "reason", reason);
                }
            }
        }
        if (config().getBoolean("discord", false)) {
            var discord = plugin.api().discord();
            if (discord.canSend()) {
                String title = i18n().trDefault("moderation.discord." + action, "player", name);
                String body = name + " — " + reason + (timed ? " (" + dur + ")" : "");
                discord.notice(title, body, name);
            }
        }
    }

    // ------------------------------------------------------------------ consultas (cualquier hilo)

    /** Estado y historial para el perfil (E/S: no llamar en el hilo principal). */
    public JsonObject status(String target) {
        UUID uuid = plugin.data().resolve(target);
        if (uuid == null) return null;
        long now = System.currentTimeMillis();
        JsonObject out = new JsonObject();
        out.addProperty("player", nameOf(target));
        long mute = store.muteUntil(uuid, now);
        out.addProperty("muted", mute != SanctionStore.NOT_MUTED);
        if (mute > 0) out.addProperty("muted_until", mute);
        boolean banned = Bukkit.getOfflinePlayer(uuid).isBanned();
        out.addProperty("banned", banned);
        List<Sanction> history = store.history(uuid);
        if (banned) {
            for (Sanction s : history) {
                if (s.type() == Type.BAN) {
                    if (s.until() > 0) out.addProperty("banned_until", s.until());
                    break;
                }
                if (s.type() == Type.UNBAN) break;
            }
        }
        int warns = 0;
        JsonArray arr = new JsonArray();
        for (Sanction s : history) {
            if (s.type() == Type.WARN) warns++;
            arr.add(s.toJson());
        }
        out.addProperty("warnings", warns);
        out.add("history", arr);
        return out;
    }

    public int activeMutes() {
        return store.activeMutes();
    }

    private String nameOf(String target) {
        String real = plugin.data().realName(target);
        return real != null ? real : target;
    }

    private static String clip(String reason) {
        String r = reason.replace('\n', ' ').replace('\r', ' ').trim();
        return r.length() > 200 ? r.substring(0, 200) : r;
    }

    // ------------------------------------------------------------------ /lpa mod

    private void onCommand(CommandSender sender, String[] args) {
        String action = args[0].toLowerCase(Locale.ROOT);
        String target = args[1];
        if ("history".equals(action)) {
            scheduler().async(() -> {
                JsonObject st = status(target);
                scheduler().sync(() -> showHistory(sender, target, st));
            });
            return;
        }
        int from = 2;
        String duration = "";
        if (("mute".equals(action) || "ban".equals(action)) && args.length > 2) {
            try {
                Durations.parse(args[2]);
                duration = args[2];
                from = 3;
            } catch (IllegalArgumentException ignored) {
                // no es una duración: forma parte del motivo
            }
        }
        String reason = args.length > from ? String.join(" ", java.util.Arrays.copyOfRange(args, from, args.length)) : "";
        Outcome o = apply(action, target, reason, duration, sender.getName());
        if (o.code() == 200) i18n().send(sender, "moderation.applied", "action", action, "player", o.player());
        else if (o.code() == 404) i18n().send(sender, "general.player-offline", "player", target);
        else sender.sendMessage(i18n().prefix() + "§c" + o.error());
    }

    private void showHistory(CommandSender sender, String target, JsonObject st) {
        if (st == null) {
            i18n().send(sender, "general.player-offline", "player", target);
            return;
        }
        JsonArray h = st.getAsJsonArray("history");
        i18n().send(sender, "moderation.history-header", "player", st.get("player").getAsString(), "count", h.size());
        if (h.isEmpty()) {
            i18n().send(sender, "moderation.history-empty");
            return;
        }
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");
        int shown = 0;
        for (var el : h) {
            if (shown++ >= 10) break;
            JsonObject o = el.getAsJsonObject();
            sender.sendMessage(Text.color(i18n().tr(sender, "moderation.history-line",
                    "date", fmt.format(new Date(o.get("at").getAsLong())),
                    "action", o.get("type").getAsString(),
                    "reason", o.get("reason").getAsString(),
                    "by", o.get("by").getAsString())));
        }
    }
}
