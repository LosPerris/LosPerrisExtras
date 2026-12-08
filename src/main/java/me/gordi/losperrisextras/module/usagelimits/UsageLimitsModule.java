package me.gordi.losperrisextras.module.usagelimits;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.api.UsageLimitsService;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.PlayerResetEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.ServicePriority;

import java.util.Set;

/**
 * Motor central de cuotas y cooldowns. Otros módulos (p. ej. custom-commands) y plugins externos
 * usan {@link UsageLimitsService}.
 */
public final class UsageLimitsModule extends ExtrasModule implements Listener {

    public static final String ID = "usage-limits";
    public static final String DATA_KEY = UsageStore.DATA_KEY;

    private final UsageSettings settings = new UsageSettings();
    private UsageStore store;
    private UsageEngine engine;
    private CommandIntercept intercept;
    private UsageCommands commands;

    public UsageLimitsModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        store = new UsageStore(plugin);
        engine = new UsageEngine(settings, store);
        intercept = new CommandIntercept(this);
        commands = new UsageCommands(this);
        reloadSettings();
        listen(this);
        listen(intercept);
        subscribe(PlayerDataReadyEvent.class, e -> store.loadPlayer(e.player()));
        subscribe(PlayerResetEvent.class, e -> {
            store.forget(e.uuid());
            engine.resetAll(e.uuid());
        });
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.data().isLoaded(p.getUniqueId())) store.loadPlayer(p);
        }
        command(SubCommand.of("usagelimits")
                .aliases("usage-limits", "ulimits")
                .permission(ExtrasPerms.USAGE_LIMITS_ADMIN)
                .executes(commands::execute)
                .completes(commands::complete)
                .build());
        Bukkit.getServicesManager().register(UsageLimitsService.class, engine, plugin, ServicePriority.Normal);
        long ticks = Math.max(10L, settings.saveIntervalSeconds) * 20L;
        syncTimer("save", ticks, ticks, store::saveAll);
        log().info("usage-limits: " + settings.limits.size() + " límite(s), zona " + settings.zone
                + ", comandos ajenos indexados: " + settings.commandIndex.size() + ".");
    }

    @Override
    protected void onDisable() {
        if (store != null) store.saveAll();
        Bukkit.getServicesManager().unregister(UsageLimitsService.class, engine);
        engine = null;
        store = null;
        intercept = null;
    }

    /** Lo llama custom-commands para que no se intercepten sus labels como comandos ajenos. */
    public void setOwnedCommands(Set<String> labels) {
        if (intercept != null) intercept.setOwnedCommands(labels);
    }

    public UsageLimitsService service() {
        return engine;
    }

    UsageEngine engine() {
        return engine;
    }

    UsageSettings cfg() {
        return settings;
    }

    LosPerrisExtras plugin() {
        return plugin;
    }

    CommandIntercept intercept() {
        return intercept;
    }

    void reloadFromFile() {
        plugin.configs().forget(ID);
        reloadSettings();
    }

    private void reloadSettings() {
        settings.load(config(), log());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (store == null) return;
        store.save(e.getPlayer().getUniqueId());
        store.forget(e.getPlayer().getUniqueId());
    }
}
