package me.gordi.losperrisextras.module.streaks;

import java.time.LocalDate;
import java.util.List;
import java.util.NavigableMap;

/** Cálculo puro de rachas de conexión (JUnit). */
public final class StreakMath {

    private StreakMath() {}

    /**
     * Racha tras conectarse hoy. Mismo día = sin cambios; día siguiente = +1; si pasó más de un
     * día (o no hay registro) vuelve a 1.
     */
    public static int next(LocalDate last, LocalDate today, int current) {
        if (last == null || current <= 0) return 1;
        if (today.equals(last)) return current;
        if (today.equals(last.plusDays(1))) return current + 1;
        return today.isBefore(last) ? current : 1; // reloj atrasado: no se castiga
    }

    /**
     * Recompensa del día {@code streak}: la exacta si existe; si no y hay ciclo, la del día
     * equivalente dentro del ciclo (con ciclo 7 el día 8 repite la del 1). null si no hay.
     */
    public static <T> T rewardFor(int streak, NavigableMap<Integer, T> rewards, int cycle) {
        if (streak <= 0 || rewards.isEmpty()) return null;
        T exact = rewards.get(streak);
        if (exact != null) return exact;
        if (cycle > 0 && streak > cycle) return rewards.get(((streak - 1) % cycle) + 1);
        return null;
    }

    /** Utilidad para mostrar el siguiente día con premio (o -1). */
    public static int nextRewardDay(int streak, NavigableMap<Integer, List<String>> rewards, int cycle) {
        for (int d = streak + 1; d <= streak + Math.max(cycle, rewards.isEmpty() ? 0 : rewards.lastKey()) + 1; d++) {
            if (rewardFor(d, rewards, cycle) != null) return d;
        }
        return -1;
    }
}
