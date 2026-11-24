package me.gordi.losperrisextras.module.playtime;

/** Cálculo puro de recompensas por tiempo activo (JUnit). */
public final class PlaytimeMath {

    private PlaytimeMath() {}

    /** Cuántos múltiplos de {@code interval} se cruzaron al pasar de {@code before} a {@code after}. */
    public static long crossed(long before, long after, long interval) {
        if (interval <= 0 || after <= before) return 0;
        return Math.max(0, after / interval - Math.max(0, before) / interval);
    }

    /** Segundos que faltan para la siguiente recompensa. */
    public static long untilNext(long seconds, long interval) {
        if (interval <= 0) return -1;
        return interval - (Math.max(0, seconds) % interval);
    }
}
