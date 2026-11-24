package me.gordi.losperrisextras.module.holograms;

import java.util.Locale;

/**
 * Holograma de ranking colocado por un admin: qué top muestra y dónde.
 *
 * @param source  ALLTIME, WEEKLY, MONTHLY, SEASON o EVENT (en este último {@code stat} se ignora)
 * @param stat    clave de la estadística ({@code StatType.key})
 */
public record HologramSpot(String id, Source source, String stat, int size, String world, double x, double y, double z) {

    public static final int MAX_SIZE = 15;

    /** Origen de los datos del top. */
    public enum Source {
        ALLTIME, WEEKLY, MONTHLY, SEASON, EVENT;

        public final String id = name().toLowerCase(Locale.ROOT);

        /** Acepta el id en inglés o español; null si no existe. */
        public static Source parse(String raw) {
            if (raw == null) return null;
            return switch (raw.trim().toLowerCase(Locale.ROOT)) {
                case "alltime", "all", "total", "global", "siempre" -> ALLTIME;
                case "weekly", "week", "semanal", "semana" -> WEEKLY;
                case "monthly", "month", "mensual", "mes" -> MONTHLY;
                case "season", "temporada" -> SEASON;
                case "event", "evento" -> EVENT;
                default -> null;
            };
        }
    }

    /** Nombre del holograma en el plugin de hologramas (sin guardarse en sus archivos). */
    public String backendName() {
        return "lpa_" + id;
    }

    /** {@code [a-z0-9_-]{1,24}}. */
    public static boolean validId(String id) {
        return id != null && id.matches("[a-z0-9_-]{1,24}");
    }

    public static int clampSize(int size) {
        return Math.max(1, Math.min(MAX_SIZE, size));
    }

    public HologramSpot at(String world, double x, double y, double z) {
        return new HologramSpot(id, source, stat, size, world, x, y, z);
    }
}
