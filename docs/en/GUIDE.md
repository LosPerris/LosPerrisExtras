# LosPerrisExtras guide

Español: [GUIA.md](../es/GUIA.md)

Addon for [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/GUIDE.md) with quests, rank evolution, titles, streaks, active playtime, seasons, events, holograms, moderation and alerts. For endpoints, placeholders and technical details see the [reference](API_REFERENCE.md).

## 1. Install

1. Needs **LosPerrisStatsAPI 1.5** or newer. Copy `LosPerrisExtras-1.3.jar` into `plugins/` next to the core and start the server.
2. `plugins/LosPerrisExtras/` is created with `config.yml` (banner and a note), `lang/` and `data/`. Its switches are added to the **core** `config.yml`, in the `# ===== LosPerrisExtras =====` group, and ship **off**.
3. Turn on the ones you want with `/lpa modules enable <module>` (or in the core `config.yml` followed by `/lpa reload`). Their settings are created in `settings/<module>.yml` the first time.
4. `/lpa help` lists the commands you can use and `/lpa modules` shows each module's state, next to the core ones. `/lpx` still works as an alias of `/lpa` for now.

If you come from LosPerrisStatsAPI 1.3 there is nothing to do: on start, the core saves a copy to `plugins/LosPerrisStatsAPI/backups/migration-v10-<date>.zip` and moves these modules' settings and data (seasons, events, holograms, sanctions) here. The addon imports the modules you had on.

## 2. Where everything is

| Folder or file | What it is for |
|---|---|
| `config.yml` | Just a note: the switches (`modules:`) live in `LosPerrisStatsAPI/config.yml`, group `# ===== LosPerrisExtras =====` |
| `settings/<module>.yml` | Each module's settings (`quests.yml`, `titles.yml`…). Created when enabled; a disabled module's file is never opened |
| `lang/` | The addon's texts (`es.yml`, `en.yml`) |
| `data/` | `seasons/`, `events/`, `holograms.json` and `sanctions/` |

Language, time zone and message prefix come from LosPerrisStatsAPI. Rewards use the core's system (commands, items and money via Vault).

## 3. Permissions

`losperris.extras.admin` (OPs by default) includes all of them; it is also added to the core's `losperris.admin`.

| Permission | Allows |
|---|---|
| `losperris.inspect` (core) | `/lpa quests <player>` |
| `losperris.evolution.admin` | `/lpa evolucion <player> \| set <player> <rank> \| reset <player>` |
| `losperris.titles.admin` | `/lpa title give\|take <player> <id>` |
| `losperris.seasons.admin` | `/lpa season end \| rename <name>` |
| `losperris.events.admin` | `/lpa event start <preset\|type> [duration] [name] \| stop \| cancel` |
| `losperris.holograms.admin` | `/lpa holo create\|remove\|move\|list\|refresh` |
| `losperris.moderation` | `/lpa mod <action> <player> [duration] [reason]` and sanction notices |
| `losperris.alerts.notify` | Receive TPS, memory and database alerts in game |
| `losperris.title.staff` | Staff titles (no admin permission includes it; give it to whoever needs it) |
| `losperris.modules` · `losperris.modules.toggle` · `losperris.reload` (core) | `/lpa modules`, `/lpa modules enable\|disable`, `/lpa reload` |

## 4. Players

<a id="titles"></a>

### Titles (`titles`)

Titles earned by statistics, by finishing in a season top or by permission. Players choose which one to show and it appears through `%title%` in chat, TAB and scoreboard.

- Enable: `modules.titles: true` in the core `config.yml` or `/lpa modules enable titles` (default: off)
- Settings: `settings/titles.yml` — `titles`: the list of titles and how to earn them; `format / chat-prefix / tab-prefix`: how they are shown
- List: at the end of `settings/titles.yml`, below the settings
- Commands: `/lpa title [set <id>|clear]` (player), `/lpa title give|take <player> <id>` (admin)
- Permissions: `losperris.titles.admin`, `losperris.title.staff`
- Variables: [titles.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/titles.md)

<a id="quests"></a>

### Quests (`quests`)

Daily and weekly quests with rewards. Ships off: review the rewards before enabling it.

