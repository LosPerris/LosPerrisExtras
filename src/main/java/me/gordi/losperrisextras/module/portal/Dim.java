package me.gordi.losperrisextras.module.portal;

import org.bukkit.World;

import java.util.Locale;

/** Dimensión de un mundo (con respaldo por nombre para servidores híbridos que lo llaman DIM-1 / DIM1). */
enum Dim {
    OVERWORLD, NETHER, END;

    static Dim of(World w) {
        if (w == null) return OVERWORLD;
        switch (w.getEnvironment()) {
            case NETHER: return NETHER;
            case THE_END: return END;
            default: break;
        }
        String n = w.getName().toLowerCase(Locale.ROOT);
        if (n.contains("nether") || n.endsWith("dim-1")) return NETHER;
        if (n.contains("the_end") || n.endsWith("dim1")) return END;
        return OVERWORLD;
    }
}
