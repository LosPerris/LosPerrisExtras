package me.gordi.losperrisextras.module.calendar;

import org.bukkit.Bukkit;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** Ejecuta los comandos de consola de las entradas (registrando cada uno) y recupera estados tras un reinicio. */
final class CalendarRunner {

    private final Logger log;

    CalendarRunner(Logger log) {
        this.log = log;
    }

    /** @return false si algún comando no existe, fue rechazado o lanzó un error */
    boolean runCommands(CalendarEntry e, ZoneId zone) {
        Map<String, String> vars = e.vars(zone);
        boolean allOk = true;
        for (String cmd : e.commands()) {
            if (cmd == null || cmd.isBlank()) continue;
            String filled = CalendarAnnouncer.fill(cmd, vars);
            String line = filled.startsWith("/") ? filled.substring(1) : filled;
            boolean ok;
            try {
                ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
            } catch (Exception ex) {
                ok = false;
                log.warning("calendar: [" + e.id() + "] error ejecutando /" + line + ": " + ex);
            }
            log.info("calendar: [" + e.id() + "] /" + line + " → "
                    + (ok ? "ejecutado" : "FALLÓ (comando desconocido o rechazado)"));
            if (!ok) allOk = false;
        }
        return allOk;
    }

    /**
     * Recupera el estado programado tras un reinicio: por cada {@code sync-group}, ejecuta SOLO los comandos
     * (sin avisos) de la entrada cuyo horario pasó más recientemente. Así, si el servidor estuvo apagado durante
     * un cierre o una apertura, el estado de los portales no se queda con el último valor guardado.
     *
     * @return grupos sincronizados
     */
    int catchUp(List<CalendarEntry> entries, ZoneId zone) {
        ZonedDateTime now = ZonedDateTime.now(zone);
        Map<String, CalendarEntry> best = new LinkedHashMap<>();
        Map<String, ZonedDateTime> bestAt = new HashMap<>();
        for (CalendarEntry e : entries) {
            if (!e.enabled() || e.syncGroup().isEmpty() || e.commands().isEmpty()) continue;
            ZonedDateTime last = e.lastOccurrence(now, zone);
            if (last == null) continue;
            ZonedDateTime prev = bestAt.get(e.syncGroup());
            if (prev == null || last.isAfter(prev)) {
                bestAt.put(e.syncGroup(), last);
                best.put(e.syncGroup(), e);
            }
        }
        for (Map.Entry<String, CalendarEntry> g : best.entrySet()) {
            CalendarEntry e = g.getValue();
            log.info("calendar: sincronizando grupo '" + g.getKey() + "' → entrada [" + e.id() + "] (último horario: "
                    + bestAt.get(g.getKey()).toLocalDateTime().withSecond(0).withNano(0) + ")");
            runCommands(e, zone);
        }
        if (best.isEmpty()) log.info("calendar: ninguna entrada tiene sync-group; nada que sincronizar.");
        return best.size();
    }
}
