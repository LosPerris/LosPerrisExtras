package me.gordi.losperrisextras.module.portal;

import me.gordi.losperrisextras.LosPerrisExtras;
import me.gordi.mineapi.core.i18n.I18n;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.logging.Logger;

/** Lo que comparten el módulo y sus comandos: ajustes, portales, puertas y acceso al archivo y a los textos. */
final class PortalContext {

    final LosPerrisExtras plugin;
    final String moduleId;
    final PortalSettings settings = new PortalSettings();
    final PortalRegistry registry = new PortalRegistry();
    final PortalGates gates = new PortalGates();

    PortalContext(LosPerrisExtras plugin, String moduleId) {
        this.plugin = plugin;
        this.moduleId = moduleId;
    }

    I18n i18n() { return plugin.i18n(); }

    Logger log() { return plugin.getLogger(); }

    /** Ajustes vivos de settings/portal.yml. */
    YamlConfiguration yaml() { return (YamlConfiguration) plugin.moduleConfig(moduleId); }

    /** Guarda solo esos bloques de primer nivel en settings/portal.yml (comentarios y resto intactos). */
    boolean save(String... tops) {
        return plugin.configs().saveTops(moduleId, yaml(), tops);
    }

    void savePortals() {
        registry.save(plugin.configs(), moduleId, yaml());
    }
}
