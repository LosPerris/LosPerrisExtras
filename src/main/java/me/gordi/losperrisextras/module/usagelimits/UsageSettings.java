package me.gordi.losperrisextras.module.usagelimits;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

final class UsageSettings {

    ZoneId zone = ZoneId.systemDefault();
    DayOfWeek weekStartsOn = DayOfWeek.MONDAY;
    String bypassPermission = "losperris.usagelimits.bypass";
    long saveIntervalSeconds = 60;
    Map<String, LimitDef> limits = Map.of();
    /** target-command → id del límite (solo comandos ajenos). */
    Map<String, String> commandIndex = Map.of();

    void load(FileConfiguration c, Logger log) {
        zone = PeriodClock.zone(c.getString("timezone", "America/Costa_Rica"));
        weekStartsOn = day(c.getString("week-starts-on", "MONDAY"), DayOfWeek.MONDAY);
        bypassPermission = c.getString("bypass-permission", "losperris.usagelimits.bypass");
        saveIntervalSeconds = Math.max(10, c.getLong("storage.save-interval-seconds",
                c.getLong("storage.save-interval", 60)));

        Map<String, LimitDef> map = new LinkedHashMap<>();
        Map<String, String> cmds = new LinkedHashMap<>();
        ConfigurationSection sec = c.getConfigurationSection("limits");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                LimitDef def = LimitDef.parse(id.toLowerCase(Locale.ROOT), sec.getConfigurationSection(id), log);
                if (def == null || !def.enabled) continue;
                map.put(def.id, def);
                if (def.targetCommand != null) cmds.put(def.targetCommand, def.id);
            }
        }
        limits = Collections.unmodifiableMap(map);
        commandIndex = Collections.unmodifiableMap(cmds);
    }

    private static DayOfWeek day(String raw, DayOfWeek def) {
        try {
            return DayOfWeek.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return def;
        }
    }
}
