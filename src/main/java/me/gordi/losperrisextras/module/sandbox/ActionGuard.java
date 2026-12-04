package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasPerms;
import org.bukkit.GameMode;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;

import java.util.Locale;

/**
 * Acciones en el mundo: usar o colocar objetos y bloques prohibidos, tocar entidades, atacar jugadores,
 * comandos, mundos y cambios de modo de juego. También gestiona la entrada y salida del servidor.
 */
final class ActionGuard implements Listener {

    private final SandboxContext ctx;

    ActionGuard(SandboxContext ctx) {
        this.ctx = ctx;
    }

    private Player sandboxed(Entity who) {
        return who instanceof Player p && ctx.manager.isActive(p) ? p : null;
    }

    /** Cancela el evento y avisa, si hay motivo. */
    private boolean refuse(Player p, Event e, String reason) {
        if (reason == null) return false;
        if (e instanceof org.bukkit.event.Cancellable c) c.setCancelled(true);
        ctx.deny(p, reason);
        return true;
    }

    // ------------------------------------------------------------------ objetos y bloques

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null || e.getAction() == Action.PHYSICAL) return;
        if (refuse(p, e, ctx.policy.stackDenial(p, e.getItem()))) return;
        if (e.getClickedBlock() != null) refuse(p, e, ctx.policy.itemDenial(p, e.getClickedBlock().getType()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null) return;
        if (refuse(p, e, ctx.policy.stackDenial(p, e.getItemInHand()))) return;
        refuse(p, e, ctx.policy.itemDenial(p, e.getBlockPlaced().getType()));
    }

    /** Romper bloques prohibidos o con inventario destruiría sus objetos (en creativo no sueltan nada). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null) return;
        if (refuse(p, e, ctx.policy.itemDenial(p, e.getBlock().getType()))) return;
        if (ctx.settings.containers && !p.hasPermission(ExtrasPerms.SANDBOX_CONTAINERS)
                && e.getBlock().getState() instanceof Container) {
            refuse(p, e, "container");
        }
    }

    // ------------------------------------------------------------------ entidades

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p != null) refuse(p, e, ctx.policy.entityDenial(p, e.getRightClicked()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p != null) refuse(p, e, ctx.policy.entityDenial(p, e.getRightClicked()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent e) {
        Player p = sandboxed(e.getRemover());
        if (p != null) refuse(p, e, ctx.policy.entityDenial(p, e.getEntity()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent e) {
        Player p = e.getAttacker() == null ? null : sandboxed(e.getAttacker());
        if (p != null) refuse(p, e, ctx.policy.entityDenial(p, e.getVehicle()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        Entity damager = e.getDamager();
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Entity shooter) damager = shooter;
        Player p = sandboxed(damager);
        if (p == null) return;
        if (e.getEntity() instanceof Player victim) {
            if (ctx.settings.pvp && !victim.equals(p)) refuse(p, e, "pvp");
            return;
        }
        refuse(p, e, ctx.policy.entityDenial(p, e.getEntity()));
    }

    // ------------------------------------------------------------------ comandos, mundos, modo de juego

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null || ctx.settings.blockedCommands.isEmpty()) return;
        String word = e.getMessage().substring(1).split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int colon = word.indexOf(':');
        String bare = colon >= 0 ? word.substring(colon + 1) : word;
        if (ctx.settings.blockedCommands.contains(word) || ctx.settings.blockedCommands.contains(bare)) {
            refuse(p, e, "command");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null || e.getTo() == null || e.getTo().getWorld() == null) return;
        String world = e.getTo().getWorld().getName();
        if (ctx.manager.worldAllowed(world)) return;
        e.setCancelled(true);
        ctx.plugin.i18n().send(p, "sandbox.denied-world", "world", world);
    }

    /** Si otro plugin o un comando cambia el modo de juego, el sandbox termina y se devuelve el inventario. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGameMode(PlayerGameModeChangeEvent e) {
        Player p = sandboxed(e.getPlayer());
        if (p == null || ctx.manager.isSelfChange(p) || e.getNewGameMode() == GameMode.CREATIVE) return;
        e.setCancelled(true);
        ctx.plugin.scheduler().later(1L, () -> {
            if (p.isOnline()) ctx.manager.exit(p, true);
        });
    }

    // ------------------------------------------------------------------ conexión

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        ctx.plugin.scheduler().later(1L, () -> {
            if (p.isOnline()) ctx.manager.onJoin(p);
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        ctx.manager.onQuit(e.getPlayer());
        ctx.forget(e.getPlayer().getUniqueId());
    }
}
