package me.gordi.losperrisextras.module.evolution;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evolución de un jugador, guardada en su JSON (clave {@code evolution}): {@code rank} (rango actual),
 * {@code rewarded} (el más alto ya premiado: sus recompensas nunca se repiten) y {@code counters} (objetivos
 * "event:" contados desde que se activó el módulo). Se modifica en el hilo principal; la web solo lee.
 */
public final class EvolutionState {

    public volatile int rank;
    public volatile int rewarded;
    /** true si no había nada guardado (primera vez con el módulo). */
    public final boolean fresh;
    private final Map<String, Double> counters = new ConcurrentHashMap<>();

    public EvolutionState(int rank, int rewarded, boolean fresh) {
        this.rank = rank;
        this.rewarded = rewarded;
        this.fresh = fresh;
    }

    public double count(String objective) {
        return counters.getOrDefault(objective, 0d);
    }

    public void add(String objective, double amount) {
        counters.merge(objective, amount, Double::sum);
    }

    public void clearCounters() {
        counters.clear();
    }

    /** Lee lo guardado. Un id que ya no existe en la lista cuenta como el rango inicial. */
    public static EvolutionState fromJson(JsonElement saved, List<RankDef> ranks) {
        if (saved == null || !saved.isJsonObject()) return new EvolutionState(0, 0, true);
        JsonObject o = saved.getAsJsonObject();
        int rank = position(ranks, str(o, "rank"));
        EvolutionState st = new EvolutionState(rank, Math.max(rank, position(ranks, str(o, "rewarded"))), false);
        if (o.has("counters") && o.get("counters").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("counters").entrySet()) {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
                    st.counters.put(e.getKey(), e.getValue().getAsDouble());
                }
            }
        }
        return st;
    }

    public JsonObject toJson(List<RankDef> ranks) {
        JsonObject o = new JsonObject();
        o.addProperty("rank", ranks.get(Math.min(rank, ranks.size() - 1)).id());
        o.addProperty("rewarded", ranks.get(Math.min(rewarded, ranks.size() - 1)).id());
        JsonObject c = new JsonObject();
        counters.forEach(c::addProperty);
        o.add("counters", c);
        return o;
    }

    /** Posición del rango con ese id (0 si no existe). */
    static int position(List<RankDef> ranks, String id) {
        if (id == null) return 0;
        for (RankDef r : ranks) if (r.id().equals(id)) return r.position();
        return 0;
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : null;
    }
}
