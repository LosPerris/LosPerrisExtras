package me.gordi.losperrisextras.module.evolution;

import com.google.gson.JsonObject;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.api.MenuApi;
import me.gordi.mineapi.api.WebApi;
import me.gordi.mineapi.core.text.Text;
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

/** Evolución en la web ({@code /api/evolution}, perfil) y en el menú /lpa menu. Web and menu integration. */
final class EvolutionHooks {

    static final String PAGE = "evolution";

    private EvolutionHooks() {
    }

    static void register(EvolutionModule em, LosPerrisExtras plugin) {
        var web = plugin.api().web();
        var i18n = plugin.i18n();

        // Lista de rangos; con ?name= incluye la situación del jugador
        web.read(em, "evolution", null, r -> {
            String name = r.param("name");
            UUID uuid = null;
            if (name != null && (!WebApi.validName(name) || (uuid = plugin.data().resolve(name)) == null)) {
                return WebApi.Reply.error(404, "Player not found");
            }
            JsonObject out = em.toApi(uuid, r.param("lang"));
            if (uuid != null) out.addProperty("name", plugin.data().realName(name));
            return WebApi.Reply.ok(out);
        });
        web.profile(em, (name, uuid, lang, out) -> out.add("evolution", em.toApi(uuid, lang)));

        plugin.api().menus().page(em, new MenuApi.Page() {
            public String id() { return PAGE; }
            public Material icon() { return Material.BONE; }
            public String button(Player viewer) { return i18n.tr(viewer, "gui.nav.evolution"); }
            public String title(Player viewer, Player target) { return i18n.tr(viewer, "gui.evolution.title", "player", target.getName()); }

            /** Un ítem por rango: alcanzados en verde (el actual brilla), el siguiente con su progreso y el resto bloqueados. */
            public void render(MenuApi.Canvas c) {
                Player viewer = c.viewer();
                String lang = i18n.locale(viewer);
                String fallback = i18n.defaultLanguage();
                EvolutionModule.View v = em.view(c.target().getUniqueId(), lang);
                List<RankDef> ranks = em.ranks();
                int page = c.paginate(ranks.size());
                int from = page * c.perPage();
                for (int i = from; i < Math.min(ranks.size(), from + c.perPage()); i++) {
                    RankDef r = ranks.get(i);
                    boolean reached = r.position() <= v.rank().position();
                    boolean next = v.next() != null && r.position() == v.next().position();
                    List<String> lore = new ArrayList<>();
                    lore.add(i18n.tr(viewer, r.position() == v.rank().position() ? "gui.evolution.current"
                            : reached ? "gui.evolution.reached" : next ? "gui.evolution.next" : "gui.evolution.locked"));
                    if (r.position() == 0) {
                        lore.add(i18n.tr(viewer, "gui.evolution.start"));
                    } else if (!reached) {
                        for (EvolutionModule.Part part : next ? v.parts() : em.parts(r, null, lang)) {
                            lore.add(next ? i18n.tr(viewer, part.done() ? "gui.evolution.requirement-done" : "gui.evolution.requirement",
                                    "progress", part.valueText(), "goal", part.goalText(), "value", part.description())
                                    : i18n.tr(viewer, "gui.evolution.goal", "value", part.description()));
                        }
                        if (next) lore.add(Text.color(bar(v.ratio())));
                    }
                    if (!r.rewardText().isEmpty()) lore.add(i18n.tr(viewer, "gui.evolution.reward", "reward", r.rewardText()));
                    ItemStack it = item(reached || next ? material(r.icon(), Material.BONE) : Material.GRAY_DYE,
                            Text.color((reached ? "&a" : next ? "&e" : "&7") + r.name(lang, fallback)), lore);
                    if (r.position() == v.rank().position()) glow(it);
                    c.set(9 + i - from, it);
                }
            }
        });
    }
}
