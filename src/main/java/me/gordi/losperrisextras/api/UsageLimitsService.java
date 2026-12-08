package me.gordi.losperrisextras.api;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * API pública del módulo {@code usage-limits}: cuotas y cooldowns reutilizables.
 * Se obtiene con {@code Bukkit.getServicesManager().load(UsageLimitsService.class)} o desde el addon.
 */
public interface UsageLimitsService {

    /** Motivo por el que una acción no está disponible. */
    enum Deny {
        /** Disponible (o bypass). */
        NONE,
        /** No hay límite configurado con ese id. */
        UNKNOWN,
        /** Se alcanzó el máximo de usos del período. */
        LIMIT,
        /** Aún no ha pasado el cooldown. */
        COOLDOWN
    }

    /** Estado actual de una acción para un jugador. */
    record Snapshot(
            String actionId,
            int used,
            int limit,
            long cooldownLeftMs,
            String periodKey,
            long nextResetEpochMs
    ) {
    }

    /** true si existe un límite habilitado con ese id. */
    boolean known(String actionId);

    /** Comprueba sin consumir. */
    Deny check(Player player, String actionId);

    /** Igual que {@link #check} pero con UUID (bypass/overrides vía OfflinePlayer si está cacheado). */
    Deny check(UUID uuid, String actionId);

    /** Si está disponible, consume un uso y arranca cooldown. false si no. */
    boolean tryConsume(Player player, String actionId);

    /** Fuerza el consumo (p. ej. tras confirmar éxito). false si UNKNOWN. */
    boolean consume(Player player, String actionId);

    /** Devuelve un uso del período actual (si hubo uno). */
    boolean refund(Player player, String actionId);

    void reset(UUID uuid, String actionId);

    void resetAll(UUID uuid);

    Snapshot snapshot(Player player, String actionId);

    Snapshot snapshot(UUID uuid, String actionId);
}
