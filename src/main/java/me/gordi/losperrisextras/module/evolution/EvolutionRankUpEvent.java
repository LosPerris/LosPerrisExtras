package me.gordi.losperrisextras.module.evolution;

import java.util.UUID;

/** Un jugador subió de rango (bus del núcleo, hilo principal). {@code rewarded}: false si ese rango ya se premió antes. */
public record EvolutionRankUpEvent(UUID uuid, String name, RankDef from, RankDef to, boolean rewarded) {
}
