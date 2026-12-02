package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.ExtrasConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/** Portales oficiales registrados: lectura, guardado (solo el bloque {@code portals}) y búsquedas. */
final class PortalRegistry {

    private final Map<String, PortalDef> portals = new LinkedHashMap<>();

    void load(FileConfiguration c, int defaultRadius, Logger log) {
        portals.clear();
        ConfigurationSection root = c.getConfigurationSection("portals");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            if (!PortalDef.validId(id)) {
                log.warning("portal: id inválido '" + id + "' (use [a-z0-9_-]{1,24}).");
                continue;
            }
            PortalDef def = PortalDef.from(id, root.getConfigurationSection(id), defaultRadius);
            if (def != null) portals.put(id, def);
        }
    }

    void clear() { portals.clear(); }
    int size() { return portals.size(); }
    boolean isEmpty() { return portals.isEmpty(); }
    boolean has(String id) { return portals.containsKey(id); }
    PortalDef get(String id) { return portals.get(id); }
    void put(PortalDef def) { portals.put(def.id(), def); }
    PortalDef remove(String id) { return portals.remove(id); }
    Collection<PortalDef> all() { return portals.values(); }
    java.util.Set<String> ids() { return portals.keySet(); }

    /** Quita de los demás portales el destino que apuntaba a {@code id}. */
    void clearLinksTo(String id) {
        for (Map.Entry<String, PortalDef> e : new ArrayList<>(portals.entrySet())) {
            if (id.equals(e.getValue().destination())) portals.put(e.getKey(), e.getValue().withDestination(null));
        }
    }

    /** Portal oficial más cercano que contiene el punto (null si no está en ninguno). */
    PortalDef find(Location loc) {
        PortalDef best = null;
        double bestDist = Double.MAX_VALUE;
        for (PortalDef def : portals.values()) {
            if (!def.contains(loc)) continue;
            Location c = def.location();
            if (c == null) continue;
            double d = c.distanceSquared(loc);
            if (d < bestDist) {
                bestDist = d;
                best = def;
            }
        }
        return best;
    }

    /** ¿Es obsidiana / bloque de portal dentro de un portal oficial protegido? */
    boolean isProtected(Block b) {
        Material m = b.getType();
        if (m != Material.OBSIDIAN && m != Material.NETHER_PORTAL && m != Material.CRYING_OBSIDIAN) return false;
        Location loc = b.getLocation().add(0.5, 0.5, 0.5);
        for (PortalDef def : portals.values()) {
            if (def.protect() && def.contains(loc)) return true;
        }
        return false;
    }

    /** Guarda solo el bloque {@code portals} de settings/portal.yml (el resto, comentarios incluidos, no se toca). */
    void save(ExtrasConfig configs, String moduleId, YamlConfiguration c) {
        ConfigurationSection root = c.getConfigurationSection("portals");
        if (root == null) root = c.createSection("portals");
        for (String k : new ArrayList<>(root.getKeys(false))) {
            if (!portals.containsKey(k)) root.set(k, null);
        }
        for (PortalDef def : portals.values()) {
            ConfigurationSection sec = root.getConfigurationSection(def.id());
            if (sec == null) sec = root.createSection(def.id());
            def.write(sec);
        }
        configs.saveTops(moduleId, c, "portals");
    }
}
