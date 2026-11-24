package me.gordi.losperrisextras.module.seasons;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/** Cálculos puros de temporadas (calendario y nombres). Sin Bukkit: se prueba con JUnit. */
public final class SeasonMath {

    private SeasonMath() {
    }

    public enum Kind { MONTHLY, WEEKLY, DAYS, MANUAL }

    /** Calendario: {@code monthly}, {@code weekly}, {@code <N>d} (cada N días) o {@code manual}. */
    public record Schedule(Kind kind, int days) {

        public static final Schedule MANUAL = new Schedule(Kind.MANUAL, 0);

        /** @return el calendario, o null si el texto no es válido */
        public static Schedule parse(String raw) {
            if (raw == null) return null;
            String s = raw.trim().toLowerCase(Locale.ROOT);
            switch (s) {
                case "monthly": case "mensual": return new Schedule(Kind.MONTHLY, 0);
                case "weekly": case "semanal": return new Schedule(Kind.WEEKLY, 0);
                case "manual": case "": return MANUAL;
                default:
                    if (s.matches("\\d{1,4}d")) {
                        int d = Integer.parseInt(s.substring(0, s.length() - 1));
                        return d > 0 ? new Schedule(Kind.DAYS, d) : null;
                    }
                    return null;
            }
        }

        public String id() {
            return kind == Kind.DAYS ? days + "d" : kind.name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Fin de una temporada que empieza en {@code start}. Mensual: día 1 del mes siguiente a las 00:00;
     * semanal: siguiente inicio de semana; N días: {@code start + N·24h}; manual: 0 (sin fin).
     */
    public static long end(Schedule s, long start, ZoneId zone, DayOfWeek weekStart) {
        LocalDate day = java.time.Instant.ofEpochMilli(start).atZone(zone).toLocalDate();
        switch (s.kind()) {
            case MONTHLY:
                return day.withDayOfMonth(1).plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli();
            case WEEKLY:
                return day.with(TemporalAdjusters.previousOrSame(weekStart)).plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli();
            case DAYS:
                return start + s.days() * 86_400_000L;
            default:
                return 0L;
        }
    }

    /** ¿Ya terminó? Las manuales nunca terminan solas. */
    public static boolean due(long end, long now) {
        return end > 0 && now >= end;
    }

    /** Días completos o parciales que faltan (redondeo hacia arriba); -1 si no tiene fin. */
    public static long daysLeft(long end, long now) {
        if (end <= 0) return -1;
        long ms = Math.max(0, end - now);
        return (ms + 86_399_999L) / 86_400_000L;
    }

    /** Nombre a partir del formato: {@code {number}}, {@code {year}}, {@code {month}} (01-12). */
    public static String name(String format, int number, LocalDate start) {
        String f = format == null || format.isBlank() ? "#{number}" : format;
        return f.replace("{number}", String.valueOf(number))
                .replace("{year}", String.valueOf(start.getYear()))
                .replace("{month}", String.format(Locale.ROOT, "%02d", start.getMonthValue()));
    }
}
