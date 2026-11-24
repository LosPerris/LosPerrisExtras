package me.gordi.losperrisextras;

import com.google.gson.JsonObject;

/** Lectura segura de cuerpos JSON de la API de administración. Safe JSON body access. */
public final class WebBody {

    private WebBody() {
    }

    /** Texto de {@code key} o null si falta o no es un valor simple. */
    public static String str(JsonObject body, String key) {
        return body.has(key) && body.get(key).isJsonPrimitive() ? body.get(key).getAsString() : null;
    }
}
