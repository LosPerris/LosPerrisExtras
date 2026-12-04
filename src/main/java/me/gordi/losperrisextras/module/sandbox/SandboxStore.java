package me.gordi.losperrisextras.module.sandbox;

import me.gordi.mineapi.core.config.ConfigService;
import org.bukkit.GameMode;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Copia de seguridad en disco del inventario real ({@code sandbox/<uuid>.yml}). Sirve para recuperarlo si el
 * servidor se cae con alguien en sandbox. En condiciones normales el inventario vuelve desde la memoria, que
 * conserva los datos de mods tal cual; el disco es solo la red de seguridad.
 */
final class SandboxStore {

    private final File dir;
    private final Logger log;

    SandboxStore(File dataFolder, Logger log) {
        this.dir = new File(dataFolder, "sandbox");
        this.log = log;
    }

    private File file(UUID id) {
        return new File(dir, id + ".yml");
    }

    boolean has(UUID id) {
        return file(id).isFile();
    }

    /** @return false si no se pudo escribir (entonces no se debe activar el sandbox) */
    boolean save(UUID id, SandboxState st) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("mode", st.mode.name());
        y.set("allow-flight", st.allowFlight);
        y.set("flying", st.flying);
        y.set("glowing", st.glowing);
        y.set("items", new ArrayList<>(Arrays.asList(st.contents)));
        try {
            Files.createDirectories(dir.toPath());
            ConfigService.writeAtomic(file(id), y.saveToString());
            return true;
        } catch (IOException | RuntimeException e) {
            log.warning("sandbox: no se pudo guardar la copia de " + id + ": " + e.getMessage());
            return false;
        }
    }

    /** Lee la copia (null si no existe o está ilegible). */
    SandboxState load(UUID id) {
        File f = file(id);
        if (!f.isFile()) return null;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.loadFromString(Files.readString(f.toPath(), StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException e) {
            log.severe("sandbox: copia ilegible de " + id + " (" + f.getName() + "): " + e.getMessage());
            return null;
        }
        List<?> raw = y.getList("items", List.of());
        ItemStack[] items = new ItemStack[raw.size()];
        for (int i = 0; i < items.length; i++) items[i] = raw.get(i) instanceof ItemStack is ? is : null;
        GameMode mode;
        try {
            mode = GameMode.valueOf(y.getString("mode", "SURVIVAL"));
        } catch (IllegalArgumentException e) {
            mode = GameMode.SURVIVAL;
        }
        return new SandboxState(items, mode, y.getBoolean("allow-flight"), y.getBoolean("flying"), y.getBoolean("glowing"));
    }

    void delete(UUID id) {
        File f = file(id);
        if (f.isFile() && !f.delete()) log.warning("sandbox: no se pudo borrar " + f.getName());
    }
}
