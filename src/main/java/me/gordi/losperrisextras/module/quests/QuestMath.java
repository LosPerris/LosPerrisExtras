package me.gordi.losperrisextras.module.quests;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Cálculos puros de periodos y selección de misiones (JUnit). */
public final class QuestMath {

    private QuestMath() {}

    public static LocalDate startDay(QuestKind kind, LocalDate day, DayOfWeek weekStart) {
        return kind == QuestKind.DAILY ? day : day.with(TemporalAdjusters.previousOrSame(weekStart));
    }

    /** Identificador del periodo: diario = 2026-10-29; semanal = "w" + fecha de inicio. */
    public static String periodId(QuestKind kind, LocalDate day, DayOfWeek weekStart) {
        LocalDate s = startDay(kind, day, weekStart);
        return kind == QuestKind.DAILY ? s.toString() : "w" + s;
    }

    /** Instante del siguiente reinicio (medianoche de la zona configurada). */
    public static long endMillis(QuestKind kind, LocalDate day, DayOfWeek weekStart, ZoneId zone) {
        LocalDate s = startDay(kind, day, weekStart);
        return (kind == QuestKind.DAILY ? s.plusDays(1) : s.plusWeeks(1)).atStartOfDay(zone).toInstant().toEpochMilli();
    }

    /**
     * Misiones activas del periodo: {@code count} de la lista elegidas al azar pero iguales para
     * todo el servidor (semilla = periodo). count &lt;= 0 o &gt;= tamaño = todas, en su orden.
     */
    public static List<String> select(List<String> pool, int count, String periodId) {
        if (count <= 0 || count >= pool.size()) return List.copyOf(pool);
        List<String> copy = new ArrayList<>(pool);
        Collections.shuffle(copy, new Random(periodId.hashCode() * 31L + pool.size()));
        List<String> chosen = copy.subList(0, count);
        // se muestran en el orden del archivo
        List<String> out = new ArrayList<>(count);
        for (String id : pool) if (chosen.contains(id)) out.add(id);
        return out;
    }

    /** Avance de un objetivo, 0..1. */
    public static double ratio(QuestDef.Goal goal, double progress) {
        return goal.amount() <= 0 ? 0 : Math.min(1, Math.max(0, progress) / goal.amount());
    }

    /** Avance total, 0..1: la media de los objetivos (cada uno topado en 1). Faltantes = 0. */
    public static double ratio(List<QuestDef.Goal> goals, double[] progress) {
        if (goals.isEmpty()) return 0;
        double sum = 0;
        for (int i = 0; i < goals.size(); i++) sum += ratio(goals.get(i), i < progress.length ? progress[i] : 0);
        return sum / goals.size();
    }

    /** true si todos los objetivos llegaron a su cantidad. */
    public static boolean met(List<QuestDef.Goal> goals, double[] progress) {
        if (progress.length < goals.size()) return false;
        for (int i = 0; i < goals.size(); i++) if (progress[i] < goals.get(i).amount()) return false;
        return true;
    }

    /** Porcentaje entero hacia abajo: 100 solo si está completa. */
    public static int percent(double ratio) {
        return (int) Math.floor(ratio * 100 + 1e-9);
    }
}
