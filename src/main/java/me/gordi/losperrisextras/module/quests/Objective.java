package me.gordi.losperrisextras.module.quests;

import java.util.Locale;
import java.util.Set;

/**
 * Objetivo de una misión:
 * <ul>
 *   <li>{@code stat:<estadística>}: lo que suba la estadística durante el periodo (mob_kills, time...).</li>
 *   <li>{@code event:<tipo>[:<filtro>]}: cuenta eventos. Tipos: break, place, kill, craft, consume,
 *       fish, enchant, chat. Filtro opcional: material o entidad (DIAMOND_ORE, ZOMBIE...).</li>
 * </ul>
 */
public record Objective(Type type, String key, String filter) {

    public enum Type { STAT, EVENT }

    public static final Set<String> EVENTS = Set.of("break", "place", "kill", "craft", "consume", "fish", "enchant", "chat");

    /** @throws IllegalArgumentException con el motivo si no es válido */
    public static Objective parse(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("objective vacío");
        String[] p = raw.trim().split(":", 3);
        String kind = p[0].toLowerCase(Locale.ROOT);
        if (p.length < 2 || p[1].isBlank()) throw new IllegalArgumentException("formato: stat:<estadística> o event:<tipo>[:<filtro>]");
        String key = p[1].trim().toLowerCase(Locale.ROOT);
        switch (kind) {
            case "stat" -> {
                if (p.length > 2) throw new IllegalArgumentException("stat no admite filtro");
                return new Objective(Type.STAT, key, null);
            }
            case "event" -> {
                if (!EVENTS.contains(key)) throw new IllegalArgumentException("evento desconocido '" + key + "' (válidos: " + String.join(", ", EVENTS) + ")");
                String filter = p.length > 2 && !p[2].isBlank() ? p[2].trim().toUpperCase(Locale.ROOT).replace("MINECRAFT:", "") : null;
                if (filter != null && (key.equals("chat") || key.equals("fish") || key.equals("enchant"))) {
                    throw new IllegalArgumentException("el evento '" + key + "' no admite filtro");
                }
                return new Objective(Type.EVENT, key, filter);
            }
            default -> throw new IllegalArgumentException("tipo desconocido '" + kind + "' (stat o event)");
        }
    }

    /** true si el evento {@code event} con el objeto/entidad {@code what} cuenta. */
    public boolean matches(String event, String what) {
        return type == Type.EVENT && key.equals(event) && (filter == null || filter.equalsIgnoreCase(what));
    }

    @Override
    public String toString() {
        return type == Type.STAT ? "stat:" + key : "event:" + key + (filter == null ? "" : ":" + filter);
    }
}
