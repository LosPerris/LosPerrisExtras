package me.gordi.losperrisextras;

import me.gordi.mineapi.core.command.CatalogView;
import me.gordi.mineapi.core.command.HelpCatalog;
import me.gordi.mineapi.core.module.Perms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Catálogo del addon para /lpa help y /lpa modules (textos en lang). */
public final class ExtrasCatalog implements CatalogView {

    public static final String PLAYERS = "players";
    public static final String COMPETITION = "competition";
    public static final String STAFF = "staff";

    private static final Map<String, Mod> MODS = new LinkedHashMap<>();
    private static final List<HelpCatalog.Entry> HELP = new ArrayList<>();

    static {
        mod("titles", PLAYERS, List.of("title"), List.of(ExtrasPerms.TITLES_ADMIN, ExtrasPerms.TITLE_STAFF), null);
        mod("quests", PLAYERS, List.of("quests"), List.of(Perms.INSPECT), null);
        mod("evolution", PLAYERS, List.of("evolucion"), List.of(ExtrasPerms.EVOLUTION_ADMIN), null);
        mod("streaks", PLAYERS, List.of("streak"), List.of(), null);
        mod("playtime", PLAYERS, List.of("playtime"), List.of(), null);
        mod("seasons", COMPETITION, List.of("season"), List.of(ExtrasPerms.SEASONS_ADMIN), null);
        mod("events", COMPETITION, List.of("event"), List.of(ExtrasPerms.EVENTS_ADMIN), null);
        mod("holograms", COMPETITION, List.of("holo"), List.of(ExtrasPerms.HOLOGRAMS_ADMIN), "DecentHolograms / FancyHolograms");
        mod("moderation", STAFF, List.of("mod"), List.of(ExtrasPerms.MODERATION), null);
        mod("alerts", STAFF, List.of("alerts"), List.of(ExtrasPerms.ALERTS_NOTIFY), null);
        mod("portal", STAFF, List.of("portal"), List.of(ExtrasPerms.PORTAL_ADMIN), null);
        mod("calendar", STAFF, List.of("calendar"), List.of(ExtrasPerms.CALENDAR_ADMIN), null);
        mod("sandbox", STAFF, List.of("sandbox"), List.of(ExtrasPerms.SANDBOX_ADMIN), null);
        mod("usage-limits", STAFF, List.of("usagelimits"), List.of(ExtrasPerms.USAGE_LIMITS_ADMIN), null);
        mod("custom-commands", STAFF, List.of("customcommands"), List.of(ExtrasPerms.CUSTOM_COMMANDS_ADMIN), "usage-limits");

        help("quests", "quests", null, false, "/lpa quests");
        help("evolution", "evolution", null, false, "/lpa evolucion");
        help("title", "titles", null, false, "/lpa title ");
        help("streak", "streaks", null, false, "/lpa streak");
        help("playtime", "playtime", null, false, "/lpa playtime");
        help("season", "seasons", null, false, "/lpa season ");
        help("event", "events", null, false, "/lpa event");
        help("quests-other", "quests", Perms.INSPECT, true, "/lpa quests ");
        help("evolution-admin", "evolution", ExtrasPerms.EVOLUTION_ADMIN, true, "/lpa evolucion set ");
        help("title-admin", "titles", ExtrasPerms.TITLES_ADMIN, true, "/lpa title give ");
        help("season-admin", "seasons", ExtrasPerms.SEASONS_ADMIN, true, "/lpa season end");
        help("event-admin", "events", ExtrasPerms.EVENTS_ADMIN, true, "/lpa event start ");
        help("holo", "holograms", ExtrasPerms.HOLOGRAMS_ADMIN, true, "/lpa holo create ");
        help("mod", "moderation", ExtrasPerms.MODERATION, true, "/lpa mod ");
        help("alerts", "alerts", ExtrasPerms.ALERTS_NOTIFY, true, "/lpa alerts");
        help("portal", "portal", ExtrasPerms.PORTAL_ADMIN, true, "/lpa portal ");
        help("calendar", "calendar", ExtrasPerms.CALENDAR_ADMIN, true, "/lpa calendar ");
        help("sandbox", "sandbox", ExtrasPerms.SANDBOX_ADMIN, true, "/lpa sandbox ");
        help("usagelimits", "usage-limits", ExtrasPerms.USAGE_LIMITS_ADMIN, true, "/lpa usagelimits ");
        help("customcommands", "custom-commands", ExtrasPerms.CUSTOM_COMMANDS_ADMIN, true, "/lpa customcommands ");
    }

    public static final ExtrasCatalog INSTANCE = new ExtrasCatalog();

    private ExtrasCatalog() {
    }

    private static void mod(String id, String category, List<String> cmds, List<String> perms, String requires) {
        MODS.put(id, new Mod(id, category, "LosPerrisExtras/settings/" + id + ".yml", cmds, perms, requires));
    }

    private static void help(String key, String module, String perm, boolean admin, String suggest) {
        HELP.add(new HelpCatalog.Entry(key, module, perm, admin, suggest));
    }

    /** Ids en orden. */
    public static List<String> ids() {
        return List.copyOf(MODS.keySet());
    }

    @Override public List<String> categories() { return List.of(PLAYERS, COMPETITION, STAFF); }
    @Override public List<Mod> all() { return List.copyOf(MODS.values()); }
    @Override public Mod get(String id) { return id == null ? null : MODS.get(id.toLowerCase(Locale.ROOT)); }
    @Override public List<HelpCatalog.Entry> help() { return List.copyOf(HELP); }
    @Override public String guide() { return ExtrasLinks.DOCS; }
}
