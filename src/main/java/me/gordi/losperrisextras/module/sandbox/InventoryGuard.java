package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasPerms;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.inventory.InventoryType.SlotType;

/**
 * Inventarios y objetos: cierra todo contenedor (de Minecraft o de mods: mochilas, cofres, baúles de cofres…) que no
 * esté en la lista de permitidos, filtra lo que se saca del inventario creativo y evita sacar cosas del sandbox.
 */
final class InventoryGuard implements Listener {

    private final SandboxContext ctx;

    InventoryGuard(SandboxContext ctx) {
        this.ctx = ctx;
    }

    private boolean sandboxed(Object who) {
        return who instanceof Player p && ctx.manager.isActive(p);
    }

    // ------------------------------------------------------------------ contenedores

    @EventHandler(priority = EventPriority.HIGH)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        boolean inSandbox = ctx.manager.isActive(p);
        boolean allowed = !inSandbox || ctx.policy.allowsInventory(p, e.getInventory().getType());
        if (ctx.settings.probe) probe(p, e, inSandbox, allowed);
        if (allowed || e.isCancelled()) return;
        e.setCancelled(true);
        ctx.deny(p, "container");
        // Algunos menús de mods se abren aunque se cancele el evento: si siguen abiertos, se cierran un tick después.
        ctx.plugin.scheduler().later(1L, () -> {
            if (p.isOnline() && ctx.manager.isActive(p)
                    && !ctx.policy.allowsInventory(p, p.getOpenInventory().getTopInventory().getType())) {
                p.closeInventory();
            }
        });
    }

    /** Escribe qué se abrió, para saber qué tipo de inventario usa cada mod y decidir si permitirlo. */
    private void probe(Player p, InventoryOpenEvent e, boolean inSandbox, boolean allowed) {
        String holder;
        try {
            InventoryHolder h = e.getInventory().getHolder();
            holder = h == null ? "null" : h.getClass().getName();
        } catch (RuntimeException ex) {
            holder = "?";
        }
        String line = "tipo=" + e.getInventory().getType() + " holder=" + holder
                + " título=\"" + e.getView().getTitle() + "\" tamaño=" + e.getInventory().getSize()
                + (inSandbox ? (allowed ? " → PERMITIDO" : " → BLOQUEADO") : " (fuera de sandbox)");
        ctx.plugin.getLogger().info("sandbox[probe] " + p.getName() + ": " + line);
        if (p.hasPermission(ExtrasPerms.SANDBOX_ADMIN)) p.sendMessage("§8[sandbox probe] §7" + line);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !ctx.manager.isActive(p)) return;
        InventoryType top = e.getView().getTopInventory().getType();
        if (!ctx.policy.allowsInventory(p, top)) {
            e.setCancelled(true);
            ctx.deny(p, "container");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !ctx.manager.isActive(p)) return;
        if (!ctx.policy.allowsInventory(p, e.getView().getTopInventory().getType())) e.setCancelled(true);
    }

    // ------------------------------------------------------------------ creativo

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreative(InventoryCreativeEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !ctx.manager.isActive(p)) return;
        if (e.getSlotType() == SlotType.OUTSIDE && ctx.settings.dropItems
                && !p.hasPermission(ExtrasPerms.SANDBOX_DROPITEMS)) {
            e.setCancelled(true);
            ctx.deny(p, "drop");
            return;
        }
        String reason = ctx.policy.stackDenial(p, e.getCursor());
        if (reason != null) {
            e.setCancelled(true);
            ctx.deny(p, reason);
        }
    }

    // ------------------------------------------------------------------ tirar, recoger, morir

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (!sandboxed(p) || !ctx.settings.dropItems || p.hasPermission(ExtrasPerms.SANDBOX_DROPITEMS)) return;
        e.setCancelled(true);
        ctx.deny(p, "drop");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (sandboxed(e.getEntity()) && ctx.settings.pickupItems) e.setCancelled(true);
    }

    /** Al morir en sandbox no se suelta nada: el inventario del sandbox se queda, el real sigue guardado. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        if (!sandboxed(e.getEntity())) return;
        e.setKeepInventory(true);
        e.setKeepLevel(true);
        e.setDroppedExp(0);
        e.getDrops().clear();
    }
}
