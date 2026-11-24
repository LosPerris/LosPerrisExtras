package me.gordi.losperrisextras.module.events;

import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.core.text.LangText;
import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Evento predefinido de settings/events.yml ({@code presets.<id>}): estadística, duración, nombre
 * (texto o {es, en}) y premios por puesto opcionales (si no, se usan {@code events.rewards}).
 */
public record EventPreset(String id, StatType stat, long duration, Map<String, String> names, Map<Integer, List<String>> rewards) {

    public String name(String lang, String fallback) {
        String v = LangText.pick(names, lang, fallback);
        return v == null ? id : v;
    }

    public static EventPreset parse(String id, ConfigurationSection s, Consumer<String> warn) {
        if (s == null) return null;
        StatType stat = StatType.parse(s.getString("stat", ""));
        if (stat == null) {
            warn.accept("events.presets." + id + ": estadística inválida");
            return null;
        }
        long duration;
        try {
            duration = Durations.parse(s.getString("duration", "1h"));
        } catch (IllegalArgumentException e) {
            warn.accept("events.presets." + id + ": duración inválida");
            return null;
        }
        if (duration <= 0) {
            warn.accept("events.presets." + id + ": la duración no puede ser permanente");
            return null;
        }
        return new EventPreset(id.toLowerCase(Locale.ROOT), stat, duration, LangText.parse(s, "name"), rewards(s.getConfigurationSection("rewards")));
    }

    /** {"1": [...], "2": [...]} → mapa ordenado por puesto. */
    public static Map<Integer, List<String>> rewards(ConfigurationSection sec) {
        Map<Integer, List<String>> out = new TreeMap<>();
        if (sec == null) return out;
        for (String k : sec.getKeys(false)) {
            try {
                int pos = Integer.parseInt(k.trim());
                List<String> lines = sec.getStringList(k);
                if (pos > 0 && !lines.isEmpty()) out.put(pos, List.copyOf(lines));
            } catch (NumberFormatException ignored) {
                // clave no numérica: se ignora
            }
        }
        return out;
    }
}
