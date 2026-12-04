# LosPerrisExtras Guide

Español: [GUIA.md](../es/GUIA.md)

Addon for [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI) **1.6.1+** (Extras JAR **1.5**).
Repo: https://github.com/LosPerris/LosPerrisExtras · Releases: https://github.com/LosPerris/LosPerrisExtras/releases/latest · Site: https://losperris.site

Adds quests, evolution, titles, streaks, active playtime, seasons, events, holograms, moderation, alerts, **portals** and **calendar**.

Every module ships **off**. Enable only what you need. Commands live under `/lpa` (temporary alias: `/lpx`).

Technical reference (placeholders, HTTP API): [API_REFERENCE.md](API_REFERENCE.md).

---

## 1. Install (step by step)

1. Install **LosPerrisStatsAPI 1.6.1+** first.
2. Drop `LosPerrisExtras-1.4.jar` into the server `plugins/` folder.
3. Start (or restart) the server.
4. `plugins/LosPerrisExtras/` is created with `config.yml` (note only), `lang/` and `data/`.
5. Addon switches appear in **`plugins/LosPerrisStatsAPI/config.yml`**, group `# ===== LosPerrisExtras =====`, all `false`.
6. Enable a module:
   - In-game / console: `/lpa modules enable <module>`
   - Or edit the core `config.yml`, then `/lpa reload`
7. The first time you enable a module, `plugins/LosPerrisExtras/settings/<module>.yml` is created.
8. Check `/lpa modules` (status) and `/lpa help` (commands you can use).

### Folders

| Path | What it is |
|---|---|
| `LosPerrisStatsAPI/config.yml` | Switches `modules.quests`, `modules.portal`, etc. |
| `LosPerrisExtras/settings/<module>.yml` | That module’s settings (created when enabled) |
| `LosPerrisExtras/lang/` | Addon texts (es / en) |
| `LosPerrisExtras/data/` | Data: seasons, events, holograms, sanctions… |

### Permissions (summary)

`losperris.extras.admin` (default OP) covers most addon perms and hangs under core `losperris.admin`.

| Permission | What it allows |
|---|---|
| `losperris.inspect` | View another player’s quests |
| `losperris.evolution.admin` | View / set / reset others’ evolution |
| `losperris.titles.admin` | Give or take titles |
| `losperris.title.staff` | Unlock staff-marked titles (not granted by admin alone) |
| `losperris.seasons.admin` | End or rename season |
| `losperris.events.admin` | Start / stop / cancel events |
| `losperris.holograms.admin` | Create and manage holograms |
| `losperris.moderation` | `/lpa mod …` and sanction notices |
| `losperris.alerts.notify` | In-game alerts and `/lpa alerts` |
| `losperris.portal.admin` | Manage official portals and light them |
| `losperris.extras.portal.bypass` | **Admin** portal bypass (only if `/lpa portal bypass` is ON; skips closing and tickets) |
| `losperris.extras.portal.nether` / `.end` / `.overworld` | Access **tickets**: use the official portal while it is **open** (when that gate requires a ticket). They never skip closing. Nobody by default |
| `losperris.calendar.admin` | Calendar |
| `losperris.sandbox.admin` | Enable the sandbox for players |
| `losperris.modules` / `.toggle` / `losperris.reload` | Modules and reload (core) |

---

## 2. Enabling and disabling modules

| Action | Command | What it does |
|---|---|---|
| Status | `/lpa modules` | Lists core + addon modules (on/off / ⚠) |
| One module | `/lpa modules quests` | Detail for that module |
| Enable | `/lpa modules enable quests` | Turns on; creates `settings/quests.yml` if missing |
| Disable | `/lpa modules disable quests` | Turns off; commands and timers stop |
| Reload configs | `/lpa reload` | Reloads core + addon settings and lang |

If a module is off, **its commands do not exist** (Tab will not suggest them).

---

## 3. Players

<a id="titles"></a>

### Titles (`titles`)

Titles earned by stats, season top, or permission. The player picks which one to show (`%losperrisapi_title%`).

**Enable:** `/lpa modules enable titles`  
**Settings:** `settings/titles.yml`

| Command | Who | What it does |
|---|---|---|
| `/lpa title` | Player | Lists owned and locked titles (with progress when applicable) |
| `/lpa title set <id>` | Player | Equips that title (only if owned) |
| `/lpa title clear` | Player | Clears the active title |
| `/lpa title give <player> <id>` | Admin (`titles.admin`) | Grants it even if not unlocked |
| `/lpa title take <player> <id>` | Admin | Removes it |

