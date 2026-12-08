package me.gordi.losperrisextras.module.usagelimits;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;

/** Claves de período y próximo reinicio según zona horaria (cálculo lazy, sin depender de un timer). */
final class PeriodClock {

    private PeriodClock() {
    }

    static String key(ZonedDateTime now, PeriodType type, int amount, DayOfWeek weekStartsOn) {
        int a = Math.max(1, amount);
        return switch (type) {
            case SECONDLY -> "s:" + (now.toEpochSecond() / a);
            case MINUTELY -> "m:" + (now.toEpochSecond() / 60 / a);
            case HOURLY -> "h:" + (now.toEpochSecond() / 3600 / a);
            case DAILY -> "d:" + (now.toLocalDate().toEpochDay() / a);
            case WEEKLY -> keyWeekly(now, weekStartsOn, a);
            case MONTHLY -> {
                int ym = now.getYear() * 12 + (now.getMonthValue() - 1);
                yield "M:" + (ym / a);
            }
        };
    }

    private static String keyWeekly(ZonedDateTime now, DayOfWeek weekStartsOn, int amount) {
        WeekFields wf = WeekFields.of(weekStartsOn, 1);
        int week = now.get(wf.weekOfWeekBasedYear());
        int year = now.get(wf.weekBasedYear());
        long index = year * 54L + week;
        return "w:" + (index / amount);
    }

    static Instant nextReset(ZonedDateTime now, PeriodType type, int amount, DayOfWeek weekStartsOn) {
        int a = Math.max(1, amount);
        ZonedDateTime next = switch (type) {
            case SECONDLY -> {
                long epoch = now.toEpochSecond();
                long bucket = (epoch / a + 1) * a;
                yield Instant.ofEpochSecond(bucket).atZone(now.getZone());
            }
            case MINUTELY -> {
                long mins = now.toEpochSecond() / 60;
                long bucket = (mins / a + 1) * a;
                yield Instant.ofEpochSecond(bucket * 60).atZone(now.getZone());
            }
            case HOURLY -> {
                long hours = now.toEpochSecond() / 3600;
                long bucket = (hours / a + 1) * a;
                yield Instant.ofEpochSecond(bucket * 3600).atZone(now.getZone());
            }
            case DAILY -> {
                long epoch = now.toLocalDate().toEpochDay();
                long bucket = (epoch / a + 1) * a;
                yield LocalDate.ofEpochDay(bucket).atStartOfDay(now.getZone());
            }
            case WEEKLY -> now.with(TemporalAdjusters.previousOrSame(weekStartsOn))
                    .truncatedTo(ChronoUnit.DAYS).plusWeeks(a);
            case MONTHLY -> now.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS).plusMonths(a);
        };
        return next.toInstant();
    }

    static ZoneId zone(String id) {
        try {
            return ZoneId.of(id);
        } catch (Exception e) {
            return ZoneId.systemDefault();
        }
    }
}
