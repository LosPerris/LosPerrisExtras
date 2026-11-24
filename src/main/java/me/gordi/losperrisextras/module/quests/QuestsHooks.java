package me.gordi.losperrisextras.module.quests;

import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.api.MenuApi;
import me.gordi.mineapi.api.WebApi;
import me.gordi.mineapi.core.text.Text;
import me.gordi.mineapi.core.time.Durations;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static me.gordi.mineapi.api.MenuItems.bar;
import static me.gordi.mineapi.api.MenuItems.glow;
import static me.gordi.mineapi.api.MenuItems.item;
import static me.gordi.mineapi.api.MenuItems.material;

/** Misiones en la web ({@code /api/quests}, perfil) y en el menú /lpa menu. Web and menu integration. */
final class QuestsHooks {

    static final String PAGE = "quests";

    private QuestsHooks() {
    }

    static void register(QuestsModule qm, LosPerrisExtras plugin) {
        var web = plugin.api().web();
        var i18n = plugin.i18n();

        // Misiones activas; con ?name= incluye el progreso del jugador
        web.read(qm, "quests", null, r -> {
            String name = r.param("name");
            UUID uuid = null;
            if (name != null && (!WebApi.validName(name) || (uuid = plugin.data().resolve(name)) == null)) {
                return WebApi.Reply.error(404, "Player not found");
            }
            JsonObject out = qm.toApi(uuid, r.param("lang"));
            if (uuid != null) out.addProperty("name", plugin.data().realName(name));
            return WebApi.Reply.ok(out);
        });
        web.profile(qm, (name, uuid, lang, out) -> out.add("quests", qm.toApi(uuid, lang)));

        plugin.api().menus().page(qm, new MenuApi.Page() {
            public String id() { return PAGE; }
            public Material icon() { return Material.WRITABLE_BOOK; }
            public String button(Player viewer) { return i18n.tr(viewer, "gui.nav.quests"); }
            public String title(Player viewer, Player target) { return i18n.tr(viewer, "gui.quests.title", "player", target.getName()); }

            /** Una fila por tipo: cabecera con el reinicio y las misiones activas con su progreso. */
            public void render(MenuApi.Canvas c) {
                Player viewer = c.viewer();
                String lang = i18n.locale(viewer);
                int row = 1;
                for (QuestKind kind : QuestKind.values()) {
                    List<QuestsModule.View> views = qm.views(c.target().getUniqueId(), kind, lang);
                    if (views.isEmpty()) continue;
                    long left = Math.max(1000, qm.resetsAt(kind) - System.currentTimeMillis());
                    c.set(row * 9, item(kind == QuestKind.DAILY ? Material.SUNFLOWER : Material.CLOCK,
                            i18n.tr(viewer, "gui.quests." + kind.id), List.of(i18n.tr(viewer, "gui.quests.resets", "time", Durations.format(left)))));
                    int col = 1;
                    for (QuestsModule.View v : views) {
                        if (col > 8) break;
                        List<String> lore = new ArrayList<>();
                        if (v.parts().size() == 1) {
                            lore.add(Text.color("&7" + v.description()));
                            lore.add(i18n.tr(viewer, "gui.quests.progress", "progress", v.progressText(), "goal", v.goalText()));
                        } else {
                            // con descripción automática cada línea de objetivo ya la dice
                            if (v.customDescription()) lore.add(Text.color("&7" + v.description()));
                            for (QuestsModule.Part part : v.parts()) {
                                lore.add(i18n.tr(viewer, part.done() ? "gui.quests.objective-done" : "gui.quests.objective",
                                        "progress", part.progressText(), "goal", part.goalText(), "value", part.description()));
                            }
                            lore.add(i18n.tr(viewer, "gui.quests.overall", "value", String.valueOf(v.percent())));
                        }
                        lore.add(Text.color(bar(v.ratio())));
                        if (!v.rewards().isEmpty()) lore.add(i18n.tr(viewer, "gui.quests.reward", "reward", v.rewards()));
                        lore.add(i18n.tr(viewer, v.done() ? "gui.quests.done" : "gui.quests.pending"));
                        ItemStack it = item(material(v.def().icon(), Material.BOOK), Text.color((v.done() ? "&a" : "&e") + v.name()), lore);
                        if (v.done()) glow(it);
                        c.set(row * 9 + col++, it);
                    }
                    row += 2;
                }
            }
        });
    }
}