Aliases: `titulo`, `titles`, `titulos`.

<a id="quests"></a>

### Quests (`quests`)

Daily and weekly quests with rewards. **Review rewards** in `settings/quests.yml` before enabling.

**Enable:** `/lpa modules enable quests`

| Command | Who | What it does |
|---|---|---|
| `/lpa quests` | Player | Daily/weekly list, progress and reset timers |
| `/lpa quests <player>` | Staff (`losperris.inspect`) | Same for another player |

Aliases: `misiones`.

<a id="evolution"></a>

### Evolution (`evolution`)

Lifetime ranks. Completing the next rank’s objectives promotes **one step at a time** and grants rewards once.

**Enable:** `/lpa modules enable evolution`  
**Settings:** `settings/evolution.yml` — sample generic ranks. Edit before opening the server.

| Command | Who | What it does |
|---|---|---|
| `/lpa evolucion` | Player | Current rank, next, % and each requirement |
| `/lpa evolucion ranks` | Player | Lists every rank |
| `/lpa evolucion <player>` | Admin | View another player |
| `/lpa evolucion set <player> <rank>` | Admin | Sets rank **without** rewards |
| `/lpa evolucion reset <player>` | Admin | Back to start; clears `event:` counters |

Aliases: `evolution`, `evo`.

**Note:** on first enable, players who already meet several ranks may climb multiple steps on join (each reward once).

<a id="streaks"></a>

### Streaks (`streaks`)

Each calendar day the player joins (server timezone) adds +1. Missing a day resets to 1. Per-day rewards in `settings/streaks.yml`.

**Enable:** `/lpa modules enable streaks`

| Command | Who | What it does |
|---|---|---|
| `/lpa streak` | Player | Current streak, best, and next reward day |

Aliases: `racha`, `streaks`. Also messages on join when the day counts.

<a id="playtime"></a>

### Active playtime (`playtime`)

Counts **active** seconds (AFK excluded if `exclude-afk: true` and core `afk` is on). Every `every-hours` grants `settings/playtime.yml` rewards.

**Enable:** `/lpa modules enable playtime`

| Command | Who | What it does |
|---|---|---|
| `/lpa playtime` | Player | Active hours and time until next reward |

Aliases: `tiempo`, `tiempoactivo`.

---

## 4. Competition

<a id="seasons"></a>

### Seasons (`seasons`)

Own ranking (monthly / weekly / every N days / manual), place rewards, hall of fame.

**Enable:** `/lpa modules enable seasons`  
Configure `rewards` in `settings/seasons.yml` (empty by default) before ending a season.

| Command | What it does |
|---|---|
| `/lpa season` | Name, time left, your gains and place |
| `/lpa season top <type>` | Season leaderboard for that stat |
| `/lpa season hall` | Hall of fame |
| `/lpa season end` | Admin: end season (rewards, announce, archive, start next) |
| `/lpa season rename <name>` | Admin: rename current season |

Aliases: `temporada`, `seasons`. Admin needs `losperris.seasons.admin`.

<a id="events"></a>

### Events (`events`)

Short contests (e.g. most blocks in 1 hour) with bossbar and live ranking.

**Enable:** `/lpa modules enable events`

| Command | What it does |
|---|---|
| `/lpa event` | Active event: name, time, your score and rank |
| `/lpa event list` | Available presets |
| `/lpa event start <preset\|stat> [duration] [name]` | Admin: start. Ex: `/lpa event start mineria` |
| `/lpa event stop` | Admin: end with rewards |
| `/lpa event cancel` | Admin: cancel **without** rewards |

Aliases: `evento`, `events`. Only **one** event at a time.

<a id="holograms"></a>

### Holograms (`holograms`)

Floating leaderboards. **Requires** DecentHolograms or FancyHolograms.

| Command | What it does |
|---|---|
| `/lpa holo create <id> <stat\|event> [period] [size]` | Creates at **your feet**. Period: `alltime` (default), `weekly`, `monthly`, `season` |
| `/lpa holo remove <id>` | Deletes |
| `/lpa holo move <id>` | Moves to your position |
| `/lpa holo list` | Lists ids |
| `/lpa holo refresh` | Forces text refresh |

**Example:** stand at spawn → `/lpa holo create top_kills player_kills weekly 10`

---

## 5. Staff

<a id="moderation"></a>

### Moderation (`moderation`)

