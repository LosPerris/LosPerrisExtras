package me.gordi.losperrisextras.module.seasons;

import com.google.gson.JsonObject;

/**
 * Terminó una temporada (hilo de trabajo). {@code result} es la entrada del salón de la fama:
 * {@code {number, name, start, end, ended_at, forced, winners{stat:[{name,uuid,value}]}}}.
 */
public record SeasonEndedEvent(JsonObject result) {
}
