package me.gordi.losperrisextras.module.streaks;

import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.event.PlayerDataReadyEvent;
import me.gordi.mineapi.core.event.PlayerResetEvent;
import me.gordi.mineapi.core.reward.Rewards;
import me.gordi.mineapi.core.time.Zones;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Rachas de conexión diaria: +1 por cada día seguido (zona horaria del servidor) con recompensas
 * por día y ciclo opcional. Se guarda en el JSON del jugador (login_streak, best_login_streak,
 * streak_last_day), así aparece en el perfil, la API y la exportación sin código extra.
 */
public final class StreaksModule extends ExtrasModule implements Listener {

    public static final String ID = "streaks";
    public static final String STREAK = "login_streak";
    public static final String BEST = "best_login_streak";
    public static final String LAST_DAY = "streak_last_day";

    private ZoneId zone;
    private final NavigableMap<Integer, List<String>> rewards = new TreeMap<>();
    private final NavigableMap<Integer, String> texts = new TreeMap<>();
    private int cycle;
    /** Último día contado de cada jugador conectado (evita leer el JSON cada minuto). */
    private final Map<UUID, LocalDate> counted = new HashMap<>();

    public StreaksModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        zone = Zones.of(settings().getString("timezone", ""));
        cycle = Math.max(0, config().getInt("cycle-days", 7));
        rewards.clear();
        texts.clear();
        ConfigurationSection sec = config().getConfigurationSection("rewards");
        boolean money = plugin.rewards().moneyAvailable();
        if (sec != null) {
            for (String k : sec.getKeys(false)) {
                try {
                    int day = Integer.parseInt(k.trim());
                    List<String> lines = sec.getStringList(k);
                    if (day > 0 && !lines.isEmpty()) {
                        // se valida (y avisa) una sola vez; el texto para el mensaje queda listo
                        texts.put(day, Rewards.describe(plugin.rewards().parseAll(lines, "settings/streaks.yml → rewards." + k), money));
                        rewards.put(day, List.copyOf(lines));
                    }
                } catch (NumberFormatException e) {
                    log().warning("settings/streaks.yml → rewards: '" + k + "' no es un número de día");
                }
            }
        }
        listen(this);
        subscribe(PlayerDataReadyEvent.class, e -> apply(e.player()));
        subscribe(PlayerResetEvent.class, e -> counted.remove(e.uuid()));
        command(SubCommand.of("streak").aliases("racha", "streaks")
                .executes(this::onCommand)
                .build());
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.data().isLoaded(p.getUniqueId())) apply(p);
        }
        // quien sigue conectado al cambiar de día también suma
        syncTimer("streaks", 20L * 60, 20L * 60, () -> {
            LocalDate today = LocalDate.now(zone);
            for (Player p : Bukkit.getOnlinePlayers()) {
                LocalDate d = counted.get(p.getUniqueId());
                if (d != null && !d.equals(today)) apply(p);
            }
        });
        placeholder("streak_", this::placeholder);
    }

    private void onCommand(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            i18n().send(s, "streaks.players-only");
            return;
        }
        int cur = streak(p.getUniqueId());
        Double bestD = plugin.data().read(p.getUniqueId(), json -> json == null ? 0d : PlayerDataService.num(json, BEST));
        int best = bestD == null ? 0 : bestD.intValue();
        int next = StreakMath.nextRewardDay(cur, rewards, cycle);
        i18n().send(p, "streaks.status",
                "value", String.valueOf(cur),
                "best", String.valueOf(best),
                "next", next < 0 ? "-" : String.valueOf(next));
    }

    @Override
    protected void onDisable() {
        counted.clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        counted.remove(e.getPlayer().getUniqueId());
    }

    private void apply(Player p) {
        LocalDate today = LocalDate.now(zone);
        int[] result = {0, 0}; // racha, 1 si cambió
        plugin.data().mutate(p, json -> {
            LocalDate last = null;
            try {
                if (json.has(LAST_DAY)) last = LocalDate.parse(json.get(LAST_DAY).getAsString());
            } catch (Exception ignored) {
            }
            int cur = (int) PlayerDataService.num(json, STREAK);
            int next = StreakMath.next(last, today, cur);
            result[0] = next;
            if (last != null && last.equals(today) && cur > 0) return;
            result[1] = 1;
            json.addProperty(STREAK, next);
            json.addProperty(LAST_DAY, today.toString());
            if (next > PlayerDataService.num(json, BEST)) json.addProperty(BEST, next);
        });
        counted.put(p.getUniqueId(), today);
        if (result[1] == 0) return;
        int streak = result[0];
        List<String> lines = StreakMath.rewardFor(streak, rewards, cycle);
        // un poco después de entrar, para que el mensaje no se pierda entre los del servidor
        scheduler().later(40L, () -> {
            if (!p.isOnline()) return;
            if (lines == null) {
                i18n().send(p, "streaks.day", "value", streak);
                return;
            }
            plugin.rewards().giveLines(p, p.getName(), lines, "settings/streaks.yml → rewards." + streak);
            String text = StreakMath.rewardFor(streak, texts, cycle);
            i18n().send(p, "streaks.reward", "value", streak, "reward", text == null || text.isEmpty() ? "-" : text);
        });
    }

    public int streak(UUID uuid) {
        Double d = plugin.data().read(uuid, json -> json == null ? 0d : PlayerDataService.num(json, STREAK));
        return d == null ? 0 : d.intValue();
    }

    private String placeholder(OfflinePlayer p, String token) {
        return switch (token) {
            case "streak_current" -> String.valueOf(streak(p.getUniqueId()));
            case "streak_best" -> {
                Double d = plugin.data().read(p.getUniqueId(), json -> json == null ? 0d : PlayerDataService.num(json, BEST));
                yield String.valueOf(d == null ? 0 : d.intValue());
            }
            case "streak_next_reward" -> {
                int n = StreakMath.nextRewardDay(streak(p.getUniqueId()), rewards, cycle);
                yield n < 0 ? "-" : String.valueOf(n);
            }
            default -> null;
        };
    }
}
