package me.gordi.losperrisextras.module.quests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Progreso de un jugador en un tipo de periodo (diario o semanal). Se guarda dentro del JSON del
 * jugador en {@code quests.<daily|weekly>}: {"id": periodo, "q": {mision: entrada}}. Entrada con un objetivo
 * (formato de 1.0): {"p": progreso, "b": base, "d": hecha}; con varios: {"o": [{"p", "b"}, ...], "d": hecha}.
 */
public final class QuestProgress {

    public static final class Entry {
        /** Progreso de cada objetivo, en el orden de {@link QuestDef#goals()}. */
        public double[] progress;
        /** Valor de la estadística al empezar (solo objetivos stat). */
        public double[] base;
        public boolean done;

        Entry(double[] progress, double[] base, boolean done) {
            this.progress = progress;
            this.base = base;
            this.done = done;
        }

        public int size() {
            return progress.length;
        }

        /** Ajusta al número de objetivos: conserva los existentes y los nuevos empiezan en 0. */
        void resize(int goals) {
            progress = Arrays.copyOf(progress, goals);
            base = Arrays.copyOf(base, goals);
        }
    }

    private final String periodId;
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public QuestProgress(String periodId) {
        this.periodId = periodId;
    }

    public String periodId() {
        return periodId;
    }

    public Entry get(String questId) {
        return entries.get(questId);
    }

    /** Entrada vacía con {@code goals} objetivos (o la existente). */
    public Entry start(String questId, int goals) {
        return entries.computeIfAbsent(questId, k -> new Entry(new double[goals], new double[goals], false));
    }

    public Map<String, Entry> entries() {
        return entries;
    }

    public int completed() {
        int n = 0;
        for (Entry e : entries.values()) if (e.done) n++;
        return n;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("id", periodId);
        JsonObject q = new JsonObject();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            Entry v = e.getValue();
            JsonObject x;
            if (v.size() == 1) {
                x = part(v, 0);
            } else {
                x = new JsonObject();
                JsonArray parts = new JsonArray();
                for (int i = 0; i < v.size(); i++) parts.add(part(v, i));
                x.add("o", parts);
            }
            if (v.done) x.addProperty("d", true);
            q.add(e.getKey(), x);
        }
        o.add("q", q);
        return o;
    }

    private static JsonObject part(Entry v, int i) {
        JsonObject x = new JsonObject();
        x.addProperty("p", round(v.progress[i]));
        if (v.base[i] != 0) x.addProperty("b", v.base[i]);
        return x;
    }

    /** null si no hay datos o son de otro periodo. */
    public static QuestProgress fromJson(JsonElement el, String expectedPeriod) {
        if (el == null || !el.isJsonObject()) return null;
        JsonObject o = el.getAsJsonObject();
        if (!o.has("id") || !o.get("id").getAsString().equals(expectedPeriod)) return null;
        QuestProgress qp = new QuestProgress(expectedPeriod);
        if (o.has("q") && o.get("q").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("q").entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject x = e.getValue().getAsJsonObject();
                JsonArray parts = x.has("o") && x.get("o").isJsonArray() ? x.getAsJsonArray("o") : null;
                int n = parts == null ? 1 : parts.size();
                double[] progress = new double[n];
                double[] base = new double[n];
                for (int i = 0; i < n; i++) {
                    JsonElement pe = parts == null ? x : parts.get(i);
                    if (!pe.isJsonObject()) continue;
                    JsonObject p = pe.getAsJsonObject();
                    progress[i] = p.has("p") ? p.get("p").getAsDouble() : 0;
                    base[i] = p.has("b") ? p.get("b").getAsDouble() : 0;
                }
                qp.entries.put(e.getKey(), new Entry(progress, base, x.has("d") && x.get("d").getAsBoolean()));
            }
        }
        return qp;
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
