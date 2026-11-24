package me.gordi.losperrisextras.module.quests;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;

/**
 * Listeners de objetivos "event:" (misiones y evolución). Solo se registran si el módulo tiene alguno, y cada uno
 * sale con una consulta O(1) si nadie cuenta ese evento. Listeners for "event:" objectives.
 */
public final class QuestEvents implements Listener {

    /** Quien cuenta los eventos (hilo principal). Who counts the events. */
    public interface Sink {
        /** true si algún objetivo activo usa este evento (consulta O(1)). */
        boolean listens(String event);

        /** Suma {@code amount} a los objetivos que encajan con {@code event} y {@code what}. */
        void count(Player p, String event, String what, int amount);

        /** Ejecuta en el hilo principal (el chat llega en otro hilo). */
        void scheduleSync(Runnable task);
    }

    private final Sink sink;

    public QuestEvents(Sink sink) {
        this.sink = sink;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (sink.listens("break")) sink.count(e.getPlayer(), "break", e.getBlock().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (sink.listens("place")) sink.count(e.getPlayer(), "place", e.getBlockPlaced().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(EntityDeathEvent e) {
        if (!sink.listens("kill")) return;
        Player killer = e.getEntity().getKiller();
        if (killer != null && killer != e.getEntity()) sink.count(killer, "kill", e.getEntityType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        if (!sink.listens("craft") || !(e.getWhoClicked() instanceof Player p)) return;
        // shift-click cuenta una receta (el resultado de una vez): evita recalcular el inventario
        sink.count(p, "craft", e.getRecipe().getResult().getType().name(), Math.max(1, e.getRecipe().getResult().getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        if (sink.listens("consume")) sink.count(e.getPlayer(), "consume", e.getItem().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (sink.listens("fish") && e.getState() == PlayerFishEvent.State.CAUGHT_FISH) sink.count(e.getPlayer(), "fish", null, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent e) {
        if (sink.listens("enchant")) sink.count(e.getEnchanter(), "enchant", null, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    @SuppressWarnings("deprecation")
    public void onChat(AsyncPlayerChatEvent e) {
        if (!sink.listens("chat")) return;
        Player p = e.getPlayer();
        sink.scheduleSync(() -> {
            if (p.isOnline()) sink.count(p, "chat", null, 1);
        });
    }
}
