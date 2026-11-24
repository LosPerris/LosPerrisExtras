package me.gordi.losperrisextras.module.seasons;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SeasonMathTest {

    private static final ZoneId Z = ZoneId.of("Europe/Madrid");

    private static long at(int y, int m, int d, int h) {
        return ZonedDateTime.of(y, m, d, h, 0, 0, 0, Z).toInstant().toEpochMilli();
    }

    @Test
    void parsesSchedules() {
        assertEquals(SeasonMath.Kind.MONTHLY, SeasonMath.Schedule.parse("monthly").kind());
        assertEquals(SeasonMath.Kind.MONTHLY, SeasonMath.Schedule.parse("Mensual").kind());
        assertEquals(SeasonMath.Kind.WEEKLY, SeasonMath.Schedule.parse("semanal").kind());
        assertEquals(SeasonMath.Schedule.MANUAL, SeasonMath.Schedule.parse(""));
        SeasonMath.Schedule d = SeasonMath.Schedule.parse("45d");
        assertEquals(45, d.days());
        assertEquals("45d", d.id());
        assertNull(SeasonMath.Schedule.parse("0d"));
        assertNull(SeasonMath.Schedule.parse("every month"));
        assertNull(SeasonMath.Schedule.parse(null));
    }

    @Test
    void monthlyEndsFirstOfNextMonthAtMidnight() {
        long start = at(2026, 1, 31, 23);
        assertEquals(at(2026, 2, 1, 0), SeasonMath.end(SeasonMath.Schedule.parse("monthly"), start, Z, DayOfWeek.MONDAY));
        // cambio de año
        assertEquals(at(2027, 1, 1, 0), SeasonMath.end(SeasonMath.Schedule.parse("monthly"), at(2026, 12, 15, 12), Z, DayOfWeek.MONDAY));
    }

    @Test
    void weeklyAndDaysAndManual() {
        long wed = at(2026, 10, 28, 15); // miércoles
        assertEquals(at(2026, 11, 2, 0), SeasonMath.end(SeasonMath.Schedule.parse("weekly"), wed, Z, DayOfWeek.MONDAY));
        assertEquals(at(2026, 11, 1, 0), SeasonMath.end(SeasonMath.Schedule.parse("weekly"), wed, Z, DayOfWeek.SUNDAY));
        assertEquals(wed + 10 * 86_400_000L, SeasonMath.end(SeasonMath.Schedule.parse("10d"), wed, Z, DayOfWeek.MONDAY));
        assertEquals(0L, SeasonMath.end(SeasonMath.Schedule.MANUAL, wed, Z, DayOfWeek.MONDAY));
    }

    @Test
    void dueAndDaysLeft() {
        assertFalse(SeasonMath.due(0, Long.MAX_VALUE), "manual nunca vence");
        assertTrue(SeasonMath.due(1000, 1000));
        assertFalse(SeasonMath.due(1000, 999));
        assertEquals(-1, SeasonMath.daysLeft(0, 5));
        assertEquals(1, SeasonMath.daysLeft(10, 5));
        assertEquals(2, SeasonMath.daysLeft(86_400_000L + 1, 0));
        assertEquals(0, SeasonMath.daysLeft(5, 10));
    }

    @Test
    void names() {
        LocalDate d = LocalDate.of(2026, 3, 1);
        assertEquals("Temporada 7", SeasonMath.name("Temporada {number}", 7, d));
        assertEquals("S2 2026-03", SeasonMath.name("S{number} {year}-{month}", 2, d));
        assertEquals("#3", SeasonMath.name("", 3, d));
    }
}
