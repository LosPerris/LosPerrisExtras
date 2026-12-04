# Guía de LosPerrisExtras

English: [GUIDE.md](../en/GUIDE.md)

Addon de [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI) **1.6.1+** (JAR Extras **1.5**).
Repo: https://github.com/LosPerris/LosPerrisExtras · Releases: https://github.com/LosPerris/LosPerrisExtras/releases/latest · Web: https://losperris.site

Añade misiones, evolución, títulos, rachas, tiempo activo, temporadas, eventos, hologramas, moderación, alertas, **portales** y **calendario**.

Todos los módulos vienen **apagados**. Active solo los que use. Sus comandos viven en `/lpa` (alias temporal: `/lpx`).

Referencia técnica (placeholders, API HTTP): [API_REFERENCE.md](API_REFERENCE.md).

---

## 1. Instalar (paso a paso)

1. Instale primero **LosPerrisStatsAPI 1.6.1+** (el JAR del núcleo).
2. Copie `LosPerrisExtras-1.4.jar` en la carpeta `plugins/` del servidor.
3. Arranque (o reinicie) el servidor.
4. Se crea `plugins/LosPerrisExtras/` con `config.yml` (solo una nota), `lang/` y `data/`.
5. Los interruptores del addon aparecen en **`plugins/LosPerrisStatsAPI/config.yml`**, grupo `# ===== LosPerrisExtras =====`, todos en `false`.
6. Active un módulo:
   - En juego / consola: `/lpa modules enable <módulo>`
   - O edite el `config.yml` del núcleo y luego `/lpa reload`
7. La primera vez que active un módulo se crea `plugins/LosPerrisExtras/settings/<módulo>.yml`.
8. Compruebe con `/lpa modules` (estado) y `/lpa help` (comandos que puede usar usted).

### Carpetas

| Ruta | Qué es |
|---|---|
| `LosPerrisStatsAPI/config.yml` | Interruptores `modules.quests`, `modules.portal`, etc. |
| `LosPerrisExtras/settings/<módulo>.yml` | Ajustes de ese módulo (solo se crea si está activo) |
| `LosPerrisExtras/lang/` | Textos del addon (es / en) |
| `LosPerrisExtras/data/` | Datos: temporadas, eventos, hologramas, sanciones… |

### Permisos (resumen)

`losperris.extras.admin` (OP por defecto) incluye casi todos los del addon y se cuelga de `losperris.admin` del núcleo.

| Permiso | Para qué |
|---|---|
| `losperris.inspect` | Ver misiones de otro jugador |
| `losperris.evolution.admin` | Ver / set / reset evolución de otros |
| `losperris.titles.admin` | Dar o quitar títulos |
| `losperris.title.staff` | Desbloquear títulos marcados como staff (no lo dan los admin solos) |
| `losperris.seasons.admin` | Cerrar o renombrar temporada |
| `losperris.events.admin` | Iniciar / parar / cancelar eventos |
| `losperris.holograms.admin` | Crear y gestionar hologramas |
| `losperris.moderation` | `/lpa mod …` y avisos de sanciones |
| `losperris.alerts.notify` | Recibir alertas in-game y `/lpa alerts` |
| `losperris.portal.admin` | Gestionar portales oficiales y encenderlos |
| `losperris.extras.portal.bypass` | Bypass **admin** de portales (solo si `/lpa portal bypass` está ON; salta cierre y ticket) |
| `losperris.extras.portal.nether` / `.end` / `.overworld` | **Tickets** de acceso: usar el portal oficial mientras está **abierto** (si esa puerta exige ticket). No saltan el cierre. Por defecto nadie |
| `losperris.calendar.admin` | Calendario |
| `losperris.sandbox.admin` | Activar el sandbox a jugadores |
| `losperris.modules` / `.toggle` / `losperris.reload` | Módulos y reload (núcleo) |

---

## 2. Cómo activar y desactivar módulos