| Command | What it does |
|---|---|
| `/lpa mod kick <player> [reason]` | Kick (must be online) |
| `/lpa mod warn <player> [reason]` | Warning (logged) |
| `/lpa mod mute <player> <duration> [reason]` | Mute |
| `/lpa mod unmute <player> [reason]` | Unmute |
| `/lpa mod ban <player> <duration> [reason]` | Ban (`perm` allowed) |
| `/lpa mod unban <player> [reason]` | Unban |
| `/lpa mod history <player>` | Sanction history |

Durations: `30s`, `10m`, `1h`, `1h30m`, `7d`, `1w`, `perm`.

<a id="alerts"></a>

### Alerts (`alerts`)

Watches TPS, memory and database. Notifies web, staff chat and Discord with **readable titles**.

| Command | Who | What it does |
|---|---|---|
| `/lpa alerts` | Staff (`alerts.notify`) | Shows TPS, memory % and DB status |

Optional: `notify.discord-webhook` / `discord-image` in `settings/alerts.yml`.

<a id="portal"></a>

### Portals (`portal`)

Only **registered** portals work. Players may place obsidian but cannot light or travel through unofficial ones. Travel uses a **fixed destination** (no 8:1). Minecraft will not generate portals on travel.

#### Recommended setup (spawn ↔ Nether)

1. Build and **light** the spawn portal (admin or bypass ON).
2. Stand in it: `/lpa portal create spawn`
3. Light the Nether arrival portal: `/lpa portal create nether_hub`
4. Link: `/lpa portal link spawn nether_hub`

#### Access per dimension: open/closed + ticket

Each dimension is a "gate" with **two independent switches** in `settings/portal.yml`:

| Gate | Command | YAML section | Controls |
|---|---|---|---|
| Nether | `nether` | `nether` | Entering the Nether |
| End | `end` | `end` | Entering the End |
| Return from Nether | `overworld-nether` | `overworld-from-nether` | Going back from the Nether to the Overworld |
| Return from End | `overworld-end` | `overworld-from-end` | Going back from the End to the Overworld |

- **Open / closed** (`enabled`, command `<gate> on|off`): driven by the calendar. **Closed = nobody gets in, not even with a ticket.** Closing always wins.
- **Ticket** (`bypass.enabled`, command `<gate> bypass on|off`): when ON, with the gate open only holders of `bypass.permission` pass (e.g. via LuckPerms). When OFF, the open portal is public.

| Gate open | Ticket required | Player has permission | Result |
|---|---|---|---|
| Yes | Yes | Yes | Allowed |
| Yes | Yes | No | Denied (`bypass.deny-message`) |
| Yes | No | Anyone | Allowed |
| No | Anyone | Anyone | Denied (`deny-message`) |

The ticket does **not** allow entering out of hours, lighting unofficial portals, breaking official ones, or skipping the fixed destination. Opening/closing never touches registered portals or their links. Closing the Nether does not stop players coming back (different gate: `overworld-nether`).

```yaml
nether:
  enabled: true                 # open (driven by the calendar)
  deny-message: "&cThe Nether is closed."
  bypass:
    enabled: true               # require ticket
    permission: "losperris.extras.portal.nether"
    deny-message: "&cYou do not have access to the Nether portal."
```

Grant the ticket with LuckPerms (the group is only an example): `/lp group velociraptor permission set losperris.extras.portal.nether true`. Permissions: `losperris.extras.portal.nether`, `.end`, `.overworld` (default: **nobody**, operators included).

**General (admin) bypass:** `/lpa portal bypass on|off` and the global `bypass.enabled` (**off by default**). It is a different thing: with `losperris.extras.portal.bypass` it lets staff light, break and travel outside official portals and skips closing and tickets. Do not give it to players. Having `losperris.portal.admin` does **not** grant a ticket nor skip the schedule.

**Upgrading from 1.5:** if `nether`/`end` in your `portal.yml` have no `bypass:` block, it is added on start with the ticket **required** (as in the template). To keep it public for now: `/lpa portal nether bypass off` and `/lpa portal end bypass off`. The old `bypass-permission` key is honored as the permission. "The permission opens a closed End" no longer exists: closing wins.

#### Commands (all admin; console and calendar work too)

