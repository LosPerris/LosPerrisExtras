# Registro de cambios

English: [CHANGELOG.md](CHANGELOG.md)

## 1.7.0 — usage-limits + custom-commands

### Añadido
- Módulo `usage-limits`: cuotas por período (SECONDLY…MONTHLY) y cooldowns, overrides por permiso, bypass, persistencia en el JSON del jugador, admin `/lpa usagelimits`, intercept opcional de comandos ajenos (`target-command`) y `UsageLimitsService` en el ServicesManager.
- Módulo `custom-commands` (depende de `usage-limits`): comandos in-game propios en YAML (`run-as` console/player), comprueba cuota antes de ejecutar y solo consume si todas las líneas salieron bien.
- Requiere LosPerrisStatsAPI **1.6.2+** (los hitos ya no se re-premian al reconectar).

### Docs
- Guía partida en páginas por módulo `docs/{es,en}/modules/<id>.md` (qué sí / qué no), índices GUIA/GUIDE cortos y test de paridad ES=EN.

## 1.6.0 — módulo sandbox

### Añadido
- Módulo `sandbox` (apagado por defecto): `/lpa sandbox <jugador|@a> [on|off]`, `list`, `probe`, `reload`. El jugador pasa a creativo con inventario vacío y permisos limitados; su inventario real queda en memoria más una copia en disco (por si el servidor se cae) y vuelve intacto al salir.
- Cubre las mochilas y baúles de mods **denegando por defecto**: solo se abren inventarios `PLAYER`/`CRAFTING`/`CREATIVE` y se rechaza todo objeto, bloque y entidad fuera del espacio de nombres `minecraft` (`allowed-mods` para exceptuar), más patrones por nombre (`deny-items`, `deny-entities`).
- También bloquea tirar/recoger, huevos de aparición, objetos con datos de bloque, romper bloques con inventario, marcos y soportes de armadura, PvP, comandos y mundos opcionales; concede o niega permisos y ejecuta comandos de consola al entrar/salir (grupos de LuckPerms); `require-moderator-online`, `end-on-quit`, `restore-on-disable`; modo `probe` para descubrir qué inventario abre cada mod.
- Permisos: `losperris.sandbox.admin`; saltos opcionales `losperris.sandbox.containers|dropitems|spawneggs|mods`.

## 1.5.2 — control de acceso de portales, recuperación del calendario

### Correcciones
- `/lpa portal nether on|off` devolvía el mensaje de uso: el Nether no tenía interruptor. Ahora `nether`, `end`, `overworld-nether` y `overworld-end` tienen `on|off`, se aplican al instante, se guardan en `portal.yml` (solo su bloque: comentarios y portales registrados intactos) y quedan en consola.
- Un portal registrado y vinculado ya no salta las reglas de la dimensión: origen → destino → dimensión abierta → ticket → viaje.
- `/lpa portal status` muestra Nether/End abiertos o cerrados, tickets, retornos, nº de portales, bloqueos, protección y bypass general, con etiquetas sin ambigüedad (ACTIVADO/DESACTIVADO).

### Cambios
- **Modelo de ticket:** cada puerta tiene `bypass.enabled` + `bypass.permission` (`/lpa portal <puerta> bypass on|off`). El permiso solo permite usar el portal oficial mientras está **abierto**; el cierre manda siempre. Los permisos `losperris.extras.portal.nether|end|overworld` no los tiene nadie por defecto. Desaparece «el permiso abre el End cerrado»; la clave antigua `bypass-permission` se respeta como permiso. Sin bloque `bypass:` el ticket queda apagado (compatibilidad); la plantilla lo activa para Nether y End.
- El bypass administrativo general queda **apagado por defecto** y separado de los tickets.
- Volver al Overworld es su propia puerta: cerrar el Nether no deja a nadie atrapado.
- Calendario: los comandos se ejecutan **antes** que los avisos (`announce-after-commands`), cada comando queda en consola y un comando fallido suprime el aviso; `catch-up` + `sync-group` recuperan el estado programado tras reiniciar (`/lpa calendar sync`).
- Los textos de uso/ayuda de portal y calendar se actualizan solos.
- Código: `PortalModule` y `CalendarModule` divididos en clases pequeñas (`PortalTravel`, `PortalProtection`, `PortalCommands`, `GateCommands`, `PortalRegistry`, `Gate`...; `CalendarEntry`, `CalendarAnnouncer`, `CalendarRunner`). Tests nuevos de la tabla de acceso y del guardado que conserva comentarios.

## 1.5.1 — avisos de variables en lang

### Correcciones
- Al arrancar ya no avisa de variables desconocidas `{best}`, `{next}`, `{tps}`, `{memory}`, `{db}` en los lang de Extras (placeholders propios de rachas/tiempo/alertas).

## 1.5 — portales, Discord calendario, docs, comandos jugador

### Cambios
- `portal`: solo oficiales, destinos fijos, bloqueo creación/auto-gen, protección, bypass on/off.
- `calendar`: webhook e imagen por entrada; títulos legibles (nunca el id).
- `alerts` / `moderation`: títulos Discord legibles; alerts con webhook/imagen; `/lpa alerts`.
- Comandos `/lpa streak` y `/lpa playtime`; guías ES/EN completas; enlaces GitHub alineados.
- Requiere LosPerrisStatsAPI **1.6.1+**.

## 1.4 — portal, calendar, evolution genérico

### Cambios
- Módulos `portal` / `calendar` (apagados); evolution genérico; docs en LosPerrisExtras.

## 1.3 — evolución

