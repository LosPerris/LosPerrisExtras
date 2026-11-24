package me.gordi.losperrisextras.module.quests;

import me.gordi.mineapi.core.reward.Rewards;
import me.gordi.mineapi.core.text.LangText;
import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.NumberConversions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** settings/quests.yml interpretado y validado una vez (al activar o recargar). Sin estado de Bukkit: se prueba con JUnit. */
public final class QuestsConfig {

    public final Map<QuestKind, Map<String, QuestDef>> pool = new EnumMap<>(QuestKind.class);
    public final Map<QuestKind, Integer> counts = new EnumMap<>(QuestKind.class);
    public final int updateSeconds;
    public final boolean broadcast;
    public final boolean webToast;
    public int warnings;
    private final boolean money;

    public QuestsConfig(ConfigurationSection root, Logger log) {
        this(root, log, true);
    }

    /** @param money false si no hay economía: el dinero no aparece en el texto de recompensas */
    public QuestsConfig(ConfigurationSection root, Logger log, boolean money) {
        this.money = money;
        ConfigurationSection s = root.getConfigurationSection("settings");
        counts.put(QuestKind.DAILY, s == null ? 3 : s.getInt("daily-count", 3));
        counts.put(QuestKind.WEEKLY, s == null ? 2 : s.getInt("weekly-count", 2));
        updateSeconds = Math.max(2, s == null ? 10 : s.getInt("update-seconds", 10));
        broadcast = s != null && s.getBoolean("broadcast", false);
        webToast = s == null || s.getBoolean("web-toast", true);
        for (QuestKind kind : QuestKind.values()) {
            Map<String, QuestDef> map = new LinkedHashMap<>();
            ConfigurationSection sec = root.getConfigurationSection(kind.id);
            if (sec != null) {
                for (String id : sec.getKeys(false)) {
                    ConfigurationSection q = sec.getConfigurationSection(id);
                    if (q == null) continue;
                    QuestDef def = parse(kind, id, q, log);
                    if (def != null) map.put(id, def);
                }
            }
            pool.put(kind, Collections.unmodifiableMap(map));
        }
    }

    private QuestDef parse(QuestKind kind, String id, ConfigurationSection q, Logger log) {
        String where = "settings/quests.yml " + kind.id + "." + id;
        List<QuestDef.Goal> goals;
        try {
            goals = goals(q);
        } catch (IllegalArgumentException e) {
            warn(log, where + ": " + e.getMessage());
            return null;
        }
        List<String> rewards = q.getStringList("rewards");
        List<Rewards.Reward> parsed = new ArrayList<>();
        for (String line : rewards) {
            Rewards.Reward r = Rewards.parse(line);
            if (r == null) warn(log, where + ": recompensa no válida '" + line + "'");
            else parsed.add(r);
        }
        String icon = q.getString("icon", defaultIcon(goals.get(0).objective()));
        return new QuestDef(id, kind, LangText.parse(q, "name"), LangText.parse(q, "description"), goals,
                List.copyOf(rewards), Rewards.describe(parsed, money), icon.toUpperCase(Locale.ROOT));
    }

    /**
     * Objetivos de una misión: la lista {@code objectives} ({@code {objective, amount}} por entrada) o, si no
     * está, el par {@code objective} + {@code amount} de 1.0.
     * También la usa la evolución para los requisitos de cada rango.
     * @throws IllegalArgumentException con el motivo si alguno no es válido
     */
    public static List<QuestDef.Goal> goals(ConfigurationSection q) {
        if (!q.isList("objectives")) return List.of(goal(q.get("objective"), q.get("amount")));
        List<?> raw = q.getList("objectives");
        if (raw == null || raw.isEmpty()) throw new IllegalArgumentException("objectives está vacío");
        List<QuestDef.Goal> out = new ArrayList<>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            String at = "objectives[" + (i + 1) + "]: ";
            if (!(raw.get(i) instanceof Map<?, ?> m)) throw new IllegalArgumentException(at + "use {objective: \"...\", amount: N}");
            try {
                out.add(goal(m.get("objective"), m.get("amount")));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(at + e.getMessage());
            }
        }
        return List.copyOf(out);
    }

    private static QuestDef.Goal goal(Object rawObjective, Object rawAmount) {
        Objective obj = Objective.parse(rawObjective == null ? null : rawObjective.toString());
        if (obj.type() == Objective.Type.STAT) {
            StatType t = StatType.parse(obj.key());
            if (t == null) throw new IllegalArgumentException("estadística desconocida '" + obj.key() + "'");
            obj = new Objective(Objective.Type.STAT, t.key, null);
        }
        double amount = NumberConversions.toDouble(rawAmount);
        if (!(amount > 0)) throw new IllegalArgumentException("amount debe ser > 0");
        return new QuestDef.Goal(obj, amount);
    }

    static String defaultIcon(Objective o) {
        if (o.type() == Objective.Type.STAT) return "BOOK";
        return switch (o.key()) {
            case "break" -> "IRON_PICKAXE";
            case "place" -> "BRICKS";
            case "kill" -> "IRON_SWORD";
            case "craft" -> "CRAFTING_TABLE";
            case "consume" -> "COOKED_BEEF";
            case "fish" -> "FISHING_ROD";
            case "enchant" -> "ENCHANTING_TABLE";
            default -> "PAPER";
        };
    }

    private void warn(Logger log, String msg) {
        warnings++;
        if (log != null) log.warning(msg);
    }

    public boolean isEmpty() {
        for (Map<String, QuestDef> m : pool.values()) if (!m.isEmpty()) return false;
        return true;
    }
}
