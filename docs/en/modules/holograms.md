<a id="holograms"></a>

### Holograms (`holograms`)

Español: [Español](../../es/modules/holograms.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.holograms: true` · `/lpa modules enable holograms`
- Settings: `settings/holograms.yml` · `LosPerrisExtras/settings/holograms.yml`
- Permission: `losperris.holograms.admin`
- Requires: DecentHolograms / FancyHolograms

#### Commands

| Command |
|---|
| `/lpa holo create|remove|move|list|refresh` |

## What it does

- Ranking holograms via DecentHolograms or FancyHolograms.

## What it does not

- Does nothing without one of those plugins.
- Does not create arbitrary decorative holograms outside its types.

#### Details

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

---

Back to the [guide](../GUIDE.md).
