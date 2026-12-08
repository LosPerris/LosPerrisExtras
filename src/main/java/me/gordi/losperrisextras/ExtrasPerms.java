package me.gordi.losperrisextras;

/** Permisos de LosPerrisExtras (los mismos nombres que tenían en el núcleo). Addon permissions. */
public final class ExtrasPerms {

    /** Padre de todos los de este addon; se añade como hijo de losperris.admin al arrancar. */
    public static final String ADMIN = "losperris.extras.admin";
    public static final String SEASONS_ADMIN = "losperris.seasons.admin";
    public static final String EVENTS_ADMIN = "losperris.events.admin";
    public static final String TITLES_ADMIN = "losperris.titles.admin";
    public static final String TITLE_STAFF = "losperris.title.staff";
    public static final String EVOLUTION_ADMIN = "losperris.evolution.admin";
    public static final String HOLOGRAMS_ADMIN = "losperris.holograms.admin";
    public static final String MODERATION = "losperris.moderation";
    public static final String ALERTS_NOTIFY = "losperris.alerts.notify";
    public static final String PORTAL_ADMIN = "losperris.portal.admin";
    public static final String PORTAL_BYPASS = "losperris.extras.portal.bypass";
    public static final String CALENDAR_ADMIN = "losperris.calendar.admin";

    public static final String SANDBOX_ADMIN = "losperris.sandbox.admin";
    /** Saltan restricciones concretas del sandbox (todos en false por defecto). */
    public static final String SANDBOX_CONTAINERS = "losperris.sandbox.containers";
    public static final String SANDBOX_DROPITEMS = "losperris.sandbox.dropitems";
    public static final String SANDBOX_SPAWNEGGS = "losperris.sandbox.spawneggs";
    public static final String SANDBOX_MODS = "losperris.sandbox.mods";
    public static final String USAGE_LIMITS_ADMIN = "losperris.usagelimits.admin";
    public static final String USAGE_LIMITS_BYPASS = "losperris.usagelimits.bypass";
    public static final String CUSTOM_COMMANDS_ADMIN = "losperris.customcommands.admin";

    private ExtrasPerms() {
    }
}
