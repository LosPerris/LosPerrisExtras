package me.gordi.losperrisextras.module.portal;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;

/** Las cuatro puertas: Nether, End y los retornos al Overworld desde cada uno. */
final class PortalGates {

    final Gate nether = new Gate("nether", "nether", "losperris.extras.portal.nether",
            "&cEl Nether está cerrado.", "&cNo tienes acceso al portal del Nether.");
    final Gate end = new Gate("end", "end", "losperris.extras.portal.end",
            "&cEl End está cerrado.", "&cNo tienes acceso al portal del End.");
    final Gate backNether = new Gate("overworld-from-nether", "overworld-nether", "losperris.extras.portal.overworld",
            "&cEl retorno al Overworld está cerrado.", "&cNo tienes acceso a este portal.");
    final Gate backEnd = new Gate("overworld-from-end", "overworld-end", "losperris.extras.portal.overworld",
            "&cEl retorno al Overworld está cerrado.", "&cNo tienes acceso a este portal.");

    private final List<Gate> all = List.of(nether, end, backNether, backEnd);

    List<Gate> all() {
        return all;
    }

    void load(FileConfiguration c) {
        for (Gate g : all) g.load(c);
    }

    /** Puerta que se cruza al ir de {@code from} a {@code to} (null si no hay cambio de dimensión controlado). */
    Gate between(Dim from, Dim to) {
        if (from == to) return null;
        if (to == Dim.NETHER) return nether;
        if (to == Dim.END) return end;
        if (from == Dim.NETHER) return backNether;
        if (from == Dim.END) return backEnd;
        return null;
    }

    /** Portal del End: Overworld → End usa {@code end}; End → Overworld usa {@code overworld-from-end}. */
    Gate forEndPortal(Dim from) {
        return from == Dim.END ? backEnd : from == Dim.OVERWORLD ? end : null;
    }

    /** Puerta por su palabra de comando o por el nombre de la sección (null si no existe). */
    Gate byArg(String raw) {
        String a = raw.toLowerCase(Locale.ROOT);
        for (Gate g : all) {
            if (g.arg.equals(a) || g.key.equals(a) || g.arg.replace('-', '_').equals(a)) return g;
        }
        return null;
    }
}
