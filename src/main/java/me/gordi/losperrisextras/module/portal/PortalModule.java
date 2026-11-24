package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Bloquea o permite portales Nether / End / Overworld.
 * Bypass por permiso Bukkit (grupos LuckPerms sin API extra).
 */
public final class PortalModule extends ExtrasModule implements Listener {

    public static final String ID = "portal";

    private boolean nether;
    private boolean end;
    private boolean overworldFromNether;
    private boolean overworldFromEnd;
    private String denyNether;
    private String denyEnd;
    private String denyOverworld;
    private String bypassNether;
    private String bypassEnd;
    private String bypassOverworld;
    private Set<String> worlds;

    public PortalModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        reloadSettings();
        listen(this);
        command(SubCommand.of("portal")
                .permission(ExtrasPerms.PORTAL_ADMIN)
                .executes(this::onCommand)
                .completes((s, a) -> {
                    if (a.length == 1) return List.of("status", "nether", "end", "overworld-nether", "overworld-end");
                    if (a.length == 2) return List.of("on", "off");
                    return List.of();
                })
                .build());
    }

    private void reloadSettings() {
        FileConfiguration c = config();
        nether = c.getBoolean("nether.enabled", true);
        end = c.getBoolean("end.enabled", true);
        overworldFromNether = c.getBoolean("overworld-from-nether.enabled", true);
        overworldFromEnd = c.getBoolean("overworld-from-end.enabled", true);
        denyNether = Text.color(c.getString("nether.deny-message", "&cEl Nether está cerrado."));
        denyEnd = Text.color(c.getString("end.deny-message", "&cEl End está cerrado."));
        denyOverworld = Text.color(c.getString("overworld-from-nether.deny-message",
                c.getString("overworld-from-end.deny-message", "&cNo puede volver al Overworld por portal ahora.")));
        bypassNether = c.getString("nether.bypass-permission", "losperris.extras.portal.nether");
        bypassEnd = c.getString("end.bypass-permission", "losperris.extras.portal.end");
        bypassOverworld = c.getString("overworld-from-nether.bypass-permission",
                c.getString("overworld-from-end.bypass-permission", "losperris.extras.portal.overworld"));
        worlds = new HashSet<>();
        for (String w : c.getStringList("worlds")) if (w != null && !w.isBlank()) worlds.add(w.trim());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        Player p = e.getPlayer();
        if (!applies(p.getWorld()) || p.hasPermission(ExtrasPerms.PORTAL_BYPASS)) return;

        PlayerTeleportEvent.TeleportCause cause = e.getCause();
        World.Environment from = p.getWorld().getEnvironment();
        World to = e.getTo() == null ? null : e.getTo().getWorld();
        World.Environment dest = to == null ? null : to.getEnvironment();

        if (cause == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            if (from == World.Environment.NORMAL && dest == World.Environment.NETHER) {
                if (!nether && !p.hasPermission(bypassNether)) block(e, p, denyNether);
            } else if (from == World.Environment.NETHER && (dest == null || dest == World.Environment.NORMAL)) {
                if (!overworldFromNether && !p.hasPermission(bypassOverworld)) block(e, p, denyOverworld);
            }
        } else if (cause == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            if (from == World.Environment.NORMAL && dest == World.Environment.THE_END) {
                if (!end && !p.hasPermission(bypassEnd)) block(e, p, denyEnd);
            } else if (from == World.Environment.THE_END && (dest == null || dest == World.Environment.NORMAL)) {
                if (!overworldFromEnd && !p.hasPermission(bypassOverworld)) block(e, p, denyOverworld);
            }
        }
    }

    private boolean applies(World world) {
        return worlds.isEmpty() || worlds.contains(world.getName());
    }

    private static void block(PlayerPortalEvent e, Player p, String msg) {
        e.setCancelled(true);
        p.sendMessage(msg);
    }

    private void onCommand(CommandSender s, String[] a) {
        if (a.length == 0 || "status".equalsIgnoreCase(a[0])) {
            s.sendMessage(Text.color("&7Nether: " + onOff(nether) + " &8| &7End: " + onOff(end)
                    + " &8| &7OW←Nether: " + onOff(overworldFromNether)
                    + " &8| &7OW←End: " + onOff(overworldFromEnd)));
            return;
        }
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        Boolean value = parseOnOff(a[1]);
        if (value == null) {
            i18n().send(s, "portal.usage");
            return;
        }
        String key = a[0].toLowerCase(Locale.ROOT);
        switch (key) {
            case "nether" -> {
                nether = value;
                config().set("nether.enabled", value);
            }
            case "end" -> {
                end = value;
                config().set("end.enabled", value);
            }
            case "overworld-nether" -> {
                overworldFromNether = value;
                config().set("overworld-from-nether.enabled", value);
            }
            case "overworld-end" -> {
                overworldFromEnd = value;
                config().set("overworld-from-end.enabled", value);
            }
            default -> {
                i18n().send(s, "portal.usage");
                return;
            }
        }
        try {
            java.io.File f = new java.io.File(plugin.getDataFolder(), "settings/portal.yml");
            config().save(f);
            plugin.configs().forget(ID);
        } catch (java.io.IOException ex) {
            log().warning("portal: no se pudo guardar settings/portal.yml: " + ex.getMessage());
        }
        i18n().send(s, "portal.set", "value", key, "title", onOff(value));
    }

    private static Boolean parseOnOff(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        if (s.equals("on") || s.equals("true") || s.equals("1") || s.equals("enable") || s.equals("activar")) return true;
        if (s.equals("off") || s.equals("false") || s.equals("0") || s.equals("disable") || s.equals("desactivar")) return false;
        return null;
    }

    private static String onOff(boolean v) {
        return v ? "&aON" : "&cOFF";
    }
}
