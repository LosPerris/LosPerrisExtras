# Changelog

Español: [REGISTRO_DE_CAMBIOS.md](REGISTRO_DE_CAMBIOS.md)

## 1.7.0 — usage-limits + custom-commands

### Added
- `usage-limits` module: reusable period quotas (SECONDLY…MONTHLY) and cooldowns, permission overrides, bypass, PlayerData persistence, admin `/lpa usagelimits`, optional intercept of other plugins' commands via `target-command`, and `UsageLimitsService` on the Bukkit ServicesManager.
- `custom-commands` module (depends on `usage-limits`): define your own in-game commands in YAML (`run-as` console/player), check quota before run, consume only if every dispatched line succeeds.
- Requires LosPerrisStatsAPI **1.6.2+** (milestones no longer re-award after reconnect).

### Docs
- Guide split into per-module pages under `docs/{es,en}/modules/<id>.md` (what it does / does not), short GUIA/GUIDE indexes, ES=EN parity test.

## 1.6.0 — sandbox module

### Added
- `sandbox` module (off by default): `/lpa sandbox <player|@a> [on|off]`, `list`, `probe`, `reload`. The player gets creative mode with an empty inventory and limited permissions; the real inventory is kept in memory plus a disk backup (crash recovery) and returns untouched on exit.
- Covers mod backpacks/chests by denying by default: only `PLAYER`/`CRAFTING`/`CREATIVE` inventories may open, and every item, block and entity outside the `minecraft` namespace is rejected (`allowed-mods` to except), plus name patterns (`deny-items`, `deny-entities`).
- Also blocks dropping/pickup, spawn eggs, block-data items, breaking blocks with inventories, item frames/armor stands, PvP, optional blocked commands and worlds; permission grant/deny and `on-enter`/`on-exit` console commands (LuckPerms groups); `require-moderator-online`, `end-on-quit`, `restore-on-disable`; `probe` mode to discover the inventory type each mod opens.
- Permissions: `losperris.sandbox.admin`; opt-in bypasses `losperris.sandbox.containers|dropitems|spawneggs|mods`.

## 1.5.2 — portal access control, calendar recovery

### Fixes
- `/lpa portal nether on|off` returned the usage message: the Nether had no switch at all. Now `nether`, `end`, `overworld-nether` and `overworld-end` each have `on|off`, applied instantly, saved to `portal.yml` (only their own block: comments and registered portals untouched) and logged.
- Registered, linked portals no longer skip the dimension rules: validation order is source portal → destination → dimension open → ticket → travel.
- `/lpa portal status` now shows Nether/End open or closed, tickets, returns, portal count, creation/auto-gen blocks, protection and general bypass, with unambiguous labels (ENABLED/DISABLED).

### Changes
- **Ticket model:** each gate has `bypass.enabled` + `bypass.permission` (`/lpa portal <gate> bypass on|off`). The permission only allows using the official portal while it is **open**; closing always wins. Permissions `losperris.extras.portal.nether|end|overworld` default to nobody. The old `end` "permission opens a closed End" is gone; legacy `bypass-permission` is honored as the permission. Without a `bypass:` block the ticket stays off (compatibility); the bundled template turns it on for Nether and End.
- The general admin bypass is now **off by default** and separate from tickets.
- Returning to the Overworld is its own gate: closing the Nether does not trap players.
- Calendar: commands run **before** announcements (`announce-after-commands`), every command is logged, a failed command suppresses the announcement; `catch-up` + `sync-group` restore the scheduled state after a restart (`/lpa calendar sync`).
- Lang help/usage texts for portal and calendar refresh themselves on update.
- Code: `PortalModule` and `CalendarModule` split into small classes (`PortalTravel`, `PortalProtection`, `PortalCommands`, `GateCommands`, `PortalRegistry`, `Gate`...; `CalendarEntry`, `CalendarAnnouncer`, `CalendarRunner`). New tests for the access table and comment-preserving saves.

## 1.5.1 — lang variable warnings

### Fixes
- Startup no longer warns about unknown `{best}`, `{next}`, `{tps}`, `{memory}`, `{db}` in Extras lang files (addon-local placeholders for streak/playtime/alerts status).

## 1.5 — portals, calendar Discord, docs, player commands

### Changes
- `portal`: official portals only, fixed destinations, block lighting/auto-gen, protect, bypass on/off.
- `calendar`: custom Discord webhook + image per entry; human titles (never raw ids).
- `alerts` / `moderation`: readable Discord titles; alerts optional webhook/image; `/lpa alerts`.
- `streak` / `playtime` player commands + `/lpa help` entries.
- Full command guides (ES/EN); aligned GitHub links. Requires LosPerrisStatsAPI **1.6.1+**.

## 1.4 — portal, calendar, generic evolution defaults

