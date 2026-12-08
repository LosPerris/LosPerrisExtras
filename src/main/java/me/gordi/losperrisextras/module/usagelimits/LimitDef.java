package me.gordi.losperrisextras.module.usagelimits;

import me.gordi.mineapi.core.time.Durations;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/** Un límite de {@code settings/usage-limits.yml}. */
final class LimitDef {

    record Override(String permission, int limit, Long cooldownMs) {
    }

    final String id;
    final boolean enabled;
    final PeriodType period;
    final int periodAmount;
    final int baseLimit;
    final long baseCooldownMs;
    /** Raíz de comando ajeno a interceptar (sin /), o null. */
    final String targetCommand;
    final List<Override> overrides;

    private LimitDef(String id, boolean enabled, PeriodType period, int periodAmount, int baseLimit,
                     long baseCooldownMs, String targetCommand, List<Override> overrides) {
        this.id = id;
        this.enabled = enabled;
        this.period = period;
        this.periodAmount = periodAmount;
        this.baseLimit = baseLimit;
        this.baseCooldownMs = baseCooldownMs;
        this.targetCommand = targetCommand;
        this.overrides = overrides;
    }

    static LimitDef parse(String id, ConfigurationSection c, Logger log) {
        if (c == null) return null;
        PeriodType period = PeriodType.parse(c.getString("period", "DAILY"), PeriodType.DAILY);
        int amount = Math.max(1, c.getInt("period-amount", c.getInt("period.amount", 1)));
        // period.type anidado (propuesta del usuario)
        ConfigurationSection periodSec = c.getConfigurationSection("period");
        if (periodSec != null) {
            period = PeriodType.parse(periodSec.getString("type", period.name()), period);
            amount = Math.max(1, periodSec.getInt("amount", amount));
        }
        int limit = c.getInt("limit", 0);
        long cooldownMs = cooldown(c, "cooldown", 0L, log, id);
        ConfigurationSection cd = c.getConfigurationSection("cooldown");
        if (cd != null && cd.getBoolean("enabled", true)) {
            cooldownMs = cooldown(cd, "duration", cooldownMs, log, id);
        }
        String target = c.getString("target-command", c.getString("target", null));
        if (target != null) {
            target = target.trim().toLowerCase(Locale.ROOT);
            if (target.startsWith("/")) target = target.substring(1);
            if (target.isEmpty()) target = null;
        }
        List<Override> overs = new ArrayList<>();
        List<?> raw = c.getList("overrides");
        if (raw != null) {
            for (Object o : raw) {
                if (!(o instanceof java.util.Map<?, ?> map)) continue;
                Object perm = map.get("permission");
                if (perm == null) continue;
                int lim = map.get("limit") instanceof Number n ? n.intValue() : limit;
                Long cdMs = null;
                if (map.containsKey("cooldown")) {
                    try {
                        cdMs = Durations.parse(String.valueOf(map.get("cooldown")));
                    } catch (IllegalArgumentException e) {
                        log.warning("usage-limits: override cooldown inválido en " + id + ": " + map.get("cooldown"));
                    }
                }
                overs.add(new Override(String.valueOf(perm), lim, cdMs));
            }
        }
        return new LimitDef(id, c.getBoolean("enabled", true), period, amount, limit, cooldownMs, target, List.copyOf(overs));
    }

    private static long cooldown(ConfigurationSection c, String key, long def, Logger log, String id) {
        if (!c.contains(key)) return def;
        Object raw = c.get(key);
        if (raw instanceof ConfigurationSection) return def;
        if (raw instanceof Boolean) return def;
        try {
            if (raw instanceof Number n) return Math.max(0, n.longValue()) * 1000L;
            return Math.max(0, Durations.parse(String.valueOf(raw)));
        } catch (IllegalArgumentException e) {
            log.warning("usage-limits: cooldown inválido en " + id + ": " + raw);
            return def;
        }
    }

    /** Límite efectivo: el mayor entre base y overrides cuyo permiso tiene el jugador. */
    int effectiveLimit(Permissible p) {
        int best = baseLimit;
        for (Override o : overrides) {
            if (p.hasPermission(o.permission) && o.limit > best) best = o.limit;
        }
        return best;
    }

    long effectiveCooldownMs(Permissible p) {
        long best = baseCooldownMs;
        Long matched = null;
        int bestLimit = baseLimit;
        for (Override o : overrides) {
            if (!p.hasPermission(o.permission)) continue;
            if (o.limit >= bestLimit) {
                bestLimit = o.limit;
                if (o.cooldownMs != null) matched = o.cooldownMs;
            }
        }
        return matched != null ? matched : best;
    }

    boolean bypass(Player p, String bypassPerm) {
        return bypassPerm != null && !bypassPerm.isBlank() && p.hasPermission(bypassPerm);
    }
}
