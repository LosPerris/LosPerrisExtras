package me.gordi.losperrisextras.module.portal;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Viaje por portal. Orden de validación en el portal Nether:
 * 1) el portal de origen está registrado, 2) tiene destino válido, 3) la dimensión de destino está abierta,
 * 4) el jugador tiene el ticket si se exige, 5) se permite el viaje (destino fijo, sin ratio 8:1).
 * El cierre manda sobre el ticket; el retorno al Overworld es independiente de la apertura del Nether.
 */
final class PortalTravel implements Listener {

    private static final long TRAVEL_COOLDOWN_MS = 1500L;
    private static final long NOTICE_COOLDOWN_MS = 2000L;

    private final PortalContext ctx;
    private final Map<UUID, Long> travelled = new ConcurrentHashMap<>();
    private final Map<UUID, Long> notified = new ConcurrentHashMap<>();

    PortalTravel(PortalContext ctx) {
        this.ctx = ctx;
    }

    void clear() {
        travelled.clear();
        notified.clear();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        Player p = e.getPlayer();
        if (!ctx.settings.applies(p.getWorld())) return;
        if (e.getCause() == TeleportCause.END_PORTAL) {
            endPortal(e, p);
        } else if (e.getCause() == TeleportCause.NETHER_PORTAL) {
            netherPortal(e, p);
        }
    }

    private void netherPortal(PlayerPortalEvent e, Player p) {
        boolean admin = ctx.settings.canBypass(p);
        PortalDef from = ctx.registry.find(p.getLocation());
        if (admin && from == null) {
            // bypass administrativo, fuera de portal oficial: viaje vanilla sin crear portal destino
            e.setCanCreatePortal(false);
            return;
        }

        // 1-2) origen autorizado con destino válido
        PortalDef to = from == null || from.destination() == null ? null : ctx.registry.get(from.destination());
        Location dest = to == null ? null : to.location();
        if (dest == null) {
            deny(e, p, ctx.settings.denyUse);
            if (from != null && from.destination() != null) {
                ctx.log().warning("portal: destino de '" + from.id() + "' ('" + from.destination() + "') no existe o su mundo no está cargado.");
            }
            return;
        }

        // 3-4) dimensión de destino abierta y ticket
        if (!admin) {
            Gate gate = ctx.gates.between(Dim.of(p.getWorld()), Dim.of(dest.getWorld()));
            String why = gate == null ? null : gate.denial(p);
            if (why != null) {
                deny(e, p, why);
                return;
            }
        }

        // 5) viaje permitido
        long now = System.currentTimeMillis();
        Long last = travelled.get(p.getUniqueId());
        if (last != null && now - last < TRAVEL_COOLDOWN_MS) {
            e.setCancelled(true);
            return;
        }
        travelled.put(p.getUniqueId(), now);
        e.setCanCreatePortal(false);
        e.setTo(dest);
    }

    /** Portales del End: Overworld → End usa la puerta {@code end}; End → Overworld usa {@code overworld-from-end}. */
    private void endPortal(PlayerPortalEvent e, Player p) {
        if (ctx.settings.canBypass(p)) return;
        Gate gate = ctx.gates.forEndPortal(Dim.of(p.getWorld()));
        String why = gate == null ? null : gate.denial(p);
        if (why != null) deny(e, p, why);
    }

    private void deny(PlayerPortalEvent e, Player p, String message) {
        e.setCancelled(true);
        // PlayerPortalEvent se repite mientras el jugador está dentro: un solo aviso cada pocos segundos
        long now = System.currentTimeMillis();
        Long last = notified.get(p.getUniqueId());
        if (last != null && now - last < NOTICE_COOLDOWN_MS) return;
        notified.put(p.getUniqueId(), now);
        p.sendMessage(message);
    }
}
