# LosPerrisExtras 1.5 reference

Commands, placeholders and HTTP API. Español: [API_REFERENCE.md](../es/API_REFERENCE.md). Full guide: [GUIDE.md](GUIDE.md).  
Core: https://github.com/LosPerris/LosPerrisStatsAPI · Addon: https://github.com/LosPerris/LosPerrisExtras · Site: https://losperris.site  
Shared parts (api-key, public page, dashboard): [core reference](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/API_REFERENCE.md).

---

## 🎮 1. Commands
**Command:** `/lpa` (the core one; `/losperrisextras` and `/lpx` stay as temporary aliases). Subcommands of a disabled module do not exist.

| Command | Description |
| :--- | :--- |
| `/lpa help` · `/lpa version` | Core and addon help together (only what you can use); core and addon versions. |
| `/lpa quests` (alias `misiones`) | Daily and weekly quests, progress and time until reset (`quests` module). |
| `/lpa evolucion` (aliases `evolution`, `evo`) · `/lpa evolucion ranks` | Your rank, the next one with each requirement's progress and its reward; `ranks` lists every rank (`evolution` module). Also in `/lpa menu`. |
| `/lpa season` (alias `temporada`) · `/lpa season top <type>` · `/lpa season hall` | Current season (what you earned and your rank), season top and hall of fame (`seasons` module). |
| `/lpa title` (alias `titulo`) · `/lpa title set <id>` · `/lpa title clear` | Your titles (earned and locked with progress), choose the active one or clear it (`titles` module). Also in `/lpa menu`. |
| `/lpa event` (alias `evento`) · `/lpa event list` | Running event with your rank, or the prepared events (`events` module). |

| Admin command | Permission | Description |
| :--- | :--- | :--- |
| `/lpa modules [module]` · `/lpa modules enable\|disable <module>` | `losperris.modules` · `losperris.modules.toggle` | Module state (core and addon), or turn them on/off live. |
| `/lpa reload` | `losperris.reload` | Reloads the core and the addon (`settings/` and `lang/`). |
| `/lpa quests <player>` | `losperris.inspect` | Another player's quests. |
| `/lpa evolucion <player>` | `losperris.evolution.admin` | Another player's evolution. |
| `/lpa evolucion set <player> <rank>` · `/lpa evolucion reset <player>` | `losperris.evolution.admin` | Set a rank (no rewards, and they will not be given later) or go back to the start rank (clears the `event:` counters). With LuckPerms the group is applied. If the player's stats already meet a higher rank, they climb again on the next check, without repeating rewards. |
| `/lpa mod <warn\|kick\|mute\|unmute\|ban\|unban> <player> [duration] [reason]` | `losperris.moderation` | Sanctions (`moderation` module). Duration for `mute`/`ban`: `30s`, `10m`, `1h30m`, `7d`, `1w` or `perm`. |
| `/lpa mod history <player>` | `losperris.moderation` | Sanction history. |
| `/lpa season end` · `/lpa season rename <name>` | `losperris.seasons.admin` | End the season now (archive, rewards, hall of fame and a new season) or rename the current one. |
| `/lpa title give\|take <player> <id>` | `losperris.titles.admin` | Give or take a title manually. |
| `/lpa event start <preset\|stat> [duration] [name]` | `losperris.events.admin` | Start an event (e.g. `/lpa event start mineria` or `/lpa event start kills 30m Duel`). |
| `/lpa event stop` · `/lpa event cancel` | `losperris.events.admin` | End the event with rewards and announcement, or cancel it without rewards. |
| `/lpa holo create <id> <stat\|event> [alltime\|weekly\|monthly\|season] [size]` | `losperris.holograms.admin` | Leaderboard hologram where you stand (DecentHolograms or FancyHolograms). |
| `/lpa holo remove\|move\|refresh <id>` · `/lpa holo list` | `losperris.holograms.admin` | Delete, move to your position, refresh or list holograms. |

---

