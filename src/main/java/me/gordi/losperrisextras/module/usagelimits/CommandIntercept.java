package me.gordi.losperrisextras.module.usagelimits;

import me.gordi.losperrisextras.api.UsageLimitsService.Deny;
import me.gordi.losperrisextras.api.UsageLimitsService.Snapshot;
import me.gordi.mineapi.core.time.Durations;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita comandos de otros plugins ({@code target-command} en usage-limits.yml).
 * Los comandos propios de {@code custom-commands} se saltan (los gestiona ese módulo).
 * Tras dejar pasar el comando se consume el uso: Bukkit no confirma el éxito del plugin ajeno.
 */
final class CommandIntercept implements Listener {

    private final UsageLimitsModule module;
    /** Labels que custom-commands reclama (sin /). */
    private final Set<String> owned = ConcurrentHashMap.newKeySet();

    CommandIntercept(UsageLimitsModule module) {
        this.module = module;
    }

    void setOwnedCommands(Set<String> labels) {
        owned.clear();
        if (labels != null) owned.addAll(labels);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage();
        if (msg.length() < 2 || msg.charAt(0) != '/') return;
        String word = msg.substring(1).split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int colon = word.indexOf(':');
        String bare = colon >= 0 ? word.substring(colon + 1) : word;
        if (owned.contains(bare) || owned.contains(word)) return;

        String actionId = module.cfg().commandIndex.get(bare);
        if (actionId == null) actionId = module.cfg().commandIndex.get(word);
        if (actionId == null) return;

        Player p = e.getPlayer();
        Deny deny = module.engine().check(p, actionId);
        if (deny == Deny.NONE) {
            // Se consume al dejar pasar: no hay señal fiable de éxito del plugin externo.
            module.engine().tryConsume(p, actionId);
            return;
        }
        if (deny == Deny.UNKNOWN) return;
        e.setCancelled(true);
        denyMessage(p, actionId, deny);
    }

    void denyMessage(Player p, String actionId, Deny deny) {
        Snapshot snap = module.engine().snapshot(p, actionId);
        if (deny == Deny.COOLDOWN) {
            module.plugin().i18n().send(p, "usage-limits.denied-cooldown",
                    "action", actionId,
                    "time", Durations.format(snap.cooldownLeftMs()),
                    "remaining", String.valueOf(Math.max(0, snap.limit() - snap.used())),
                    "limit", String.valueOf(snap.limit()),
                    "used", String.valueOf(snap.used()));
        } else {
            module.plugin().i18n().send(p, "usage-limits.denied-limit",
                    "action", actionId,
                    "remaining", "0",
                    "limit", String.valueOf(snap.limit()),
                    "used", String.valueOf(snap.used()),
                    "time", Durations.format(snap.cooldownLeftMs()));
        }
    }
}
