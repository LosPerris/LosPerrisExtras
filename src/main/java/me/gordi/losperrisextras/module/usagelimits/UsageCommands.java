package me.gordi.losperrisextras.module.usagelimits;

import me.gordi.losperrisextras.api.UsageLimitsService.Deny;
import me.gordi.losperrisextras.api.UsageLimitsService.Snapshot;
import me.gordi.mineapi.core.time.Durations;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class UsageCommands {

    private final UsageLimitsModule module;

    UsageCommands(UsageLimitsModule module) {
        this.module = module;
    }

    List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) return List.of("reload", "check", "reset", "info");
        if (a.length == 2) {
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (sub.equals("check") || sub.equals("reset")) {
                List<String> names = new ArrayList<>();
                for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
                return names;
            }
            if (sub.equals("info")) return new ArrayList<>(module.cfg().limits.keySet());
        }
        if (a.length == 3) {
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (sub.equals("check") || sub.equals("reset")) {
                List<String> ids = new ArrayList<>(module.cfg().limits.keySet());
                if (sub.equals("reset")) ids.add("all");
                return ids;
            }
        }
        return List.of();
    }

    void execute(CommandSender s, String[] a) {
        if (a.length == 0) {
            i18n().send(s, "usage-limits.usage");
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                module.reloadFromFile();
                i18n().send(s, "usage-limits.reloaded", "count", String.valueOf(module.cfg().limits.size()));
            }
            case "info" -> info(s, a);
            case "check" -> check(s, a);
            case "reset" -> reset(s, a);
            default -> i18n().send(s, "usage-limits.usage");
        }
    }

    private me.gordi.mineapi.core.i18n.I18n i18n() {
        return module.plugin().i18n();
    }

    private void info(CommandSender s, String[] a) {
        if (a.length < 2) {
            i18n().send(s, "usage-limits.usage");
            return;
        }
        LimitDef def = module.cfg().limits.get(a[1].toLowerCase(Locale.ROOT));
        if (def == null) {
            i18n().send(s, "usage-limits.unknown", "action", a[1]);
            return;
        }
        i18n().send(s, "usage-limits.info",
                "action", def.id,
                "limit", String.valueOf(def.baseLimit),
                "value", def.period.name() + "×" + def.periodAmount,
                "time", Durations.format(def.baseCooldownMs),
                "title", def.targetCommand == null ? "-" : def.targetCommand);
    }

    private void check(CommandSender s, String[] a) {
        if (a.length < 3) {
            i18n().send(s, "usage-limits.usage");
            return;
        }
        Player p = Bukkit.getPlayerExact(a[1]);
        if (p == null) {
            i18n().send(s, "general.player-offline", "player", a[1]);
            return;
        }
        String action = a[2].toLowerCase(Locale.ROOT);
        if (!module.engine().known(action)) {
            i18n().send(s, "usage-limits.unknown", "action", action);
            return;
        }
        Snapshot snap = module.engine().snapshot(p, action);
        Deny deny = module.engine().check(p, action);
        int remaining = Math.max(0, snap.limit() - snap.used());
        i18n().send(s, "usage-limits.check",
                "player", p.getName(),
                "action", action,
                "used", String.valueOf(snap.used()),
                "limit", String.valueOf(snap.limit()),
                "remaining", String.valueOf(remaining),
                "time", Durations.format(snap.cooldownLeftMs()),
                "value", deny.name());
    }

    private void reset(CommandSender s, String[] a) {
        if (a.length < 3) {
            i18n().send(s, "usage-limits.usage");
            return;
        }
        Player p = Bukkit.getPlayerExact(a[1]);
        if (p == null) {
            i18n().send(s, "general.player-offline", "player", a[1]);
            return;
        }
        String action = a[2].toLowerCase(Locale.ROOT);
        if (action.equals("all")) {
            module.engine().resetAll(p.getUniqueId());
            i18n().send(s, "usage-limits.reset-all", "player", p.getName());
            return;
        }
        if (!module.engine().known(action)) {
            i18n().send(s, "usage-limits.unknown", "action", action);
            return;
        }
        module.engine().reset(p.getUniqueId(), action);
        i18n().send(s, "usage-limits.reset", "player", p.getName(), "action", action);
    }
}
