package me.gordi.losperrisextras.module.alerts;

/**
 * Decide cuándo avisar de una condición: tiene que durar {@code sustainMs} seguidos y entre dos
 * avisos del mismo tipo pasa al menos {@code cooldownMs}. Avisa también cuando se normaliza.
 * Código puro (JUnit); no es thread-safe (cada tipo se evalúa en un solo hilo).
 */
public final class AlertGate {

    public enum Signal { NONE, FIRE, RESOLVED }

    private final long sustainMs;
    private final long cooldownMs;
    private long badSince = -1;
    private long lastFired = Long.MIN_VALUE / 2;
    private boolean active;

    public AlertGate(long sustainMs, long cooldownMs) {
        this.sustainMs = Math.max(0, sustainMs);
        this.cooldownMs = Math.max(0, cooldownMs);
    }

    public Signal update(boolean bad, long now) {
        if (!bad) {
            badSince = -1;
            if (active) {
                active = false;
                return Signal.RESOLVED;
            }
            return Signal.NONE;
        }
        if (badSince < 0) badSince = now;
        if (now - badSince < sustainMs) return Signal.NONE;
        if (now - lastFired < cooldownMs) return Signal.NONE;
        // primer aviso o recordatorio tras el cooldown si sigue mal
        active = true;
        lastFired = now;
        return Signal.FIRE;
    }

    public boolean active() {
        return active;
    }
}
