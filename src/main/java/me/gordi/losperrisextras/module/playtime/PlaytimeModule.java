package me.gordi.losperrisextras.module.playtime;

import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.losperrisextras.ExtrasModule;
import me.gordi.mineapi.core.command.SubCommand;
import me.gordi.mineapi.core.data.PlayerDataService;
import me.gordi.mineapi.core.reward.Rewards;
import me.gordi.mineapi.core.time.Durations;
import me.gordi.mineapi.module.afk.AfkModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Recompensas cada X horas de juego ACTIVO (sin contar el tiempo AFK si el módulo afk está
 * activo). Contador en segundos en el JSON del jugador: {@code active_playtime}.
 */
public final class PlaytimeModule extends ExtrasModule {

    public static final String ID = "playtime";
    public static final String KEY = "active_playtime";
    private static final int STEP_SECONDS = 60;

    private long intervalSeconds;
    private List<String> rewards;
    private String rewardText;
    private boolean excludeAfk;

    public PlaytimeModule(LosPerrisExtras plugin) {
        super(plugin, ID);
    }

    @Override
    protected void onEnable() {
        double hours = config().getDouble("every-hours", 1);
        intervalSeconds = Math.max(60, Math.round(hours * 3600));
        excludeAfk = config().getBoolean("exclude-afk", true);
        rewards = List.copyOf(config().getStringList("rewards"));
        rewardText = Rewards.describe(plugin.rewards().parseAll(rewards, "settings/playtime.yml → rewards"), plugin.rewards().moneyAvailable());
        syncTimer("playtime", 20L * STEP_SECONDS, 20L * STEP_SECONDS, this::tick);
        command(SubCommand.of("playtime").aliases("tiempo", "tiempoactivo")
                .executes(this::onCommand)
                .build());
        placeholder("playtime_", this::placeholder);
    }

    private void onCommand(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            i18n().send(s, "playtime.players-only");
            return;
        }
        long sec = seconds(p.getUniqueId());
        String next = Durations.format(Math.max(1000L, PlaytimeMath.untilNext(sec, intervalSeconds) * 1000L));
        i18n().send(p, "playtime.status", "value", hours(sec), "next", next);
    }

    private void tick() {
        AfkModule afk = excludeAfk ? plugin.core().modules().get(AfkModule.class) : null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!plugin.data().isLoaded(p.getUniqueId())) continue;
            if (afk != null && afk.isAfk(p)) continue;
            long[] v = new long[2];
            plugin.data().mutate(p, json -> {
                v[0] = (long) PlayerDataService.num(json, KEY);
                v[1] = v[0] + STEP_SECONDS;
                json.addProperty(KEY, v[1]);
            });
            long times = PlaytimeMath.crossed(v[0], v[1], intervalSeconds);
            if (times > 0 && !rewards.isEmpty()) {
                for (long i = 0; i < times; i++) plugin.rewards().giveLines(p, p.getName(), rewards, "settings/playtime.yml → rewards");
                i18n().send(p, "playtime.reward", "value", hours(v[1]), "reward", rewardText.isEmpty() ? "-" : rewardText);
            }
        }
    }

    private static String hours(long seconds) {
        return String.format(Locale.US, "%.1f", seconds / 3600.0);
    }

    public long seconds(UUID uuid) {
        Double d = plugin.data().read(uuid, json -> json == null ? 0d : PlayerDataService.num(json, KEY));
        return d == null ? 0 : d.longValue();
    }

    private String placeholder(OfflinePlayer p, String token) {
        return switch (token) {
            case "playtime_active" -> hours(seconds(p.getUniqueId()));
            case "playtime_next" -> Durations.format(Math.max(1000L, PlaytimeMath.untilNext(seconds(p.getUniqueId()), intervalSeconds) * 1000L));
            default -> null;
        };
    }
}