## 🏷️ 2. Placeholders (PlaceholderAPI)
They use the core's prefix and need its `placeholders` module.
- Evolution: `%losperrisapi_evolution_rank%` (coloured name), `evolution_rank_id`, `evolution_position`, `evolution_total`, `evolution_next` (or "MAX"), `evolution_next_id`, `evolution_percent` (0–100 towards the next), `evolution_progress` (20-segment bar with %)
- Quests: `%losperrisapi_quests_completed%`, `quests_daily_done`, `quests_daily_total`, `quests_daily_reset`, `quests_weekly_done`, `quests_weekly_total`, `quests_weekly_reset`
- Streaks: `%losperrisapi_streak_current%`, `streak_best`, `streak_next_reward`
- Active playtime (no AFK): `%losperrisapi_playtime_active%`, `playtime_next`
- Season: `%losperrisapi_season_name%`, `season_number`, `season_time_left`, `season_days_left`, `season_<type>` (earned), `season_rank_<type>`, `season_<type>_<pos>_<name|value>`
- Titles: `%losperrisapi_title%` (with `titles.format`), `title_name`, `title_id`, `titles_unlocked`, `titles_total`
- Event: `%losperrisapi_event_active%`, `event_name`, `event_stat`, `event_time`, `event_score`, `event_rank`, `event_<pos>_<name|value>`

**TAB:** through PlaceholderAPI, e.g. `tabprefix: "%losperrisapi_evolution_rank% &r"` in TAB's `groups.yml`, or a scoreboard line `Rank: %losperrisapi_evolution_rank%` and `Next: %losperrisapi_evolution_next% (%losperrisapi_evolution_percent%%)`. When TAB asks from another thread the percentage uses saved values (it may lag a few seconds); the rank is always current.

Variables for each module's texts: [core variables](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/README.md).

---

## 🌐 3. HTTP API
Routes are served by the core's web server and use its api-key. They only exist with the addon and the module enabled; otherwise `404`.

| Endpoint | Response |
| :--- | :--- |
| `/api/quests?name=X&lang=en` | Quests `{daily, weekly, completed_total}` with progress, goal, rewards and `resets_at` (`quests` module). Each quest has `percent` (overall) and `objectives` (`objective`, `description`, `progress`, `goal`, `progress_text`, `goal_text`, `percent`, `done` per objective); with several objectives `progress`/`goal` is the overall progress (0–1 out of 1) and `progress_text`/`goal_text` the percentage. The profile includes them in `quests`. |
| `/api/evolution?name=X&lang=en` | Ranks `{ranks[{id, name, position, icon, rewards, objectives[{objective, description, goal, goal_text}]}], total}`; with `name`, also `rank`, `rank_name`, `position`, `max`, `percent` and `next` (the next rank, whose `objectives` add `progress`, `progress_text`, `percent`, `done`). The profile includes it in `evolution` (`evolution` module). |
| `/api/seasons?name=X&limit=10` | Season `{name, number, schedule, start, end, now, stats, boards, hall[]}` and, with `name`, `player` (earned and rank) (`seasons` module). |
| `/api/events?name=X&lang=en` | Event `{active{id, name, stat, start, end, participants, top[]}, presets[], history[], max_duration}`; with `name`, `player` (`events` module). |
| `/api/titles?name=X&lang=en` | Titles `{titles[{id, name, kind, icon, stat, value, season_top, owned}]}`; with `name`, `active` and `active_name`. The profile includes `title`. |

With `streaks` and `playtime`, the profile (`/api/profile`) adds `login_streak`, `best_login_streak` and `active_playtime` (seconds without AFK).

