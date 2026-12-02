package me.gordi.losperrisextras.module.portal;

import me.gordi.mineapi.core.text.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * Puerta de acceso de una dimensión: apertura ({@code enabled}) y ticket opcional ({@code bypass}).
 * El cierre manda sobre el ticket: cerrada no entra nadie; abierta con ticket exigido solo pasa quien tenga el permiso.
 */
final class Gate {

    /** Sección de portal.yml (nether, end, overworld-from-nether...). */
    final String key;
    /** Palabra del comando (nether, end, overworld-nether...). */
    final String arg;
    private final String defaultPerm;
    private final String defaultDeny;
    private final String defaultTicketDeny;

    boolean enabled = true;
    boolean ticket;
    String perm;
    private String deny;
    private String ticketDeny;

    Gate(String key, String arg, String defaultPerm, String defaultDeny, String defaultTicketDeny) {
        this.key = key;
        this.arg = arg;
        this.defaultPerm = defaultPerm;
        this.defaultDeny = defaultDeny;
        this.defaultTicketDeny = defaultTicketDeny;
        this.perm = defaultPerm;
        this.deny = Text.color(defaultDeny);
        this.ticketDeny = Text.color(defaultTicketDeny);
    }

    /**
     * Lee la puerta. Compatibilidad: sin sección {@code bypass} el ticket queda apagado (como antes) y el permiso
     * sale de la clave antigua {@code bypass-permission} si existe.
     */
    void load(FileConfiguration c) {
        enabled = c.getBoolean(key + ".enabled", true);
        deny = Text.color(c.getString(key + ".deny-message", defaultDeny));
        ticket = c.getBoolean(key + ".bypass.enabled", false);
        String p = trim(c.getString(key + ".bypass.permission", ""));
        if (p.isEmpty()) p = trim(c.getString(key + ".bypass-permission", ""));
        perm = p.isEmpty() ? defaultPerm : p;
        ticketDeny = Text.color(c.getString(key + ".bypass.deny-message", defaultTicketDeny));
    }

    /** Resultado de pasar por la puerta. */
    enum Verdict { ALLOW, CLOSED, NO_TICKET }

    /**
     * Regla de acceso: el cierre manda; con la puerta abierta y el ticket exigido solo pasa quien lo tiene;
     * sin ticket exigido, el portal abierto es público.
     */
    static Verdict verdict(boolean open, boolean ticketRequired, boolean hasTicket) {
        if (!open) return Verdict.CLOSED;
        if (ticketRequired && !hasTicket) return Verdict.NO_TICKET;
        return Verdict.ALLOW;
    }

    /** Mensaje de rechazo o null si el jugador puede pasar. */
    String denial(Player p) {
        switch (verdict(enabled, ticket, ticket && p.hasPermission(perm))) {
            case CLOSED: return deny;
            case NO_TICKET: return ticketDeny;
            default: return null;
        }
    }

    /** Guarda un valor de esta puerta (solo su bloque de portal.yml); avisa a {@code s} si no se pudo escribir. */
    void save(PortalContext ctx, String path, boolean value, CommandSender s) {
        ctx.yaml().set(key + "." + path, value);
        if (!ctx.save(key)) ctx.i18n().send(s, "portal.save-failed");
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
