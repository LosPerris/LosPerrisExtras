package me.gordi.losperrisextras.module.usagelimits;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class PeriodClockTest {

    private static final ZoneId Z = ZoneId.of("America/Costa_Rica");

    @Test
    void dailyKeyChangesAtMidnight() {
        ZonedDateTime before = ZonedDateTime.of(LocalDate.of(2026, 5, 8), LocalTime.of(23, 59), Z);
        ZonedDateTime after = ZonedDateTime.of(LocalDate.of(2026, 5, 9), LocalTime.of(0, 0), Z);
        assertNotEquals(
                PeriodClock.key(before, PeriodType.DAILY, 1, DayOfWeek.MONDAY),
                PeriodClock.key(after, PeriodType.DAILY, 1, DayOfWeek.MONDAY));
        assertEquals(
                PeriodClock.key(before.minusHours(1), PeriodType.DAILY, 1, DayOfWeek.MONDAY),
                PeriodClock.key(before, PeriodType.DAILY, 1, DayOfWeek.MONDAY));
    }

    @Test
    void weeklyKeyUsesConfiguredStartDay() {
        // Thursday 2026-05-07; week starting Monday → same week as Friday
        ZonedDateTime thu = ZonedDateTime.of(LocalDate.of(2026, 5, 7), LocalTime.NOON, Z);
        ZonedDateTime fri = ZonedDateTime.of(LocalDate.of(2026, 5, 8), LocalTime.NOON, Z);
        ZonedDateTime mon = ZonedDateTime.of(LocalDate.of(2026, 5, 11), LocalTime.NOON, Z);
        String a = PeriodClock.key(thu, PeriodType.WEEKLY, 1, DayOfWeek.MONDAY);
        String b = PeriodClock.key(fri, PeriodType.WEEKLY, 1, DayOfWeek.MONDAY);
        String c = PeriodClock.key(mon, PeriodType.WEEKLY, 1, DayOfWeek.MONDAY);
        assertEquals(a, b);
        assertNotEquals(a, c);
    }

    @Test
    void hourlyBuckets() {
        ZonedDateTime t1 = ZonedDateTime.of(LocalDate.of(2026, 5, 8), LocalTime.of(10, 15), Z);
        ZonedDateTime t2 = ZonedDateTime.of(LocalDate.of(2026, 5, 8), LocalTime.of(10, 59), Z);
        ZonedDateTime t3 = ZonedDateTime.of(LocalDate.of(2026, 5, 8), LocalTime.of(11, 0), Z);
        assertEquals(
                PeriodClock.key(t1, PeriodType.HOURLY, 1, DayOfWeek.MONDAY),
                PeriodClock.key(t2, PeriodType.HOURLY, 1, DayOfWeek.MONDAY));
        assertNotEquals(
                PeriodClock.key(t1, PeriodType.HOURLY, 1, DayOfWeek.MONDAY),
                PeriodClock.key(t3, PeriodType.HOURLY, 1, DayOfWeek.MONDAY));
    }
}
