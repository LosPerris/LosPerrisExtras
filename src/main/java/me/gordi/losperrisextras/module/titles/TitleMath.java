package me.gordi.losperrisextras.module.titles;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Reglas puras de títulos (sin Bukkit): qué se desbloquea y cómo se muestra. */
public final class TitleMath {

    private TitleMath() {
    }

    /**
     * Títulos por estadística que el jugador ya cumple y aún no tiene.
     * @param value valor de por vida de cada estadística
     */
    public static List<TitleDef> newlyUnlocked(Collection<TitleDef> defs, Set<String> owned, ToDoubleFunction<TitleDef> value) {
        List<TitleDef> out = new ArrayList<>();
        for (TitleDef d : defs) {
            if (d.kind() != TitleDef.Kind.STAT || owned.contains(d.id())) continue;
            if (value.applyAsDouble(d) >= d.value()) out.add(d);
        }
        return out;
    }

    /** Títulos de temporada que da acabar en el puesto {@code bestRank} (1 = primero). */
    public static List<TitleDef> seasonTitles(Collection<TitleDef> defs, int bestRank) {
        List<TitleDef> out = new ArrayList<>();
        if (bestRank < 1) return out;
        for (TitleDef d : defs) if (d.kind() == TitleDef.Kind.SEASON && bestRank <= d.seasonTop()) out.add(d);
        return out;
    }

    /** Aplica el formato ({@code {title}}); cadena vacía si no hay título. */
    public static String format(String format, String title) {
        if (title == null || title.isEmpty()) return "";
        return (format == null || format.isEmpty() ? "{title}" : format).replace("{title}", title);
    }

    /** Progreso 0..1 hacia un título por estadística. */
    public static double progress(TitleDef d, double current) {
        if (d.kind() != TitleDef.Kind.STAT) return 0;
        return Math.max(0, Math.min(1, current / d.value()));
    }
}
