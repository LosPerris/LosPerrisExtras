package me.gordi.losperrisextras.module.alerts;

import me.gordi.mineapi.api.WebApi;
import me.gordi.losperrisextras.ExtrasPerms;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Alertas del servidor: TPS bajo, memoria alta y base de datos sin respuesta. Cada una con
 * umbral, tiempo sostenido y cooldown; se avisa en el dashboard (aviso emergente + lista), en
 * Discord y a los administradores conectados. Desactivado: ningún temporizador.
 */
public final class AlertsModule extends ExtrasModule {

    public static final String ID = "alerts";
    private static final int RECENT_MAX = 50;

    private final Deque<JsonObject> recent = new ArrayDeque<>();

    private Method paperTps;
    private long lastCheckNanos;
    private long periodTicks;

    private AlertGate tpsGate;
    private AlertGate memGate;
    private AlertGate dbGate;
    private double tpsThreshold;
    private int memThreshold;
    private volatile double lastTps = 20.0;
    private volatile int lastMem;
    private volatile boolean dbOk = true;

    public AlertsModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        FileConfiguration c = config();
        long cooldown = Math.max(0, c.getLong("cooldown-minutes", 10)) * 60_000L;
        int interval = Math.max(1, c.getInt("check-interval-seconds", 5));
        periodTicks = interval * 20L;
        try {
            paperTps = Bukkit.getServer().getClass().getMethod("getTPS");
        } catch (Exception e) {
            paperTps = null; // Spigot: se mide con el propio temporizador
        }
        lastCheckNanos = System.nanoTime();
        boolean any = false;
        if (c.getBoolean("tps.enabled", true)) {
            tpsThreshold = c.getDouble("tps.threshold", 15.0);
            tpsGate = new AlertGate(c.getLong("tps.sustain-seconds", 30) * 1000L, cooldown);
            any = true;
        }
        if (c.getBoolean("memory.enabled", true)) {
            memThreshold = Math.max(10, Math.min(100, c.getInt("memory.percent", 90)));
            memGate = new AlertGate(c.getLong("memory.sustain-seconds", 60) * 1000L, cooldown);
            any = true;
        }
        if (any) syncTimer("check", periodTicks, periodTicks, this::checkServer);
        if (c.getBoolean("database.enabled", true)) {
            dbGate = new AlertGate(0, cooldown);
            long every = Math.max(10, c.getInt("database.check-interval-seconds", 30)) * 1000L;
            asyncTimer("database", every, every, this::checkDatabase);
        }
        plugin.api().web().admin(this, "GET", "alerts", r -> WebApi.Reply.ok(status()));
        command(SubCommand.of("alerts").aliases("alertas")
                .permission(ExtrasPerms.ALERTS_NOTIFY)
                .executes(this::onCommand)
                .build());
    }

    private void onCommand(CommandSender s, String[] a) {
        String db = dbOk ? i18n().trDefault("alerts.status-ok") : i18n().trDefault("alerts.status-bad");
        i18n().send(s, "alerts.status",
                "tps", String.format(Locale.ROOT, "%.1f", lastTps),
                "memory", String.valueOf(lastMem),
                "db", Text.color(db));
    }

    @Override
    protected void onDisable() {
        tpsGate = memGate = dbGate = null;
    }

    // ------------------------------------------------------------------ comprobaciones

    private void checkServer() {
        long now = System.currentTimeMillis();
        long nanos = System.nanoTime();
        double measured = Math.min(20.0, periodTicks * 1e9 / Math.max(1, nanos - lastCheckNanos));
        lastCheckNanos = nanos;
        double tps = readTps(measured);
        lastTps = tps;
        if (tpsGate != null) {
            String v = String.format(Locale.ROOT, "%.1f", tps);
            handle("tps", tpsGate.update(tps < tpsThreshold, now), v, String.valueOf(tpsThreshold));
        }
        Runtime rt = Runtime.getRuntime();
        int mem = (int) Math.round((rt.totalMemory() - rt.freeMemory()) * 100.0 / rt.maxMemory());
        lastMem = mem;
        if (memGate != null) handle("memory", memGate.update(mem >= memThreshold, now), String.valueOf(mem), String.valueOf(memThreshold));
    }

    private double readTps(double measured) {
        if (paperTps != null) {
            try {
                double[] tps = (double[]) paperTps.invoke(Bukkit.getServer());
                if (tps != null && tps.length > 0) return Math.min(20.0, tps[0]);
            } catch (Throwable t) {
                paperTps = null;
            }
        }
        return measured;
    }

    private void checkDatabase() {
        AlertGate gate = dbGate;
        if (gate == null) return;
        boolean ok = plugin.data().storageHealthy();
        dbOk = ok;
        AlertGate.Signal s = gate.update(!ok, System.currentTimeMillis());
        if (s != AlertGate.Signal.NONE) {
            String name = plugin.data().storageName();
            scheduler().sync(() -> {
                if (isEnabled()) handle("database", s, name, "");
            });
        }
    }

    /** Hilo principal. */
    private void handle(String type, AlertGate.Signal signal, String value, String threshold) {
        if (signal == AlertGate.Signal.NONE) return;
        boolean resolved = signal == AlertGate.Signal.RESOLVED;
        String key = resolved ? "alerts." + type + "-resolved" : "alerts." + type;
        String text = i18n().trDefault(key, "value", value, "threshold", threshold);
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.addProperty("level", resolved ? "ok" : "warn");
        o.addProperty("message", text);
        o.addProperty("value", value);
        o.addProperty("time", System.currentTimeMillis());
        synchronized (recent) {
            recent.addFirst(o);
            while (recent.size() > RECENT_MAX) recent.removeLast();
        }
        if (resolved) log().info("[Alerta] " + text);
        else log().warning("[Alerta] " + text);
        FileConfiguration c = config();
        if (c.getBoolean("notify.web", true)) {
            plugin.api().web().notify("alert", null, text, resolved ? "ok" : "warn");
        }
        if (c.getBoolean("notify.in-game", true)) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.hasPermission(ExtrasPerms.ALERTS_NOTIFY)) i18n().send(p, key, "value", value, "threshold", threshold);
            }
        }
        if (c.getBoolean("notify.discord", true) && (!resolved || c.getBoolean("notify.discord-resolved", true))) {
            var discord = plugin.api().discord();
            if (!discord.canSend()) return;
            String webhook = blank(c.getString("notify.discord-webhook", ""));
            String image = blank(c.getString("notify.discord-image", ""));
            if (webhook.isEmpty() && !discord.available()) return;
            String titleKey = resolved ? "alerts.discord." + type + "-resolved" : "alerts.discord." + type;
            String title = i18n().trDefault(titleKey, "value", value, "threshold", threshold);
            discord.alert(title, text, resolved ? 0x55FF55 : 0xFF5555,
                    webhook.isEmpty() ? null : webhook, image.isEmpty() ? null : image);
        }
    }

    private static String blank(String s) {
        return s == null ? "" : s.trim();
    }

    // ------------------------------------------------------------------ consultas

    /** Estado actual y últimas alertas (más reciente primero). */
    public JsonObject status() {
        JsonObject out = new JsonObject();
        out.addProperty("tps", Math.round(lastTps * 100.0) / 100.0);
        out.addProperty("memory_percent", lastMem);
        out.addProperty("database_ok", dbOk);
        JsonArray active = new JsonArray();
        if (tpsGate != null && tpsGate.active()) active.add("tps");
        if (memGate != null && memGate.active()) active.add("memory");
        if (dbGate != null && dbGate.active()) active.add("database");
        out.add("active", active);
        JsonObject thresholds = new JsonObject();
        if (tpsGate != null) thresholds.addProperty("tps", tpsThreshold);
        if (memGate != null) thresholds.addProperty("memory_percent", memThreshold);
        out.add("thresholds", thresholds);
        List<JsonObject> list;
        synchronized (recent) {
            list = new ArrayList<>(recent);
        }
        JsonArray arr = new JsonArray();
        list.forEach(arr::add);
        out.add("recent", arr);
        return out;
    }
}
