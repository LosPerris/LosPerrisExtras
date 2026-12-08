package me.gordi.losperrisextras.module.customcommands;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.api.UsageLimitsService;
import me.gordi.losperrisextras.module.usagelimits.UsageLimitsModule;
import me.gordi.mineapi.core.command.SubCommand;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Comandos propios definidos en YAML. Si tienen {@code usage-limit}, consultan el motor
 * {@link UsageLimitsModule} antes de ejecutar y solo consumen cuota si los comandos salieron bien.
 */
public final class CustomCommandsModule extends ExtrasModule {

    public static final String ID = "custom-commands";

    private Map<String, CustomCommandDef> byId = Map.of();
    private Map<String, CustomCommandDef> byLabel = Map.of();
    private final CustomCommandsCommands commands = new CustomCommandsCommands(this);

    public CustomCommandsModule(LosPerrisExtras plugin) {
        super(plugin, ID, UsageLimitsModule.ID);
    }

    @Override
    protected void onEnable() {
        reloadSettings();
        listen(new CustomCommandListener(this));
        command(SubCommand.of("customcommands")
                .aliases("custom-commands", "ccmd")
                .permission(ExtrasPerms.CUSTOM_COMMANDS_ADMIN)
                .executes(commands::execute)
                .completes(commands::complete)
                .build());
        log().info("custom-commands: " + byId.size() + " comando(s) propio(s).");
    }

    @Override
    protected void onDisable() {
        notifyOwned(Set.of());
        byId = Map.of();
        byLabel = Map.of();
    }

    void reloadFromFile() {
        plugin.configs().forget(ID);
        reloadSettings();
    }

    private void reloadSettings() {
        Map<String, CustomCommandDef> ids = new LinkedHashMap<>();
        Map<String, CustomCommandDef> labels = new LinkedHashMap<>();
        ConfigurationSection sec = config().getConfigurationSection("commands");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                CustomCommandDef def = CustomCommandDef.parse(key.toLowerCase(Locale.ROOT),
                        sec.getConfigurationSection(key), log());
                if (def == null || !def.enabled) continue;
                ids.put(def.id, def);
                for (String label : def.labels()) {
                    CustomCommandDef prev = labels.put(label, def);
                    if (prev != null && prev != def) {
                        log().warning("custom-commands: etiqueta /" + label + " duplicada ("
                                + prev.id + " y " + def.id + "); gana " + def.id + ".");
                    }
                }
            }
        }
        byId = Collections.unmodifiableMap(ids);
        byLabel = Collections.unmodifiableMap(labels);
        notifyOwned(new HashSet<>(byLabel.keySet()));
    }

    private void notifyOwned(Set<String> labels) {
        UsageLimitsModule ul = plugin.modules().get(UsageLimitsModule.class);
        if (ul != null) ul.setOwnedCommands(labels);
    }

    UsageLimitsService usageLimits() {
        UsageLimitsModule ul = plugin.modules().get(UsageLimitsModule.class);
        if (ul != null) return ul.service();
        return Bukkit.getServicesManager().load(UsageLimitsService.class);
    }

    Map<String, CustomCommandDef> byLabel() {
        return byLabel;
    }

    Collection<CustomCommandDef> defs() {
        return byId.values();
    }

    int size() {
        return byId.size();
    }

    LosPerrisExtras plugin() {
        return plugin;
    }
}