### Cambios
- Nuevo módulo `evolution` (apagado por defecto): los jugadores suben de rango (de serie, dinosaurios, de
  `velociraptor` a `spinosaurus`) al cumplir los requisitos de cada uno, de uno en uno. Los requisitos usan la sintaxis
  de las misiones (`objectives:` con `stat:` / `event:`) y cuentan de por vida (los bloques rotos usan la estadística
  `blocks_broken` del núcleo).
- Cada rango da sus recompensas una sola vez (se guarda el rango más alto premiado) y, con LuckPerms, mueve al jugador
  por el track `dinosaurios` con un comando de consola configurable (`parent settrack` de serie). Sin LuckPerms los
  rangos y las recompensas funcionan igual y la consola lo avisa.
- Se revisa al entrar y cuando cambia una estadística; las que no avisan (horas, distancia...) cada `check-seconds`,
  solo si algún rango las usa.
- `/lpa evolucion` (alias `evolution`, `evo`; `ranks` los lista), `/lpa evolucion <jugador>|set|reset` con
  `losperris.evolution.admin`, página en `/lpa menu`, `/api/evolution`, campo `evolution` en el perfil y los
  placeholders `evolution_*` (`%losperrisapi_evolution_rank%` para TAB). El perfil web del núcleo 1.5.1 lo muestra
  en una tarjeta.
- Misiones y evolución comparten los listeners de `event:` (`QuestEvents`).

### Cambios de comportamiento
- Ninguno en los módulos que ya existían.

### Migración automática
- Ninguna. El interruptor `evolution` se añade apagado a `config.yml` del núcleo.

## 1.2

### Cambios
- Necesita LosPerrisStatsAPI 1.5 o posterior; con un núcleo más antiguo no arranca y lo dice en la consola.
- Todos sus comandos van en `/lpa` (`/lpa quests`, `/lpa title`, `/lpa season`, `/lpa event`, `/lpa holo`, `/lpa mod`),
  con la ayuda y el autocompletado de `/lpa help`. `/lpx` queda como alias temporal.
- Sus módulos se gestionan con `/lpa modules`, el dashboard y `/lpa reload`, como los del núcleo.
- Sus interruptores están en `config.yml` del núcleo, en el grupo `# ===== LosPerrisExtras =====`. Los ajustes de cada
  módulo siguen en `plugins/LosPerrisExtras/settings/`.
- Moderación: el desbaneo usa la lista de baneos por perfil (sin API obsoleta).

### Cambios de comportamiento
- `/lpx help`, `/lpx modules`, `/lpx reload` y `/lpx version` son ahora los de `/lpa`.
- Su `config.yml` ya no tiene interruptores (config-version 2): solo una nota que apunta al del núcleo.

### Migración automática
- La primera vez pasa sus `modules.<id>` (de su `config.yml` o de `import.yml`) a `config.yml` del núcleo con el mismo
  valor, sin cambiar los que ya estén allí, y reescribe su `config.yml` con una línea que dice qué valores pasó.

## 1.1

### Cambios
- Misiones con varios objetivos: lista `objectives:` en `settings/quests.yml`, cada entrada `{objective: "...", amount: N}`. La misión se completa al cumplir todos y las recompensas se dan una vez.
- El progreso se lleva por objetivo. El menú, `/lpx quests` y `/api/quests` (y el perfil) muestran cada objetivo y el total en %. Campos nuevos de la API por misión: `percent` y `objectives`.
- La descripción automática enumera todos los objetivos; las descripciones propias aceptan `{goal1}`, `{goal2}`… además de `{goal}`.
- `quests.yml` por defecto: documenta la forma de lista y agrega el ejemplo semanal `veteran_hunter` (5 h de juego + 100 criaturas).

### Cambios de comportamiento
- Las misiones de un objetivo (`objective` + `amount`) funcionan igual y sus campos de la API mantienen el significado.
- Con varios objetivos, `progress`/`goal` de la API es el avance total (0–1 sobre 1) y `progress_text`/`goal_text` muestran el porcentaje.

### Migración automática
- El progreso guardado mantiene el formato de 1.0 en las misiones de un objetivo. Si una misión gana objetivos durante el periodo, el primero conserva su progreso y los nuevos empiezan desde ese momento.

## 1.0

Primera versión. Los módulos salen de LosPerrisStatsAPI 1.3 para que el núcleo quede en estadísticas, web, API e integración con Discord.

### Cambios
- Nueve módulos, todos apagados por defecto: `titles`, `quests`, `streaks`, `playtime` (jugadores), `seasons`, `events`, `holograms` (competición), `moderation`, `alerts` (staff).
- `config.yml` propio con banner y recuadro «EMPIECE AQUÍ»; ajustes de cada módulo en `settings/<módulo>.yml`, que solo se cargan si el módulo está activo.
- Comando `/lpx` (`/losperrisextras`) con ayuda agrupada, `modules`, `reload` y los subcomandos de cada módulo.
- Placeholders, endpoints, secciones de la página pública, páginas del dashboard y menús registrados mediante la API Java del núcleo.
- Textos en español e inglés; usa el idioma, la zona horaria y el prefijo del núcleo.

### Cambios de comportamiento
- Los comandos pasan de `/lpa quests|season|title|event|mod|holo` a `/lpx …`.
- Sin el addon o con el módulo apagado, sus endpoints responden 404.

### Migración automática
- Desde LosPerrisStatsAPI 1.3 (config-version 9): el núcleo guarda `backups/migration-v10-<fecha>.zip`, mueve los ajustes y los datos (temporadas, eventos, hologramas, sanciones) a `plugins/LosPerrisExtras/` y el addon activa los módulos que estaban activos.
