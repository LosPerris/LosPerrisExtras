package me.gordi.losperrisextras.module.calendar;

import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.logging.Logger;

/** Avisos de una entrada: chat, título en pantalla y Discord (webhook e imagen del núcleo o propios). */
final class CalendarAnnouncer {

    private static final String FALLBACK_TITLE = "Aviso del servidor";

    private final LosPerrisExtras plugin;
    private final Logger log;
    private String defaultWebhook = "";
    private String defaultImage = "";
    private String defaultTitle = FALLBACK_TITLE;

    CalendarAnnouncer(LosPerrisExtras plugin, Logger log) {
        this.plugin = plugin;
        this.log = log;
    }

    /** Lee la sección {@code discord:} (valores por defecto de todas las entradas). */
    void load(ConfigurationSection discord) {
        defaultWebhook = discord == null ? "" : trim(discord.getString("webhook", ""));
        defaultImage = discord == null ? "" : trim(discord.getString("image", ""));
        String title = discord == null ? "" : trim(discord.getString("title", FALLBACK_TITLE));
        defaultTitle = title.isBlank() ? FALLBACK_TITLE : title;
    }

    void announce(CalendarEntry e, Map<String, String> vars) {
        if (!e.chat().isBlank()) Bukkit.broadcastMessage(Text.color(fill(e.chat(), vars)));
        if (!e.title().isBlank()) {
            String t = Text.color(fill(e.title(), vars));
            String st = Text.color(fill(e.subtitle(), vars));
            for (Player p : Bukkit.getOnlinePlayers()) p.sendTitle(t, st, 10, 70, 20);
        }
        if (e.discord()) sendDiscord(e, vars);
    }

    private void sendDiscord(CalendarEntry e, Map<String, String> vars) {
        var discord = plugin.api().discord();
        if (!discord.canSend()) {
            log.warning("calendar: Discord no disponible (active discord-webhook en el núcleo).");
            return;
        }
        String webhook = firstNonBlank(e.discordWebhook(), defaultWebhook);
        String image = firstNonBlank(e.discordImage(), defaultImage);
        if (webhook.isEmpty() && !discord.available()) {
            log.warning("calendar: entries." + e.id() + " pide Discord sin webhook propio ni el del núcleo.");
            return;
        }
        // Título legible: discord-title → title del juego → discord.title global. Nunca el id feo.
        String title = firstNonBlank(plain(e.discordTitle(), vars), plain(e.title(), vars), plain(defaultTitle, vars));
        if (title.isBlank()) title = FALLBACK_TITLE;

        String chat = plain(e.chat(), vars);
        String subtitle = plain(e.subtitle(), vars);
        String body = !chat.isBlank() ? chat
                : !subtitle.isBlank() ? subtitle
                : vars.get("date") + " · " + vars.get("time");

        discord.notice(title, body, null, webhook.isEmpty() ? null : webhook, image.isEmpty() ? null : image);
    }

    static String fill(String template, Map<String, String> vars) {
        String out = template;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }

    private static String plain(String template, Map<String, String> vars) {
        if (template == null || template.isBlank()) return "";
        return Text.strip(Text.color(fill(template, vars))).trim();
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }
}
