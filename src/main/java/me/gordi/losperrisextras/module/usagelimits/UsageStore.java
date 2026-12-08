package me.gordi.losperrisextras.module.usagelimits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.data.PlayerDataService;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Caché + persistencia en el JSON del jugador ({@code usage_limits}). */
final class UsageStore {

    public static final String DATA_KEY = "usage_limits";

    private final LosPerrisExtras plugin;
    private final Map<UUID, Map<String, UsageRecord>> cache = new ConcurrentHashMap<>();

    UsageStore(LosPerrisExtras plugin) {
        this.plugin = plugin;
    }

    Map<String, UsageRecord> map(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::load);
    }

    UsageRecord get(UUID uuid, String actionId) {
        return map(uuid).computeIfAbsent(actionId, k -> new UsageRecord());
    }

    private Map<String, UsageRecord> load(UUID uuid) {
        Map<String, UsageRecord> out = new HashMap<>();
        if (!plugin.data().isLoaded(uuid)) return out;
        plugin.data().read(uuid, json -> {
            if (json == null || !json.has(DATA_KEY) || !json.get(DATA_KEY).isJsonObject()) return null;
            JsonObject root = json.getAsJsonObject(DATA_KEY);
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                int used = o.has("used") ? o.get("used").getAsInt() : 0;
                String period = o.has("period") ? o.get("period").getAsString() : "";
                long last = o.has("last") ? o.get("last").getAsLong() : 0L;
                out.put(e.getKey(), new UsageRecord(used, period, last));
            }
            return null;
        });
        return out;
    }

    void forget(UUID uuid) {
        cache.remove(uuid);
    }

    void save(UUID uuid) {
        if (!plugin.data().isLoaded(uuid)) return;
        Map<String, UsageRecord> map = cache.get(uuid);
        if (map == null) return;
        plugin.data().mutate(uuid, json -> {
            JsonObject root = new JsonObject();
            for (Map.Entry<String, UsageRecord> e : map.entrySet()) {
                UsageRecord r = e.getValue();
                if (r.used <= 0 && r.lastUseMs <= 0) continue;
                JsonObject o = new JsonObject();
                o.addProperty("used", r.used);
                o.addProperty("period", r.periodKey);
                o.addProperty("last", r.lastUseMs);
                root.add(e.getKey(), o);
            }
            if (root.size() == 0) json.remove(DATA_KEY);
            else json.add(DATA_KEY, root);
        });
        plugin.data().queueSave(uuid, true);
    }

    void saveAll() {
        for (UUID id : cache.keySet()) save(id);
    }

    void loadPlayer(Player p) {
        cache.put(p.getUniqueId(), load(p.getUniqueId()));
    }

    void clearAction(UUID uuid, String actionId) {
        Map<String, UsageRecord> map = map(uuid);
        map.remove(actionId);
        save(uuid);
    }

    void clearAll(UUID uuid) {
        cache.put(uuid, new HashMap<>());
        save(uuid);
    }
}
