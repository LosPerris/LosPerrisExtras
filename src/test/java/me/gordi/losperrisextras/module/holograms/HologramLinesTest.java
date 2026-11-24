package me.gordi.losperrisextras.module.holograms;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HologramLinesTest {

    private static final List<HologramLines.Entry> ROWS = List.of(new HologramLines.Entry("Ana", "30"), new HologramLines.Entry("Bob", "12"));

    @Test
    void buildsHeaderRowsAndFooter() {
        List<String> l = HologramLines.build("&6{title}", "Asesinatos", "#{position} {player}: {value}", null, "&7pie", ROWS, 5);
        assertEquals(List.of("&6Asesinatos", "#1 Ana: 30", "#2 Bob: 12", "&7pie"), l);
    }

    @Test
    void fillsEmptySlotsWhenAsked() {
        List<String> l = HologramLines.build("{title}", "T", "{position}.{player}", "{position}.{player}={value}", "", ROWS, 4);
        assertEquals(List.of("T", "1.Ana", "2.Bob", "3.---=0", "4.---=0"), l);
    }

    @Test
    void spotHelpers() {
        assertEquals(HologramSpot.Source.WEEKLY, HologramSpot.Source.parse("Semanal"));
        assertEquals(HologramSpot.Source.ALLTIME, HologramSpot.Source.parse("total"));
        assertEquals(HologramSpot.Source.EVENT, HologramSpot.Source.parse("evento"));
        assertNull(HologramSpot.Source.parse("daily"));
        assertTrue(HologramSpot.validId("spawn_top-1"));
        assertFalse(HologramSpot.validId("Spawn"));
        assertFalse(HologramSpot.validId("a b"));
        assertEquals(1, HologramSpot.clampSize(0));
        assertEquals(HologramSpot.MAX_SIZE, HologramSpot.clampSize(99));
        HologramSpot s = new HologramSpot("spawn", HologramSpot.Source.SEASON, "kills", 10, "world", 1, 2, 3);
        assertEquals("lpa_spawn", s.backendName());
        HologramSpot moved = s.at("nether", 4, 5, 6);
        assertEquals("nether", moved.world());
        assertEquals(6, moved.z());
        assertEquals("kills", moved.stat());
    }
}