| Command | What it does |
|---|---|
| `/lpa portal` / `status` | Summary: Nether/End open or closed, tickets, returns, portal count, locks, protection, general bypass |
| `/lpa portal nether on\|off` | Open/close entering the Nether (only `nether.enabled`) |
| `/lpa portal end on\|off` | Open/close entering the End (only `end.enabled`) |
| `/lpa portal overworld-nether on\|off` | Open/close the Nether → Overworld return |
| `/lpa portal overworld-end on\|off` | Open/close the End → Overworld return |
| `/lpa portal <gate> bypass on\|off` | Require the ticket of **that** gate or not (does not change opening) |
| `/lpa portal <gate>` | Show that gate's state and ticket |
| `/lpa portal list` | All portals |
| `/lpa portal create <id> [radius]` | Register at **your location** |
| `/lpa portal link <a> <b>` | Two-way fixed link |
| `/lpa portal unlink <id>` | Clear destination |
| `/lpa portal remove <id>` | Unregister (does not break world blocks) |
| `/lpa portal info <id>` | Details |
| `/lpa portal tp <id>` | Teleport there |
| `/lpa portal bypass on\|off` | General admin bypass (not the ticket); when OFF, `portal.bypass` does **nothing** |
| `/lpa portal reload` | Reload YAML |

Open/ticket changes apply **instantly**, are saved to `portal.yml` **only in their own block** (comments and portals untouched) and are logged: `portal: nether → ABIERTO (por CONSOLE)`.

**Validation order when crossing:** 1) the source portal is registered, 2) it has a valid destination, 3) the target dimension is open, 4) the ticket is held if required, 5) travel is allowed. A registered, linked portal does **not** skip the dimension rules.

<a id="calendar"></a>

### Calendar (`calendar`)

At a given time and days: chat, title, Discord and/or console commands.

| Command | What it does |
|---|---|
| `/lpa calendar` / `list` | List entries |
| `/lpa calendar run <id>` | Run that entry **now** (test) |
| `/lpa calendar sync` | Restore scheduled state: runs only the commands of the latest entry of each `sync-group` |
| `/lpa calendar reload` | Reload YAML |

#### Opening and closing dimensions (Nether / End)

The calendar **only opens and closes**; it never touches tickets. Commands run as the console:

```yaml
announce-after-commands: true   # commands first; the announcement goes out only if they worked
catch-up:
  enabled: true                 # on start, restore the right state (see below)
  delay-seconds: 10
entries:
  morning_open:
    time: "08:00"
    sync-group: dimensions      # entries driving the same state share a group
    message:
      chat: "&aNether and End are open for authorized players."
      discord: true
      discord-title: "Portals open"
    commands: ["lpa portal nether on", "lpa portal end on"]
  morning_close:
    time: "14:00"
    sync-group: dimensions
    message:
      chat: "&cNether and End are closed."
    commands: ["lpa portal nether off", "lpa portal end off"]
```

Announce "for **authorized** players" when the ticket is on, and do not say some ranks can keep entering after closing: the ticket does not skip the schedule. With `timezone: "America/Costa_Rica"` times are local.

**Console log:** every command logs `calendar: [id] /lpa portal nether on → ejecutado` (or `FALLÓ`), and the portal confirms `portal: nether → ABIERTO (por CONSOLE)`. With `announce-after-commands: true`, if a command is unknown or errors, **nothing is announced**.

**Restarts outside the schedule (`catch-up`):** if the server stops at 13:00 and comes back at 15:00, the Nether would stay open. With `catch-up.enabled: true`, on start (after `delay-seconds`) **only the commands**, no announcements, of the most recent entry of each `sync-group` are run (here `morning_close`). Also by hand: `/lpa calendar sync`.

```yaml
entries:
  server_closing:                 # internal id only
    enabled: true
    time: "20:00"
    days: [FRI]
    message:
      chat: "&cServer closes tomorrow."
      discord: true
      discord-title: "Server closing"   # ← nice Discord title
      discord-image: "https://cdn.example.com/closing.png"
```

Discord title order: `discord-title` → message `title` → `discord.title`. **Never** the raw id.  
Webhook/image: entry → global `discord.*` → core webhook.

<a id="sandbox"></a>

### Sandbox (`sandbox`)

A moderator enables the sandbox for a player: they switch to **creative with an empty inventory** (their real inventory is stored and returns untouched on exit) and with limits. Use it to take items from the creative inventory and build safely, even when the server has mods with backpacks or chests.

**Enable:** `/lpa modules enable sandbox`  
**Settings:** `settings/sandbox.yml`  
**Permission:** `losperris.sandbox.admin`

#### Commands (console too)