### Changes
- `portal` / `calendar` modules (off by default); generic evolution ranks; docs under LosPerrisExtras.

## 1.3 — evolution

### Changes
- New `evolution` module (off by default): players climb ranks (by default dinosaurs, from `velociraptor` to
  `spinosaurus`) by meeting each rank's requirements, one rank at a time. Requirements use the quest syntax
  (`objectives:` with `stat:` / `event:`) and count lifetime totals (blocks broken use the core `blocks_broken` stat).
- Each rank gives its rewards only once (the highest rewarded rank is stored per player) and, with LuckPerms, moves the
  player on the `dinosaurios` track with a configurable console command (`parent settrack` by default). Without
  LuckPerms ranks and rewards still work and the console says so.
- Checked on join and when a stat changes; stats with no change event (hours, distance...) every `check-seconds`, only
  if a rank uses them.
- `/lpa evolucion` (aliases `evolution`, `evo`, `ranks` lists them), `/lpa evolucion <player>|set|reset` with
  `losperris.evolution.admin`, a `/lpa menu` page, `/api/evolution`, an `evolution` field on the profile and the
  `evolution_*` placeholders (`%losperrisapi_evolution_rank%` for TAB). The core 1.5.1 web profile shows it as a card.
- Quests and evolution share the `event:` listeners (`QuestEvents`).

### Behavior changes
- None for existing modules.

### Automatic migration
- None. The `evolution` switch is added to the core `config.yml`, off.

## 1.2

### Changes
- Requires LosPerrisStatsAPI 1.5 or newer; with an older core it does not start and says so in the console.
- All its commands live in `/lpa` (`/lpa quests`, `/lpa title`, `/lpa season`, `/lpa event`, `/lpa holo`, `/lpa mod`),
  with `/lpa help` help and tab completion. `/lpx` stays as a temporary alias.
- Its modules are managed with `/lpa modules`, the dashboard and `/lpa reload`, like the core ones.
- Its switches live in the core `config.yml`, in the `# ===== LosPerrisExtras =====` group. Each module's settings
  stay in `plugins/LosPerrisExtras/settings/`.
- Moderation: unban uses the profile ban list (no deprecated API).

### Behavior changes
- `/lpx help`, `/lpx modules`, `/lpx reload` and `/lpx version` are now the `/lpa` ones.
- Its `config.yml` no longer has switches (config-version 2): only a note pointing to the core one.

### Automatic migration
- On first start it moves its `modules.<id>` (from its `config.yml` or `import.yml`) into the core `config.yml` with
  the same value, without changing ones already there, and rewrites its `config.yml` with a line listing what moved.

## 1.1

### Changes
- Quests with several objectives: `objectives:` list in `settings/quests.yml`, each entry `{objective: "...", amount: N}`. The quest completes when all are met and the rewards are given once.
- Progress is tracked per objective. The menu, `/lpx quests` and `/api/quests` (and the profile) show each objective and the overall %. New API fields per quest: `percent` and `objectives`.
- The automatic description lists every objective; custom descriptions accept `{goal1}`, `{goal2}`… besides `{goal}`.
- Default `quests.yml`: documents the list form and adds the weekly `veteran_hunter` example (5 h played + 100 mob kills).

### Behavior changes
- Single-objective quests (`objective` + `amount`) work as before, and their API fields keep the same meaning.
- With several objectives, `progress`/`goal` in the API is the overall progress (0–1 out of 1) and `progress_text`/`goal_text` show the percentage.

### Automatic migration
- Saved progress keeps the 1.0 format for single-objective quests. If a quest gains objectives during the period, the first one keeps its progress and the new ones start from that moment.

## 1.0

First release. The modules move out of LosPerrisStatsAPI 1.3 so the core stays focused on stats, web, API and Discord.

### Changes
- Nine modules, all off by default: `titles`, `quests`, `streaks`, `playtime` (players), `seasons`, `events`, `holograms` (competition), `moderation`, `alerts` (staff).
- Its own `config.yml` with banner and "START HERE" box; each module's settings in `settings/<module>.yml`, loaded only when the module is on.
- `/lpx` command (`/losperrisextras`) with grouped help, `modules`, `reload` and each module's subcommands.
- Placeholders, endpoints, public page sections, dashboard pages and menus registered through the core's Java API.
- Spanish and English texts; uses the core's language, time zone and prefix.

### Behavior changes
- Commands move from `/lpa quests|season|title|event|mod|holo` to `/lpx …`.
- Without the addon, or with the module off, its endpoints answer 404.

### Automatic migration
- From LosPerrisStatsAPI 1.3 (config-version 9): the core saves `backups/migration-v10-<date>.zip`, moves settings and data (seasons, events, holograms, sanctions) to `plugins/LosPerrisExtras/` and the addon enables the modules that were on.
