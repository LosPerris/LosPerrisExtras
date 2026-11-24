package me.gordi.losperrisextras.module.holograms;

import java.util.ArrayList;
import java.util.List;

/**
 * Construye las líneas de un holograma de ranking (puro, sin Bukkit: se prueba con JUnit).
 * Formatos con {@code {position}}, {@code {player}}, {@code {value}}; cabecera con {@code {title}}.
 */
public final class HologramLines {

    /** Fila ya formateada del top. */
    public record Entry(String player, String value) {
    }

    private HologramLines() {
    }

    /**
     * @param header  cabecera (puede tener {title})
     * @param title   título del top ("Asesinatos — semanal")
     * @param line    formato de cada puesto
     * @param empty   formato de un hueco sin jugador (null = no se rellenan los huecos)
     * @param footer  pie (null o vacío = sin pie)
     */
    public static List<String> build(String header, String title, String line, String empty, String footer,
                                     List<Entry> rows, int size) {
        List<String> out = new ArrayList<>(size + 2);
        out.add(header.replace("{title}", title));
        for (int i = 0; i < size; i++) {
            if (i < rows.size()) {
                Entry e = rows.get(i);
                out.add(apply(line, i + 1, e.player(), e.value()));
            } else if (empty != null) {
                out.add(apply(empty, i + 1, "---", "0"));
            } else {
                break;
            }
        }
        if (footer != null && !footer.isEmpty()) out.add(footer);
        return out;
    }

    private static String apply(String fmt, int pos, String player, String value) {
        return fmt.replace("{position}", String.valueOf(pos)).replace("{player}", player).replace("{value}", value);
    }
}
