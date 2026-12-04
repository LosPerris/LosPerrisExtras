package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.command.SubCommand;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Sandbox: los jugadores que un administrador activa reciben creativo y un inventario vacío, con permisos limitados;
 * al terminar recuperan su inventario real. Cubre los inventarios de mods (mochilas, baúles…) con una política de
 * «denegar por defecto» sobre el tipo de inventario y el espacio de nombres de objetos, bloques y entidades.
 * <p>
 * Piezas: {@link SandboxSettings}, {@link SandboxPolicy} (qué se permite), {@link SandboxManager} (entrar/salir),
 * {@link SandboxStore} (copia en disco), {@link InventoryGuard} y {@link ActionGuard} (restricciones) y
 * {@link SandboxCommands}.
 */
public final class SandboxModule extends ExtrasModule {

    public static final String ID = "sandbox";
    private static final long MODERATOR_CHECK_TICKS = 100L;

    private final SandboxContext ctx;
    private final SandboxCommands commands;

    public SandboxModule(LosPerrisExtras plugin) {
        super(plugin, ID);
        this.ctx = new SandboxContext(plugin);
        this.commands = new SandboxCommands(ctx, this::reloadFromFile);
    }

    @Override
    protected void onEnable() {
        ctx.settings.load(config());
        listen(new InventoryGuard(ctx));
        listen(new ActionGuard(ctx));
        command(SubCommand.of("sandbox")
                .permission(ExtrasPerms.SANDBOX_ADMIN)
                .executes(commands::execute)
                .completes(commands::complete)
                .build());
        syncTimer("moderators", MODERATOR_CHECK_TICKS, MODERATOR_CHECK_TICKS, this::checkModerators);
        SandboxSettings s = ctx.settings;
        log().info("sandbox: contenedores " + (s.containers ? "bloqueados salvo " + s.allowedInventories : "sin restricción")
                + ", objetos de mods " + (s.moddedItems ? "bloqueados" : "permitidos")
                + (s.allowedMods.isEmpty() ? "" : " salvo " + s.allowedMods)
                + ", moderador requerido " + (s.requireModerator ? "sí" : "no")
                + (s.probe ? ", PROBE activo" : "") + ".");
    }

    @Override
    protected void onDisable() {
        ctx.manager.shutdown();
    }

    /** Sin moderadores conectados, el sandbox termina (si así se configuró). */
    private void checkModerators() {
        if (!ctx.settings.requireModerator || ctx.manager.size() == 0 || ctx.manager.moderatorOnline()) return;
        var ids = ctx.manager.activeIds();
        ctx.manager.exitAll(false);
        log().info("sandbox: sin moderadores conectados, " + ids.size() + " jugador(es) salen del sandbox.");
        for (var id : ids) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) i18n().send(p, "sandbox.no-moderator-ended");
        }
    }

    /** {@code /lpa sandbox reload}: vuelve a leer settings/sandbox.yml sin sacar a nadie del sandbox. */
    private void reloadFromFile() {
        plugin.configs().forget(ID);
        ctx.settings.load(config());
    }
}