| Method | Admin route | Body (JSON, `Content-Type: application/json`) | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/sanctions?player=X` | — | `{player, muted, muted_until?, banned, banned_until?, warnings, history[]}` (newest first). |
| `POST` | `/api/admin/moderation` | `{"action":"warn\|kick\|mute\|unmute\|ban\|unban","player","duration"?,"reason"?}` | Applies the sanction (reason ≤ 200). 404 if the player does not exist; 409 for `kick` when offline or `unmute`/`unban` with no active sanction. |
| `GET` | `/api/admin/alerts` | — | `{tps, memory_percent, database_ok, active[], thresholds, recent[]}`. |
| `POST` | `/api/admin/season/end` | `{}` | Ends the season (202). 409 if it is already ending. |
| `POST` | `/api/admin/event/start` | `{"what","duration"?,"name"?}` | `what` = preset or stat (1–32); name ≤ 48. 200 `{"ok": true}`, 409 if one is running, 400 if invalid. |
| `POST` | `/api/admin/event/stop` | `{"cancel"?:false}` | Ends the event with rewards and announcement (`cancel: true`, no rewards). 409 if there is no event. |

**Public page** (core `public-page` module): sections `seasons`, `events` and `titles` → `/api/public/seasons`, `/api/public/events`, `/api/public/titles`.

**Dashboard:** with the addon you get the seasons and events pages, quests, evolution (core 1.5.1), title and sanctions in the profile, and in Admin ending the season, events, moderation and alerts (depending on the enabled modules, `summary.modules`).

---

## 🎯 4. How each module works
- **Quests** (`quests`): `daily-count`/`weekly-count` picked at random per period (the same for everyone), goals `stat:<stat>` or `event:<break|place|kill|craft|consume|fish|enchant|chat>[:<filter>]`; one per quest (`objective` + `amount`) or several with `objectives` (completes when all are met).
- **Evolution** (`evolution`): ranks in order (the first is the start rank); players climb one at a time by meeting every requirement of the next one (`objectives` in the quest syntax, lifetime totals; `event:` ones since the module was turned on). Checked on join and when a reporting stat (kills, deaths, mobs, `blocks_broken`) or an event changes; other stats (`play_time`, distance...) every `check-seconds`, only if a rank uses them, and each check only looks at the next rank. Rewards once per rank (`rewarded` is stored). With LuckPerms it runs `luckperms.command` (default `lp user {uuid} parent settrack {track} {group}`) on the `luckperms.track` track; without LuckPerms only ranks and rewards. For other plugins it posts `EvolutionRankUpEvent(uuid, name, from, to, rewarded)` on the core bus.
- **Streaks** (`streaks`): +1 per consecutive day with a login; per-day rewards in `rewards`, repeated every `cycle-days`.
- **Active playtime** (`playtime`): a reward every `every-hours` hours played, AFK not counted (uses the core's `afk` module).
- **Seasons** (`seasons`): count what is earned since they start (`schedule`: `monthly`, `weekly`, `<N>d` or `manual`); when they end they are archived, rank rewards are given, they go to the hall of fame and a new one starts.
- **Titles** (`titles`): by stat (`stat` + `value`), by finishing in a season's top N (`season-top`) or by permission. Players pick the active one; `%title%` shows it in chat, TAB or scoreboard, and it appears in the web profile and the Discord bot.
- **Events** (`events`): a short competition on one stat; bossbar, scoreboard (core `scoreboard.event-lines`) and live web; when it ends, rank rewards and an announcement in game and on Discord.
- **Holograms** (`holograms`): all-time, weekly, monthly, season or event tops with DecentHolograms or FancyHolograms. Without them the module does nothing.
- **Moderation** (`moderation`): sanctions with duration and history in `data/sanctions/`.
- **Alerts** (`alerts`): TPS, memory and database with a sustain delay and cooldown; web, game and Discord (core webhook).

---

## 💾 5. Data
Everything in `plugins/LosPerrisExtras/data/`: seasons in `seasons/`, events in `events/`, holograms in `holograms.json` and sanctions in `sanctions/`. Quests, evolution (`evolution`: `rank`, `rewarded`, `counters`), streaks, playtime and titles are saved with the core's player data (JSON, MySQL or PostgreSQL).

---
© 2026 LosPerrisExtras • [Web](https://losperris.site)
