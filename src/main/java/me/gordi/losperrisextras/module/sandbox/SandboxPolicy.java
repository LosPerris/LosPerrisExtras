package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasPerms;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.Locale;

/**
 * Qué se permite dentro del sandbox. La clave para cubrir mods que no conocemos es la política de
 * «denegar por defecto»: se rechaza todo inventario fuera de la lista y todo objeto, bloque o entidad que no sea
 * de Minecraft (salvo los mods de {@code allowed-mods}), sin necesidad de conocer cada mod.
 */
final class SandboxPolicy {

    /** Razones de rechazo = claves de lang {@code sandbox.denied-<razón>}. */
    static final String ITEM = "item";
    static final String MOD = "mod";
    static final String EGG = "egg";
    static final String ENTITY = "entity";

    private final SandboxSettings s;

    SandboxPolicy(SandboxSettings s) {
        this.s = s;
    }

    /** ¿Puede abrir este tipo de inventario? (por defecto solo el suyo). */
    boolean allowsInventory(Player p, InventoryType type) {
        if (!s.containers || p.hasPermission(ExtrasPerms.SANDBOX_CONTAINERS)) return true;
        return type != null && s.allowedInventories.contains(type.name());
    }

    /** Razón por la que el jugador no puede tener/usar/colocar este objeto o bloque, o null si puede. */
    String itemDenial(Player p, Material m) {
        if (m == null || m.isAir()) return null;
        String name = m.name();
        if (s.spawnEggs && name.endsWith("_SPAWN_EGG") && !p.hasPermission(ExtrasPerms.SANDBOX_SPAWNEGGS)) return EGG;
        String key = key(m);
        if (Globs.any(s.denyItems, name, key)) return ITEM;
        if (s.moddedItems && !p.hasPermission(ExtrasPerms.SANDBOX_MODS) && modBlocked(namespace(key))) return MOD;
        return null;
    }

    /** Igual que {@link #itemDenial} pero con el objeto completo (también rechaza los que llevan un bloque con datos). */
    String stackDenial(Player p, ItemStack it) {
        if (it == null || it.getType().isAir()) return null;
        String reason = itemDenial(p, it.getType());
        if (reason != null) return reason;
        if (s.blockEntityItems && it.hasItemMeta() && it.getItemMeta() instanceof BlockStateMeta b
                && b.hasBlockState() && !p.hasPermission(ExtrasPerms.SANDBOX_CONTAINERS)) {
            return ITEM;
        }
        return null;
    }

    /** Razón por la que no puede interactuar con la entidad, o null. */
    String entityDenial(Player p, Entity e) {
        String name = e.getType().name();
        String key = entityKey(e);
        if (Globs.any(s.denyEntities, name, key)) return ENTITY;
        if (s.moddedItems && !p.hasPermission(ExtrasPerms.SANDBOX_MODS) && modBlocked(namespace(key))) return MOD;
        return null;
    }

    /** Un espacio de nombres que no es de Minecraft y no está en {@code allowed-mods}. */
    boolean modBlocked(String namespace) {
        return !"minecraft".equals(namespace) && !s.allowedMods.contains(namespace);
    }

    /** {@code namespace:ruta} en minúsculas; los materiales de mods en servidores híbridos traen su espacio de nombres. */
    static String key(Material m) {
        try {
            return m.getKey().toString().toLowerCase(Locale.ROOT);
        } catch (RuntimeException ex) {
            return "minecraft:" + m.name().toLowerCase(Locale.ROOT);
        }
    }

    static String entityKey(Entity e) {
        try {
            return e.getType().getKey().toString().toLowerCase(Locale.ROOT);
        } catch (RuntimeException ex) {
            return "minecraft:" + e.getType().name().toLowerCase(Locale.ROOT);
        }
    }

    static String namespace(String key) {
        int i = key.indexOf(':');
        return i < 0 ? "minecraft" : key.substring(0, i);
    }
}
