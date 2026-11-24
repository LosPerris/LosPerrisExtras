# 📚 Referencia de LosPerrisExtras 1.3

Comandos, placeholders y API HTTP del addon. English: [API_REFERENCE.md](../en/API_REFERENCE.md). Guía: [GUIA.md](GUIA.md).
Lo común (api-key, página pública, dashboard) está en la [referencia del núcleo](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/API_REFERENCE.md).

---

## 🎮 1. Comandos
**Comando:** `/lpa` (el del núcleo; `/losperrisextras` y `/lpx` quedan como alias temporales). Los subcomandos de un módulo apagado no existen.

| Comando | Descripción |
| :--- | :--- |
| `/lpa help` · `/lpa version` | Ayuda del núcleo y del addon juntas (solo lo que usted puede usar); versión del núcleo y de los addons. |
| `/lpa quests` (alias `misiones`) | Misiones diarias y semanales, progreso y tiempo hasta el cambio (módulo `quests`). |
| `/lpa evolucion` (alias `evolution`, `evo`) · `/lpa evolucion ranks` | Su rango, el siguiente con el avance de cada requisito y su recompensa; `ranks` lista todos los rangos (módulo `evolution`). También en `/lpa menu`. |
| `/lpa season` (alias `temporada`) · `/lpa season top <tipo>` · `/lpa season hall` | Temporada actual (lo que usted lleva y su puesto), top de la temporada y salón de la fama (módulo `seasons`). |
| `/lpa title` (alias `titulo`) · `/lpa title set <id>` · `/lpa title clear` | Sus títulos (conseguidos y bloqueados con progreso), elegir el activo o quitarlo (módulo `titles`). También en `/lpa menu`. |
| `/lpa event` (alias `evento`) · `/lpa event list` | Evento en curso con su puesto, o los eventos preparados (módulo `events`). |

| Comando de administración | Permiso | Descripción |
| :--- | :--- | :--- |
| `/lpa modules [módulo]` · `/lpa modules enable\|disable <módulo>` | `losperris.modules` · `losperris.modules.toggle` | Estado de los módulos (del núcleo y del addon) o activarlos/apagarlos en vivo. |
| `/lpa reload` | `losperris.reload` | Recarga el núcleo y el addon (`settings/` y `lang/`). |
| `/lpa quests <jugador>` | `losperris.inspect` | Misiones de otro jugador. |
| `/lpa evolucion <jugador>` | `losperris.evolution.admin` | Evolución de otro jugador. |
| `/lpa evolucion set <jugador> <rango>` · `/lpa evolucion reset <jugador>` | `losperris.evolution.admin` | Poner un rango (sin recompensas; tampoco se darán después) o volver al inicial (borra sus contadores `event:`). Con LuckPerms se aplica el grupo. Si sus estadísticas ya cumplen un rango más alto, vuelve a subir en la próxima revisión, sin repetir recompensas. |
| `/lpa mod <warn\|kick\|mute\|unmute\|ban\|unban> <jugador> [duración] [motivo]` | `losperris.moderation` | Sanciones (módulo `moderation`). Duración en `mute`/`ban`: `30s`, `10m`, `1h30m`, `7d`, `1w` o `perm`. |
| `/lpa mod history <jugador>` | `losperris.moderation` | Historial de sanciones. |
| `/lpa season end` · `/lpa season rename <nombre>` | `losperris.seasons.admin` | Terminar la temporada ya (archivo, premios, salón de la fama y nueva temporada) o renombrar la actual. |
| `/lpa title give\|take <jugador> <id>` | `losperris.titles.admin` | Dar o quitar un título manualmente. |
| `/lpa event start <preset\|estadística> [duración] [nombre]` | `losperris.events.admin` | Empezar un evento (p. ej. `/lpa event start mineria` o `/lpa event start kills 30m Duelo`). |
| `/lpa event stop` · `/lpa event cancel` | `losperris.events.admin` | Terminar el evento con premios y anuncio, o cancelarlo sin premios. |
| `/lpa holo create <id> <estadística\|event> [alltime\|weekly\|monthly\|season] [tamaño]` | `losperris.holograms.admin` | Holograma de ranking donde usted está (DecentHolograms o FancyHolograms). |
| `/lpa holo remove\|move\|refresh <id>` · `/lpa holo list` | `losperris.holograms.admin` | Borrar, mover a su posición, actualizar o listar hologramas. |

---

