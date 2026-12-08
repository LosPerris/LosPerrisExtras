package me.gordi.losperrisextras;

import me.gordi.losperrisextras.module.alerts.AlertsModule;
import me.gordi.losperrisextras.module.calendar.CalendarModule;
import me.gordi.losperrisextras.module.evolution.EvolutionModule;
import me.gordi.losperrisextras.module.events.EventsModule;
import me.gordi.losperrisextras.module.holograms.HologramsModule;
import me.gordi.losperrisextras.module.moderation.ModerationModule;
import me.gordi.losperrisextras.module.playtime.PlaytimeModule;
import me.gordi.losperrisextras.module.portal.PortalModule;
import me.gordi.losperrisextras.module.quests.QuestsModule;
import me.gordi.losperrisextras.module.customcommands.CustomCommandsModule;
import me.gordi.losperrisextras.module.sandbox.SandboxModule;
import me.gordi.losperrisextras.module.seasons.SeasonsModule;
import me.gordi.losperrisextras.module.usagelimits.UsageLimitsModule;
import me.gordi.losperrisextras.module.streaks.StreaksModule;
import me.gordi.losperrisextras.module.titles.TitlesModule;
import me.gordi.mineapi.api.Addon;
import me.gordi.mineapi.core.command.CatalogView;
import me.gordi.mineapi.core.i18n.I18n;
import me.gordi.mineapi.core.module.Module;

import java.util.List;
import java.util.Map;

/** Contrato {@link Addon}: módulos, catálogo /lpa e idiomas del addon. */
final class ExtrasAddon implements Addon {

    private final LosPerrisExtras plugin;
    private final List<Module> modules;

    private ExtrasAddon(LosPerrisExtras plugin) {
        this.plugin = plugin;
        this.modules = List.of(new TitlesModule(plugin), new QuestsModule(plugin), new EvolutionModule(plugin), new StreaksModule(plugin),
                new PlaytimeModule(plugin), new SeasonsModule(plugin), new EventsModule(plugin), new HologramsModule(plugin),
                new ModerationModule(plugin), new AlertsModule(plugin), new PortalModule(plugin), new CalendarModule(plugin),
                new SandboxModule(plugin),
                new UsageLimitsModule(plugin),
                new CustomCommandsModule(plugin));
    }

    /** Registra el addon en el núcleo y, si sus interruptores ya están en config.yml del núcleo, cierra la migración. */
    static void register(LosPerrisExtras plugin) {
        if (plugin.api().addons().register(plugin, new ExtrasAddon(plugin))) plugin.configs().finishMigration();
    }

    @Override public List<Module> modules() { return modules; }
    @Override public CatalogView catalog() { return ExtrasCatalog.INSTANCE; }
    @Override public I18n texts() { return plugin.i18n(); }
    @Override public Map<String, Boolean> initialSwitches() { return plugin.configs().legacySwitches(); }

    @Override
    public void reload() {
        plugin.configs().reload();
        plugin.i18n().load();
    }

    @Override
    public void forget(String module) {
        plugin.configs().forget(module);
    }
}
