package me.gordi.losperrisextras.module.calendar;

import org.bukkit.configuration.ConfigurationSection;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/** Una entrada de {@code settings/calendar.yml}: cuándo corre, qué anuncia y qué comandos ejecuta. */
record CalendarEntry(String id, boolean enabled, LocalTime time, Set<DayOfWeek> days,
                     String chat, boolean discord, String discordWebhook, String discordImage,
                     String discordTitle, String title, String subtitle, List<String> commands,
                     String syncGroup) {

    static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    /** @return la entrada, o null si la hora o los días no son válidos (se avisa en consola) */
    static CalendarEntry parse(String id, ConfigurationSection s, Logger log) {
        LocalTime time;
        try {
            time = LocalTime.parse(s.getString("time", "00:00").trim(), HM);
        } catch (Exception e) {
            log.warning("calendar: entries." + id + " time inválida; se ignora.");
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
                    log.warning("calendar: entries." + id + " día inválido: " + d);
                }
            }
        }
        if (days.isEmpty()) return null;
        ConfigurationSection msg = s.getConfigurationSection("message");
        return new CalendarEntry(id, s.getBoolean("enabled", true), time, Set.copyOf(days),
                text(msg, "chat"), msg != null && msg.getBoolean("discord", false),
                text(msg, "discord-webhook"), text(msg, "discord-image"), text(msg, "discord-title"),
                text(msg, "title"), text(msg, "subtitle"),
                List.copyOf(s.getStringList("commands")),
                text(s, "sync-group").toLowerCase(Locale.ROOT));
    }

    private static String text(ConfigurationSection s, String key) {
        String v = s == null ? "" : s.getString(key, "");
        return v == null ? "" : v.trim();
    }

    String hm() {
        return time.format(HM);
    }

    /** Variables de los textos y comandos: {entry}, {date}, {time}. */
    Map<String, String> vars(ZoneId zone) {
        return Map.of("entry", id, "date", LocalDate.now(zone).toString(), "time", hm());
    }

    /** Última vez (hasta {@code now}, en los últimos 8 días) que tocaba ejecutar la entrada, o null. */
    ZonedDateTime lastOccurrence(ZonedDateTime now, ZoneId zone) {
        for (int d = 0; d <= 7; d++) {
            LocalDate date = now.toLocalDate().minusDays(d);
            if (!days.contains(date.getDayOfWeek())) continue;
            ZonedDateTime t = ZonedDateTime.of(date, time, zone);
            if (!t.isAfter(now)) return t;
        }
        return null;
    }
}
