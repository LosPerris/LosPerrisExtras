package me.gordi.losperrisextras.module.sandbox;

import me.gordi.losperrisextras.ExtrasPerms;
import me.gordi.losperrisextras.LosPerrisExtras;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.PermissionAttachment;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Entrar y salir del sandbox. Al entrar el inventario real se guarda (memoria + copia en disco) y el jugador
 * queda en creativo con un inventario vacío; al salir se restaura tal cual, con los datos de mods intactos.
 */
final class SandboxManager {

    private static final int INVENTORY_SIZE = 41;

    private final LosPerrisExtras plugin;
    private final SandboxSettings settings;
    private final SandboxStore store;
    private final Logger log;
    private final Map<UUID, SandboxState> active = new ConcurrentHashMap<>();
    /** Cambios de modo de juego hechos por nosotros (para que el guardia no los confunda con los de otros). */
    private final java.util.Set<UUID> selfChange = ConcurrentHashMap.newKeySet();

    SandboxManager(LosPerrisExtras plugin, SandboxSettings settings, SandboxStore store) {
        this.plugin = plugin;
        this.settings = settings;
        this.store = store;
        this.log = plugin.getLogger();
    }

    boolean isActive(UUID id) {
        return active.containsKey(id);
    }

    boolean isActive(Player p) {
        return active.containsKey(p.getUniqueId());
    }

    boolean isSelfChange(Player p) {
        return selfChange.contains(p.getUniqueId());
    }

    Collection<UUID> activeIds() {
        return List.copyOf(active.keySet());
    }

    int size() {
        return active.size();
    }

    /** ¿Hay algún moderador (permiso de administrador del sandbox) conectado y fuera del sandbox? */
    boolean moderatorOnline() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isActive(p) && p.hasPermission(ExtrasPerms.SANDBOX_ADMIN)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ entrar

    /** Resultado de {@link #enter}. */
    enum Result { OK, ALREADY, BACKUP_FAILED, WORLD }

    Result enter(Player p) {
        if (isActive(p)) return Result.ALREADY;
        if (!worldAllowed(p.getWorld().getName())) return Result.WORLD;
        PlayerInventory inv = p.getInventory();
        SandboxState st = new SandboxState(inv.getContents(), p.getGameMode(), p.getAllowFlight(), p.isFlying(), p.isGlowing());
        if (!store.save(p.getUniqueId(), st)) return Result.BACKUP_FAILED;
        active.put(p.getUniqueId(), st);
        apply(p, st, true);
        log.info("sandbox: " + p.getName() + " ENTRA al sandbox (inventario guardado: " + count(st.contents) + " objetos).");
        runCommands(settings.onEnter, p);
        plugin.i18n().send(p, "sandbox.entered");
        return Result.OK;
    }

    /** Pone el estado de sandbox (creativo, inventario vacío, brillo, permisos). */
    private void apply(Player p, SandboxState st, boolean clearInventory) {
        if (clearInventory) p.getInventory().setContents(new ItemStack[INVENTORY_SIZE]);
        setMode(p, GameMode.CREATIVE);
        if (settings.glow) p.setGlowing(true);
        grant(p, st);
    }

    private void grant(Player p, SandboxState st) {
        if (settings.grant.isEmpty() && settings.deny.isEmpty()) return;
        PermissionAttachment at = p.addAttachment(plugin);
        for (String perm : settings.grant) at.setPermission(perm, true);
        for (String perm : settings.deny) at.setPermission(perm, false);
        st.attachment = at;
        p.recalculatePermissions();
    }

    // ------------------------------------------------------------------ salir

    /** @return false si no estaba en sandbox */
    boolean exit(Player p, boolean notify) {
        SandboxState st = active.remove(p.getUniqueId());
        if (st == null) return false;
        restore(p, st);
        store.delete(p.getUniqueId());
        log.info("sandbox: " + p.getName() + " SALE del sandbox (inventario restaurado).");
        runCommands(settings.onExit, p);
        if (notify) plugin.i18n().send(p, "sandbox.left");
        return true;
    }

    private void restore(Player p, SandboxState st) {
        if (st.attachment != null) {
            try {
                p.removeAttachment(st.attachment);
            } catch (IllegalArgumentException ignored) {
                // ya se había quitado
            }
            st.attachment = null;
            p.recalculatePermissions();
        }
        p.closeInventory();
        p.getInventory().setContents(st.contents);
        p.setFlying(false);
        setMode(p, st.mode);
        p.setAllowFlight(st.allowFlight);
        if (st.allowFlight && st.flying) p.setFlying(true);
        if (settings.glow) p.setGlowing(st.glowing);
        p.updateInventory();
    }

    private void setMode(Player p, GameMode mode) {
        selfChange.add(p.getUniqueId());
        try {
            p.setGameMode(mode);
        } finally {
            selfChange.remove(p.getUniqueId());
        }
    }

    /** Saca a todos del sandbox (moderadores ausentes, apagado, recarga). */
    int exitAll(boolean notify) {
        int n = 0;
        for (UUID id : activeIds()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && exit(p, notify)) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ conexión

    /** Al entrar al servidor: recupera un sandbox que quedó a medias (caída, reinicio con end-on-quit desactivado). */
    void onJoin(Player p) {
        UUID id = p.getUniqueId();
        SandboxState st = active.get(id);
        if (st == null) {
            if (!store.has(id)) return;
            st = store.load(id);
            if (st == null) return; // copia ilegible: se conserva el archivo para recuperarlo a mano
            active.put(id, st);
            log.warning("sandbox: " + p.getName() + " tenía un sandbox sin cerrar; se recupera.");
        }
        if (settings.requireModerator && !moderatorOnline()) {
            exit(p, false);
            plugin.i18n().send(p, "sandbox.recovered");
            return;
        }
        apply(p, st, false);
    }

    /** Al salir del servidor: se restaura antes de que el servidor guarde los datos del jugador. */
    void onQuit(Player p) {
        SandboxState st = active.get(p.getUniqueId());
        if (st == null) return;
        if (settings.endOnQuit) {
            exit(p, false);
        } else if (st.attachment != null) {
            st.attachment = null; // el servidor descarta los permisos al desconectar; se vuelven a dar al entrar
        }
    }

    /** Al apagar el módulo: lo que siga en sandbox vuelve a su inventario (o queda en disco si está desactivado). */
    void shutdown() {
        if (settings.restoreOnDisable) exitAll(true);
        active.clear();
    }

    // ------------------------------------------------------------------ utilidades

    boolean worldAllowed(String world) {
        return settings.allowedWorlds.isEmpty() || settings.allowedWorlds.contains(world);
    }

    private void runCommands(List<String> commands, Player p) {
        for (String cmd : commands) {
            if (cmd == null || cmd.isBlank()) continue;
            String line = cmd.replace("{player}", p.getName()).replace("{uuid}", p.getUniqueId().toString());
            if (line.startsWith("/")) line = line.substring(1);
            boolean ok;
            try {
                ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
            } catch (Exception e) {
                ok = false;
                log.warning("sandbox: error ejecutando /" + line + ": " + e);
            }
            log.info("sandbox: /" + line + " → " + (ok ? "ejecutado" : "FALLÓ"));
        }
    }

    private static int count(ItemStack[] items) {
        int n = 0;
        for (ItemStack i : items) if (i != null && !i.getType().isAir()) n++;
        return n;
    }
}
