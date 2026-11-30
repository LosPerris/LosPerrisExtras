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
| `losperris.extras.portal.bypass` | Bypass de portales (solo si `/lpa portal bypass` está ON) |
| `losperris.extras.portal.end` | Usar End aunque esté cerrado |
| `losperris.calendar.admin` | Calendario |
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

#### Comandos (todos admin)

| Comando | Qué hace |
|---|---|
| `/lpa portal` / `status` | Resumen: nº de portales, bloqueos, bypass, End |
| `/lpa portal list` | Lista ids, mundo, coords y destino |
| `/lpa portal create <id> [radio]` | Registra un portal en **su posición** (radio por defecto = `default-radius`) |
| `/lpa portal link <a> <b>` | Vincula ida y vuelta (destino fijo) |
| `/lpa portal unlink <id>` | Quita el destino de ese portal (y el vínculo inverso si apunta aquí) |
| `/lpa portal remove <id>` | Elimina el registro (no rompe bloques del mundo) |
| `/lpa portal info <id>` | Detalle de un portal |
| `/lpa portal tp <id>` | Se teletransporta a ese portal |
| `/lpa portal bypass on\|off` | Si OFF, el permiso `portal.bypass` **no hace nada** |
| `/lpa portal end on\|off` | Abre o cierra portales del End |
| `/lpa portal reload` | Recarga `settings/portal.yml` |

**Protección:** con `protect-official: true`, los jugadores sin admin/bypass no rompen obsidiana/`NETHER_PORTAL` cerca de un portal registrado.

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
| `/lpa calendar reload` | Recarga el YAML |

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
