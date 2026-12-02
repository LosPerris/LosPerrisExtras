package me.gordi.losperrisextras.module.portal;

import me.gordi.mineapi.core.text.Text;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;

/**
 * Comandos de acceso: {@code /lpa portal <puerta> [on|off | bypass [on|off]]}, {@code /lpa portal bypass on|off}
 * y {@code /lpa portal status}. Funcionan igual desde el juego, la consola y el calendario.
 */
final class GateCommands {

    private final PortalContext ctx;

    GateCommands(PortalContext ctx) {
        this.ctx = ctx;
    }

    /** Palabras que significan «ticket» en el comando. */
    static boolean isTicketWord(String s) {
        String a = s.toLowerCase(Locale.ROOT);
        return a.equals("bypass") || a.equals("ticket") || a.equals("access");
    }

    static Boolean parseOnOff(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        if (List.of("on", "true", "1", "enable", "activar", "open", "abrir").contains(s)) return true;
        if (List.of("off", "false", "0", "disable", "desactivar", "close", "cerrar").contains(s)) return false;
        return null;
    }

    // ------------------------------------------------------------------ puertas

    /**
     * {@code on|off} solo toca la apertura; {@code bypass on|off} solo toca el ticket. Cada cambio se aplica en
     * memoria al instante, se guarda en portal.yml y queda en la consola.
     */
    void gate(CommandSender s, Gate g, String[] a) {
        String name = Text.color(ctx.i18n().tr(s, "portal.names." + g.arg));
        if (a.length == 1) {
            s.sendMessage(Text.color(ctx.i18n().tr(s, "portal.gate-info", "value", name,
                    "title", openClosed(s, g.enabled) + " &8| &7ticket: " + ticketWord(s, g))));
            return;
        }
        if (isTicketWord(a[1])) {
            setTicket(s, g, name, a);
            return;
        }
        Boolean value = parseOnOff(a[1]);
        if (value == null) {
            ctx.i18n().send(s, "portal.usage");
            return;
        }
        g.enabled = value;
        g.save(ctx, "enabled", value, s);
        ctx.log().info("portal: " + g.arg + " → " + (value ? "ABIERTO" : "CERRADO") + " (por " + s.getName() + ").");
        ctx.i18n().send(s, "portal.set", "value", name, "title", openClosed(s, value));
    }

    private void setTicket(CommandSender s, Gate g, String name, String[] a) {
        if (a.length < 3) {
            ctx.i18n().send(s, "portal.ticket-set", "value", name, "title", ticketWord(s, g));
            return;
        }
        Boolean value = parseOnOff(a[2]);
        if (value == null) {
            ctx.i18n().send(s, "portal.usage");
            return;
        }
        g.ticket = value;
        g.save(ctx, "bypass.enabled", value, s);
        ctx.log().info("portal: ticket de " + g.arg + " → " + (value ? "REQUERIDO" : "no requerido")
                + " (por " + s.getName() + ").");
        ctx.i18n().send(s, "portal.ticket-set", "value", name, "title", ticketWord(s, g));
    }

    /** {@code /lpa portal bypass on|off}: bypass ADMINISTRATIVO general (no es el ticket). */
    void adminBypass(CommandSender s, String[] a) {
        Boolean value = a.length < 2 ? null : parseOnOff(a[1]);
        if (value == null) {
            ctx.i18n().send(s, "portal.usage");
            return;
        }
        ctx.settings.bypassEnabled = value;
        ctx.yaml().set("bypass.enabled", value);
        if (!ctx.save("bypass")) ctx.i18n().send(s, "portal.save-failed");
        ctx.log().info("portal: bypass general → " + (value ? "ON" : "OFF") + " (por " + s.getName() + ").");
        ctx.i18n().send(s, "portal.set", "value", "bypass", "title", activeWord(s, value));
    }

    // ------------------------------------------------------------------ status

    void status(CommandSender s) {
        PortalGates g = ctx.gates;
        PortalSettings cfg = ctx.settings;
        s.sendMessage(Text.color(ctx.i18n().tr(s, "portal.status.header")));
        s.sendMessage("");
        line(s, "nether", openClosed(s, g.nether.enabled));
        line(s, "end", openClosed(s, g.end.enabled));
        s.sendMessage("");
        line(s, "ticket-nether", ticketWord(s, g.nether));
        line(s, "ticket-end", ticketWord(s, g.end));
        s.sendMessage("");
        line(s, "return-nether", returnWord(s, g.backNether));
        line(s, "return-end", returnWord(s, g.backEnd));
        s.sendMessage("");
        line(s, "portals", String.valueOf(ctx.registry.size()));
        line(s, "block-creation", activeWord(s, cfg.blockCreation));
        line(s, "block-auto", activeWord(s, cfg.blockAutoGen));
        line(s, "protect", activeWord(s, cfg.protectOfficial));
        line(s, "bypass", activeWord(s, cfg.bypassEnabled));
    }

    private void line(CommandSender s, String key, String value) {
        s.sendMessage(Text.color(ctx.i18n().tr(s, "portal.status." + key, "value", value)));
    }

    private String word(CommandSender s, String key) {
        return Text.color(ctx.i18n().tr(s, "portal.state." + key));
    }

    String openClosed(CommandSender s, boolean open) { return word(s, open ? "open" : "closed"); }

    String activeWord(CommandSender s, boolean on) { return word(s, on ? "active" : "inactive"); }

    private String ticketWord(CommandSender s, Gate g) {
        return g.ticket ? word(s, "required") + " &8(" + g.perm + ")" : word(s, "not-required");
    }

    private String returnWord(CommandSender s, Gate g) {
        String base = word(s, g.enabled ? "allowed" : "blocked");
        return g.ticket ? base + " " + word(s, "ticket-tag") : base;
    }
}
