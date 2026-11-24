package me.gordi.losperrisextras.module.moderation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.gordi.mineapi.core.storage.JsonFiles;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Historial de sanciones: un archivo pequeño por jugador sancionado
 * ({@code data/sanctions/<uuid>.json}, solo se lee al consultarlo) y un índice en memoria
 * de silencios activos ({@code mutes.json}) que se consulta en cada mensaje de chat sin E/S.
 * Sin dependencias de Bukkit (JUnit).
 */
public final class SanctionStore {

    public enum Type { WARN, KICK, MUTE, UNMUTE, BAN, UNBAN }

    /** until: 0 = permanente / no aplica. */
    public record Sanction(Type type, String reason, String by, long at, long until) {
        public JsonObject toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("type", type.name().toLowerCase(Locale.ROOT));
            o.addProperty("reason", reason);
            o.addProperty("by", by);
            o.addProperty("at", at);
            if (until > 0) o.addProperty("until", until);
            return o;
        }

        static Sanction fromJson(JsonObject o) {
            try {
                return new Sanction(Type.valueOf(o.get("type").getAsString().toUpperCase(Locale.ROOT)),
                        o.has("reason") ? o.get("reason").getAsString() : "",
                        o.has("by") ? o.get("by").getAsString() : "",
                        o.get("at").getAsLong(),
                        o.has("until") ? o.get("until").getAsLong() : 0L);
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    /** Sin silencio. */
    public static final long NOT_MUTED = -1L;

    private final File dir;
    private final File mutesFile;
    private final int historyMax;
    private final Logger log;
    /** uuid -> fin del silencio (0 = permanente). */
    private final Map<UUID, Long> mutes = new ConcurrentHashMap<>();

    public SanctionStore(File dir, int historyMax, Logger log) {
        this.dir = dir;
        this.mutesFile = new File(dir, "mutes.json");
        this.historyMax = Math.max(5, historyMax);
        this.log = log;
    }

    public void loadMutes(long now) {
        mutes.clear();
        JsonObject o = JsonFiles.read(mutesFile);
        if (o == null) return;
        for (Map.Entry<String, JsonElement> e : o.entrySet()) {
            try {
                long until = e.getValue().getAsLong();
                if (until == 0 || until > now) mutes.put(UUID.fromString(e.getKey()), until);
            } catch (RuntimeException ignored) {
                // entrada corrupta: se descarta
            }
        }
    }

    /** Fin del silencio (0 = permanente) o {@link #NOT_MUTED}. Lock-free: se llama en cada chat. */
    public long muteUntil(UUID uuid, long now) {
        Long until = mutes.get(uuid);
        if (until == null) return NOT_MUTED;
        if (until != 0 && until <= now) {
            mutes.remove(uuid, until);
            return NOT_MUTED;
        }
        return until;
    }

    public int activeMutes() {
        return mutes.size();
    }

    public void setMute(UUID uuid, long until) {
        mutes.put(uuid, until);
    }

    public boolean clearMute(UUID uuid) {
        return mutes.remove(uuid) != null;
    }

    /** Escribe el índice de silencios (E/S: hilo asíncrono). */
    public synchronized void saveMutes() {
        JsonObject o = new JsonObject();
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Long> e : mutes.entrySet()) {
            if (e.getValue() == 0 || e.getValue() > now) o.addProperty(e.getKey().toString(), e.getValue());
        }
        write(mutesFile, o);
    }

    /** Añade al historial (E/S: hilo asíncrono). Conserva las {@code historyMax} más recientes. */
    public synchronized void append(UUID uuid, String name, Sanction s) {
        File f = file(uuid);
        JsonObject root = JsonFiles.read(f);
        if (root == null) root = new JsonObject();
        JsonArray list = root.has("history") && root.get("history").isJsonArray() ? root.getAsJsonArray("history") : new JsonArray();
        list.add(s.toJson());
        while (list.size() > historyMax) list.remove(0);
        root.addProperty("name", name);
        root.add("history", list);
        write(f, root);
    }

    /** Historial, más reciente primero (E/S: hilo asíncrono). */
    public synchronized List<Sanction> history(UUID uuid) {
        List<Sanction> out = new ArrayList<>();
        JsonObject root = JsonFiles.read(file(uuid));
        if (root == null || !root.has("history") || !root.get("history").isJsonArray()) return out;
        for (JsonElement el : root.getAsJsonArray("history")) {
            if (!el.isJsonObject()) continue;
            Sanction s = Sanction.fromJson(el.getAsJsonObject());
            if (s != null) out.add(0, s);
        }
        return out;
    }

    private File file(UUID uuid) {
        return new File(dir, uuid + ".json");
    }

    private void write(File f, JsonObject o) {
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("mkdirs " + dir);
            JsonFiles.write(f, o, false);
        } catch (IOException e) {
            log.warning("No se pudo guardar " + f.getName() + ": " + e.getMessage());
        }
    }
}
