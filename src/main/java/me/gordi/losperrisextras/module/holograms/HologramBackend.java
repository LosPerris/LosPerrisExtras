package me.gordi.losperrisextras.module.holograms;

import org.bukkit.Location;

import java.util.List;

/**
 * Plugin de hologramas usado (DecentHolograms o FancyHolograms). Se llama solo en el hilo
 * principal. Los hologramas se crean sin guardarse en los archivos del otro plugin: los
 * puntos se guardan en {@code data/holograms.json} y se recrean al arrancar.
 */
interface HologramBackend {

    String name();

    void create(String name, Location location, List<String> lines);

    void update(String name, List<String> lines);

    void move(String name, Location location);

    void remove(String name);
}
