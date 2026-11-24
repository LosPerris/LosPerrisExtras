package me.gordi.losperrisextras.module.events;

import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.api.WebApi;

import static me.gordi.losperrisextras.WebBody.str;

/** Eventos en la web ({@code /api/events}, iniciar/terminar) y en el scoreboard (modo evento). */
final class EventsHooks {

    private EventsHooks() {
    }

    static void register(EventsModule em, LosPerrisExtras plugin) {
        var web = plugin.api().web();
        plugin.api().eventMode(em, em::isRunning);

        // Evento en curso (tabla en vivo), presets e historial; con ?name=, puesto del jugador
        web.read(em, "events", "events", r -> {
            String name = r.param("name");
            if (name != null && !WebApi.validName(name)) return WebApi.Reply.error(400, "Invalid 'name' parameter");
            return WebApi.Reply.ok(em.json(name, r.intParam("limit", 10, 1, 100), r.param("lang")));
        });

        // {"what":"preset|stat","duration":"1h","name":"..."}
        web.admin(em, "POST", "event/start", r -> {
            JsonObject b = r.body();
            String what = str(b, "what");
            String duration = str(b, "duration");
            String name = str(b, "name");
            if (what == null || what.isBlank() || what.length() > 32) {
                return WebApi.Reply.error(400, "'what' must be a preset id or a stat type");
            }
            if (name != null) {
                name = name.replace('\n', ' ').replace('\r', ' ').trim();
                if (name.length() > 48) return WebApi.Reply.error(400, "'name' must be at most 48 characters");
            }
            String finalName = name;
            EventsModule.StartResult res = r.onMainThread(() -> em.start(what, duration, finalName, "web:" + r.ip()));
            r.log("event-start", what + (duration == null ? "" : " " + duration), res == EventsModule.StartResult.OK);
            return switch (res) {
                case OK -> WebApi.Reply.ok("{\"ok\": true}");
                case RUNNING -> WebApi.Reply.error(409, "An event is already running");
                case BAD_STAT -> WebApi.Reply.error(400, "Unknown preset or stat '" + what + "'");
                case BAD_DURATION -> WebApi.Reply.error(400, "Invalid 'duration' (e.g. 30m, 2h; up to events.max-duration)");
            };
        });

        // {"cancel":false}: cancel = sin premios ni ganadores
        web.admin(em, "POST", "event/stop", r -> {
            JsonObject b = r.body();
            boolean cancel = b.has("cancel") && b.get("cancel").isJsonPrimitive() && b.get("cancel").getAsBoolean();
            boolean ok = r.onMainThread(() -> em.stop(cancel));
            r.log(cancel ? "event-cancel" : "event-stop", "", ok);
            return ok ? WebApi.Reply.ok("{\"ok\": true}") : WebApi.Reply.error(409, "No event running");
        });
    }
}