| Acción | Comando | Qué hace |
|---|---|---|
| Ver estado | `/lpa modules` | Lista módulos del núcleo y del addon (on/off / ⚠) |
| Ver uno | `/lpa modules quests` | Detalle de ese módulo |
| Encender | `/lpa modules enable quests` | Activa, crea `settings/quests.yml` si no existe |
| Apagar | `/lpa modules disable quests` | Desactiva; deja de registrar comandos y temporizadores |
| Recargar configs | `/lpa reload` | Relee settings y lang del núcleo y del addon |

Si un módulo está apagado, **sus comandos no existen** (Tab no los sugiere).

---

## 3. Jugadores

<a id="titles"></a>

### Títulos (`titles`)

Títulos que se ganan por estadísticas, top de temporada o permiso. El jugador elige cuál mostrar (`%losperrisapi_title%`).

**Activar:** `/lpa modules enable titles`  
**Ajustes:** `settings/titles.yml`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa title` | Jugador | Lista títulos conseguidos y bloqueados (con progreso si aplica) |
| `/lpa title set <id>` | Jugador | Equipa ese título (solo si lo tiene) |
| `/lpa title clear` | Jugador | Quita el título activo |
| `/lpa title give <jugador> <id>` | Admin (`titles.admin`) | Se lo da aunque no lo haya desbloqueado |
| `/lpa title take <jugador> <id>` | Admin | Se lo quita |

**Ejemplo:** `/lpa title set veteran` · `/lpa title give Steve staff`

Aliases: `titulo`, `titles`, `titulos`.

<a id="quests"></a>

### Misiones (`quests`)

Misiones diarias y semanales con recompensas. **Revise las recompensas** en `settings/quests.yml` antes de activarlo.

**Activar:** `/lpa modules enable quests`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa quests` | Jugador | Muestra diarias/semanales, progreso y cuándo se renuevan |
| `/lpa quests <jugador>` | Staff (`losperris.inspect`) | Igual, pero de otro jugador |

Aliases: `misiones`.

**Qué ve el jugador:** nombre de cada misión, avance (`3/10`), objetivos múltiples si los hay, y recompensa al completar.

<a id="evolution"></a>

### Evolución (`evolution`)

Rangos de por vida. Al cumplir los objetivos del rango siguiente, sube **uno a uno** (no salta) y recibe recompensas una sola vez.

**Activar:** `/lpa modules enable evolution`  
**Ajustes:** `settings/evolution.yml` — rangos genéricos de ejemplo (`novice` → …). Cámbielos antes de abrir el servidor.

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa evolucion` | Jugador | Rango actual, siguiente, % y cada requisito |
| `/lpa evolucion ranks` | Jugador | Lista todos los rangos |
| `/lpa evolucion <jugador>` | Admin | Ver la evolución de otro |
| `/lpa evolucion set <jugador> <rango>` | Admin | Lo pone en ese rango **sin** dar recompensas |
| `/lpa evolucion reset <jugador>` | Admin | Vuelve al rango inicial y limpia contadores `event:` |

Aliases: `evolution`, `evo`.

**Importante:** al activar el módulo, jugadores que ya cumplen varios rangos pueden subir varios de golpe al entrar (reciben cada recompensa una vez).

<a id="streaks"></a>

### Rachas (`streaks`)

Cada día que el jugador entra (zona horaria del servidor) suma +1 a la racha. Si falta un día, vuelve a 1. Premios por día del ciclo en `settings/streaks.yml`.

**Activar:** `/lpa modules enable streaks`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa streak` | Jugador | Racha actual, mejor racha y día del próximo premio |

Aliases: `racha`, `streaks`.

También recibe un mensaje al entrar el día (y la recompensa si toca). Placeholders: `%losperrisapi_streak_current%`, `streak_best`, `streak_next_reward`.

<a id="playtime"></a>

### Tiempo activo (`playtime`)

Cuenta segundos de juego **activo** (si `exclude-afk: true` y el módulo `afk` del núcleo está on, el AFK no suma). Cada `every-hours` da la recompensa de `settings/playtime.yml`.

