package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * {@code /lpa sandbox [list]}, {@code /lpa sandbox <jugador|@a> [on|off]}, {@code /lpa sandbox probe [on|off]} y
 * {@code /lpa sandbox reload}. Funcionan desde el juego y desde la consola.
 */
final class SandboxCommands {

    private final SandboxContext ctx;
    private final Runnable reload;

    SandboxCommands(SandboxContext ctx, Runnable reload) {
        this.ctx = ctx;
        this.reload = reload;
    }

    private static Boolean parse(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        if (List.of("on", "true", "1", "enable", "activar").contains(s)) return true;
        if (List.of("off", "false", "0", "disable", "desactivar").contains(s)) return false;
        return null;
    }

    List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) {
            List<String> out = new ArrayList<>(List.of("list", "probe", "reload", "@a"));
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            return out;
        }
        if (a.length == 2) return List.of("on", "off");
        return List.of();
    }

    void execute(CommandSender s, String[] a) {
        if (a.length == 0 || "list".equalsIgnoreCase(a[0])) {
            list(s);
            return;
        }
        String first = a[0].toLowerCase(Locale.ROOT);
        if (first.equals("reload")) {
            reload.run();
            ctx.plugin.i18n().send(s, "sandbox.reloaded", "count", String.valueOf(ctx.manager.size()));
            return;
        }
        if (first.equals("probe")) {
            probe(s, a);
            return;
        }
        Boolean value = a.length > 1 ? parse(a[1]) : null;
        if (a.length > 1 && value == null) {
            ctx.plugin.i18n().send(s, "sandbox.usage");
            return;
        }
        boolean all = first.equals("@a") || first.equals("*");
        List<Player> targets = new ArrayList<>();
        if (all) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                boolean isIn = ctx.manager.isActive(p);
                if (value == null || value ? !isIn && !p.hasPermission(ExtrasPerms.SANDBOX_ADMIN) : isIn) targets.add(p);
            }
        } else {
            Player p = Bukkit.getPlayerExact(a[0]);
            if (p == null) {
                ctx.plugin.i18n().send(s, "general.player-offline", "player", a[0]);
                return;
            }
            targets.add(p);
        }
        for (Player p : targets) apply(s, p, value == null ? !ctx.manager.isActive(p) : value);
    }

    private void apply(CommandSender s, Player p, boolean on) {
        var i18n = ctx.plugin.i18n();
        if (!on) {
            if (ctx.manager.exit(p, true)) i18n.send(s, "sandbox.off", "player", p.getName());
            else i18n.send(s, "sandbox.not-in", "player", p.getName());
            return;
        }
        if (ctx.settings.requireModerator && !ctx.manager.moderatorOnline()) {
            i18n.send(s, "sandbox.no-moderator");
            return;
        }
        switch (ctx.manager.enter(p)) {
            case OK -> i18n.send(s, "sandbox.on", "player", p.getName());
            case ALREADY -> i18n.send(s, "sandbox.already", "player", p.getName());
            case BACKUP_FAILED -> i18n.send(s, "sandbox.backup-failed", "player", p.getName());
            case WORLD -> i18n.send(s, "sandbox.denied-world", "world", p.getWorld().getName());
        }
    }

    private void list(CommandSender s) {
        var ids = ctx.manager.activeIds();
        if (ids.isEmpty()) {
            ctx.plugin.i18n().send(s, "sandbox.none");
            return;
        }
        ctx.plugin.i18n().send(s, "sandbox.list-header", "count", String.valueOf(ids.size()));
        for (UUID id : ids) {
            Player p = Bukkit.getPlayer(id);
            String name = p != null ? p.getName() : Bukkit.getOfflinePlayer(id).getName();
            s.sendMessage(Text.color("&8 - &f" + (name == null ? id : name) + (p == null ? " &8(desconectado)" : "")));
        }
    }

    private void probe(CommandSender s, String[] a) {
        Boolean value = a.length > 1 ? parse(a[1]) : null;
        ctx.settings.probe = value == null ? !ctx.settings.probe : value;
        ctx.plugin.i18n().send(s, ctx.settings.probe ? "sandbox.probe-on" : "sandbox.probe-off");
    }
}
