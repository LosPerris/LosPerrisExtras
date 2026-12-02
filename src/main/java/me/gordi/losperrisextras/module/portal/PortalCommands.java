package me.gordi.losperrisextras.module.portal;

import me.gordi.mineapi.core.text.Text;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /lpa portal ...}: enruta cada subcomando. Las puertas (nether, end, retornos), el bypass y el status los
 * atiende {@link GateCommands}; aquí viven los de portales (create, link, unlink, remove, info, tp, list, reload).
 */
final class PortalCommands {

    private final PortalContext ctx;
    private final GateCommands gateCommands;
    private final Runnable reload;

    /** @param reload recarga portal.yml (lo hace el módulo) */
    PortalCommands(PortalContext ctx, Runnable reload) {
        this.ctx = ctx;
        this.gateCommands = new GateCommands(ctx);
        this.reload = reload;
    }

    List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) {
            return List.of("status", "list", "create", "link", "unlink", "remove", "info", "tp",
                    "nether", "end", "overworld-nether", "overworld-end", "bypass", "reload");
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        Gate g = ctx.gates.byArg(sub);
        if (a.length == 2) {
            if (g != null) return List.of("on", "off", "bypass");
            return switch (sub) {
                case "remove", "info", "tp", "unlink", "link" -> new ArrayList<>(ctx.registry.ids());
                case "bypass" -> List.of("on", "off");
                default -> List.of();
            };
        }
        if (a.length == 3) {
            if (g != null && GateCommands.isTicketWord(a[1])) return List.of("on", "off");
            if ("link".equals(sub)) return new ArrayList<>(ctx.registry.ids());
        }
        return List.of();
    }

    void execute(CommandSender s, String[] a) {
        if (a.length == 0 || "status".equalsIgnoreCase(a[0])) {
            gateCommands.status(s);
            return;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        Gate gate = ctx.gates.byArg(sub);
        if (gate != null) {
            gateCommands.gate(s, gate, a);
            return;
        }
        switch (sub) {
            case "list" -> list(s);
            case "create" -> create(s, a);
            case "link" -> link(s, a);
            case "unlink" -> unlink(s, a);
            case "remove" -> remove(s, a);
            case "info" -> info(s, a);
            case "tp" -> tp(s, a);
            case "bypass" -> gateCommands.adminBypass(s, a);
            case "reload" -> {
                reload.run();
                ctx.i18n().send(s, "portal.reloaded", "number", String.valueOf(ctx.registry.size()));
            }
            default -> ctx.i18n().send(s, "portal.usage");
        }
    }

    private void usage(CommandSender s) {
        ctx.i18n().send(s, "portal.usage");
    }

    private void list(CommandSender s) {
        if (ctx.registry.isEmpty()) {
            ctx.i18n().send(s, "portal.empty");
            return;
        }
        ctx.i18n().send(s, "portal.list-header", "number", String.valueOf(ctx.registry.size()));
        for (PortalDef def : ctx.registry.all()) s.sendMessage(Text.color("&8- &f" + def.summarize()));
    }

    private void create(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            ctx.i18n().send(s, "portal.players-only");
            return;
        }
        if (a.length < 2) {
            usage(s);
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        if (!PortalDef.validId(id)) {
            ctx.i18n().send(s, "portal.bad-id");
            return;
        }
        if (ctx.registry.has(id)) {
            ctx.i18n().send(s, "portal.exists", "value", id);
            return;
        }
        int radius = ctx.settings.defaultRadius;
        if (a.length >= 3) {
            try {
                radius = Math.max(1, Integer.parseInt(a[2]));
            } catch (NumberFormatException ex) {
                usage(s);
                return;
            }
        }
        ctx.registry.put(PortalDef.at(id, p.getLocation(), radius, true));
        ctx.savePortals();
        ctx.i18n().send(s, "portal.created", "value", id, "number", String.valueOf(radius));
    }

    private void link(CommandSender s, String[] a) {
        if (a.length < 3) {
            usage(s);
            return;
        }
        String aId = a[1].toLowerCase(Locale.ROOT);
        String bId = a[2].toLowerCase(Locale.ROOT);
        PortalDef aDef = ctx.registry.get(aId);
        PortalDef bDef = ctx.registry.get(bId);
        if (aDef == null || bDef == null) {
            ctx.i18n().send(s, "portal.missing", "value", aDef == null ? aId : bId);
            return;
        }
        if (aId.equals(bId)) {
            usage(s);
            return;
        }
        ctx.registry.put(aDef.withDestination(bId));
        ctx.registry.put(bDef.withDestination(aId));
        ctx.savePortals();
        ctx.i18n().send(s, "portal.linked", "value", aId, "title", bId);
    }

    private void unlink(CommandSender s, String[] a) {
        if (a.length < 2) {
            usage(s);
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        PortalDef def = ctx.registry.get(id);
        if (def == null) {
            ctx.i18n().send(s, "portal.missing", "value", id);
            return;
        }
        String other = def.destination();
        ctx.registry.put(def.withDestination(null));
        PortalDef o = other == null ? null : ctx.registry.get(other);
        if (o != null && id.equals(o.destination())) ctx.registry.put(o.withDestination(null));
        ctx.savePortals();
        ctx.i18n().send(s, "portal.unlinked", "value", id);
    }

    private void remove(CommandSender s, String[] a) {
        if (a.length < 2) {
            usage(s);
            return;
        }
        String id = a[1].toLowerCase(Locale.ROOT);
        if (ctx.registry.remove(id) == null) {
            ctx.i18n().send(s, "portal.missing", "value", id);
            return;
        }
        ctx.registry.clearLinksTo(id);
        ctx.savePortals();
        ctx.i18n().send(s, "portal.removed", "value", id);
    }

    private void info(CommandSender s, String[] a) {
        if (a.length < 2) {
            usage(s);
            return;
        }
        PortalDef def = ctx.registry.get(a[1].toLowerCase(Locale.ROOT));
        if (def == null) {
            ctx.i18n().send(s, "portal.missing", "value", a[1]);
            return;
        }
        s.sendMessage(Text.color("&7" + def.summarize()
                + " &8| &7protect: " + gateCommands.activeWord(s, def.protect())
                + (def.location() == null ? " &c(mundo no cargado)" : "")));
    }

    private void tp(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            ctx.i18n().send(s, "portal.players-only");
            return;
        }
        if (a.length < 2) {
            usage(s);
            return;
        }
        PortalDef def = ctx.registry.get(a[1].toLowerCase(Locale.ROOT));
        if (def == null) {
            ctx.i18n().send(s, "portal.missing", "value", a[1]);
            return;
        }
        Location loc = def.location();
        if (loc == null) {
            ctx.i18n().send(s, "portal.world-missing", "value", def.world());
            return;
        }
        p.teleport(loc);
        ctx.i18n().send(s, "portal.teleported", "value", def.id());
    }
}
