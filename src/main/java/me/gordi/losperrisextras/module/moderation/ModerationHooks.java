package me.gordi.losperrisextras.module.moderation;

import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.api.WebApi;

import static me.gordi.losperrisextras.WebBody.str;

/** Moderación desde el dashboard: {@code GET /api/admin/sanctions} y {@code POST /api/admin/moderation}. */
final class ModerationHooks {

    private ModerationHooks() {
    }

    static void register(ModerationModule mm, LosPerrisExtras plugin) {
        var web = plugin.api().web();

        web.admin(mm, "GET", "sanctions", r -> {
            String player = r.param("player");
            if (!WebApi.validName(player)) return WebApi.Reply.error(400, "Invalid 'player'");
            JsonObject o = mm.status(player);
            return o == null ? WebApi.Reply.error(404, "Player not found") : WebApi.Reply.ok(o);
        });

        // {"action":"kick|warn|mute|unmute|ban|unban","player":"..","reason":"..","duration":"1h"}
        web.admin(mm, "POST", "moderation", r -> {
            JsonObject b = r.body();
            String player = str(b, "player");
            String action = str(b, "action");
            String reason = str(b, "reason");
            String duration = str(b, "duration");
            if (!WebApi.validName(player)) return WebApi.Reply.error(400, "Invalid 'player'");
            if (reason != null && reason.length() > 200) return WebApi.Reply.error(400, "'reason' must be at most 200 characters");
            String by = "Web (" + r.ip() + ")";
            ModerationModule.Outcome res = r.onMainThread(() -> mm.apply(action, player, reason, duration, by));
            String desc = player + " " + action + (duration == null || duration.isEmpty() ? "" : " " + duration)
                    + (reason == null || reason.isEmpty() ? "" : ": " + reason);
            boolean ok = res.code() == 200;
            r.log("moderation", ok ? desc : desc + " -> " + res.error(), ok);
            if (!ok) return WebApi.Reply.error(res.code(), res.error());
            JsonObject out = new JsonObject();
            out.addProperty("ok", true);
            out.addProperty("player", res.player());
            out.add("sanction", res.sanction().toJson());
            return WebApi.Reply.ok(out);
        });
    }
}
