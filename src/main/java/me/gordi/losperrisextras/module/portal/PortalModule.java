package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.config.ConfigLayout;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Portales autorizados con destinos fijos.
 * Los jugadores pueden poner obsidiana, pero no encender ni usar portales no registrados.
 * Minecraft no genera portales al viajar; el destino lo marca el vínculo en portal.yml.
 */
public final class PortalModule extends ExtrasModule implements Listener {

    public static final String ID = "portal";

    private final Map<String, PortalDef> portals = new LinkedHashMap<>();
    private final Map<UUID, Long> cooldown = new ConcurrentHashMap<>();

    private boolean blockCreation;
    private boolean blockAutoGen;
    private boolean protectOfficial;
    private boolean bypassEnabled;
    private int defaultRadius;
    private boolean endEnabled;
    private String denyCreate;
    private String denyUse;
    private String denyBreak;
    private String denyEnd;
    private String bypassEnd;
    private Set<String> worlds;
    private long cooldownMs = 1500L;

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
                .completes(this::complete)
                .build());
    }

    @Override
    protected void onDisable() {
        portals.clear();
        cooldown.clear();
    }

    private void reloadSettings() {
        FileConfiguration c = config();
        blockCreation = c.getBoolean("block-creation", true);
        blockAutoGen = c.getBoolean("block-auto-generation", true);
        protectOfficial = c.getBoolean("protect-official", true);
        bypassEnabled = c.getBoolean("bypass.enabled", true);
        defaultRadius = Math.max(1, c.getInt("default-radius", 4));
        endEnabled = c.getBoolean("end.enabled", true);
        denyCreate = Text.color(c.getString("messages.deny-create", "&cSolo el staff puede encender portales oficiales."));
        denyUse = Text.color(c.getString("messages.deny-use", "&cEste portal no está autorizado."));
        denyBreak = Text.color(c.getString("messages.deny-break", "&cNo puede romper un portal oficial."));
        denyEnd = Text.color(c.getString("end.deny-message", "&cEl End está cerrado."));
        bypassEnd = c.getString("end.bypass-permission", "losperris.extras.portal.end");
        worlds = new HashSet<>();
        for (String w : c.getStringList("worlds")) if (w != null && !w.isBlank()) worlds.add(w.trim());

        portals.clear();
        ConfigurationSection root = c.getConfigurationSection("portals");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                if (!PortalDef.validId(id)) {
                    log().warning("portal: id inválido '" + id + "' (use [a-z0-9_-]{1,24}).");
                    continue;
                }
                PortalDef def = PortalDef.from(id, root.getConfigurationSection(id), defaultRadius);
                if (def != null) portals.put(id, def);
            }
        }
        log().info("Portales: " + portals.size() + " registrados"
                + (blockCreation ? ", bloqueo de creación" : "")
                + (blockAutoGen ? ", sin auto-generación" : "")
                + (protectOfficial ? ", protección ON" : "")
                + ", bypass " + (bypassEnabled ? "ON" : "OFF") + ".");
    }

    /** Bypass solo cuenta si el interruptor está ON y el jugador tiene el permiso. */
    private boolean canBypass(Player p) {
        return bypassEnabled && p.hasPermission(ExtrasPerms.PORTAL_BYPASS);
    }

    private boolean isStaff(Player p) {
        return p.hasPermission(ExtrasPerms.PORTAL_ADMIN) || canBypass(p);
    }

    // ------------------------------------------------------------------ eventos

    /** Impide encender portales (sílex) y la generación automática al viajar. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreate(PortalCreateEvent e) {
        if (!applies(e.getWorld())) return;
        PortalCreateEvent.CreateReason reason = e.getReason();
        boolean auto = reason == PortalCreateEvent.CreateReason.NETHER_PAIR;
        boolean light = reason == PortalCreateEvent.CreateReason.FIRE;

        if (auto && !blockAutoGen) return;
        if (light && !blockCreation) return;
        if (!auto && !light) return;

        if (e.getEntity() instanceof Player p) {
            if (isStaff(p)) return;
            e.setCancelled(true);
            if (light) p.sendMessage(denyCreate);
            return;
        }
        // generación por el mundo / sin entidad (viaje)
        e.setCancelled(true);
    }

    /**
     * Viaje por portal Nether: solo si el jugador está en un portal registrado con destino.
     * El destino es fijo (coordenadas del portal vinculado), sin ratio 8:1.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        Player p = e.getPlayer();
        if (!applies(p.getWorld())) return;

        PlayerTeleportEvent.TeleportCause cause = e.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            handleEnd(e, p);
            return;
        }
        if (cause != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;

        if (canBypass(p) && findPortal(p.getLocation()) == null) {
            // bypass ON + permiso, fuera de portal oficial: viaje vanilla sin crear portal destino
            e.setCanCreatePortal(false);
            return;
        }

        PortalDef from = findPortal(p.getLocation());
        if (from == null || from.destination() == null) {
            e.setCancelled(true);
            p.sendMessage(denyUse);
            return;
        }
        PortalDef to = portals.get(from.destination());
        if (to == null) {
            e.setCancelled(true);
            p.sendMessage(denyUse);
            log().warning("portal: '" + from.id() + "' apunta a '" + from.destination() + "' que no existe.");
            return;
        }
        Location dest = to.location();
        if (dest == null) {
            e.setCancelled(true);
            p.sendMessage(denyUse);
            log().warning("portal: mundo '" + to.world() + "' no cargado (destino de '" + from.id() + "').");
            return;
        }

        long now = System.currentTimeMillis();
        Long last = cooldown.get(p.getUniqueId());
        if (last != null && now - last < cooldownMs) {
            e.setCancelled(true);
            return;
        }
        cooldown.put(p.getUniqueId(), now);

        e.setCanCreatePortal(false);
        e.setTo(dest);
    }

    private void handleEnd(PlayerPortalEvent e, Player p) {
        if (canBypass(p) || p.hasPermission(bypassEnd)) return;
        World.Environment from = p.getWorld().getEnvironment();
        if (!endEnabled && (from == World.Environment.NORMAL || from == World.Environment.THE_END)) {
            e.setCancelled(true);
            p.sendMessage(denyEnd);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!protectOfficial || !applies(e.getBlock().getWorld())) return;
        Player p = e.getPlayer();
        if (isStaff(p)) return;
        if (!isProtectedBlock(e.getBlock())) return;
        e.setCancelled(true);
        p.sendMessage(denyBreak);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (!protectOfficial) return;
        e.blockList().removeIf(this::isProtectedBlock);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        if (!protectOfficial) return;
        e.blockList().removeIf(this::isProtectedBlock);
    }

    private boolean isProtectedBlock(Block b) {
        Material m = b.getType();
        if (m != Material.OBSIDIAN && m != Material.NETHER_PORTAL && m != Material.CRYING_OBSIDIAN) return false;
        if (!applies(b.getWorld())) return false;
        Location loc = b.getLocation().add(0.5, 0.5, 0.5);
        for (PortalDef def : portals.values()) {
            if (def.protect() && def.contains(loc)) return true;
        }
        return false;
    }

    private PortalDef findPortal(Location loc) {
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

    private boolean applies(World world) {
        return world != null && (worlds.isEmpty() || worlds.contains(world.getName()));
    }

    // ------------------------------------------------------------------ comandos

    private List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) {
            return List.of("status", "list", "create", "link", "unlink", "remove", "info", "tp", "bypass", "end", "reload");
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (a.length == 2) {
            return switch (sub) {
                case "remove", "info", "tp", "unlink" -> new ArrayList<>(portals.keySet());
                case "link" -> new ArrayList<>(portals.keySet());
                case "bypass", "end" -> List.of("on", "off");
                default -> List.of();
            };
        }
        if (a.length == 3 && "link".equals(sub)) return new ArrayList<>(portals.keySet());
        return List.of();
    }

    private void onCommand(CommandSender s, String[] a) {
        if (a.length == 0 || "status".equalsIgnoreCase(a[0])) {
            s.sendMessage(Text.color("&7Portales: &f" + portals.size()
                    + " &8| &7creación: " + onOff(blockCreation)
                    + " &8| &7auto-gen: " + onOff(blockAutoGen)
                    + " &8| &7protección: " + onOff(protectOfficial)
                    + " &8| &7bypass: " + onOff(bypassEnabled)
                    + " &8| &7End: " + onOff(endEnabled)));
            return;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "list" -> {
                if (portals.isEmpty()) {
                    i18n().send(s, "portal.empty");
                    return;
                }
                i18n().send(s, "portal.list-header", "number", String.valueOf(portals.size()));
                for (PortalDef def : portals.values()) {
                    s.sendMessage(Text.color("&8- &f" + def.summarize()));
                }
            }
            case "create" -> create(s, a);
            case "link" -> link(s, a);
            case "unlink" -> unlink(s, a);
            case "remove" -> remove(s, a);
            case "info" -> info(s, a);
            case "tp" -> tp(s, a);
            case "bypass" -> toggleBypass(s, a);
            case "end" -> toggleEnd(s, a);
            case "reload" -> {
                plugin.configs().forget(ID);
                reloadSettings();
                i18n().send(s, "portal.reloaded", "number", String.valueOf(portals.size()));
            }
            default -> i18n().send(s, "portal.usage");
        }
    }

    private void create(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            i18n().send(s, "portal.players-only");
            return;
        }
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        if (!PortalDef.validId(id)) {
            i18n().send(s, "portal.bad-id");
            return;
        }
        if (portals.containsKey(id)) {
            i18n().send(s, "portal.exists", "value", id);
            return;
        }
        int radius = defaultRadius;
        if (a.length >= 3) {
            try {
                radius = Math.max(1, Integer.parseInt(a[2]));
            } catch (NumberFormatException ex) {
                i18n().send(s, "portal.usage");
                return;
            }
        }
        PortalDef def = PortalDef.at(id, p.getLocation(), radius, true);
        portals.put(id, def);
        savePortals();
        i18n().send(s, "portal.created", "value", id, "number", String.valueOf(radius));
    }

    private void link(CommandSender s, String[] a) {
        if (a.length < 3) {
            i18n().send(s, "portal.usage");
            return;
        }
        String aId = a[1].toLowerCase(Locale.ROOT);
        String bId = a[2].toLowerCase(Locale.ROOT);
        PortalDef aDef = portals.get(aId);
        PortalDef bDef = portals.get(bId);
        if (aDef == null || bDef == null) {
            i18n().send(s, "portal.missing", "value", aDef == null ? aId : bId);
            return;
        }
        if (aId.equals(bId)) {
            i18n().send(s, "portal.usage");
            return;
        }
        portals.put(aId, aDef.withDestination(bId));
        portals.put(bId, bDef.withDestination(aId));
        savePortals();
        i18n().send(s, "portal.linked", "value", aId, "title", bId);
    }

    private void unlink(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        PortalDef def = portals.get(id);
        if (def == null) {
            i18n().send(s, "portal.missing", "value", id);
            return;
        }
        String other = def.destination();
        portals.put(id, def.withDestination(null));
        if (other != null) {
            PortalDef o = portals.get(other);
            if (o != null && id.equals(o.destination())) {
                portals.put(other, o.withDestination(null));
            }
        }
        savePortals();
        i18n().send(s, "portal.unlinked", "value", id);
    }

    private void remove(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        PortalDef removed = portals.remove(id);
        if (removed == null) {
            i18n().send(s, "portal.missing", "value", id);
            return;
        }
        // limpia vínculos que apuntaban aquí
        for (Map.Entry<String, PortalDef> e : new ArrayList<>(portals.entrySet())) {
            if (id.equals(e.getValue().destination())) {
                portals.put(e.getKey(), e.getValue().withDestination(null));
            }
        }
        savePortals();
        i18n().send(s, "portal.removed", "value", id);
    }

    private void info(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        PortalDef def = portals.get(a[1].toLowerCase(Locale.ROOT));
        if (def == null) {
            i18n().send(s, "portal.missing", "value", a[1]);
            return;
        }
        s.sendMessage(Text.color("&7" + def.summarize()
                + " &8| &7protect: " + onOff(def.protect())
                + (def.location() == null ? " &c(mundo no cargado)" : "")));
    }

    private void tp(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            i18n().send(s, "portal.players-only");
            return;
        }
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        PortalDef def = portals.get(a[1].toLowerCase(Locale.ROOT));
        if (def == null) {
            i18n().send(s, "portal.missing", "value", a[1]);
            return;
        }
        Location loc = def.location();
        if (loc == null) {
            i18n().send(s, "portal.world-missing", "value", def.world());
            return;
        }
        p.teleport(loc);
        i18n().send(s, "portal.teleported", "value", def.id());
    }

    private void toggleBypass(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        Boolean value = parseOnOff(a[1]);
        if (value == null) {
            i18n().send(s, "portal.usage");
            return;
        }
        bypassEnabled = value;
        YamlConfiguration c = (YamlConfiguration) config();
        c.set("bypass.enabled", value);
        persist(c);
        i18n().send(s, "portal.set", "value", "bypass", "title", onOff(value));
    }

    private void toggleEnd(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "portal.usage");
            return;
        }
        Boolean value = parseOnOff(a[1]);
        if (value == null) {
            i18n().send(s, "portal.usage");
            return;
        }
        endEnabled = value;
        YamlConfiguration c = (YamlConfiguration) config();
        c.set("end.enabled", value);
        persist(c);
        i18n().send(s, "portal.set", "value", "end", "title", onOff(value));
    }

    private void savePortals() {
        YamlConfiguration c = (YamlConfiguration) config();
        c.set("portals", null);
        ConfigurationSection root = c.createSection("portals");
        for (PortalDef def : portals.values()) {
            def.write(root.createSection(def.id()));
        }
        persist(c);
    }

    private void persist(YamlConfiguration c) {
        File f = new File(plugin.getDataFolder(), ConfigLayout.SETTINGS_DIR + "/portal.yml");
        try {
            c.save(f);
            plugin.configs().forget(ID);
        } catch (IOException ex) {
            log().warning("portal: no se pudo guardar settings/portal.yml: " + ex.getMessage());
        }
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
