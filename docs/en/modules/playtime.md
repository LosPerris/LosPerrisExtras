<a id="playtime"></a>

### Playtime (`playtime`)

Español: [Español](../../es/modules/playtime.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.playtime: true` · `/lpa modules enable playtime`
- Settings: `settings/playtime.yml` · `LosPerrisExtras/settings/playtime.yml`

#### Commands

| Command |
|---|
| `/lpa playtime` |

## What it does

- Active playtime with optional AFK exclusion (core).
- Rewards every N hours.

## What it does not

- Without core `afk`, `exclude-afk` has no real effect.
- Does not replace core hours `/lpa top`.

#### Details

Counts **active** seconds (AFK excluded if `exclude-afk: true` and core `afk` is on). Every `every-hours` grants `settings/playtime.yml` · `LosPerrisExtras/settings/playtime.yml` rewards.

**Enable:** `/lpa modules enable playtime`

| Command | Who | What it does |
|---|---|---|
| `/lpa playtime` | Player | Active hours and time until next reward |

Aliases: `tiempo`, `tiempoactivo`.

---

## 4. Competition

---

Back to the [guide](../GUIDE.md).