**Activar:** `/lpa modules enable playtime`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa playtime` | Jugador | Horas activas acumuladas y tiempo hasta el próximo premio |

Aliases: `tiempo`, `tiempoactivo`.

Placeholders: `%losperrisapi_playtime_active%`, `playtime_next`.

---

## 4. Competición

<a id="seasons"></a>

### Temporadas (`seasons`)

Temporada con ranking propio (mensual / semanal / cada N días / manual), premios por puesto y salón de la fama.

**Activar:** `/lpa modules enable seasons`  
**Ajustes:** `settings/seasons.yml` — configure `rewards` (viene vacío) antes de cerrar una temporada.

#### Comandos jugador

| Comando | Qué hace |
|---|---|
| `/lpa season` | Nombre, tiempo restante, lo que usted lleva y su puesto |
| `/lpa season top <tipo>` | Top de esa estadística en la temporada actual (`player_kills`, `mob_kills`…) |
| `/lpa season hall` | Salón de la fama (temporadas pasadas) |

#### Comandos admin (`losperris.seasons.admin`)

| Comando | Qué hace |
|---|---|
| `/lpa season end` | Cierra la temporada: premios, anuncio, archivo en el salón y empieza la siguiente |
| `/lpa season rename <nombre>` | Cambia el nombre de la temporada actual |

Aliases: `temporada`, `seasons`.

<a id="events"></a>

### Eventos (`events`)

Competición corta (ej. “más bloques en 1 hora”) con bossbar, ranking en vivo y presets.

**Activar:** `/lpa modules enable events`  
**Ajustes:** `settings/events.yml` — `presets` (ej. `mineria`, `cazadores`).

#### Comandos jugador

| Comando | Qué hace |
|---|---|
| `/lpa event` | Evento activo: nombre, tiempo, su puntuación y puesto |
| `/lpa event list` | Presets disponibles |

#### Comandos admin (`losperris.events.admin`)

| Comando | Qué hace |
|---|---|
| `/lpa event start <preset\|stat> [duración] [nombre]` | Inicia un evento. Ej: `/lpa event start mineria` · `/lpa event start mob_kills 30m Caza` |
| `/lpa event stop` | Termina con premios y anuncio |
| `/lpa event cancel` | Cancela **sin** premios |

Aliases: `evento`, `events`. Solo puede haber **un** evento a la vez.

<a id="holograms"></a>

### Hologramas (`holograms`)

Tops flotantes en el mundo. **Requiere** DecentHolograms o FancyHolograms.

**Activar:** `/lpa modules enable holograms`  
**Permiso:** `losperris.holograms.admin`

| Comando | Qué hace |
|---|---|
| `/lpa holo create <id> <stat\|event> [periodo] [tamaño]` | Crea el holograma **donde usted está**. Periodo: `alltime` (defecto), `weekly`, `monthly`, `season`. Con `event` muestra el evento activo. |
| `/lpa holo remove <id>` | Lo borra |
| `/lpa holo move <id>` | Lo mueve a su posición actual |
| `/lpa holo list` | Lista ids |
| `/lpa holo refresh` / `refresh <id>` | Fuerza actualización del texto |

**Ejemplo:** de pie en el spawn → `/lpa holo create top_kills player_kills weekly 10`

Aliases: `holograma`, `hologram`, `holograms`.

---

## 5. Staff

<a id="moderation"></a>

### Moderación (`moderation`)

Kick, warn, mute, ban (también temporales) e historial.

**Activar:** `/lpa modules enable moderation`  
**Permiso:** `losperris.moderation`  
**Duraciones:** `30s`, `10m`, `1h`, `1h30m`, `7d`, `1w`, `perm` (permanente).

| Comando | Qué hace |
|---|---|
| `/lpa mod kick <jugador> [motivo]` | Expulsa (debe estar online) |
| `/lpa mod warn <jugador> [motivo]` | Advertencia (queda en historial) |
| `/lpa mod mute <jugador> <duración> [motivo]` | Silencia chat/comandos bloqueados |
| `/lpa mod unmute <jugador> [motivo]` | Quita el mute |
| `/lpa mod ban <jugador> <duración> [motivo]` | Banea (puede ser `perm`) |
| `/lpa mod unban <jugador> [motivo]` | Desbanea |
| `/lpa mod history <jugador>` | Historial de sanciones |

**Ejemplo:** `/lpa mod mute Steve 1h Spam en chat`

Aliases: `moderation`, `sanction`.

<a id="alerts"></a>

### Alertas (`alerts`)

Vigila TPS, memoria y base de datos. Avisa en web, chat (staff) y Discord con **títulos legibles**.

**Activar:** `/lpa modules enable alerts`  
**Ajustes:** `settings/alerts.yml` — umbrales y `notify.discord-webhook` / `discord-image` opcionales.

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa alerts` | Staff (`alerts.notify`) | Muestra TPS, % memoria y si la DB responde |

