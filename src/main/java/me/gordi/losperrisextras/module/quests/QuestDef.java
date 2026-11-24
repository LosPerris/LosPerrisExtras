package me.gordi.losperrisextras.module.quests;

import me.gordi.mineapi.core.text.LangText;

import java.util.List;
import java.util.Map;

/**
 * Misión de settings/quests.yml. {@code names}/{@code descriptions}: idioma -> texto (vacío = automático).
 * {@code goals}: uno o varios objetivos; la misión se completa cuando se cumplen todos.
 * {@code rewardText}: resumen para menús ("$500, 3x diamond").
 */
public record QuestDef(String id, QuestKind kind, Map<String, String> names, Map<String, String> descriptions,
                       List<Goal> goals, List<String> rewards, String rewardText, String icon) {

    /** Objetivo con su cantidad: unidades de la estadística (horas, km...) o número de eventos. */
    public record Goal(Objective objective, double amount) {
    }

    public String name(String lang, String fallback) {
        String n = LangText.pick(names, lang, fallback);
        return n == null ? id : n;
    }

    /** Descripción configurada o null (entonces se genera desde los objetivos). */
    public String description(String lang, String fallback) {
        return LangText.pick(descriptions, lang, fallback);
    }

    /** true si algún objetivo es de ese tipo. */
    public boolean has(Objective.Type type) {
        for (Goal g : goals) if (g.objective().type() == type) return true;
        return false;
    }
}
