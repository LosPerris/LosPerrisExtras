package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Portales autorizados con destinos fijos y control de acceso por dimensión.
 * <p>
 * Los jugadores pueden poner obsidiana, pero no encender ni usar portales no registrados. Cada dimensión es una
 * {@link Gate} con su apertura ({@code enabled}) y su ticket ({@code bypass}); el cierre manda sobre el ticket.
 * <p>
 * Piezas: {@link PortalSettings} (ajustes), {@link PortalRegistry} (portales), {@link PortalGates} (puertas),
 * {@link PortalTravel} (viajes), {@link PortalProtection} (crear/romper) y {@link PortalCommands} (comandos).
 */
public final class PortalModule extends ExtrasModule {

    public static final String ID = "portal";

    private final PortalContext ctx;
    private final PortalTravel travel;
    private final PortalCommands commands;

    public PortalModule(LosPerrisExtras plugin) {
        super(plugin, ID);
        this.ctx = new PortalContext(plugin, ID);
        this.travel = new PortalTravel(ctx);
        this.commands = new PortalCommands(ctx, this::reloadFromFile);
    }

    @Override
    protected void onEnable() {
        reloadSettings();
        listen(travel);
        listen(new PortalProtection(ctx));
        command(SubCommand.of("portal")
                .permission(ExtrasPerms.PORTAL_ADMIN)
                .executes(commands::execute)
                .completes(commands::complete)
                .build());
    }

    @Override
    protected void onDisable() {
        ctx.registry.clear();
        travel.clear();
    }

    /** {@code /lpa portal reload}: descarta la copia en memoria y vuelve a leer settings/portal.yml. */
    private void reloadFromFile() {
        plugin.configs().forget(ID);
        reloadSettings();
    }

    private void reloadSettings() {
        FileConfiguration c = config();
        ctx.settings.load(c);
        ctx.gates.load(c);
        ctx.registry.load(c, ctx.settings.defaultRadius, log());
        PortalSettings s = ctx.settings;
        log().info("Portales: " + ctx.registry.size() + " registrados"
                + (s.blockCreation ? ", bloqueo de creación" : "")
                + (s.blockAutoGen ? ", sin auto-generación" : "")
                + (s.protectOfficial ? ", protección ON" : "")
                + ", bypass general " + (s.bypassEnabled ? "ON" : "OFF") + ".");
        for (Gate g : ctx.gates.all()) {
            log().info("portal: " + g.arg + " " + (g.enabled ? "ABIERTO" : "CERRADO")
                    + ", ticket " + (g.ticket ? "REQUERIDO (" + g.perm + ")" : "no requerido") + ".");
        }
    }
}
