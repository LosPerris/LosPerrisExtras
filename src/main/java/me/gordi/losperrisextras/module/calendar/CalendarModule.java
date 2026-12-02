package me.gordi.losperrisextras.module.calendar;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Horarios: a {@code HH:mm} + días → avisos (chat/título/Discord) y comandos de consola.
 * Las piezas viven en {@link CalendarEntry} (datos y horarios), {@link CalendarAnnouncer} (avisos) y
 * {@link CalendarRunner} (comandos y recuperación tras reinicio); este módulo las une.
 */
public final class CalendarModule extends ExtrasModule {

    public static final String ID = "calendar";

    private final CalendarAnnouncer announcer = new CalendarAnnouncer(plugin, log());
    private final CalendarRunner runner = new CalendarRunner(log());
    private final Map<String, String> lastRun = new HashMap<>();
    private List<CalendarEntry> entries = List.of();
    private ZoneId zone = ZoneId.systemDefault();
    /** Los avisos salen DESPUÉS de ejecutar los comandos (y no salen si un comando falla). */
    private boolean announceAfterCommands = true;

    public CalendarModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        reloadSettings();
        long tick = Math.max(10, config().getInt("tick-seconds", 30)) * 20L;
        syncTimer("tick", tick, tick, this::tick);
        if (config().getBoolean("catch-up.enabled", false)) {
            long delay = Math.max(1, config().getInt("catch-up.delay-seconds", 10)) * 20L;
            // espera a que el resto de plugins y módulos (portal...) estén listos
            scheduler().later(delay, () -> {
                if (isEnabled()) runner.catchUp(entries, zone);
            });
        }
        command(SubCommand.of("calendar")
                .permission(ExtrasPerms.CALENDAR_ADMIN)
                .executes(this::onCommand)
                .completes(this::complete)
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
        announcer.load(c.getConfigurationSection("discord"));
        announceAfterCommands = c.getBoolean("announce-after-commands", true);

        Map<String, CalendarEntry> map = new LinkedHashMap<>();
        ConfigurationSection root = c.getConfigurationSection("entries");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(id);
                if (s == null) continue;
                CalendarEntry e = CalendarEntry.parse(id.toLowerCase(Locale.ROOT), s, log());
                if (e != null) map.put(e.id(), e);
            }
        }
        entries = List.copyOf(map.values());
    }

    private void tick() {
        LocalDate date = LocalDate.now(zone);
        LocalTime now = LocalTime.now(zone);
        DayOfWeek dow = date.getDayOfWeek();
        for (CalendarEntry e : entries) {
            if (!e.enabled() || !e.days().contains(dow)) continue;
            if (now.getHour() != e.time().getHour() || now.getMinute() != e.time().getMinute()) continue;
            String stamp = date + "@" + e.hm();
            if (stamp.equals(lastRun.get(e.id()))) continue;
            lastRun.put(e.id(), stamp);
            run(e, false);
        }
    }

    /**
     * Ejecuta una entrada: comandos de consola primero y avisos después (si {@code announce-after-commands}),
     * para no anunciar un cambio que no se aplicó. Cada comando queda registrado en consola.
     */
    private void run(CalendarEntry e, boolean manual) {
        Map<String, String> vars = e.vars(zone);
        if (!announceAfterCommands) {
            announcer.announce(e, vars);
            runner.runCommands(e, zone);
        } else if (runner.runCommands(e, zone)) {
            announcer.announce(e, vars);
        } else {
            log().warning("calendar: [" + e.id() + "] no se anuncia porque un comando falló (revise las líneas anteriores).");
        }
        if (manual) log().info("calendar: ejecutada entrada " + e.id() + " (manual).");
    }

    // ------------------------------------------------------------------ comandos

    private List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) return new ArrayList<>(List.of("list", "run", "sync", "reload"));
        if (a.length == 2 && "run".equalsIgnoreCase(a[0])) {
            List<String> ids = new ArrayList<>();
            for (CalendarEntry e : entries) ids.add(e.id());
            return ids;
        }
        return List.of();
    }

    private void onCommand(CommandSender s, String[] a) {
        String sub = a.length == 0 ? "list" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "list" -> list(s);
            case "reload" -> {
                reloadSettings();
                i18n().send(s, "calendar.reloaded", "number", entries.size());
            }
            case "sync" -> i18n().send(s, "calendar.synced", "number", runner.catchUp(entries, zone));
            case "run" -> runById(s, a);
            default -> i18n().send(s, "calendar.usage");
        }
    }

    private void list(CommandSender s) {
        if (entries.isEmpty()) {
            i18n().send(s, "calendar.empty");
            return;
        }
        for (CalendarEntry e : entries) {
            s.sendMessage(Text.color("&7- &f" + e.id() + " &8| &7" + e.hm()
                    + " &8| " + (e.enabled() ? "&aon" : "&coff")
                    + (e.discord() ? " &8| &9discord" : "")));
        }
    }

    private void runById(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "calendar.usage");
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        for (CalendarEntry e : entries) {
            if (!e.id().equals(id)) continue;
            run(e, true);
            i18n().send(s, "calendar.ran", "value", id);
            return;
        }
        i18n().send(s, "calendar.missing", "value", id);
    }
}