| Command | What it does |
|---|---|
| `/lpa sandbox` / `list` | Who is in the sandbox |
| `/lpa sandbox <player> [on\|off]` | Enable or remove the sandbox (without `on\|off` it toggles) |
| `/lpa sandbox @a [on\|off]` | Everyone online (moderators are skipped when enabling) |
| `/lpa sandbox probe [on\|off]` | Log which inventories get opened (see "Mods" below) |
| `/lpa sandbox reload` | Reload `sandbox.yml` without removing anyone |

#### What happens on enter and exit

1. The whole inventory (hotbar, main, armor, off-hand) is kept **in memory** and in `plugins/LosPerrisExtras/sandbox/<uuid>.yml`. If the backup cannot be written, the sandbox is **not** enabled.
2. The player becomes creative with an empty inventory, glowing (`glow`) and with the `permissions.grant`/`deny` permissions, and `commands.on-enter` run (handy for a LuckPerms group).
3. On exit (command, disconnect with `end-on-quit`, shutdown with `restore-on-disable`, or a game mode change by another plugin) the inventory comes back from memory — mod data intact — and the backup is deleted. If the server crashes, it is recovered from disk on the next join.
4. With no moderator online (`require-moderator-online`) everybody leaves the sandbox.

#### Mods (backpacks, chests, machines)

You do not need to know each mod: the sandbox **denies by default**.

- **Inventories:** every inventory whose type is not in `allowed-inventories` (default only `PLAYER`, `CRAFTING` and `CREATIVE`) is closed, whether it is vanilla or from a mod. If a mod ignores the cancel, it is force-closed one tick later.
- **Mod items, blocks and entities:** `modded-items: true` rejects everything outside the `minecraft` namespace (except `allowed-mods`): it cannot be taken from the creative menu, placed, used or hit. Mod backpacks are out even if we do not know their name. `deny-items` also blocks by name (`*BACKPACK*`, `ENDER_CHEST`, hoppers, command blocks…).
- **Other leaks closed:** no dropping or picking up items, no spawn eggs, no items carrying block data, no breaking blocks with inventories, no item frames, armor stands or chest minecarts, no PvP. Nothing drops on death.

**To find out what each mod uses:** with a moderator **outside** the sandbox, run `/lpa sandbox probe on`, open one backpack of each mod and read the console: `sandbox[probe] … tipo=CHEST holder=… título="…"`. A mod with its own type is blocked automatically; one that opens `CHEST` too (because `CHEST` is not allowed).

**Known limits:** slots from mods such as Curios or accessories are **not** part of the Bukkit inventory and are not swapped; if a mod offers them, restrict those items with `deny-items` or `modded-items`. The design was built against Paper; on hybrid servers (Mohist, Arclight…) use `probe` and check that every backpack is blocked before opening it to players.

Permissions that skip **one** restriction (nobody has them by default): `losperris.sandbox.containers`, `.dropitems`, `.spawneggs`, `.mods`.

---

## 6. Common problems

| What happens | What to do |
|---|---|
| Addon does not start | Update LosPerrisStatsAPI to **1.6.1+** |
| Command missing | Module is off → `/lpa modules enable <id>` |
| Holograms show ⚠ | Install DecentHolograms or FancyHolograms and restart |
| Calendar/alerts Discord silent | Enable core `discord-webhook` or set a custom webhook |
| Player portals still work | Enable `portal`, keep `block-creation`, register only official ones |
| `/lpx …` | Still an alias of `/lpa` |

---

## 7. Module index

| Id | Main command | Section |
|---|---|---|
| `titles` | `/lpa title` | [Titles](#titles) |
| `quests` | `/lpa quests` | [Quests](#quests) |
| `evolution` | `/lpa evolucion` | [Evolution](#evolution) |
| `streaks` | `/lpa streak` | [Streaks](#streaks) |
| `playtime` | `/lpa playtime` | [Playtime](#playtime) |
| `seasons` | `/lpa season` | [Seasons](#seasons) |
| `events` | `/lpa event` | [Events](#events) |
| `holograms` | `/lpa holo` | [Holograms](#holograms) |
| `moderation` | `/lpa mod` | [Moderation](#moderation) |
| `alerts` | `/lpa alerts` | [Alerts](#alerts) |
| `portal` | `/lpa portal` | [Portals](#portal) |
| `calendar` | `/lpa calendar` | [Calendar](#calendar) |
| `sandbox` | `/lpa sandbox` | [Sandbox](#sandbox) |
