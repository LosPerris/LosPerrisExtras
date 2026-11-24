package me.gordi.losperrisextras.module.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tabla de un evento temporal (sin Bukkit: se prueba con JUnit). Al ver a un jugador por primera
 * vez se guarda su valor como base; su puntuación es {@code actual − base} (nunca negativa). Los que
 * se desconectan conservan su puntuación. No es seguro entre hilos: lo usa solo el hilo principal
 * y la web lee la copia inmutable de {@link #ranking()}.
 */
public final class EventBoard {

    public record Row(UUID uuid, String name, double score) {
    }

    private static final class Entry {
        String name;
        double base;
        double score;
    }

    private static final Comparator<Row> ORDER = Comparator.comparingDouble(Row::score).reversed()
            .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER);

    private final Map<UUID, Entry> entries = new HashMap<>();
    private volatile List<Row> ranking = List.of();

    /** Actualiza con el valor en vivo del jugador. @return true si cambió su puntuación */
    public boolean update(UUID uuid, String name, double current) {
        Entry e = entries.get(uuid);
        if (e == null) {
            e = new Entry();
            e.name = name;
            e.base = current;
            entries.put(uuid, e);
            return false;
        }
        e.name = name;
        double score = Math.max(0, current - e.base);
        if (current < e.base) {
            // reseteado o editado a la baja: conserva lo ganado y rebasa
            e.base = current - e.score;
            score = e.score;
        }
        if (score == e.score) return false;
        e.score = score;
        return true;
    }

    /** Recalcula la clasificación (solo jugadores con puntuación &gt; 0). */
    public List<Row> rank() {
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            if (e.getValue().score > 0) rows.add(new Row(e.getKey(), e.getValue().name, e.getValue().score));
        }
        rows.sort(ORDER);
        ranking = List.copyOf(rows);
        return ranking;
    }

    /** Última clasificación calculada (inmutable, segura entre hilos). */
    public List<Row> ranking() {
        return ranking;
    }

    /** Puesto (1..n) en la última clasificación; 0 si no puntúa. */
    public int rankOf(UUID uuid) {
        List<Row> r = ranking;
        for (int i = 0; i < r.size(); i++) if (r.get(i).uuid().equals(uuid)) return i + 1;
        return 0;
    }

    public double scoreOf(UUID uuid) {
        Entry e = entries.get(uuid);
        return e == null ? 0 : e.score;
    }

    public int participants() {
        return entries.size();
    }

    public JsonObject toJson() {
        JsonObject out = new JsonObject();
        for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
            JsonArray a = new JsonArray();
            a.add(e.getValue().name);
            a.add(e.getValue().base);
            a.add(e.getValue().score);
            out.add(e.getKey().toString(), a);
        }
        return out;
    }

    public static EventBoard fromJson(JsonObject json) {
        EventBoard b = new EventBoard();
        if (json == null) return b;
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            try {
                JsonArray a = e.getValue().getAsJsonArray();
                Entry en = new Entry();
                en.name = a.get(0).getAsString();
                en.base = a.get(1).getAsDouble();
                en.score = a.get(2).getAsDouble();
                b.entries.put(UUID.fromString(e.getKey()), en);
            } catch (Exception ignored) {
                // entrada corrupta: se ignora
            }
        }
        b.rank();
        return b;
    }

    /** Copia de las bases (para pruebas). */
    Map<UUID, Double> bases() {
        Map<UUID, Double> out = new HashMap<>();
        entries.forEach((k, v) -> out.put(k, v.base));
        return out;
    }
}
