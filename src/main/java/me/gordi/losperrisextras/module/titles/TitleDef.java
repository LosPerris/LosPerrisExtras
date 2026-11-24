package me.gordi.losperrisextras.module.titles;

import me.gordi.mineapi.core.text.LangText;
import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Un título de settings/titles.yml. Se consigue de una de tres formas:
 * <ul>
 *   <li>{@code stat} + {@code value}: al llegar a ese valor de por vida (ej. 100000 bloques rotos);</li>
 *   <li>{@code season-top}: acabar una temporada en ese puesto o mejor en cualquier estadística;</li>
 *   <li>{@code permission}: disponible mientras se tenga el permiso (no se guarda).</li>
 * </ul>
 * {@code name} es texto o {@code {es: ..., en: ...}}.
 */
public record TitleDef(String id, StatType stat, double value, int seasonTop, String permission,
                       Map<String, String> names, String icon) {

    public enum Kind { STAT, SEASON, PERMISSION }

    public Kind kind() {
        if (stat != null) return Kind.STAT;
        if (seasonTop > 0) return Kind.SEASON;
        return Kind.PERMISSION;
    }

    /** ¿Se guarda al conseguirlo? (los de permiso no). */
    public boolean stored() {
        return kind() != Kind.PERMISSION;
    }

    /** Nombre en el idioma pedido, luego el idioma por defecto, luego cualquiera; si no hay, el id. */
    public String name(String lang, String fallback) {
        String v = LangText.pick(names, lang, fallback);
        return v == null ? id : v;
    }

    /** @return el título o null (con el motivo en {@code warn}) */
    public static TitleDef parse(String id, ConfigurationSection s, Consumer<String> warn) {
        if (s == null) return null;
        String key = id.toLowerCase(Locale.ROOT);
        if (!key.matches("[a-z0-9_-]{1,32}")) {
            warn.accept("settings/titles.yml: id inválido '" + id + "' (a-z, 0-9, _ o -, máx. 32)");
            return null;
        }
        StatType stat = null;
        double value = 0;
        if (s.contains("stat")) {
            stat = StatType.parse(s.getString("stat", ""));
            value = s.getDouble("value", 0);
            if (stat == null || value <= 0) {
                warn.accept("settings/titles.yml: '" + id + "' necesita una estadística válida y value > 0");
                return null;
            }
        }
        int seasonTop = Math.max(0, s.getInt("season-top", 0));
        String permission = s.getString("permission", "");
        if (stat == null && seasonTop == 0 && (permission == null || permission.isBlank())) {
            warn.accept("settings/titles.yml: '" + id + "' no tiene cómo conseguirse (stat+value, season-top o permission)");
            return null;
        }
        String icon = s.getString("icon", stat != null ? "NAME_TAG" : seasonTop > 0 ? "NETHER_STAR" : "PAPER").toUpperCase(Locale.ROOT);
        return new TitleDef(key, stat, value, seasonTop, permission == null ? "" : permission, LangText.parse(s, "name"), icon);
    }
}
