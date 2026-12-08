<a id="calendar"></a>

### Calendar (`calendar`)

Español: [Español](../../es/modules/calendar.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.calendar: true` · `/lpa modules enable calendar`
- Settings: `settings/calendar.yml` · `LosPerrisExtras/settings/calendar.yml`
- Permission: `losperris.calendar.admin`

#### Commands

| Command |
|---|
| `/lpa calendar [list|run <id>|sync|reload]` |

## What it does

- Runs messages/commands on a schedule.
- Catch-up and sync-group after restarts.

## What it does not

- Not a visual in-game calendar UI.
- If a command fails with announce-after-commands, nothing is announced.

#### Details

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

---

Back to the [guide](../GUIDE.md).
