package me.gordi.losperrisextras.module.portal;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

/** Portal autorizado: punto de entrada y destino fijo vinculado. */
public final class PortalDef {

    private final String id;
    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final int radius;
    private final String destination;
    private final boolean protect;

    public PortalDef(String id, String world, double x, double y, double z,
                     float yaw, float pitch, int radius, String destination, boolean protect) {
        this.id = id;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.radius = Math.max(1, radius);
        this.destination = destination == null || destination.isBlank() ? null : destination;
        this.protect = protect;
    }

    public static boolean validId(String id) {
        return id != null && id.matches("[a-z0-9_-]{1,24}");
    }

    public static PortalDef from(String id, ConfigurationSection s, int defaultRadius) {
        if (s == null) return null;
        String world = s.getString("world");
        if (world == null || world.isBlank()) return null;
        return new PortalDef(
                id,
                world.trim(),
                s.getDouble("x"),
                s.getDouble("y"),
                s.getDouble("z"),
                (float) s.getDouble("yaw", 0),
                (float) s.getDouble("pitch", 0),
                s.getInt("radius", defaultRadius),
                s.getString("destination"),
                s.getBoolean("protect", true)
        );
    }

    public static PortalDef at(String id, Location loc, int radius, boolean protect) {
        return new PortalDef(
                id,
                loc.getWorld().getName(),
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                loc.getYaw(),
                loc.getPitch(),
                radius,
                null,
                protect
        );
    }

    public PortalDef withDestination(String dest) {
        return new PortalDef(id, world, x, y, z, yaw, pitch, radius, dest, protect);
    }

    public PortalDef withLocation(Location loc) {
        return new PortalDef(id, loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(),
                loc.getYaw(), loc.getPitch(), radius, destination, protect);
    }

    public String id() { return id; }
    public String world() { return world; }
    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }
    public float yaw() { return yaw; }
    public float pitch() { return pitch; }
    public int radius() { return radius; }
    public String destination() { return destination; }
    public boolean protect() { return protect; }

    public Location location() {
        World w = Bukkit.getWorld(world);
        if (w == null) return null;
        return new Location(w, x, y, z, yaw, pitch);
    }

    /** ¿El punto está dentro del radio del portal (mismo mundo)? */
    public boolean contains(Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        if (!loc.getWorld().getName().equalsIgnoreCase(world)) return false;
        double dx = loc.getX() - x;
        double dy = loc.getY() - y;
        double dz = loc.getZ() - z;
        double r = radius;
        return dx * dx + dy * dy + dz * dz <= r * r;
    }

    public void write(ConfigurationSection s) {
        s.set("world", world);
        s.set("x", x);
        s.set("y", y);
        s.set("z", z);
        s.set("yaw", yaw);
        s.set("pitch", pitch);
        s.set("radius", radius);
        s.set("destination", destination);
        s.set("protect", protect);
    }

    public String summarize() {
        String dest = destination == null ? "—" : destination;
        return id + " @ " + world + " " + fmt(x) + "," + fmt(y) + "," + fmt(z)
                + " r=" + radius + " → " + dest;
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
