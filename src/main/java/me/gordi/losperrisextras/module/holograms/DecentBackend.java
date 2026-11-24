package me.gordi.losperrisextras.module.holograms;

import org.bukkit.Location;

import java.lang.reflect.Method;
import java.util.List;

/** DecentHolograms por reflexión (DHAPI): sin dependencia en compilación. */
final class DecentBackend implements HologramBackend {

    private final Method create, get, setLines, move, remove;

    DecentBackend() throws ReflectiveOperationException {
        Class<?> api = Class.forName("eu.decentsoftware.holograms.api.DHAPI");
        Class<?> holo = Class.forName("eu.decentsoftware.holograms.api.holograms.Hologram");
        create = api.getMethod("createHologram", String.class, Location.class, boolean.class, List.class);
        get = api.getMethod("getHologram", String.class);
        setLines = api.getMethod("setHologramLines", holo, List.class);
        move = api.getMethod("moveHologram", String.class, Location.class);
        remove = api.getMethod("removeHologram", String.class);
    }

    @Override
    public String name() {
        return "DecentHolograms";
    }

    @Override
    public void create(String name, Location location, List<String> lines) {
        remove(name); // por si quedó uno de una recarga anterior
        invoke(create, name, location, false, lines);
    }

    @Override
    public void update(String name, List<String> lines) {
        Object h = invoke(get, name);
        if (h != null) invoke(setLines, h, lines);
    }

    @Override
    public void move(String name, Location location) {
        if (invoke(get, name) != null) invoke(move, name, location);
    }

    @Override
    public void remove(String name) {
        if (invoke(get, name) != null) invoke(remove, name);
    }

    private static Object invoke(Method m, Object... args) {
        try {
            return m.invoke(null, args);
        } catch (ReflectiveOperationException e) {
            Throwable c = e.getCause() == null ? e : e.getCause();
            throw new IllegalStateException("DecentHolograms: " + c.getMessage(), c);
        }
    }
}