Aliases: `alertas`.

<a id="portal"></a>

### Portales (`portal`)

Solo funcionan los portales **registrados**. Los jugadores pueden poner obsidiana, pero no encender ni viajar por portales no oficiales. El viaje usa **destino fijo** (sin ratio 8:1). Minecraft no genera portales al cruzar.

**Activar:** `/lpa modules enable portal`  
**Permiso gestión:** `losperris.portal.admin`

#### Setup recomendado (spawn ↔ Nether)

1. Construya el marco de obsidiana en el spawn y **enciéndalo** (hace falta admin o bypass ON).
2. Párese en el portal: `/lpa portal create spawn`
3. Vaya al Nether, encienda el portal de llegada: `/lpa portal create nether_hub`
4. Vincúlelos: `/lpa portal link spawn nether_hub`
5. Pruebe: al entrar en spawn → llega a `nether_hub`; al volver → spawn.

#### Acceso por dimensión: abierto/cerrado + ticket

Cada dimensión es una «puerta» con **dos interruptores independientes** en `settings/portal.yml`:

| Puerta | Comando | Sección YAML | Qué controla |
|---|---|---|---|
| Nether | `nether` | `nether` | Entrar al Nether |
| End | `end` | `end` | Entrar al End |
| Retorno del Nether | `overworld-nether` | `overworld-from-nether` | Volver del Nether al Overworld |
| Retorno del End | `overworld-end` | `overworld-from-end` | Volver del End al Overworld |

- **Abierta / cerrada** (`enabled`, comando `<puerta> on|off`): la maneja el calendario. **Cerrada = no entra nadie, ni con ticket.** El cierre manda siempre.
- **Ticket** (`bypass.enabled`, comando `<puerta> bypass on|off`): si está ON, con la puerta abierta solo pasa quien tenga el permiso `bypass.permission` (p. ej. con LuckPerms). Si está OFF, el portal abierto es público.

| Puerta abierta | Ticket exigido | Jugador con permiso | Resultado |
|---|---|---|---|
| Sí | Sí | Sí | Pasa |
| Sí | Sí | No | Denegado (`bypass.deny-message`) |
| Sí | No | Cualquiera | Pasa |
| No | Cualquiera | Cualquiera | Denegado (`deny-message`) |

El ticket **no** permite entrar fuera de horario, ni encender portales no oficiales, ni romper los oficiales, ni saltarse el destino fijo. Abrir o cerrar **no toca** los portales registrados ni sus vínculos. Cerrar el Nether no impide volver al Overworld (es otra puerta: `overworld-nether`).

```yaml
nether:
  enabled: true                 # abierta (la maneja el calendario)
  deny-message: "&cEl Nether está cerrado."
  bypass:
    enabled: true               # exigir ticket
    permission: "losperris.extras.portal.nether"
    deny-message: "&cNo tienes acceso al portal del Nether."
```

Dar el ticket con LuckPerms (el grupo es solo un ejemplo): `/lp group velociraptor permission set losperris.extras.portal.nether true`. Permisos: `losperris.extras.portal.nether`, `.end` y `.overworld` (por defecto **nadie**, ni los operadores).

**Bypass general (admin):** `/lpa portal bypass on|off` y `bypass.enabled` global (**apagado por defecto**). Es otra cosa: con el permiso `losperris.extras.portal.bypass` permite encender, romper y viajar fuera de portales oficiales y salta cierre y ticket. No lo dé a jugadores. Tener `losperris.portal.admin` **no** da ticket ni salta el horario.

