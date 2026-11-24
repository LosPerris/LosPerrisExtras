# Guía de LosPerrisExtras

English: [GUIDE.md](../en/GUIDE.md)

Addon de [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/GUIA.md) con misiones, evolución por rangos, títulos, rachas, tiempo activo, temporadas, eventos, hologramas, moderación y alertas. Para endpoints, placeholders y detalles técnicos vea la [referencia](API_REFERENCE.md).

## 1. Instalar

1. Necesita **LosPerrisStatsAPI 1.5** o superior. Copie `LosPerrisExtras-1.3.jar` en `plugins/` junto al núcleo y arranque el servidor.
2. Se crea `plugins/LosPerrisExtras/` con `config.yml` (banner y una nota), `lang/` y `data/`. Sus interruptores se añaden a `config.yml` **del núcleo**, en el grupo `# ===== LosPerrisExtras =====`, y vienen **apagados**.
3. Active los que quiera con `/lpa modules enable <módulo>` (o en `config.yml` del núcleo y luego `/lpa reload`). Sus ajustes se crean en `settings/<módulo>.yml` la primera vez.
4. `/lpa help` muestra los comandos que puede usar y `/lpa modules` el estado de cada módulo, junto a los del núcleo. `/lpx` sigue funcionando como alias de `/lpa` por ahora.

Si viene de LosPerrisStatsAPI 1.3, no tiene que hacer nada: al arrancar, el núcleo guarda una copia en `plugins/LosPerrisStatsAPI/backups/migration-v10-<fecha>.zip` y mueve aquí los ajustes y datos de estos módulos (temporadas, eventos, hologramas, sanciones). El addon importa los módulos que tenía activos.

## 2. Dónde está cada cosa

| Carpeta o archivo | Para qué sirve |
|---|---|
| `config.yml` | Solo una nota: los interruptores (`modules:`) están en `LosPerrisStatsAPI/config.yml`, grupo `# ===== LosPerrisExtras =====` |
| `settings/<módulo>.yml` | Ajustes de cada módulo (`quests.yml`, `titles.yml`…). Se crea al activarlo; el de un módulo apagado no se abre |
| `lang/` | Textos del addon (`es.yml`, `en.yml`) |
| `data/` | `seasons/`, `events/`, `holograms.json` y `sanctions/` |

El idioma, la zona horaria y el prefijo de los mensajes son los de LosPerrisStatsAPI. Las recompensas usan el sistema del núcleo (comandos, items y dinero con Vault).

## 3. Permisos

`losperris.extras.admin` (por defecto, los OP) incluye todos; además se añade a `losperris.admin` del núcleo.

| Permiso | Permite |
|---|---|
| `losperris.inspect` (núcleo) | `/lpa quests <jugador>` |
| `losperris.evolution.admin` | `/lpa evolucion <jugador> \| set <jugador> <rango> \| reset <jugador>` |
| `losperris.titles.admin` | `/lpa title give\|take <jugador> <id>` |
| `losperris.seasons.admin` | `/lpa season end \| rename <nombre>` |
| `losperris.events.admin` | `/lpa event start <preset\|tipo> [duración] [nombre] \| stop \| cancel` |
| `losperris.holograms.admin` | `/lpa holo create\|remove\|move\|list\|refresh` |
| `losperris.moderation` | `/lpa mod <acción> <jugador> [duración] [motivo]` y avisos de sanciones |
| `losperris.alerts.notify` | Recibir alertas de TPS, memoria y base de datos en el juego |
| `losperris.title.staff` | Títulos de staff (no lo incluye ningún admin; déselo a quien corresponda) |
| `losperris.modules` · `losperris.modules.toggle` · `losperris.reload` (núcleo) | `/lpa modules`, `/lpa modules enable\|disable`, `/lpa reload` |

## 4. Jugadores

<a id="titles"></a>

### Títulos (`titles`)

Títulos que se ganan por estadísticas, por quedar en el top de una temporada o por permiso. El jugador elige cuál mostrar y aparece con `%title%` en chat, TAB y scoreboard.

- Activar: `modules.titles: true` en `config.yml` del núcleo o `/lpa modules enable titles` (por defecto: apagado)
- Ajustes: `settings/titles.yml` — `titles`: la lista de títulos y cómo se consiguen; `format / chat-prefix / tab-prefix`: cómo se muestran
- Lista: al final de `settings/titles.yml`, debajo de los ajustes
- Comandos: `/lpa title [set <id>|clear]` (jugador), `/lpa title give|take <jugador> <id>` (admin)
- Permisos: `losperris.titles.admin`, `losperris.title.staff`
- Variables: [titles.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/titles.md)

<a id="quests"></a>

### Misiones (`quests`)

Misiones diarias y semanales con recompensas. Viene apagado: revise las recompensas antes de activarlo.

