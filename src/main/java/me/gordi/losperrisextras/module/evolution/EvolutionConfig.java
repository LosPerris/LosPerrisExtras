package me.gordi.losperrisextras.module.evolution;

import me.gordi.losperrisextras.module.quests.Objective;
import me.gordi.losperrisextras.module.quests.QuestDef;
import me.gordi.losperrisextras.module.quests.QuestsConfig;
import me.gordi.mineapi.core.reward.Rewards;
import me.gordi.mineapi.core.text.LangText;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/** settings/evolution.yml interpretado y validado una vez (al activar o recargar). Sin estado de Bukkit: se prueba con JUnit. */
public final class EvolutionConfig {

    public static final String DEFAULT_COMMAND = "lp user {uuid} parent settrack {track} {group}";

    /** En orden: el primero es el inicial. Ranks in order, the first one is the start rank. */
    public final List<RankDef> ranks;
    public final boolean announce;
    public final boolean webToast;
    /** Segundos entre revisiones de las estadísticas que no avisan al cambiar (horas, distancia...). */
    public final int checkSeconds;
    /** Track de LuckPerms ("" = sin LuckPerms). */
    public final String track;
    public final String command;
    public final boolean assignStart;
    public int warnings;
    private final Map<String, RankDef> byId;
    private final boolean money;

    /** @param money false si no hay economía: el dinero no aparece en el texto de recompensas */
    public EvolutionConfig(ConfigurationSection root, Logger log, boolean money) {
        this.money = money;
        ConfigurationSection s = root.getConfigurationSection("settings");
        announce = s == null || s.getBoolean("announce", true);
        webToast = s == null || s.getBoolean("web-toast", true);
        checkSeconds = Math.max(10, s == null ? 60 : s.getInt("check-seconds", 60));
        ConfigurationSection lp = root.getConfigurationSection("luckperms");
        track = lp == null ? "" : lp.getString("track", "").trim();
        command = lp == null ? DEFAULT_COMMAND : lp.getString("command", DEFAULT_COMMAND).trim();
        assignStart = lp == null || lp.getBoolean("assign-start", true);
        List<RankDef> list = new ArrayList<>();
        Map<String, RankDef> map = new LinkedHashMap<>();
        ConfigurationSection sec = root.getConfigurationSection("ranks");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection r = sec.getConfigurationSection(key);
                if (r == null) continue;
                RankDef def = parse(key.toLowerCase(Locale.ROOT), list.size(), r, log);
                if (def == null) continue;
                list.add(def);
                map.put(def.id(), def);
            }
        }
        ranks = List.copyOf(list);
        byId = map;
    }

    private RankDef parse(String id, int position, ConfigurationSection r, Logger log) {
        String where = "settings/evolution.yml ranks." + id;
        List<QuestDef.Goal> goals = List.of();
        boolean hasGoals = r.contains("objectives") || r.contains("objective");
        if (position == 0) {
            if (hasGoals) warn(log, where + ": es el rango inicial; sus requisitos se ignoran");
        } else {
            if (!hasGoals) {
                warn(log, where + ": sin requisitos (objectives); el rango se ignora");
                return null;
            }
            try {
                goals = QuestsConfig.goals(r);
            } catch (IllegalArgumentException e) {
                warn(log, where + ": " + e.getMessage() + "; el rango se ignora");
                return null;
            }
        }
        List<String> rewards = r.getStringList("rewards");
        List<Rewards.Reward> parsed = new ArrayList<>();
        for (String line : rewards) {
            Rewards.Reward rw = Rewards.parse(line);
            if (rw == null) warn(log, where + ": recompensa no válida '" + line + "'");
            else parsed.add(rw);
        }
        String group = r.getString("group", id).trim();
        return new RankDef(id, position, LangText.parse(r, "name"), group.isEmpty() ? id : group, goals, List.copyOf(rewards),
                Rewards.describe(parsed, money), r.getString("icon", "BONE").toUpperCase(Locale.ROOT));
    }

    private void warn(Logger log, String msg) {
        warnings++;
        if (log != null) log.warning(msg);
    }

    public boolean isEmpty() {
        return ranks.isEmpty();
    }

    /** Rango por id (sin distinguir mayúsculas) o null. */
    public RankDef rank(String id) {
        return id == null ? null : byId.get(id.toLowerCase(Locale.ROOT));
    }

    /** Estadísticas usadas en algún requisito (claves). */
    public Set<String> stats() {
        Set<String> out = new LinkedHashSet<>();
        for (RankDef r : ranks) {
            for (QuestDef.Goal g : r.goals()) if (g.objective().type() == Objective.Type.STAT) out.add(g.objective().key());
        }
        return out;
    }

    /** Objetivos "event:" de todos los rangos, agrupados por evento. */
    public Map<String, List<Objective>> events() {
        Map<String, List<Objective>> out = new LinkedHashMap<>();
        for (RankDef r : ranks) {
            for (QuestDef.Goal g : r.goals()) {
                Objective o = g.objective();
                if (o.type() != Objective.Type.EVENT) continue;
                List<Objective> list = out.computeIfAbsent(o.key(), k -> new ArrayList<>());
                if (!list.contains(o)) list.add(o);
            }
        }
        return out;
    }
}