**Actualizar desde la 1.5:** si su `portal.yml` no tiene `bypass:` dentro de `nether`/`end`, se añade al arrancar con el ticket **activado** (como en la plantilla). Si no quiere exigir ticket todavía: `/lpa portal nether bypass off` y `/lpa portal end bypass off`. La clave antigua `bypass-permission` se respeta como permiso. Ya **no** existe «el permiso abre el End cerrado»: el cierre manda.

#### Comandos (todos admin; también desde la consola y el calendario)

| Comando | Qué hace |
|---|---|
| `/lpa portal` / `status` | Resumen: Nether/End abiertos o cerrados, tickets, retornos, nº de portales, bloqueos, protección y bypass general |
| `/lpa portal nether on\|off` | Abre o cierra la entrada al Nether (solo `nether.enabled`) |
| `/lpa portal end on\|off` | Abre o cierra la entrada al End (solo `end.enabled`) |
| `/lpa portal overworld-nether on\|off` | Abre o cierra el retorno Nether → Overworld |
| `/lpa portal overworld-end on\|off` | Abre o cierra el retorno End → Overworld |
| `/lpa portal <puerta> bypass on\|off` | Exige o no el ticket de **esa** puerta (no cambia su apertura) |
| `/lpa portal <puerta>` | Muestra el estado y el ticket de esa puerta |
| `/lpa portal list` | Lista ids, mundo, coords y destino |
| `/lpa portal create <id> [radio]` | Registra un portal en **su posición** (radio por defecto = `default-radius`) |
| `/lpa portal link <a> <b>` | Vincula ida y vuelta (destino fijo) |
| `/lpa portal unlink <id>` | Quita el destino de ese portal (y el vínculo inverso si apunta aquí) |
| `/lpa portal remove <id>` | Elimina el registro (no rompe bloques del mundo) |
| `/lpa portal info <id>` | Detalle de un portal |
| `/lpa portal tp <id>` | Se teletransporta a ese portal |
| `/lpa portal bypass on\|off` | Bypass general de admin (no es el ticket); si OFF, `portal.bypass` **no hace nada** |
| `/lpa portal reload` | Recarga `settings/portal.yml` |

Los cambios de apertura y ticket se aplican **al instante**, se guardan en `portal.yml` **solo en su bloque** (comentarios y portales intactos) y quedan en la consola: `portal: nether → ABIERTO (por CONSOLE)`.

**Protección:** con `protect-official: true`, los jugadores sin admin/bypass no rompen obsidiana/`NETHER_PORTAL` cerca de un portal registrado.

**Orden de validación al cruzar:** 1) el portal de origen está registrado, 2) tiene destino válido, 3) la dimensión de destino está abierta, 4) hay ticket si se exige, 5) se permite el viaje. Un portal registrado y vinculado **no** salta las restricciones de la dimensión.

<a id="calendar"></a>

### Calendario (`calendar`)

A una hora y días: mensaje de chat, título en pantalla, Discord y/o comandos de consola.

**Activar:** `/lpa modules enable calendar`  
**Ajustes:** `settings/calendar.yml`  
**Permiso:** `losperris.calendar.admin`

#### Comandos

| Comando | Qué hace |
|---|---|
| `/lpa calendar` / `list` | Lista entradas (id, hora, on/off, si usa Discord) |
| `/lpa calendar run <id>` | Ejecuta esa entrada **ahora** (prueba) |
| `/lpa calendar sync` | Recupera el estado programado: ejecuta solo los comandos de la última entrada de cada `sync-group` |
| `/lpa calendar reload` | Recarga el YAML |

#### Abrir y cerrar dimensiones (Nether / End)

El calendario **solo abre y cierra**; no toca los tickets. Los comandos se ejecutan con la consola:

