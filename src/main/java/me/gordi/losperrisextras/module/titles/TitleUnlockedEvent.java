package me.gordi.losperrisextras.module.titles;

import java.util.UUID;

/** Un jugador consiguió un título (hilo principal o de trabajo si fue por temporada). */
public record TitleUnlockedEvent(UUID uuid, String name, TitleDef title) {
}
