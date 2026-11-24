package me.gordi.losperrisextras.module.streaks;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

class StreakMathTest {

    private static final LocalDate D = LocalDate.of(2026, 10, 29);

    @Test
    void nextStreak() {
        assertEquals(1, StreakMath.next(null, D, 0));
        assertEquals(5, StreakMath.next(D, D, 5), "mismo día");
        assertEquals(6, StreakMath.next(D.minusDays(1), D, 5));
        assertEquals(1, StreakMath.next(D.minusDays(2), D, 5), "se rompe");
        assertEquals(5, StreakMath.next(D.plusDays(1), D, 5), "reloj atrasado");
    }

    @Test
    void rewardsWithCycle() {
        NavigableMap<Integer, List<String>> r = new TreeMap<>();
        r.put(1, List.of("money:10"));
        r.put(3, List.of("money:30"));
        r.put(7, List.of("item:diamond"));
        assertEquals(List.of("money:30"), StreakMath.rewardFor(3, r, 7));
        assertNull(StreakMath.rewardFor(2, r, 7));
        assertEquals(List.of("money:10"), StreakMath.rewardFor(8, r, 7));
        assertEquals(List.of("item:diamond"), StreakMath.rewardFor(14, r, 7));
        assertNull(StreakMath.rewardFor(8, r, 0), "sin ciclo");
        assertEquals(3, StreakMath.nextRewardDay(1, r, 7));
        assertEquals(8, StreakMath.nextRewardDay(7, r, 7));
        assertEquals(-1, StreakMath.nextRewardDay(7, r, 0));
    }
}
