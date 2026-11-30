# Referencia de LosPerrisExtras 1.5

Comandos, placeholders y API HTTP del addon. English: [API_REFERENCE.md](../en/API_REFERENCE.md). Guía detallada: [GUIA.md](GUIA.md).
Núcleo: https://github.com/LosPerris/LosPerrisStatsAPI · Addon: https://github.com/LosPerris/LosPerrisExtras · Web: https://losperris.site  
Lo común (api-key, página pública, dashboard) está en la [referencia del núcleo](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/es/API_REFERENCE.md).

---

## 1. Comandos

**Base:** `/lpa` (núcleo; `/losperrisextras` y `/lpx` son alias temporales). Si el módulo está apagado, el subcomando no existe.
Explicación paso a paso de cada uno: [GUIA.md](GUIA.md).

| Comando | Módulo | Descripción |
| :--- | :--- | :--- |
| `/lpa help` · `/lpa version` | núcleo | Ayuda (solo lo que puede usar) y versiones |
| `/lpa quests` · `misiones` | quests | Sus misiones diarias/semanales |
| `/lpa evolucion` · `evolution` · `evo` · `ranks` | evolution | Su rango / lista de rangos |
| `/lpa title` · `set` · `clear` | titles | Ver, equipar o quitar título |
| `/lpa streak` · `racha` | streaks | Racha actual, mejor y próximo premio |
| `/lpa playtime` · `tiempo` | playtime | Horas activas y próximo premio |
| `/lpa season` · `top` · `hall` | seasons | Temporada, top y salón de la fama |
| `/lpa event` · `list` | events | Evento activo o presets |

| Comando de administración | Permiso | Descripción |
| :--- | :--- | :--- |
| `/lpa modules …` · `/lpa reload` | `modules` / `reload` | Estado, enable/disable, recarga |
| `/lpa quests <jugador>` | `inspect` | Misiones de otro |
| `/lpa evolucion <jugador\|set\|reset>` | `evolution.admin` | Ver / forzar rango / reset |
| `/lpa title give\|take <jugador> <id>` | `titles.admin` | Dar o quitar título |
| `/lpa season end\|rename` | `seasons.admin` | Cerrar o renombrar temporada |
| `/lpa event start\|stop\|cancel` | `events.admin` | Gestionar eventos |
| `/lpa holo create\|remove\|move\|list\|refresh` | `holograms.admin` | Hologramas de ranking |
| `/lpa mod <kick\|warn\|mute\|unmute\|ban\|unban\|history>` | `moderation` | Sanciones; duración `30s`…`perm` |
| `/lpa alerts` | `alerts.notify` | Estado TPS / memoria / DB |
| `/lpa portal status\|list\|create\|link\|unlink\|remove\|info\|tp\|bypass\|end\|reload` | `portal.admin` | Portales oficiales |
| `/lpa calendar list\|run\|reload` | `calendar.admin` | Calendario de avisos |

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