- Enable: `modules.quests: true` in the core `config.yml` or `/lpa modules enable quests` (default: off)
- Settings: `settings/quests.yml` — `daily / weekly`: the quests and their rewards
- List: at the end of `settings/quests.yml`, below the settings
- Objectives: one (`objective` + `amount`) or several with `objectives`, each with its own amount; the quest completes when all are met and the reward is given once. The menu, `/lpa quests` and the web show each objective's progress and the overall %:

  ```yaml
  weekly:
    veteran_hunter:
      name: {es: "Veterano cazador", en: "Veteran hunter"}
      objectives:
        - {objective: "stat:play_time", amount: 5}
        - {objective: "stat:mob_kills", amount: 100}
      rewards: ["money:2500"]
  ```
- Commands: `/lpa quests` (player), `/lpa quests <player>` (admin)
- Permissions: `losperris.inspect`
- Variables: [quests.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/quests.md), [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/rewards.md)

<a id="evolution"></a>

### Evolution (`evolution`)

Ranks players climb by meeting requirements, with rewards and an optional LuckPerms track. By default they are dinosaurs for T-Rex Craft: from `velociraptor` (start) to `spinosaurus` (top). Ships off: **the default middle ranks and amounts are an example**; tune them before enabling it.

- Enable: `modules.evolution: true` in the core `config.yml` or `/lpa modules enable evolution` (default: off)
- Settings: `settings/evolution.yml` — `settings`: announcements and how often hours are checked; `luckperms`: track and command; `ranks`: the ranks in order
- Requirements: the same syntax as quests, but counted **for life**. Players climb one rank at a time (a rank is never skipped):

  ```yaml
  ranks:
    velociraptor:            # the first one is the start rank: no requirements
      name: {es: "&aVelociraptor", en: "&aVelociraptor"}
    triceratops:
      group: triceratops     # track group (defaults to the id)
      objectives:
        - {objective: "stat:play_time", amount: 6}        # hours played
        - {objective: "stat:blocks_broken", amount: 5000} # blocks broken (core stat)
        - {objective: "stat:mob_kills", amount: 200}
      rewards: ["money:1500", "item:IRON_INGOT:16"]
  ```
- Rewards: once per rank; the highest rewarded rank is stored, so neither `set`/`reset` nor climbing again repeats them.
- LuckPerms (optional): create the track with the groups in the same order, e.g. `/lp createtrack dinosaurios` and `/lp track dinosaurios append velociraptor` (and so on for each group). On rank-up it runs `lp user {uuid} parent settrack dinosaurios <group>`, which puts the player exactly in the rank's group without touching their other groups (change it in `luckperms.command`, e.g. to `lp user {player} promote {track}`). Without LuckPerms ranks are saved and rewards given; the console says so on enable.
- When it checks: on join, when kills, deaths, mobs or blocks broken change, and on every `event:` objective. Hours and other stats with no change event are checked every `check-seconds` (60), only if a rank uses them.
- When you turn it on, players who already meet several ranks climb them all on join and get each rank's rewards.
- Commands: `/lpa evolucion [ranks]` (player), `/lpa evolucion <player> | set <player> <rank> | reset <player>` (admin). Also in `/lpa menu`, the web profile and `/api/evolution`
- Permissions: `losperris.evolution.admin`
- TAB / scoreboard: `%losperrisapi_evolution_rank%`, `%losperrisapi_evolution_next%`, `%losperrisapi_evolution_percent%`, `%losperrisapi_evolution_progress%` (full list in the [reference](API_REFERENCE.md#%EF%B8%8F-2-placeholders-placeholderapi))

<a id="streaks"></a>

### Streaks (`streaks`)

Streak of consecutive login days with a reward for each day of the cycle. Ships off.

- Enable: `modules.streaks: true` in the core `config.yml` or `/lpa modules enable streaks` (default: off)
- Settings: `settings/streaks.yml` — `cycle-days`: days in the cycle before it restarts; `rewards`: reward for each day
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/rewards.md)

<a id="playtime"></a>

### Playtime (`playtime`)

Reward every N hours of active play (AFK time does not count). Ships off.

- Enable: `modules.playtime: true` in the core `config.yml` or `/lpa modules enable playtime` (default: off)
- Settings: `settings/playtime.yml` — `every-hours`: how many hours between rewards; `rewards`: what is given
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/rewards.md)

## 5. Competition

<a id="seasons"></a>

