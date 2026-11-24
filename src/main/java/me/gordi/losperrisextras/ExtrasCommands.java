package me.gordi.losperrisextras;

import org.bukkit.command.PluginCommand;

/**
 * Los comandos del addon son subcomandos de /lpa (los registran sus módulos). /lpa (y /losperrisextras) queda como
 * alias temporal: va al mismo ejecutor que /lpa. The addon commands live under /lpa; /lpa is a temporary alias.
 */
final class ExtrasCommands {

    private ExtrasCommands() {
    }

    static void linkAlias(LosPerrisExtras plugin) {
        PluginCommand cmd = plugin.getCommand("losperrisextras");
        if (cmd == null) return;
        cmd.setExecutor(plugin.api().commands().executor());
        cmd.setTabCompleter(plugin.api().commands().executor());
    }
}
