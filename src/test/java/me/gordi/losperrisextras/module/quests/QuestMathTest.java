package me.gordi.losperrisextras.module.quests;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuestMathTest {

    private static final LocalDate THU = LocalDate.of(2026, 10, 29);

    @Test
    void periodsAndResets() {
        assertEquals("2026-10-29", QuestMath.periodId(QuestKind.DAILY, THU, DayOfWeek.MONDAY));
        assertEquals("w2026-10-26", QuestMath.periodId(QuestKind.WEEKLY, THU, DayOfWeek.MONDAY));
        ZoneId z = ZoneId.of("America/Costa_Rica");
        assertEquals(ZonedDateTime.of(2026, 10, 30, 0, 0, 0, 0, z).toInstant().toEpochMilli(),
                QuestMath.endMillis(QuestKind.DAILY, THU, DayOfWeek.MONDAY, z));
        assertEquals(ZonedDateTime.of(2026, 11, 2, 0, 0, 0, 0, z).toInstant().toEpochMilli(),
                QuestMath.endMillis(QuestKind.WEEKLY, THU, DayOfWeek.MONDAY, z));
    }

    @Test
    void selectionIsStablePerPeriodAndKeepsFileOrder() {
        List<String> pool = List.of("a", "b", "c", "d", "e", "f");
        List<String> s1 = QuestMath.select(pool, 3, "2026-10-29");
        assertEquals(3, s1.size());
        assertEquals(s1, QuestMath.select(pool, 3, "2026-10-29"));
        assertEquals(s1.stream().sorted().toList(), s1, "orden del archivo");
        assertEquals(pool, QuestMath.select(pool, 0, "x"));
        assertEquals(pool, QuestMath.select(pool, 10, "x"));
    }

    @Test
    void objectives() {
        Objective s = Objective.parse("stat:blocks_broken");
        assertEquals(Objective.Type.STAT, s.type());
        Objective e = Objective.parse("event:break:minecraft:diamond_ore");
        assertEquals("DIAMOND_ORE", e.filter());
        assertTrue(e.matches("break", "diamond_ore"));
        assertFalse(e.matches("break", "stone"));
        assertTrue(Objective.parse("event:kill").matches("kill", "ZOMBIE"));
        assertEquals("event:break:DIAMOND_ORE", e.toString());
        for (String bad : new String[]{"", "stat", "stat:x:y", "event:fly", "event:chat:hello", "foo:bar"}) {
            assertThrows(IllegalArgumentException.class, () -> Objective.parse(bad), bad);
        }
    }

    @Test
    void progressRoundTripAndPeriodReset() {
        QuestProgress qp = new QuestProgress("2026-10-29");
        QuestProgress.Entry mine = qp.start("mine", 1);
        mine.progress[0] = 5.12345;
        mine.base[0] = 120;
        qp.start("chat", 1).done = true;
        JsonObject json = qp.toJson();
        assertEquals(5.123, json.getAsJsonObject("q").getAsJsonObject("mine").get("p").getAsDouble(), "un objetivo: formato de 1.0");
        QuestProgress back = QuestProgress.fromJson(json, "2026-10-29");
        assertNotNull(back);
        assertEquals(5.123, back.get("mine").progress[0]);
        assertEquals(120, back.get("mine").base[0]);
        assertEquals(1, back.completed());
        assertNull(QuestProgress.fromJson(json, "2026-10-30"), "otro periodo = vacío");
        assertNull(QuestProgress.fromJson(null, "2026-10-29"));
    }

    @Test
    void multiObjectiveProgressRoundTripAndOldData() {
        QuestProgress qp = new QuestProgress("w2026-10-26");
        QuestProgress.Entry e = qp.start("veteran_hunter", 2);
        e.progress[0] = 1.5;
        e.base[0] = 30;
        e.progress[1] = 40;
        JsonObject json = qp.toJson();
        assertTrue(json.getAsJsonObject("q").getAsJsonObject("veteran_hunter").has("o"));
        QuestProgress.Entry back = QuestProgress.fromJson(json, "w2026-10-26").get("veteran_hunter");
        assertArrayEquals(new double[]{1.5, 40}, back.progress);
        assertArrayEquals(new double[]{30, 0}, back.base);

        // progreso guardado por 1.0 en una misión que ahora tiene dos objetivos: se conserva el primero
        JsonObject old = JsonParser.parseString("{\"id\":\"w2026-10-26\",\"q\":{\"veteran\":{\"p\":3.5,\"b\":12}}}").getAsJsonObject();
        QuestProgress.Entry legacy = QuestProgress.fromJson(old, "w2026-10-26").get("veteran");
        assertEquals(1, legacy.size());
        legacy.resize(2);
        assertArrayEquals(new double[]{3.5, 0}, legacy.progress);
        assertArrayEquals(new double[]{12, 0}, legacy.base);
    }

    @Test
    void completionNeedsEveryObjective() {
        List<QuestDef.Goal> goals = List.of(
                new QuestDef.Goal(Objective.parse("stat:play_time"), 2),
                new QuestDef.Goal(Objective.parse("event:kill"), 50));
        assertFalse(QuestMath.met(goals, new double[]{2, 49}));
        assertFalse(QuestMath.met(goals, new double[]{2}), "faltan objetivos");
        assertTrue(QuestMath.met(goals, new double[]{2, 50}));
        assertEquals(0.75, QuestMath.ratio(goals, new double[]{1, 50}), 1e-9);
        assertEquals(0.5, QuestMath.ratio(goals, new double[]{5, 0}), 1e-9, "cada objetivo topado en 1");
        assertEquals(99, QuestMath.percent(QuestMath.ratio(goals, new double[]{2, 49})), "100 % solo al completar");
        assertEquals(100, QuestMath.percent(QuestMath.ratio(goals, new double[]{2, 50})));
    }

    @Test
    void goalsFromYaml() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString("""
                old:
                  objective: "event:break:diamond_ore"
                  amount: 3
                multi:
                  objectives:
                    - {objective: "stat:play_time", amount: 2}
                    - {objective: "event:kill", amount: 50}
                    - {objective: "event:fish", amount: 2.5}
                bad-stat:
                  objectives:
                    - {objective: "stat:nope", amount: 1}
                empty:
                  objectives: []
                bad-amount:
                  objectives:
                    - {objective: "event:kill", amount: 50}
                    - {objective: "event:fish", amount: 0}
                bad-entry:
                  objectives: ["event:kill"]
                bad-objective:
                  objectives:
                    - {objective: "event:fly", amount: 1}
                """);
        List<QuestDef.Goal> old = QuestsConfig.goals(y.getConfigurationSection("old"));
        assertEquals(List.of(new QuestDef.Goal(Objective.parse("event:break:DIAMOND_ORE"), 3)), old);
        List<QuestDef.Goal> multi = QuestsConfig.goals(y.getConfigurationSection("multi"));
        assertEquals(3, multi.size());
        assertEquals(Objective.Type.STAT, multi.get(0).objective().type());
        assertEquals("event:kill", multi.get(1).objective().toString());
        assertEquals(2.5, multi.get(2).amount());
        for (String bad : new String[]{"bad-stat", "empty", "bad-amount", "bad-entry", "bad-objective"}) {
            assertThrows(IllegalArgumentException.class, () -> QuestsConfig.goals(y.getConfigurationSection(bad)), bad);
        }
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> QuestsConfig.goals(y.getConfigurationSection("bad-amount")));
        assertTrue(e.getMessage().startsWith("objectives[2]: "), e.getMessage());
    }
}
