package me.gordi.losperrisextras.module.customcommands;

import me.gordi.mineapi.core.text.Text;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;

final class CustomCommandsCommands {

    private final CustomCommandsModule module;

    CustomCommandsCommands(CustomCommandsModule module) {
        this.module = module;
    }

    List<String> complete(CommandSender s, String[] a) {
        if (a.length == 1) return List.of("reload", "list");
        return List.of();
    }

    void execute(CommandSender s, String[] a) {
        if (a.length == 0 || "list".equalsIgnoreCase(a[0])) {
            list(s);
            return;
        }
        if ("reload".equalsIgnoreCase(a[0])) {
            module.reloadFromFile();
            module.plugin().i18n().send(s, "custom-commands.reloaded", "count", String.valueOf(module.size()));
            return;
        }
        module.plugin().i18n().send(s, "custom-commands.usage");
    }

    private void list(CommandSender s) {
        if (module.size() == 0) {
            module.plugin().i18n().send(s, "custom-commands.empty");
            return;
        }
        module.plugin().i18n().send(s, "custom-commands.list-header", "count", String.valueOf(module.size()));
        for (CustomCommandDef d : module.defs()) {
            String lim = d.usageLimitId.isEmpty() ? "-" : d.usageLimitId;
            s.sendMessage(Text.color("&8 - &f/" + d.label
                    + (d.aliases.isEmpty() ? "" : " &8(" + String.join(", ", d.aliases) + ")")
                    + " &7→ &f" + d.commands.size() + " cmd(s) &8| límite: &7" + lim));
        }
    }
}
