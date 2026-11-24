package me.gordi.losperrisextras.module.holograms;

import org.bukkit.Location;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/** FancyHolograms 2.x por reflexión: sin dependencia en compilación. */
final class FancyBackend implements HologramBackend {

    private final Object manager;
    private final Constructor<?> dataNew;
    private final Method setText, setPersistent, setLocation, create, add, removeH, getH, getData, queueUpdate, forceUpdate;

    FancyBackend() throws ReflectiveOperationException {
        Class<?> plugin = Class.forName("de.oliver.fancyholograms.api.FancyHologramsPlugin");
        manager = plugin.getMethod("getHologramManager").invoke(plugin.getMethod("get").invoke(null));
        Class<?> mgr = Class.forName("de.oliver.fancyholograms.api.HologramManager");
        Class<?> data = Class.forName("de.oliver.fancyholograms.api.data.HologramData");
        Class<?> text = Class.forName("de.oliver.fancyholograms.api.data.TextHologramData");
        Class<?> holo = Class.forName("de.oliver.fancyholograms.api.hologram.Hologram");
        dataNew = text.getConstructor(String.class, Location.class);
        setText = text.getMethod("setText", List.class);
        setPersistent = data.getMethod("setPersistent", boolean.class);
        setLocation = data.getMethod("setLocation", Location.class);
        create = mgr.getMethod("create", data);
        add = mgr.getMethod("addHologram", holo);
        removeH = mgr.getMethod("removeHologram", holo);
        getH = mgr.getMethod("getHologram", String.class);
        getData = holo.getMethod("getData");
        queueUpdate = holo.getMethod("queueUpdate");
        forceUpdate = holo.getMethod("forceUpdate");
    }

    @Override
    public String name() {
        return "FancyHolograms";
    }

    @Override
    public void create(String name, Location location, List<String> lines) {
        remove(name);
        Object d = call(dataNew, name, location);
        call(setPersistent, d, false);
        call(setText, d, lines);
        Object h = call(create, manager, d);
        call(add, manager, h);
    }

    @Override
    public void update(String name, List<String> lines) {
        Object h = find(name);
        if (h == null) return;
        call(setText, call(getData, h), lines);
        call(forceUpdate, h);
        call(queueUpdate, h);
    }

    @Override
    public void move(String name, Location location) {
        Object h = find(name);
        if (h == null) return;
        call(setLocation, call(getData, h), location);
        call(forceUpdate, h);
        call(queueUpdate, h);
    }

    @Override
    public void remove(String name) {
        Object h = find(name);
        if (h != null) call(removeH, manager, h);
    }

    private Object find(String name) {
        return ((Optional<?>) call(getH, manager, name)).orElse(null);
    }

    private static Object call(Constructor<?> c, Object... args) {
        try {
            return c.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("FancyHolograms: " + e.getMessage(), e);
        }
    }

    private static Object call(Method m, Object target, Object... args) {
        try {
            return m.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            Throwable c = e.getCause() == null ? e : e.getCause();
            throw new IllegalStateException("FancyHolograms: " + c.getMessage(), c);
        }
    }
}