## 🏷️ 2. Placeholders (PlaceholderAPI)
Usan el mismo prefijo que el núcleo y necesitan su módulo `placeholders`.
- Evolución: `%losperrisapi_evolution_rank%` (nombre con colores), `evolution_rank_id`, `evolution_position`, `evolution_total`, `evolution_next` (o «MÁX»), `evolution_next_id`, `evolution_percent` (0–100 hacia el siguiente), `evolution_progress` (barra de 20 con %)
- Misiones: `%losperrisapi_quests_completed%`, `quests_daily_done`, `quests_daily_total`, `quests_daily_reset`, `quests_weekly_done`, `quests_weekly_total`, `quests_weekly_reset`
- Rachas: `%losperrisapi_streak_current%`, `streak_best`, `streak_next_reward`
- Tiempo activo (sin AFK): `%losperrisapi_playtime_active%`, `playtime_next`
- Temporada: `%losperrisapi_season_name%`, `season_number`, `season_time_left`, `season_days_left`, `season_<tipo>` (lo ganado), `season_rank_<tipo>`, `season_<tipo>_<pos>_<name|value>`
- Títulos: `%losperrisapi_title%` (con `titles.format`), `title_name`, `title_id`, `titles_unlocked`, `titles_total`
- Evento: `%losperrisapi_event_active%`, `event_name`, `event_stat`, `event_time`, `event_score`, `event_rank`, `event_<pos>_<name|value>`

**TAB:** con PlaceholderAPI, p. ej. `tabprefix: "%losperrisapi_evolution_rank% &r"` en `groups.yml` de TAB, o en un scoreboard `Rango: %losperrisapi_evolution_rank%` y `Siguiente: %losperrisapi_evolution_next% (%losperrisapi_evolution_percent%%)`. Si TAB pide los placeholders desde otro hilo, el porcentaje usa los valores guardados (puede ir unos segundos por detrás); el rango siempre es el actual.

Las variables de los textos de cada módulo: [variables del núcleo](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/variables/README.md).

---

## 🌐 3. API HTTP
Las rutas se sirven en el servidor web del núcleo y usan su api-key. Solo existen con el addon y el módulo activos; si no, `404`.

| Endpoint | Respuesta |
| :--- | :--- |
| `/api/quests?name=X&lang=es` | Misiones `{daily, weekly, completed_total}` con progreso, objetivo, recompensas y `resets_at` (módulo `quests`). Cada misión trae `percent` (total) y `objectives` (`objective`, `description`, `progress`, `goal`, `progress_text`, `goal_text`, `percent`, `done` por objetivo); con varios objetivos `progress`/`goal` es el avance total (0–1 sobre 1) y `progress_text`/`goal_text` el porcentaje. El perfil las incluye en `quests`. |
| `/api/evolution?name=X&lang=es` | Rangos `{ranks[{id, name, position, icon, rewards, objectives[{objective, description, goal, goal_text}]}], total}`; con `name`, además `rank`, `rank_name`, `position`, `max`, `percent` y `next` (el siguiente rango con `objectives` que añaden `progress`, `progress_text`, `percent`, `done`). El perfil lo incluye en `evolution` (módulo `evolution`). |
| `/api/seasons?name=X&limit=10` | Temporada `{name, number, schedule, start, end, now, stats, boards, hall[]}` y, con `name`, `player` (lo ganado y su puesto) (módulo `seasons`). |
| `/api/events?name=X&lang=es` | Evento `{active{id, name, stat, start, end, participants, top[]}, presets[], history[], max_duration}`; con `name`, `player` (módulo `events`). |
| `/api/titles?name=X&lang=es` | Títulos `{titles[{id, name, kind, icon, stat, value, season_top, owned}]}`; con `name`, `active` y `active_name`. El perfil incluye `title`. |

Con `streaks` y `playtime`, el perfil (`/api/profile`) añade `login_streak`, `best_login_streak` y `active_playtime` (segundos sin AFK).

