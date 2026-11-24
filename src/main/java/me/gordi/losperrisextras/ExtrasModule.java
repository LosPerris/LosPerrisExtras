package me.gordi.losperrisextras;

import me.gordi.mineapi.core.module.BaseModule;

/** Base de los módulos del addon: lo registrado (listeners, tareas, comandos, API) se libera solo al apagarlo. */
public abstract class ExtrasModule extends BaseModule<LosPerrisExtras> {

    protected ExtrasModule(LosPerrisExtras plugin, String id, String... dependencies) {
        super(plugin, id, dependencies);
    }
}
