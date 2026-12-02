package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;

/** Ajustes generales de portal.yml (los de cada dimensión están en {@link Gate}). */
final class PortalSettings {

    boolean blockCreation;
    boolean blockAutoGen;
    boolean protectOfficial;
    /** Bypass ADMINISTRATIVO general; nada que ver con el ticket de cada puerta. Apagado por defecto. */
    boolean bypassEnabled;
    int defaultRadius = 4;
    String denyCreate = "";
    String denyUse = "";
    String denyBreak = "";
    private Set<String> worlds = Set.of();

    void load(FileConfiguration c) {
        blockCreation = c.getBoolean("block-creation", true);
        blockAutoGen = c.getBoolean("block-auto-generation", true);
        protectOfficial = c.getBoolean("protect-official", true);
        bypassEnabled = c.getBoolean("bypass.enabled", false);
        defaultRadius = Math.max(1, c.getInt("default-radius", 4));
        denyCreate = Text.color(c.getString("messages.deny-create", "&cSolo el staff puede encender portales oficiales."));
        denyUse = Text.color(c.getString("messages.deny-use", "&cEste portal no está autorizado."));
        denyBreak = Text.color(c.getString("messages.deny-break", "&cNo puede romper un portal oficial."));
        Set<String> w = new HashSet<>();
        for (String name : c.getStringList("worlds")) if (name != null && !name.isBlank()) w.add(name.trim());
        worlds = w;
    }

    /** ¿Las reglas aplican en este mundo? (lista vacía = todos). */
    boolean applies(World world) {
        return world != null && (worlds.isEmpty() || worlds.contains(world.getName()));
    }

    /** Bypass administrativo: solo cuenta con el interruptor global ON y el permiso. Salta cierre y ticket. */
    boolean canBypass(Player p) {
        return bypassEnabled && p.hasPermission(ExtrasPerms.PORTAL_BYPASS);
    }

    /** Puede encender y romper portales oficiales: admin de portales o bypass. */
    boolean isStaff(Player p) {
        return p.hasPermission(ExtrasPerms.PORTAL_ADMIN) || canBypass(p);
    }
}