- Activar: `modules.quests: true` en `config.yml` del núcleo o `/lpa modules enable quests` (por defecto: apagado)
- Ajustes: `settings/quests.yml` — `daily / weekly`: las misiones y sus recompensas
- Lista: al final de `settings/quests.yml`, debajo de los ajustes
- Objetivos: uno (`objective` + `amount`) o varios con `objectives`, cada uno con su cantidad; la misión se completa al cumplir todos y la recompensa se da una vez. El menú, `/lpa quests` y la web muestran el progreso de cada objetivo y el total en %:

  ```yaml
  weekly:
    veteran_hunter:
      name: {es: "Veterano cazador", en: "Veteran hunter"}
      objectives:
        - {objective: "stat:play_time", amount: 5}
        - {objective: "stat:mob_kills", amount: 100}
      rewards: ["money:2500"]
  ```
- Comandos: `/lpa quests` (jugador), `/lpa quests <jugador>` (admin)
- Permisos: `losperris.inspect`
- Variables: [quests.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/quests.md), [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/rewards.md)

<a id="evolution"></a>

### Evolución (`evolution`)

Rangos que el jugador sube al cumplir requisitos, con recompensas y, si quiere, un track de LuckPerms. De serie son dinosaurios para T-Rex Craft: de `velociraptor` (inicial) a `spinosaurus` (máximo). Viene apagado: **los rangos intermedios y las cantidades de serie son un ejemplo**; ajústelos antes de activarlo.

- Activar: `modules.evolution: true` en `config.yml` del núcleo o `/lpa modules enable evolution` (por defecto: apagado)
- Ajustes: `settings/evolution.yml` — `settings`: anuncios y cada cuánto se revisan las horas; `luckperms`: track y comando; `ranks`: los rangos en orden
- Requisitos: la misma sintaxis que las misiones, pero contados **de por vida**. Se sube de uno en uno (nunca se salta un rango):

  ```yaml
  ranks:
    velociraptor:            # el primero es el inicial: sin requisitos
      name: {es: "&aVelociraptor", en: "&aVelociraptor"}
    triceratops:
      group: triceratops     # grupo del track (por defecto, el id)
      objectives:
        - {objective: "stat:play_time", amount: 6}        # horas jugadas
        - {objective: "stat:blocks_broken", amount: 5000} # bloques rotos (estadística del núcleo)
        - {objective: "stat:mob_kills", amount: 200}
      rewards: ["money:1500", "item:IRON_INGOT:16"]
  ```
- Recompensas: una sola vez por rango; se guarda el rango más alto premiado, así que ni `set`/`reset` ni volver a subir las repiten.
- LuckPerms (opcional): cree el track con los grupos en el mismo orden, p. ej. `/lp createtrack dinosaurios` y `/lp track dinosaurios append velociraptor` (y así con cada grupo). Al subir se ejecuta `lp user {uuid} parent settrack dinosaurios <grupo>`, que deja al jugador justo en el grupo de su rango sin tocar sus otros grupos (puede cambiar el comando en `luckperms.command`, p. ej. a `lp user {player} promote {track}`). Sin LuckPerms se guardan los rangos y se dan las recompensas; la consola lo avisa al activar.
- Cuándo se revisa: al entrar, al cambiar las bajas, muertes, criaturas o bloques rotos y con cada objetivo `event:`. Las horas y otras estadísticas que no avisan se revisan cada `check-seconds` (60) solo si algún rango las usa.
- Al activarlo, los jugadores que ya cumplen varios rangos suben todos de golpe al entrar y reciben las recompensas de cada uno.
- Comandos: `/lpa evolucion [ranks]` (jugador), `/lpa evolucion <jugador> | set <jugador> <rango> | reset <jugador>` (admin). También en `/lpa menu`, en el perfil web y en `/api/evolution`
- Permisos: `losperris.evolution.admin`
- TAB / scoreboard: `%losperrisapi_evolution_rank%`, `%losperrisapi_evolution_next%`, `%losperrisapi_evolution_percent%`, `%losperrisapi_evolution_progress%` (lista completa en la [referencia](API_REFERENCE.md#%EF%B8%8F-2-placeholders-placeholderapi))

<a id="streaks"></a>

### Rachas (`streaks`)

Racha de días seguidos con conexión y un premio por cada día del ciclo. Viene apagado.

- Activar: `modules.streaks: true` en `config.yml` del núcleo o `/lpa modules enable streaks` (por defecto: apagado)
- Ajustes: `settings/streaks.yml` — `cycle-days`: días del ciclo antes de volver a empezar; `rewards`: premio de cada día
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/rewards.md)

<a id="playtime"></a>

### Tiempo activo (`playtime`)

Premio cada N horas de juego activo (el tiempo AFK no cuenta). Viene apagado.

- Activar: `modules.playtime: true` en `config.yml` del núcleo o `/lpa modules enable playtime` (por defecto: apagado)
- Ajustes: `settings/playtime.yml` — `every-hours`: cada cuántas horas se premia; `rewards`: qué se da
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/rewards.md)

