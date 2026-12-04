package me.gordi.losperrisextras.module.sandbox;

import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachment;

/** Lo que había antes de entrar al sandbox (se restaura al salir). */
final class SandboxState {

    /** Inventario completo (hotbar, mochila, armadura y mano secundaria). */
    final ItemStack[] contents;
    final GameMode mode;
    final boolean allowFlight;
    final boolean flying;
    final boolean glowing;
    /** Permisos temporales del sandbox (solo mientras está conectado). */
    PermissionAttachment attachment;

    SandboxState(ItemStack[] contents, GameMode mode, boolean allowFlight, boolean flying, boolean glowing) {
        this.contents = contents;
        this.mode = mode;
        this.allowFlight = allowFlight;
        this.flying = flying;
        this.glowing = glowing;
    }
}
