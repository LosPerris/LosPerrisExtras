package me.gordi.losperrisextras.module.titles;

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

import static me.gordi.mineapi.api.MenuItems.bar;
import static me.gordi.mineapi.api.MenuItems.glow;
import static me.gordi.mineapi.api.MenuItems.item;
import static me.gordi.mineapi.api.MenuItems.material;

/** Títulos en la web ({@code /api/titles}, título del perfil y del bot de Discord) y en /lpa menu. */
final class TitlesHooks {

    private static final int HEAD = 4;

    private TitlesHooks() {
    }

    static void register(TitlesModule tm, LosPerrisExtras plugin) {
        var web = plugin.api().web();
        var i18n = plugin.i18n();

        // Catálogo de títulos; con ?name=, los del jugador y el activo
        web.read(tm, "titles", "titles", r -> {
            String name = r.param("name");
            if (name != null && !WebApi.validName(name)) return WebApi.Reply.error(400, "Invalid 'name' parameter");
            return WebApi.Reply.ok(tm.json(name, r.param("lang")));
        });
        // título activo junto al nombre (perfil web y embed del bot)
        plugin.api().playerTag(tm, (name, lang) -> {
            JsonObject t = tm.json(name, lang);
            return t.has("active_name") ? t.get("active_name").getAsString() : null;
        });

        plugin.api().menus().page(tm, new MenuApi.Page() {
            public String id() { return TitlesModule.MENU_PAGE; }
            public Material icon() { return Material.NAME_TAG; }
            public String button(Player viewer) { return i18n.tr(viewer, "gui.nav.titles"); }
            public String title(Player viewer, Player target) { return i18n.tr(viewer, "gui.titles.title", "player", target.getName()); }

            /** 36 por página. Si el que mira es el dueño: clic en uno obtenido = usarlo; en el activo = quitarlo. */
            public void render(MenuApi.Canvas c) {
                Player viewer = c.viewer();
                Player target = c.target();
                boolean own = viewer.equals(target);
                List<TitlesModule.View> views = tm.views(target);
                long owned = views.stream().filter(TitlesModule.View::owned).count();
                c.set(HEAD, item(Material.NAME_TAG, i18n.tr(viewer, "gui.titles.summary", "obtained", owned, "total", views.size()),
                        List.of(i18n.tr(viewer, own ? "gui.titles.hint" : "gui.titles.hint-other"))));
                int p = c.paginate(views.size());
                int per = c.perPage();
                int slot = 9;
                for (TitlesModule.View v : views.subList(p * per, Math.min(views.size(), (p + 1) * per))) {
                    List<String> lore = new ArrayList<>();
                    lore.add(Text.color("&7" + v.requirement()));
                    if (!v.owned() && v.def().kind() == TitleDef.Kind.STAT) lore.add(Text.color(bar(v.progress())));
                    lore.add(i18n.tr(viewer, v.active() ? "gui.titles.active" : v.owned() ? "gui.titles.owned" : "gui.titles.locked"));
                    ItemStack it = item(v.owned() ? material(v.def().icon(), Material.NAME_TAG) : Material.GRAY_DYE,
                            Text.color((v.active() ? "&a" : v.owned() ? "&e" : "&8") + Text.strip(Text.color(v.name()))), lore);
                    if (v.active()) glow(it);
                    if (v.owned() && own) {
                        String id = v.active() ? null : v.def().id();
                        c.button(slot, it, () -> {
                            tm.select(viewer, id);
                            c.reopen(p);
                        });
                    } else {
                        c.set(slot, it);
                    }
                    slot++;
                }
            }
        });
    }
}
