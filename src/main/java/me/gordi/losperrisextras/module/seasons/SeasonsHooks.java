package me.gordi.losperrisextras.module.seasons;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.api.MenuApi;
import me.gordi.mineapi.api.MenuItems;
import me.gordi.mineapi.api.WebApi;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.module.periods.PeriodMath;
import me.gordi.mineapi.module.stats.StatType;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static me.gordi.mineapi.api.MenuItems.item;

/** Temporadas en la web ({@code /api/seasons}, {@code /api/admin/season/end}) y en /lpa menu. */
final class SeasonsHooks {

    private SeasonsHooks() {
    }

    static void register(SeasonsModule sm, LosPerrisExtras plugin) {
        var web = plugin.api().web();
        var i18n = plugin.i18n();

        // Temporada actual (tops), salón de la fama y, con ?name=, los puntos y puestos del jugador
        web.read(sm, "seasons", "seasons", r -> {
            String name = r.param("name");
            UUID uuid = null;
            if (name != null && !name.isEmpty()
                    && (!WebApi.validName(name) || (uuid = plugin.data().resolve(name)) == null)) {
                return WebApi.Reply.error(404, "Player not found");
            }
            return WebApi.Reply.ok(sm.json(uuid, r.intParam("limit", 10, 1, 100)));
        });
        web.admin(sm, "POST", "season/end", r -> {
            boolean ok = sm.endSeason(true, null);
            r.log("season-end", Text.strip(Text.color(sm.name())), ok);
            if (!ok) return WebApi.Reply.error(409, "Season already ending");
            web.invalidate(null);
            return WebApi.Reply.of(202, "{\"ok\": true, \"message\": \"Season end scheduled\"}");
        });

        plugin.api().menus().page(sm, new MenuApi.Page() {
            public String id() { return "seasons"; }
            public Material icon() { return Material.TOTEM_OF_UNDYING; }
            public String button(Player viewer) { return i18n.tr(viewer, "gui.nav.seasons"); }
            public String title(Player viewer, Player target) { return i18n.tr(viewer, "gui.seasons.title", "player", target.getName()); }

            /** Temporada actual (puntos y puesto por estadística) y salón de la fama (últimas 7). */
            public void render(MenuApi.Canvas c) {
                Player viewer = c.viewer();
                UUID target = c.target().getUniqueId();
                c.set(9, item(Material.CLOCK, Text.color("&6" + sm.name()),
                        List.of(i18n.tr(viewer, "gui.seasons.ends", "time", sm.remaining(i18n.locale(viewer))))));
                double[] g = sm.gains(target);
                int[] r = sm.ranks(target);
                int col = 1;
                for (StatType t : sm.tracked()) {
                    if (col > 8) break;
                    List<String> lore = new ArrayList<>();
                    lore.add(i18n.tr(viewer, "gui.periods.points", "value", t.format(g[t.ordinal()])));
                    lore.add(i18n.tr(viewer, "gui.lore.rank", "rank", r[t.ordinal()] > 0 ? String.valueOf(r[t.ordinal()]) : "-"));
                    List<PeriodMath.Row> top = sm.top(t);
                    if (!top.isEmpty()) lore.add(i18n.tr(viewer, "gui.seasons.leader", "player", top.get(0).name(), "value", t.format(top.get(0).value())));
                    c.set(9 + col++, item(MenuItems.icon(t), i18n.tr(viewer, "gui.items." + t.key), lore));
                }
                JsonArray hall = sm.hall();
                c.set(27, item(Material.TOTEM_OF_UNDYING, i18n.tr(viewer, "gui.seasons.hall"),
                        hall.isEmpty() ? List.of(i18n.tr(viewer, "gui.seasons.hall-empty")) : List.of()));
                for (int i = 0; i < Math.min(7, hall.size()); i++) {
                    JsonObject e = hall.get(i).getAsJsonObject();
                    c.set(28 + i, item(Material.GOLD_BLOCK, Text.color("&e" + e.get("name").getAsString()), champions(viewer, e)));
                }
            }

            private List<String> champions(Player viewer, JsonObject season) {
                List<String> lore = new ArrayList<>();
                JsonObject winners = season.has("winners") && season.get("winners").isJsonObject() ? season.getAsJsonObject("winners") : new JsonObject();
                for (String key : winners.keySet()) {
                    StatType t = StatType.parse(key);
                    JsonArray w = winners.getAsJsonArray(key);
                    if (t == null || w.isEmpty()) continue;
                    JsonObject first = w.get(0).getAsJsonObject();
                    lore.add(i18n.tr(viewer, "gui.seasons.champion", "stat", i18n.tr(viewer, "gui.items." + t.key),
                            "player", first.get("name").getAsString(), "value", t.format(first.get("value").getAsDouble())));
                }
                if (lore.isEmpty()) lore.add(i18n.tr(viewer, "gui.seasons.no-winners"));
                return lore;
            }
        });
    }
}
