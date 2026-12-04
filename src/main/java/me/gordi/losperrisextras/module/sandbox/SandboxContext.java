package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.LosPerrisExtras;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Piezas compartidas por el módulo, los guardias y los comandos. */
final class SandboxContext {

    private static final long NOTICE_GAP_MS = 1500;

    final LosPerrisExtras plugin;
    final SandboxSettings settings = new SandboxSettings();
    final SandboxPolicy policy = new SandboxPolicy(settings);
    final SandboxManager manager;
    private final Map<UUID, Long> lastNotice = new ConcurrentHashMap<>();

    SandboxContext(LosPerrisExtras plugin) {
        this.plugin = plugin;
        this.manager = new SandboxManager(plugin, settings, new SandboxStore(plugin.getDataFolder(), plugin.getLogger()));
    }

    /** Avisa al jugador de por qué no puede (como mucho cada 1,5 s para no llenar el chat). */
    void deny(Player p, String reason) {
        long now = System.currentTimeMillis();
        Long last = lastNotice.get(p.getUniqueId());
        if (last != null && now - last < NOTICE_GAP_MS) return;
        lastNotice.put(p.getUniqueId(), now);
        plugin.i18n().send(p, "sandbox.denied-" + reason);
    }

    void forget(UUID id) {
        lastNotice.remove(id);
    }
}