| Método | Ruta de administración | Cuerpo (JSON, `Content-Type: application/json`) | Respuesta |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/sanctions?player=X` | — | `{player, muted, muted_until?, banned, banned_until?, warnings, history[]}` (más reciente primero). |
| `POST` | `/api/admin/moderation` | `{"action":"warn\|kick\|mute\|unmute\|ban\|unban","player","duration"?,"reason"?}` | Aplica la sanción (motivo ≤ 200). 404 si el jugador no existe; 409 si `kick` y no está conectado o `unmute`/`unban` sin sanción activa. |
| `GET` | `/api/admin/alerts` | — | `{tps, memory_percent, database_ok, active[], thresholds, recent[]}`. |
| `POST` | `/api/admin/season/end` | `{}` | Termina la temporada (202). 409 si ya se está terminando. |
| `POST` | `/api/admin/event/start` | `{"what","duration"?,"name"?}` | `what` = preset o estadística (1–32); nombre ≤ 48. 200 `{"ok": true}`, 409 si ya hay uno, 400 si no es válido. |
| `POST` | `/api/admin/event/stop` | `{"cancel"?:false}` | Termina el evento con premios y anuncio (`cancel: true`, sin premios). 409 si no hay evento. |

**Página pública** (módulo `public-page` del núcleo): secciones `seasons`, `events` y `titles` → `/api/public/seasons`, `/api/public/events`, `/api/public/titles`.

**Dashboard:** con el addon aparecen las páginas de temporadas y eventos, las misiones, la evolución (núcleo 1.5.1), el título y las sanciones en el perfil, y en Admin terminar la temporada, eventos, moderación y alertas (según los módulos activos, `summary.modules`).

---

## 🎯 4. Cómo funciona cada módulo
- **Misiones** (`quests`): `daily-count`/`weekly-count` elegidas al azar por periodo (iguales para todos), objetivos `stat:<estadística>` o `event:<break|place|kill|craft|consume|fish|enchant|chat>[:<filtro>]`; uno por misión (`objective` + `amount`) o varios con `objectives` (se completa al cumplir todos).
- **Evolución** (`evolution`): rangos en orden (el primero es el inicial); se sube de uno en uno al cumplir todos los requisitos del siguiente (`objectives` con la sintaxis de las misiones, contados de por vida; los `event:` desde que se activa el módulo). Se revisa al entrar y cuando cambia una estadística que avisa (bajas, muertes, criaturas, `blocks_broken`) o un evento; las demás (`play_time`, distancia...) cada `check-seconds`, solo si algún rango las usa, y cada revisión mira solo el rango siguiente. Recompensas una vez por rango (`rewarded` guardado). Con LuckPerms ejecuta `luckperms.command` (de serie `lp user {uuid} parent settrack {track} {group}`) en el track `luckperms.track`; sin LuckPerms solo rangos y recompensas. Para otros plugins publica `EvolutionRankUpEvent(uuid, name, from, to, rewarded)` en el bus del núcleo.
- **Rachas** (`streaks`): +1 por día seguido con conexión; premios por día en `rewards`, repetidos cada `cycle-days`.
- **Tiempo activo** (`playtime`): premio cada `every-hours` horas jugadas, sin contar AFK (usa el módulo `afk` del núcleo).
- **Temporadas** (`seasons`): cuentan lo ganado desde su inicio (`schedule`: `monthly`, `weekly`, `<N>d` o `manual`); al terminar se archivan, se entregan los premios por puesto, se guardan en el salón de la fama y empieza otra.
- **Títulos** (`titles`): por estadística (`stat` + `value`), por quedar en el top N de una temporada (`season-top`) o por permiso. El jugador elige el activo; `%title%` lo muestra en chat, TAB o scoreboard, y aparece en el perfil web y en el bot de Discord.
- **Eventos** (`events`): competición corta sobre una estadística; bossbar, scoreboard (`scoreboard.event-lines` del núcleo) y web en vivo; al terminar, premios por puesto y anuncio en el juego y en Discord.
- **Hologramas** (`holograms`): tops totales, semanales, mensuales, de temporada o del evento con DecentHolograms o FancyHolograms. Sin ellos el módulo no hace nada.
- **Moderación** (`moderation`): sanciones con duración e historial en `data/sanctions/`.
- **Alertas** (`alerts`): TPS, memoria y base de datos con espera y cooldown; web, juego y Discord (webhook del núcleo).

---

## 💾 5. Datos
Todo en `plugins/LosPerrisExtras/data/`: temporadas en `seasons/`, eventos en `events/`, hologramas en `holograms.json` y sanciones en `sanctions/`. Misiones, evolución (`evolution`: `rank`, `rewarded`, `counters`), rachas, tiempo activo y títulos se guardan con los datos del jugador del núcleo (JSON, MySQL o PostgreSQL).

---
© 2026 LosPerrisExtras • [Web](https://losperris.site)
