package me.gordi.losperrisextras.module.sandbox;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Ajustes de settings/sandbox.yml ya leídos. */
final class SandboxSettings {

    boolean requireModerator;
    boolean endOnQuit;
    boolean restoreOnDisable;
    boolean glow;
    /** Registra en consola qué inventarios se abren (para descubrir los de los mods); se cambia con /lpa sandbox probe. */
    volatile boolean probe;
    Set<String> allowedWorlds = Set.of();

    boolean containers;
    Set<String> allowedInventories = Set.of();
    boolean dropItems;
    boolean pickupItems;
    boolean spawnEggs;
    boolean pvp;
    boolean blockEntityItems;
    boolean moddedItems;
    Set<String> allowedMods = Set.of();
    List<Pattern> denyItems = List.of();
    List<Pattern> denyEntities = List.of();
    Set<String> blockedCommands = Set.of();

    List<String> grant = List.of();
    List<String> deny = List.of();
    List<String> onEnter = List.of();
    List<String> onExit = List.of();

    void load(FileConfiguration c) {
        requireModerator = c.getBoolean("require-moderator-online", true);
        endOnQuit = c.getBoolean("end-on-quit", true);
        restoreOnDisable = c.getBoolean("restore-on-disable", true);
        glow = c.getBoolean("glow", true);
        probe = c.getBoolean("probe", false);
        allowedWorlds = new HashSet<>(c.getStringList("allowed-worlds"));

        containers = c.getBoolean("restrictions.containers", true);
        allowedInventories = upper(c.getStringList("restrictions.allowed-inventories"));
        dropItems = c.getBoolean("restrictions.drop-items", true);
        pickupItems = c.getBoolean("restrictions.pickup-items", true);
        spawnEggs = c.getBoolean("restrictions.spawn-eggs", true);
        pvp = c.getBoolean("restrictions.pvp", true);
        blockEntityItems = c.getBoolean("restrictions.block-entity-items", true);
        moddedItems = c.getBoolean("restrictions.modded-items", true);
        allowedMods = lower(c.getStringList("restrictions.allowed-mods"));
        denyItems = Globs.compile(c.getStringList("restrictions.deny-items"));
        denyEntities = Globs.compile(c.getStringList("restrictions.deny-entities"));
        blockedCommands = lower(c.getStringList("restrictions.blocked-commands"));

        grant = c.getStringList("permissions.grant");
        deny = c.getStringList("permissions.deny");
        onEnter = c.getStringList("commands.on-enter");
        onExit = c.getStringList("commands.on-exit");
    }

    private static Set<String> upper(List<String> in) {
        Set<String> out = new HashSet<>();
        for (String s : in) if (s != null && !s.isBlank()) out.add(s.trim().toUpperCase(Locale.ROOT));
        return out;
    }

    private static Set<String> lower(List<String> in) {
        Set<String> out = new HashSet<>();
        for (String s : in) if (s != null && !s.isBlank()) out.add(s.trim().toLowerCase(Locale.ROOT));
        return out;
    }
}
