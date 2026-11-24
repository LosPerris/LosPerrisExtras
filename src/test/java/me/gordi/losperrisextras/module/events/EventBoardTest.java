package me.gordi.losperrisextras.module.events;

import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventBoardTest {

    private final UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();

    @Test
    void firstSightIsBaselineAndScoresAreGains() {
        EventBoard board = new EventBoard();
        assertFalse(board.update(a, "Ana", 100));
        assertFalse(board.update(b, "Bob", 5));
        assertTrue(board.update(a, "Ana", 130));
        assertTrue(board.update(b, "Bob", 45));
        board.update(c, "Cid", 0);
        List<EventBoard.Row> r = board.rank();
        assertEquals(2, r.size(), "sin puntuación no aparece");
        assertEquals("Bob", r.get(0).name());
        assertEquals(40, r.get(0).score(), 1e-9);
        assertEquals(1, board.rankOf(b));
        assertEquals(2, board.rankOf(a));
        assertEquals(0, board.rankOf(c));
        assertEquals(3, board.participants());
    }

    @Test
    void resetDownwardsKeepsGainedPoints() {
        EventBoard board = new EventBoard();
        board.update(a, "Ana", 100);
        board.update(a, "Ana", 110);
        assertFalse(board.update(a, "Ana", 0), "reseteo: conserva los 10");
        assertEquals(10, board.scoreOf(a), 1e-9);
        assertTrue(board.update(a, "Ana", 5));
        assertEquals(15, board.scoreOf(a), 1e-9);
    }

    @Test
    void tiesSortByName() {
        EventBoard board = new EventBoard();
        board.update(a, "zed", 0);
        board.update(b, "Amy", 0);
        board.update(a, "zed", 3);
        board.update(b, "Amy", 3);
        assertEquals("Amy", board.rank().get(0).name());
    }

    @Test
    void jsonRoundTrip() {
        EventBoard board = new EventBoard();
        board.update(a, "Ana", 10);
        board.update(a, "Ana", 17);
        board.rank();
        EventBoard copy = EventBoard.fromJson(board.toJson());
        assertEquals(7, copy.scoreOf(a), 1e-9);
        assertEquals(10, copy.bases().get(a), 1e-9);
        assertEquals(1, copy.rankOf(a));
        assertEquals(0, EventBoard.fromJson(null).participants());
    }

    @Test
    void presetsParse() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString("""
                presets:
                  mineria: {stat: blocks_broken, duration: 1h, name: {es: Minería, en: Mining}, rewards: {"1": ["give {player} diamond 3"], "x": ["no"], "2": []}}
                  malo: {stat: nope}
                  eterno: {stat: kills, duration: permanent}
                """);
        List<String> warn = new ArrayList<>();
        EventPreset p = EventPreset.parse("Mineria", y.getConfigurationSection("presets.mineria"), warn::add);
        assertNotNull(p);
        assertEquals("mineria", p.id());
        assertEquals(StatType.BLOCKS_BROKEN, p.stat());
        assertEquals(3_600_000L, p.duration());
        assertEquals("Mining", p.name("en", "es"));
        assertEquals(List.of(1), new ArrayList<>(p.rewards().keySet()));
        assertNull(EventPreset.parse("malo", y.getConfigurationSection("presets.malo"), warn::add));
        assertNull(EventPreset.parse("eterno", y.getConfigurationSection("presets.eterno"), warn::add));
        assertEquals(2, warn.size(), warn.toString());
    }
}
