package me.gordi.losperrisextras.module.events;

import com.google.gson.JsonObject;

/**
 * Terminó un evento temporal (hilo principal). {@code result} es la entrada del historial:
 * {@code {id, name, stat, start, end, cancelled, participants, top:[{name,uuid,value}]}}.
 */
public record EventEndedEvent(JsonObject result) {
}
