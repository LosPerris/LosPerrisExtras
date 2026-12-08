<a id="seasons"></a>

### Seasons (`seasons`)

Español: [Español](../../es/modules/seasons.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.seasons: true` · `/lpa modules enable seasons`
- Settings: `settings/seasons.yml` · `LosPerrisExtras/settings/seasons.yml`
- Permission: `losperris.seasons.admin`

#### Commands

| Command |
|---|
| `/lpa season [top <type>|hall]` |
| `/lpa season end | rename <name>` |

## What it does

- Seasons with ranking and end announcements.
- Can reward podiums per stat.

## What it does not

- Like periods: #1 on several stats may get several rewards.
- Does not open/close Nether (use portal + calendar).

#### Details

Own ranking (monthly / weekly / every N days / manual), place rewards, hall of fame.

**Enable:** `/lpa modules enable seasons`  
Configure `rewards` in `settings/seasons.yml` · `LosPerrisExtras/settings/seasons.yml` (empty by default) before ending a season.

| Command | What it does |
|---|---|
| `/lpa season` | Name, time left, your gains and place |
| `/lpa season top <type>` | Season leaderboard for that stat |
| `/lpa season hall` | Hall of fame |
| `/lpa season end` | Admin: end season (rewards, announce, archive, start next) |
| `/lpa season rename <name>` | Admin: rename current season |

Aliases: `temporada`, `seasons`. Admin needs `losperris.seasons.admin`.

---

Back to the [guide](../GUIDE.md).
