package me.gordi.losperrisextras.module.customcommands;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/** Un comando propio definido en settings/custom-commands.yml. */
final class CustomCommandDef {

    final String id;
    final boolean enabled;
    final String label;
    final List<String> aliases;
    final String permission;
    final String usageLimitId;
    final boolean console;
    final List<String> commands;
    final String messageOk;
    final String messageFail;

    private CustomCommandDef(String id, boolean enabled, String label, List<String> aliases, String permission,
                             String usageLimitId, boolean console, List<String> commands,
                             String messageOk, String messageFail) {
        this.id = id;
        this.enabled = enabled;
        this.label = label;
        this.aliases = aliases;
        this.permission = permission;
        this.usageLimitId = usageLimitId;
        this.console = console;
        this.commands = commands;
        this.messageOk = messageOk;
        this.messageFail = messageFail;
    }

    static CustomCommandDef parse(String id, ConfigurationSection c, Logger log) {
        if (c == null) return null;
        String label = c.getString("command", id).trim().toLowerCase(Locale.ROOT);
        if (label.startsWith("/")) label = label.substring(1);
        List<String> aliases = new ArrayList<>();
        for (String a : c.getStringList("aliases")) {
            if (a == null || a.isBlank()) continue;
            String x = a.trim().toLowerCase(Locale.ROOT);
            if (x.startsWith("/")) x = x.substring(1);
            if (!x.isEmpty()) aliases.add(x);
        }
        String perm = c.getString("permission", "");
        String limit = c.getString("usage-limit", "");
        if (limit != null) limit = limit.trim().toLowerCase(Locale.ROOT);
        String runAs = c.getString("run-as", "console").trim().toLowerCase(Locale.ROOT);
        boolean console = !runAs.equals("player");
        List<String> cmds = c.getStringList("commands");
        if (cmds.isEmpty()) {
            log.warning("custom-commands: '" + id + "' no tiene commands[]; se ignora.");
            return null;
        }
        return new CustomCommandDef(
                id.toLowerCase(Locale.ROOT),
                c.getBoolean("enabled", true),
                label,
                List.copyOf(aliases),
                perm == null ? "" : perm,
                limit == null ? "" : limit,
                console,
                List.copyOf(cmds),
                c.getString("message-ok", ""),
                c.getString("message-fail", ""));
    }

    /** Todas las etiquetas (label + aliases) sin /. */
    List<String> labels() {
        List<String> out = new ArrayList<>(1 + aliases.size());
        out.add(label);
        out.addAll(aliases);
        return out;
    }
}