## 5. Competición

<a id="seasons"></a>

### Temporadas (`seasons`)

Temporadas (mensual, semanal, cada N días o manual) con su propio ranking, premios por puesto y salón de la fama. Viene apagado porque da recompensas.

- Activar: `modules.seasons: true` en `config.yml` del núcleo o `/lpa modules enable seasons` (por defecto: apagado)
- Ajustes: `settings/seasons.yml` — `schedule`: duración de la temporada; `rewards`: premios por puesto
- Comandos: `/lpa season [top <tipo>|hall]` (jugador), `/lpa season end | rename <nombre>` (admin)
- Permisos: `losperris.seasons.admin`
- Variables: [seasons.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/seasons.md), [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/rewards.md)

<a id="events"></a>

### Eventos (`events`)

Competiciones cortas, por ejemplo "quién rompe más bloques en 1 hora", con ranking en vivo en la web, el scoreboard y una bossbar. Sin evento en curso no consume nada.

- Activar: `modules.events: true` en `config.yml` del núcleo o `/lpa modules enable events` (por defecto: apagado)
- Ajustes: `settings/events.yml` — `presets`: eventos predefinidos para `/lpa event start <preset>`; `rewards`: premios al terminar
- Comandos: `/lpa event [list]` (jugador), `/lpa event start <preset|tipo> [duración] [nombre] | stop | cancel` (admin)
- Permisos: `losperris.events.admin`
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/rewards.md)

<a id="holograms"></a>

### Hologramas (`holograms`)

Hologramas con rankings (de siempre, semanal, mensual, de temporada o de evento). Necesita DecentHolograms o FancyHolograms; sin ellos aparece como ⚠ en `/lpa modules`.

- Activar: `modules.holograms: true` en `config.yml` del núcleo o `/lpa modules enable holograms` (por defecto: apagado)
- Requiere: DecentHolograms / FancyHolograms
- Ajustes: `settings/holograms.yml` — `provider`: qué plugin de hologramas usar (auto)
- Comandos: `/lpa holo create|remove|move|list|refresh` (admin)
- Permisos: `losperris.holograms.admin`

## 6. Staff

<a id="moderation"></a>

### Moderación (`moderation`)

Kick, warn, mute y ban (también temporales) con historial, desde el juego o el dashboard.

- Activar: `modules.moderation: true` en `config.yml` del núcleo o `/lpa modules enable moderation` (por defecto: apagado)
- Ajustes: `settings/moderation.yml` — `muted-blocked-commands`: comandos bloqueados a un jugador silenciado; `notify-staff`: avisar al staff
- Comandos: `/lpa mod <acción> <jugador> [duración] [motivo]` (admin)
- Permisos: `losperris.moderation`

<a id="alerts"></a>

### Alertas (`alerts`)

Avisa si bajan los TPS, se llena la memoria o falla la base de datos (web, juego y Discord).

- Activar: `modules.alerts: true` en `config.yml` del núcleo o `/lpa modules enable alerts` (por defecto: apagado)
- Ajustes: `settings/alerts.yml` — `tps / memory / database`: umbrales; `notify`: dónde avisar
- Permisos: `losperris.alerts.notify`

<a id="portal"></a>

### Portales (`portal`)

Activa o bloquea portales al Nether, al End y el retorno al Overworld. Quien tenga el permiso de bypass (o el global)
atraviesa igual; compatible con grupos de LuckPerms.

- Activar: `modules.portal: true` o `/lpa modules enable portal`
- Ajustes: `settings/portal.yml`
- Comandos: `/lpa portal status | nether|end|overworld-nether|overworld-end on|off`
- Permisos: `losperris.portal.admin`, `losperris.extras.portal.bypass`, `losperris.extras.portal.nether|end|overworld`

<a id="calendar"></a>

### Calendario (`calendar`)

A una hora y días concretos: mensaje de chat (y opcional Discord vía webhook del núcleo) + lista de comandos de
consola. Puede llamar a `/lpa portal …` u otros comandos.

- Activar: `modules.calendar: true` o `/lpa modules enable calendar`
- Ajustes: `settings/calendar.yml` — `timezone`, `entries.<id>.time`, `days`, `message`, `commands`
- Comandos: `/lpa calendar list | run <id> | reload`
- Permisos: `losperris.calendar.admin`

## 7. Problemas frecuentes

| Qué pasa | Qué hacer |
|---|---|
| El addon no arranca | Instale o actualice LosPerrisStatsAPI a la **1.6** o superior (la consola lo dice). |
| `/lpa modules` dice «falta DecentHolograms o FancyHolograms» | Instale uno de los dos y reinicie. |
| `/api/quests` (u otro endpoint del addon) responde 404 | Active el módulo con `/lpa modules enable <módulo>`. |
| ¿Dónde están `/lpx quests`, `/lpx season`…? | Ahora son `/lpa quests`, `/lpa season`… (`/lpx` sigue valiendo como alias). |
