package me.gordi.losperrisextras.module.portal;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.PortalCreateEvent;

/** Impide encender portales nuevos, la generación automática y romper o explotar los portales oficiales. */
final class PortalProtection implements Listener {

    private final PortalContext ctx;

    PortalProtection(PortalContext ctx) {
        this.ctx = ctx;
    }

    /** Impide encender portales (sílex) y la generación automática al viajar. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreate(PortalCreateEvent e) {
        PortalSettings cfg = ctx.settings;
        if (!cfg.applies(e.getWorld())) return;
        boolean auto = e.getReason() == PortalCreateEvent.CreateReason.NETHER_PAIR;
        boolean light = e.getReason() == PortalCreateEvent.CreateReason.FIRE;

        if (auto && !cfg.blockAutoGen) return;
        if (light && !cfg.blockCreation) return;
        if (!auto && !light) return;

        if (e.getEntity() instanceof Player p) {
            if (cfg.isStaff(p)) return; // el ticket NO permite encender portales; solo staff / bypass admin
            e.setCancelled(true);
            if (light) p.sendMessage(cfg.denyCreate);
            return;
        }
        e.setCancelled(true); // generación por el mundo / sin entidad (viaje)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        PortalSettings cfg = ctx.settings;
        if (!cfg.protectOfficial || !cfg.applies(e.getBlock().getWorld())) return;
        Player p = e.getPlayer();
        if (cfg.isStaff(p) || !ctx.registry.isProtected(e.getBlock())) return;
        e.setCancelled(true);
        p.sendMessage(cfg.denyBreak);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (ctx.settings.protectOfficial) e.blockList().removeIf(this::protectedBlock);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        if (ctx.settings.protectOfficial) e.blockList().removeIf(this::protectedBlock);
    }

    private boolean protectedBlock(org.bukkit.block.Block b) {
        return ctx.settings.applies(b.getWorld()) && ctx.registry.isProtected(b);
    }
}
