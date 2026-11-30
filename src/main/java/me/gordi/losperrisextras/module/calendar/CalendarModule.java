package me.gordi.losperrisextras.module.calendar;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Horarios: a {@code HH:mm} + días → mensaje (chat/Discord) y comandos de consola.
 * Discord puede usar el webhook del núcleo o uno propio por entrada, con imagen opcional.
 */
public final class CalendarModule extends ExtrasModule {

    public static final String ID = "calendar";
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private record Entry(String id, boolean enabled, LocalTime time, Set<DayOfWeek> days,
                         String chat, boolean discord, String discordWebhook, String discordImage,
                         String discordTitle, String title, String subtitle, List<String> commands) {
    }

    private ZoneId zone;
    private String defaultWebhook = "";
    private String defaultImage = "";
    private String defaultTitle = "";
    private List<Entry> entries = List.of();
    private final Map<String, String> lastRun = new HashMap<>();

    public CalendarModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        reloadSettings();
        long tick = Math.max(10, config().getInt("tick-seconds", 30)) * 20L;
        syncTimer("tick", tick, tick, this::tick);
        command(SubCommand.of("calendar")
                .permission(ExtrasPerms.CALENDAR_ADMIN)
                .executes(this::onCommand)
                .completes((s, a) -> {
                    if (a.length == 1) {
                        return new ArrayList<>(List.of("list", "run", "reload"));
                    }
                    if (a.length == 2 && "run".equalsIgnoreCase(a[0])) {
                        List<String> ids = new ArrayList<>();
                        for (Entry e : entries) ids.add(e.id);
                        return ids;
                    }
                    return List.of();
                })
                .build());
    }

    private void reloadSettings() {
        FileConfiguration c = config();
        String tz = c.getString("timezone", "system");
        try {
            zone = "system".equalsIgnoreCase(tz) || tz.isBlank() ? ZoneId.systemDefault() : ZoneId.of(tz);
        } catch (Exception e) {
            log().warning("calendar: timezone inválida '" + tz + "', se usa la del sistema.");
            zone = ZoneId.systemDefault();
        }
        ConfigurationSection discord = c.getConfigurationSection("discord");
        defaultWebhook = discord == null ? "" : blankToEmpty(discord.getString("webhook", ""));
        defaultImage = discord == null ? "" : blankToEmpty(discord.getString("image", ""));
        defaultTitle = discord == null ? "" : blankToEmpty(discord.getString("title", "Aviso del servidor"));
        if (defaultTitle.isBlank()) defaultTitle = "Aviso del servidor";

        Map<String, Entry> map = new LinkedHashMap<>();
        ConfigurationSection root = c.getConfigurationSection("entries");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(id);
                if (s == null) continue;
                Entry e = parse(id.toLowerCase(Locale.ROOT), s);
                if (e != null) map.put(e.id, e);
            }
        }
        entries = List.copyOf(map.values());
    }

    private Entry parse(String id, ConfigurationSection s) {
        boolean enabled = s.getBoolean("enabled", true);
        LocalTime time;
        try {
            time = LocalTime.parse(s.getString("time", "00:00").trim(), HM);
        } catch (Exception e) {
            log().warning("calendar: entries." + id + " time inválida; se ignora.");
            return null;
        }
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        List<String> rawDays = s.getStringList("days");
        if (rawDays.isEmpty()) {
            days.addAll(EnumSet.allOf(DayOfWeek.class));
        } else {
            for (String d : rawDays) {
                try {
                    days.add(DayOfWeek.valueOf(d.trim().toUpperCase(Locale.ROOT)));
                } catch (Exception ignored) {
                    log().warning("calendar: entries." + id + " día inválido: " + d);
                }
            }
        }
        if (days.isEmpty()) return null;
        ConfigurationSection msg = s.getConfigurationSection("message");
        String chat = msg == null ? "" : msg.getString("chat", "");
        boolean discord = msg != null && msg.getBoolean("discord", false);
        String discordWebhook = msg == null ? "" : blankToEmpty(msg.getString("discord-webhook", ""));
        String discordImage = msg == null ? "" : blankToEmpty(msg.getString("discord-image", ""));
        String discordTitle = msg == null ? "" : blankToEmpty(msg.getString("discord-title", ""));
        String title = msg == null ? "" : msg.getString("title", "");
        String subtitle = msg == null ? "" : msg.getString("subtitle", "");
        List<String> commands = s.getStringList("commands");
        return new Entry(id, enabled, time, Set.copyOf(days), chat, discord, discordWebhook, discordImage,
                discordTitle, title, subtitle, List.copyOf(commands));
    }

    private void tick() {
        LocalDate date = LocalDate.now(zone);
        LocalTime now = LocalTime.now(zone);
        DayOfWeek dow = date.getDayOfWeek();
        String dayKey = date.toString();
        for (Entry e : entries) {
            if (!e.enabled || !e.days.contains(dow)) continue;
            if (now.getHour() != e.time.getHour() || now.getMinute() != e.time.getMinute()) continue;
            String stamp = dayKey + "@" + e.time.format(HM);
            if (stamp.equals(lastRun.get(e.id))) continue;
            lastRun.put(e.id, stamp);
            run(e, false);
        }
    }

    private void run(Entry e, boolean force) {
        Map<String, String> vars = Map.of(
                "entry", e.id,
                "date", LocalDate.now(zone).toString(),
                "time", e.time.format(HM));
        if (e.chat != null && !e.chat.isBlank()) {
            String line = Text.color(fill(e.chat, vars));
            Bukkit.broadcastMessage(line);
        }
        if (e.title != null && !e.title.isBlank()) {
            String t = Text.color(fill(e.title, vars));
            String st = Text.color(fill(e.subtitle == null ? "" : e.subtitle, vars));
            for (Player p : Bukkit.getOnlinePlayers()) p.sendTitle(t, st, 10, 70, 20);
        }
        if (e.discord) sendDiscord(e, vars);
        for (String cmd : e.commands) {
            if (cmd == null || cmd.isBlank()) continue;
            String line = fill(cmd, vars);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line.startsWith("/") ? line.substring(1) : line);
        }
        if (force) log().info("calendar: ejecutada entrada " + e.id + " (manual).");
    }

    private void sendDiscord(Entry e, Map<String, String> vars) {
        var discord = plugin.api().discord();
        if (!discord.canSend()) {
            log().warning("calendar: Discord no disponible (active discord-webhook en el núcleo).");
            return;
        }
        String webhook = firstNonBlank(e.discordWebhook, defaultWebhook);
        String image = firstNonBlank(e.discordImage, defaultImage);
        if (webhook.isEmpty() && !discord.available()) {
            log().warning("calendar: entries." + e.id + " pide Discord sin webhook propio ni el del núcleo.");
            return;
        }
        // Título legible: discord-title → title del juego → discord.title global. Nunca el id feo.
        String title = firstNonBlank(
                plain(e.discordTitle, vars),
                plain(e.title, vars),
                plain(defaultTitle, vars));
        if (title.isBlank()) title = "Aviso del servidor";

        String chat = plain(e.chat, vars);
        String subtitle = plain(e.subtitle, vars);
        String body = !chat.isBlank() ? chat
                : !subtitle.isBlank() ? subtitle
                : vars.get("date") + " · " + vars.get("time");

        discord.notice(title, body, null, webhook.isEmpty() ? null : webhook, image.isEmpty() ? null : image);
    }

    private static String plain(String template, Map<String, String> vars) {
        if (template == null || template.isBlank()) return "";
        return Text.strip(Text.color(fill(template, vars))).trim();
    }

    private static String blankToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    private static String fill(String template, Map<String, String> vars) {
        String out = template;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }

    private void onCommand(CommandSender s, String[] a) {
        if (a.length == 0 || "list".equalsIgnoreCase(a[0])) {
            if (entries.isEmpty()) {
                i18n().send(s, "calendar.empty");
                return;
            }
            for (Entry e : entries) {
                s.sendMessage(Text.color("&7- &f" + e.id + " &8| &7" + e.time.format(HM)
                        + " &8| " + (e.enabled ? "&aon" : "&coff")
                        + (e.discord ? " &8| &9discord" : "")));
            }
            return;
        }
        if ("reload".equalsIgnoreCase(a[0])) {
            reloadSettings();
            i18n().send(s, "calendar.reloaded", "number", entries.size());
            return;
        }
        if ("run".equalsIgnoreCase(a[0]) && a.length >= 2) {
            String id = a[1].toLowerCase(Locale.ROOT);
            Entry found = null;
            for (Entry e : entries) if (e.id.equals(id)) found = e;
            if (found == null) {
                i18n().send(s, "calendar.missing", "value", id);
                return;
            }
            run(found, true);
            i18n().send(s, "calendar.ran", "value", id);
            return;
        }
        i18n().send(s, "calendar.usage");
    }
}
