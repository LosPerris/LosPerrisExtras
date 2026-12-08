package me.gordi.losperrisextras.module.usagelimits;

import me.gordi.losperrisextras.api.UsageLimitsService;
import me.gordi.losperrisextras.api.UsageLimitsService.Deny;
import me.gordi.losperrisextras.api.UsageLimitsService.Snapshot;
import me.gordi.mineapi.core.time.Durations;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Motor atómico de cuotas. Cada UUID tiene un candado propio para que dos clics no pasen el límite.
 */
final class UsageEngine implements UsageLimitsService {

    private final UsageSettings settings;
    private final UsageStore store;
    private final ConcurrentHashMap<UUID, Object> locks = new ConcurrentHashMap<>();

    UsageEngine(UsageSettings settings, UsageStore store) {
        this.settings = settings;
        this.store = store;
    }

    private Object lock(UUID id) {
        return locks.computeIfAbsent(id, k -> new Object());
    }

    @Override
    public boolean known(String actionId) {
        return settings.limits.containsKey(norm(actionId));
    }

    @Override
    public Deny check(Player player, String actionId) {
        return check(player.getUniqueId(), player, actionId);
    }

    @Override
    public Deny check(UUID uuid, String actionId) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) return check(uuid, online, actionId);
        return checkOffline(uuid, actionId);
    }

    private Deny check(UUID uuid, Permissible perm, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return Deny.UNKNOWN;
        if (perm instanceof Player p && def.bypass(p, settings.bypassPermission)) return Deny.NONE;
        synchronized (lock(uuid)) {
            return evaluate(uuid, perm, def).deny;
        }
    }

    @Override
    public boolean tryConsume(Player player, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return false;
        if (def.bypass(player, settings.bypassPermission)) return true;
        UUID uuid = player.getUniqueId();
        synchronized (lock(uuid)) {
            Eval e = evaluate(uuid, player, def);
            if (e.deny != Deny.NONE) return false;
            applyConsume(uuid, def, e);
            return true;
        }
    }

    @Override
    public boolean consume(Player player, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return false;
        if (def.bypass(player, settings.bypassPermission)) return true;
        UUID uuid = player.getUniqueId();
        synchronized (lock(uuid)) {
            Eval e = evaluate(uuid, player, def);
            // consume fuerza el registro aunque esté al límite (para integraciones que ya validaron)
            if (e.deny == Deny.UNKNOWN) return false;
            applyConsume(uuid, def, e);
            return true;
        }
    }

    @Override
    public boolean refund(Player player, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return false;
        UUID uuid = player.getUniqueId();
        synchronized (lock(uuid)) {
            ZonedDateTime now = ZonedDateTime.now(settings.zone);
            String key = PeriodClock.key(now, def.period, def.periodAmount, settings.weekStartsOn);
            UsageRecord rec = store.get(uuid, def.id);
            if (!key.equals(rec.periodKey) || rec.used <= 0) return false;
            rec.used--;
            store.save(uuid);
            return true;
        }
    }

    @Override
    public void reset(UUID uuid, String actionId) {
        synchronized (lock(uuid)) {
            store.clearAction(uuid, norm(actionId));
        }
    }

    @Override
    public void resetAll(UUID uuid) {
        synchronized (lock(uuid)) {
            store.clearAll(uuid);
        }
    }

    @Override
    public Snapshot snapshot(Player player, String actionId) {
        return snapshot(player.getUniqueId(), player, actionId);
    }

    @Override
    public Snapshot snapshot(UUID uuid, String actionId) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) return snapshot(uuid, online, actionId);
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return new Snapshot(norm(actionId), 0, 0, 0, "", 0);
        synchronized (lock(uuid)) {
            Eval e = evaluateBase(uuid, def);
            return new Snapshot(def.id, e.used, e.limit, e.cooldownLeft, e.periodKey, e.nextResetMs);
        }
    }

    private Snapshot snapshot(UUID uuid, Permissible perm, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return new Snapshot(norm(actionId), 0, 0, 0, "", 0);
        synchronized (lock(uuid)) {
            Eval e = evaluate(uuid, perm, def);
            return new Snapshot(def.id, e.used, e.limit, e.cooldownLeft, e.periodKey, e.nextResetMs);
        }
    }

    /** Sin jugador online no hay overrides de permiso: se usa el límite base. */
    private Deny checkOffline(UUID uuid, String actionId) {
        LimitDef def = settings.limits.get(norm(actionId));
        if (def == null) return Deny.UNKNOWN;
        synchronized (lock(uuid)) {
            return evaluateBase(uuid, def).deny;
        }
    }

    private Eval evaluateBase(UUID uuid, LimitDef def) {
        return evaluate(uuid, null, def);
    }

    /** Mensaje listo para i18n: tiempo de cooldown formateado. */
    String formatCooldown(long ms) {
        return Durations.format(ms);
    }

    private void applyConsume(UUID uuid, LimitDef def, Eval e) {
        UsageRecord rec = store.get(uuid, def.id);
        if (!e.periodKey.equals(rec.periodKey)) {
            rec.used = 0;
            rec.periodKey = e.periodKey;
        }
        rec.used++;
        rec.lastUseMs = System.currentTimeMillis();
        store.save(uuid);
    }

    private Eval evaluate(UUID uuid, Permissible perm, LimitDef def) {
        ZonedDateTime now = ZonedDateTime.now(settings.zone);
        String key = PeriodClock.key(now, def.period, def.periodAmount, settings.weekStartsOn);
        Instant next = PeriodClock.nextReset(now, def.period, def.periodAmount, settings.weekStartsOn);
        int limit = perm == null ? def.baseLimit : def.effectiveLimit(perm);
        long cooldownMs = perm == null ? def.baseCooldownMs : def.effectiveCooldownMs(perm);
        UsageRecord rec = store.get(uuid, def.id);
        int used = key.equals(rec.periodKey) ? rec.used : 0;
        long left = 0;
        if (cooldownMs > 0 && rec.lastUseMs > 0) {
            left = Math.max(0, rec.lastUseMs + cooldownMs - System.currentTimeMillis());
        }
        Deny deny = Deny.NONE;
        if (left > 0) deny = Deny.COOLDOWN;
        else if (limit > 0 && used >= limit) deny = Deny.LIMIT;
        return new Eval(deny, used, limit, left, key, next.toEpochMilli());
    }

    private static String norm(String id) {
        return id == null ? "" : id.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private record Eval(Deny deny, int used, int limit, long cooldownLeft, String periodKey, long nextResetMs) {
    }
}