```yaml
announce-after-commands: true   # primero los comandos; el aviso sale solo si funcionaron
catch-up:
  enabled: true                 # al arrancar, recupera el estado correcto (ver abajo)
  delay-seconds: 10
entries:
  apertura_manana:
    time: "08:00"
    sync-group: dimensiones     # entradas que gobiernan el mismo estado comparten grupo
    message:
      chat: "&aNether y End abiertos para los jugadores autorizados."
      discord: true
      discord-title: "Portales abiertos"
    commands: ["lpa portal nether on", "lpa portal end on"]
  cierre_manana:
    time: "14:00"
    sync-group: dimensiones
    message:
      chat: "&cNether y End cerrados."
    commands: ["lpa portal nether off", "lpa portal end off"]
```

Anuncie «para los jugadores **autorizados**» cuando el ticket esté activo, y no diga que unos rangos pueden seguir entrando tras el cierre: el ticket no salta el horario. Con `timezone: "America/Costa_Rica"` las horas son locales.

**Registro en consola:** cada comando deja `calendar: [id] /lpa portal nether on → ejecutado` (o `FALLÓ`), y el portal confirma `portal: nether → ABIERTO (por CONSOLE)`. Con `announce-after-commands: true`, si un comando no existe o da error, **no se anuncia**.

**Reinicios fuera de horario (`catch-up`):** si el servidor se apaga a las 13:00 y vuelve a las 15:00, el Nether se quedaría abierto. Con `catch-up.enabled: true`, al arrancar (tras `delay-seconds`) se ejecutan **solo los comandos**, sin avisos, de la entrada más reciente de cada `sync-group` (aquí `cierre_manana`). También a mano: `/lpa calendar sync`.

#### Cómo configurar una entrada

```yaml
discord:
  webhook: ""                 # vacío = webhook del núcleo
  image: ""
  title: "Aviso del servidor" # título por defecto del embed

entries:
  cierre_manana:              # id interno (no se muestra en Discord)
    enabled: true
    time: "20:00"
    days: [FRI]
    message:
      chat: "&cEl servidor cierra mañana."
      discord: true
      discord-title: "Cierre del servidor"   # ← título bonito en Discord
      discord-image: "https://cdn.ejemplo.com/cierre.png"
      # discord-webhook: "https://discord.com/api/webhooks/..."  # otro canal
      title: "&cCierre"
      subtitle: "&7Mañana 10:00"
    commands:
      - "say Recuerden el cierre"
```

**Prioridad del título Discord:** `discord-title` → `title` del mensaje → `discord.title` global. **Nunca** se usa el id feo (`cierre_manana`).

**Prioridad webhook / imagen:** campo de la entrada → `discord.*` global → webhook del núcleo.

<a id="sandbox"></a>

### Sandbox (`sandbox`)

Un moderador activa el sandbox a un jugador: pasa a **creativo con el inventario vacío** (su inventario real queda guardado y vuelve intacto al salir) y con límites. Sirve para sacar objetos del inventario creativo y construir sin riesgo, aunque el servidor tenga mods con mochilas o baúles.

**Activar:** `/lpa modules enable sandbox`  
**Ajustes:** `settings/sandbox.yml`  
**Permiso:** `losperris.sandbox.admin`

#### Comandos (consola incluida)

| Comando | Qué hace |
|---|---|
| `/lpa sandbox` / `list` | Quién está en sandbox |
| `/lpa sandbox <jugador> [on\|off]` | Activa o quita el sandbox (sin `on\|off` lo alterna) |
| `/lpa sandbox @a [on\|off]` | A todos los conectados (los moderadores se excluyen al activar) |
| `/lpa sandbox probe [on\|off]` | Registra qué inventarios se abren (ver «Mods» abajo) |
| `/lpa sandbox reload` | Recarga `sandbox.yml` sin sacar a nadie |

#### Qué pasa al entrar y salir

1. El inventario completo (hotbar, mochila, armadura, mano secundaria) se guarda **en memoria** y en `plugins/LosPerrisExtras/sandbox/<uuid>.yml`. Si no se puede escribir la copia, el sandbox **no se activa**.
2. El jugador pasa a creativo, con inventario vacío, brillo (`glow`) y los permisos de `permissions.grant`/`deny`, y se ejecutan los `commands.on-enter` (útil para un grupo de LuckPerms).
3. Al salir (comando, desconexión con `end-on-quit`, apagado con `restore-on-disable`, o cambio de modo de juego por otro plugin) se devuelve el inventario desde la memoria —con los datos de mods intactos— y se borra la copia. Si el servidor se cae, al reconectar se recupera desde el disco.
4. Sin moderadores conectados (`require-moderator-online`) todos salen del sandbox.

