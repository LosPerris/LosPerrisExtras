package me.gordi.losperrisextras.module.evolution;

import me.gordi.losperrisextras.module.quests.QuestDef;
import me.gordi.mineapi.core.text.LangText;

import java.util.List;
import java.util.Map;

/**
 * Rango de settings/evolution.yml. {@code position}: 0 = el inicial (sin requisitos). {@code group}: grupo de
 * LuckPerms del track. {@code goals}: requisitos con la sintaxis de las misiones (se cumplen todos).
 * {@code rewardText}: resumen para menús ("$500, 3x diamond"). One evolution rank.
 */
public record RankDef(String id, int position, Map<String, String> names, String group, List<QuestDef.Goal> goals,
                      List<String> rewards, String rewardText, String icon) {

    public String name(String lang, String fallback) {
        String n = LangText.pick(names, lang, fallback);
        return n == null ? id : n;
    }
}
