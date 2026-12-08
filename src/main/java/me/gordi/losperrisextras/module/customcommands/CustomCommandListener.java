package me.gordi.losperrisextras.module.customcommands;

import me.gordi.losperrisextras.api.UsageLimitsService;
import me.gordi.losperrisextras.api.UsageLimitsService.Deny;
import me.gordi.losperrisextras.api.UsageLimitsService.Snapshot;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Durations;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Locale;

final class CustomCommandListener implements Listener {

    private final CustomCommandsModule module;

    CustomCommandListener(CustomCommandsModule module) {
        this.module = module;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage();
        if (msg.length() < 2 || msg.charAt(0) != '/') return;
        String word = msg.substring(1).split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int colon = word.indexOf(':');
        String bare = colon >= 0 ? word.substring(colon + 1) : word;
        CustomCommandDef def = module.byLabel().get(bare);
        if (def == null) def = module.byLabel().get(word);
        if (def == null || !def.enabled) return;

        e.setCancelled(true);
        Player p = e.getPlayer();
        if (!def.permission.isEmpty() && !p.hasPermission(def.permission)) {
            module.plugin().i18n().send(p, "custom-commands.no-permission", "action", def.label);
            return;
        }

        UsageLimitsService ul = module.usageLimits();
        String limitId = def.usageLimitId;
        if (ul != null && !limitId.isEmpty()) {
            if (!ul.known(limitId)) {
                module.plugin().getLogger().warning("custom-commands: '" + def.id + "' apunta a usage-limit '" + limitId
                        + "' que no existe; se ejecuta sin cuota.");
            } else {
                Deny deny = ul.check(p, limitId);
                if (deny != Deny.NONE) {
                    denyUsage(p, ul, limitId, deny);
                    return;
                }
            }
        }

        boolean ok = run(def, p);
        if (!ok) {
            if (def.messageFail != null && !def.messageFail.isBlank()) {
                p.sendMessage(Text.color(fill(def.messageFail, p)));
            } else {
                module.plugin().i18n().send(p, "custom-commands.failed", "action", def.label);
            }
            return;
        }
        if (ul != null && !limitId.isEmpty() && ul.known(limitId)) {
            ul.tryConsume(p, limitId);
        }
        if (def.messageOk != null && !def.messageOk.isBlank()) {
            p.sendMessage(Text.color(fill(def.messageOk, p)));
        }
    }

    private void denyUsage(Player p, UsageLimitsService ul, String limitId, Deny deny) {
        Snapshot snap = ul.snapshot(p, limitId);
        if (deny == Deny.COOLDOWN) {
            module.plugin().i18n().send(p, "usage-limits.denied-cooldown",
                    "action", limitId,
                    "time", Durations.format(snap.cooldownLeftMs()),
                    "remaining", String.valueOf(Math.max(0, snap.limit() - snap.used())),
                    "limit", String.valueOf(snap.limit()),
                    "used", String.valueOf(snap.used()));
        } else {
            module.plugin().i18n().send(p, "usage-limits.denied-limit",
                    "action", limitId,
                    "remaining", "0",
                    "limit", String.valueOf(snap.limit()),
                    "used", String.valueOf(snap.used()),
                    "time", Durations.format(snap.cooldownLeftMs()));
        }
    }

    private boolean run(CustomCommandDef def, Player p) {
        CommandSender sender = def.console ? Bukkit.getConsoleSender() : p;
        boolean allOk = true;
        for (String raw : def.commands) {
            if (raw == null || raw.isBlank()) continue;
            String line = fill(raw, p);
            if (line.startsWith("/")) line = line.substring(1);
            boolean ok;
            try {
                ok = Bukkit.dispatchCommand(sender, line);
            } catch (Exception ex) {
                ok = false;
                module.plugin().getLogger().warning("custom-commands: [" + def.id + "] error /" + line + ": " + ex);
            }
            module.plugin().getLogger().info("custom-commands: [" + def.id + "] /" + line + " → "
                    + (ok ? "ejecutado" : "FALLÓ"));
            if (!ok) allOk = false;
        }
        return allOk;
    }

    private static String fill(String raw, Player p) {
        return raw
                .replace("{player}", p.getName())
                .replace("{PLAYER}", p.getName())
                .replace("{uuid}", p.getUniqueId().toString())
                .replace("{world}", p.getWorld().getName())
                .replace("{x}", String.valueOf(p.getLocation().getBlockX()))
                .replace("{y}", String.valueOf(p.getLocation().getBlockY()))
                .replace("{z}", String.valueOf(p.getLocation().getBlockZ()));
    }
}
