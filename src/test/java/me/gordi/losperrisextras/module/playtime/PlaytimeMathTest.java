package me.gordi.losperrisextras.module.playtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlaytimeMathTest {

    @Test
    void crossedIntervals() {
        assertEquals(0, PlaytimeMath.crossed(100, 3500, 3600));
        assertEquals(1, PlaytimeMath.crossed(3500, 3600, 3600));
        assertEquals(2, PlaytimeMath.crossed(3599, 7300, 3600));
        assertEquals(0, PlaytimeMath.crossed(7300, 7300, 3600), "sin avance (AFK)");
        assertEquals(0, PlaytimeMath.crossed(10, 5000, 0));
    }

    @Test
    void untilNext() {
        assertEquals(3600, PlaytimeMath.untilNext(0, 3600));
        assertEquals(100, PlaytimeMath.untilNext(3500, 3600));
        assertEquals(-1, PlaytimeMath.untilNext(10, 0));
    }
}