### Seasons (`seasons`)

Seasons (monthly, weekly, every N days or manual) with their own ranking, rewards per rank and a hall of fame. Ships off because it hands out rewards.

- Enable: `modules.seasons: true` in the core `config.yml` or `/lpa modules enable seasons` (default: off)
- Settings: `settings/seasons.yml` — `schedule`: season length; `rewards`: rewards per rank
- Commands: `/lpa season [top <type>|hall]` (player), `/lpa season end | rename <name>` (admin)
- Permissions: `losperris.seasons.admin`
- Variables: [seasons.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/seasons.md), [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/rewards.md)

<a id="events"></a>

### Events (`events`)

Short competitions, for example "who breaks the most blocks in 1 hour", with a live ranking on the web, the scoreboard and a bossbar. With no event running it costs nothing.

- Enable: `modules.events: true` in the core `config.yml` or `/lpa modules enable events` (default: off)
- Settings: `settings/events.yml` — `presets`: predefined events for `/lpa event start <preset>`; `rewards`: rewards at the end
- Commands: `/lpa event [list]` (player), `/lpa event start <preset|type> [duration] [name] | stop | cancel` (admin)
- Permissions: `losperris.events.admin`
- Variables: [rewards.md](https://github.com/LosPerris/LosPerrisStatsAPI/blob/main/docs/en/variables/rewards.md)

<a id="holograms"></a>

### Holograms (`holograms`)

Ranking holograms (all-time, weekly, monthly, season or event). Needs DecentHolograms or FancyHolograms; without them it shows as ⚠ in `/lpa modules`.

- Enable: `modules.holograms: true` in the core `config.yml` or `/lpa modules enable holograms` (default: off)
- Requires: DecentHolograms / FancyHolograms
- Settings: `settings/holograms.yml` — `provider`: which hologram plugin to use (auto)
- Commands: `/lpa holo create|remove|move|list|refresh` (admin)
- Permissions: `losperris.holograms.admin`

## 6. Staff

<a id="moderation"></a>

### Moderation (`moderation`)

Kick, warn, mute and ban (also temporary) with history, from the game or the dashboard.

- Enable: `modules.moderation: true` in the core `config.yml` or `/lpa modules enable moderation` (default: off)
- Settings: `settings/moderation.yml` — `muted-blocked-commands`: commands blocked for a muted player; `notify-staff`: notify staff
- Commands: `/lpa mod <action> <player> [duration] [reason]` (admin)
- Permissions: `losperris.moderation`

<a id="alerts"></a>

### Alerts (`alerts`)

Warns when TPS drop, memory fills up or the database fails (web, game and Discord).

- Enable: `modules.alerts: true` or `/lpa modules enable alerts`
- Settings: `settings/alerts.yml`
- Permission: `losperris.alerts.notify`

<a id="portal"></a>

### Portals (`portal`)

Enable or block Nether / End portals and return to the Overworld. Bypass permissions work with LuckPerms groups.

- Enable: `modules.portal: true` or `/lpa modules enable portal`
- Settings: `settings/portal.yml`
- Commands: `/lpa portal status | nether|end|overworld-nether|overworld-end on|off`
- Permissions: `losperris.portal.admin`, `losperris.extras.portal.bypass`, `losperris.extras.portal.nether|end|overworld`

<a id="calendar"></a>

### Calendar (`calendar`)

At a given time and days: chat message (optional Discord via the core webhook) + console commands. Can call
`/lpa portal …` or other commands.

- Enable: `modules.calendar: true` or `/lpa modules enable calendar`
- Settings: `settings/calendar.yml` — `timezone`, `entries.<id>.time`, `days`, `message`, `commands`
- Commands: `/lpa calendar list | run <id> | reload`
- Permission: `losperris.calendar.admin`

## 7. Common problems

| What happens | What to do |
|---|---|
| The addon does not start | Install or update LosPerrisStatsAPI to **1.6** or newer (the console says so). |
| `/lpa modules` says "DecentHolograms or FancyHolograms missing" | Install one of them and restart. |
| `/api/quests` (or another addon endpoint) answers 404 | Enable the module with `/lpa modules enable <module>`. |
| Where are `/lpx quests`, `/lpx season`…? | They are now `/lpa quests`, `/lpa season`… (`/lpx` still works as an alias). |