#### Mods (mochilas, baúles, máquinas)

No hace falta conocer cada mod: el sandbox **deniega por defecto**.

- **Inventarios:** se cierra todo inventario cuyo tipo no esté en `allowed-inventories` (por defecto solo `PLAYER`, `CRAFTING` y `CREATIVE`), sea de Minecraft o de un mod. Si el mod cancela el cierre, se fuerza un tick después.
- **Objetos, bloques y entidades de mods:** `modded-items: true` rechaza todo lo que no sea del espacio de nombres `minecraft` (salvo `allowed-mods`): no se sacan del menú creativo, ni se colocan, ni se usan, ni se golpean. Las mochilas de mods quedan fuera aunque no sepamos su nombre. Además `deny-items` bloquea por nombre (`*BACKPACK*`, `ENDER_CHEST`, hoppers, bloques de comandos…).
- **Más fugas cerradas:** no se puede tirar ni recoger objetos, ni usar huevos de aparición, ni poner objetos con bloques con datos, ni romper bloques con inventario, ni tocar marcos, soportes de armadura o vagonetas con cofre, ni hacer PvP. Al morir no se suelta nada.

**Para descubrir qué usa cada mod:** con un moderador **fuera** del sandbox, `/lpa sandbox probe on`, abra una mochila de cada mod y mire la consola: `sandbox[probe] … tipo=CHEST holder=… título="…"`. Si un mod abre un tipo propio, queda bloqueado solo; si abre `CHEST`, también (porque `CHEST` no está permitido).

**Límites conocidos:** las ranuras de mods como Curios o accesorios **no** forman parte del inventario de Bukkit y no se intercambian; si un mod las ofrece, restrinja esos objetos con `deny-items` o `modded-items`. Probado el diseño en Paper; en servidores híbridos (Mohist, Arclight…) use `probe` y compruebe que cada mochila queda bloqueada antes de abrirlo a jugadores.

Permisos que saltan **una** restricción (nadie los tiene por defecto): `losperris.sandbox.containers`, `.dropitems`, `.spawneggs`, `.mods`.

---

## 6. Problemas frecuentes

| Qué pasa | Qué hacer |
|---|---|
| El addon no arranca | Actualice LosPerrisStatsAPI a **1.6.1+** |
| Un comando no aparece | El módulo está apagado → `/lpa modules enable <id>` |
| Hologramas en ⚠ | Instale DecentHolograms o FancyHolograms y reinicie |
| Discord del calendario/alertas no llega | Active `discord-webhook` en el núcleo o ponga `discord-webhook` propio |
| Portales de jugadores siguen funcionando | Active `portal`, `block-creation` y registre solo los oficiales |
| `/lpx …` | Sigue siendo alias de `/lpa` |

---

## 7. Índice de módulos

| Id | Comando principal | Sección |
|---|---|---|
| `titles` | `/lpa title` | [Títulos](#titles) |
| `quests` | `/lpa quests` | [Misiones](#quests) |
| `evolution` | `/lpa evolucion` | [Evolución](#evolution) |
| `streaks` | `/lpa streak` | [Rachas](#streaks) |
| `playtime` | `/lpa playtime` | [Tiempo activo](#playtime) |
| `seasons` | `/lpa season` | [Temporadas](#seasons) |
| `events` | `/lpa event` | [Eventos](#events) |
| `holograms` | `/lpa holo` | [Hologramas](#holograms) |
| `moderation` | `/lpa mod` | [Moderación](#moderation) |
| `alerts` | `/lpa alerts` | [Alertas](#alerts) |
| `portal` | `/lpa portal` | [Portales](#portal) |
| `calendar` | `/lpa calendar` | [Calendario](#calendar) |
| `sandbox` | `/lpa sandbox` | [Sandbox](#sandbox) |
