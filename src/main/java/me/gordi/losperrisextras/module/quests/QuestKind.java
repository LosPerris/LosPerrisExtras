package me.gordi.losperrisextras.module.quests;

import java.util.Locale;

public enum QuestKind {
    DAILY("daily"),
    WEEKLY("weekly");

    public final String id;

    QuestKind(String id) {
        this.id = id;
    }

    public static QuestKind parse(String s) {
        if (s == null) return null;
        String v = s.toLowerCase(Locale.ROOT);
        for (QuestKind k : values()) if (k.id.equals(v)) return k;
        return null;
    }
}
