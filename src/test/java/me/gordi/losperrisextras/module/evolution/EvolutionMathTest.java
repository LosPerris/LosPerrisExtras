package me.gordi.losperrisextras.module.evolution;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.gordi.losperrisextras.module.quests.Objective;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.*;

class EvolutionMathTest {

    private static final String YAML = """
            settings:
              check-seconds: 1
            luckperms:
              track: dinos
            ranks:
              raptor:
                name: {es: "Raptor", en: "Raptor"}
                objectives:
                  - {objective: "stat:mob_kills", amount: 5}
              trike:
                group: triceratops
                objectives:
                  - {objective: "stat:play_time", amount: 2}
                  - {objective: "stat:blocks", amount: 100}
                rewards: ["money:500", "item:DIAMOND:2", "money:-5"]
              broken:
                objectives:
                  - {objective: "stat:unknown", amount: 1}
              empty:
                rewards: ["money:1"]
              rex:
                objective: "event:kill:ENDER_DRAGON"
                amount: 1
            """;

    private static EvolutionConfig config(String text) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return new EvolutionConfig(y, null, true);
    }

    @Test
    void parsesRanksInOrderAndSkipsInvalidOnes() throws Exception {
        EvolutionConfig cfg = config(YAML);
        assertEquals(List.of("raptor", "trike", "rex"), cfg.ranks.stream().map(RankDef::id).toList());
        assertEquals(List.of(0, 1, 2), cfg.ranks.stream().map(RankDef::position).toList());
        // el inicial ignora sus requisitos; rango sin requisitos o con estadística desconocida se ignora; recompensa mala
        assertEquals(4, cfg.warnings);
        assertTrue(cfg.ranks.get(0).goals().isEmpty());
        RankDef trike = cfg.rank("TRIKE");
        assertEquals("triceratops", trike.group());
        assertEquals("rex", cfg.rank("rex").group());
        assertEquals("hours_played", trike.goals().get(0).objective().key());
        assertEquals("blocks_broken", trike.goals().get(1).objective().key());
        assertEquals("$500, 2x diamond", trike.rewardText());
        assertEquals(10, cfg.checkSeconds);
        assertEquals("dinos", cfg.track);
        assertEquals(EvolutionConfig.DEFAULT_COMMAND, cfg.command);
        assertTrue(cfg.assignStart);
        assertEquals(List.of("hours_played", "blocks_broken"), List.copyOf(cfg.stats()));
        assertEquals(Map.of("kill", List.of(Objective.parse("event:kill:ENDER_DRAGON"))), cfg.events());
    }

    @Test
    void climbsOneRankAtATimeAndNeverSkips() throws Exception {
        List<RankDef> ranks = config(YAML).ranks;
        Map<String, Double> v = new java.util.HashMap<>(Map.of("hours_played", 1.0, "blocks_broken", 500.0));
        ToDoubleFunction<Objective> value = o -> v.getOrDefault(o.type() == Objective.Type.STAT ? o.key() : o.toString(), 0d);
        assertEquals(0, EvolutionMath.reachable(ranks, 0, value));
        v.put("hours_played", 2.0);
        assertEquals(1, EvolutionMath.reachable(ranks, 0, value));
        // rex cumplido pero sin trike no se salta
        v.put("hours_played", 0.0);
        v.put("event:kill:ENDER_DRAGON", 1.0);
        assertEquals(0, EvolutionMath.reachable(ranks, 0, value));
        v.put("hours_played", 5.0);
        assertEquals(2, EvolutionMath.reachable(ranks, 0, value));
        assertEquals(2, EvolutionMath.reachable(ranks, 2, value));
        assertNull(EvolutionMath.next(ranks, 2));
        assertEquals("trike", EvolutionMath.next(ranks, 0).id());
    }

    @Test
    void progressIsTheMeanOfRequirementsCappedAtOne() throws Exception {
        RankDef trike = config(YAML).rank("trike");
        double[] values = EvolutionMath.values(trike, o -> o.key().equals("hours_played") ? 1 : 300);
        assertArrayEquals(new double[]{1, 300}, values);
        assertEquals(0.75, EvolutionMath.ratio(trike, values), 1e-9);
        assertEquals(0, EvolutionMath.values(trike, o -> -5)[0]);
    }

    @Test
    void stateRoundTripKeepsRewardedAndCounters() throws Exception {
        List<RankDef> ranks = config(YAML).ranks;
        EvolutionState fresh = EvolutionState.fromJson(null, ranks);
        assertTrue(fresh.fresh);
        assertEquals(0, fresh.rank);
        EvolutionState st = new EvolutionState(1, 2, false);
        st.add("event:kill:ENDER_DRAGON", 1);
        st.add("event:kill:ENDER_DRAGON", 2);
        JsonObject json = st.toJson(ranks);
        assertEquals("trike", json.get("rank").getAsString());
        assertEquals("rex", json.get("rewarded").getAsString());
        EvolutionState back = EvolutionState.fromJson(JsonParser.parseString(json.toString()), ranks);
        assertFalse(back.fresh);
        assertEquals(1, back.rank);
        assertEquals(2, back.rewarded);
        assertEquals(3, back.count("event:kill:ENDER_DRAGON"));
        // ids que ya no existen: rango inicial; rewarded nunca por debajo del rango
        EvolutionState gone = EvolutionState.fromJson(JsonParser.parseString("{\"rank\":\"rex\",\"rewarded\":\"old\"}"), ranks);
        assertEquals(2, gone.rank);
        assertEquals(2, gone.rewarded);
    }

    @Test
    void bundledDefaultsGoFromVelociraptorToSpinosaurus() throws Exception {
        for (String lang : new String[]{"es", "en"}) {
            String path = "defaults/" + lang + "/settings/evolution.yml";
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(in, path);
                YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
                EvolutionConfig cfg = new EvolutionConfig(y, null, true);
                assertEquals(0, cfg.warnings, lang);
                assertEquals("velociraptor", cfg.ranks.get(0).id(), lang);
                assertEquals("spinosaurus", cfg.ranks.get(cfg.ranks.size() - 1).id(), lang);
                assertEquals("dinosaurios", cfg.track, lang);
                assertTrue(cfg.stats().contains("blocks_broken"), lang);
            }
        }
    }
}
