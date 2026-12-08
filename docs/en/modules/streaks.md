<a id="streaks"></a>

### Streaks (`streaks`)

Español: [Español](../../es/modules/streaks.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.streaks: true` · `/lpa modules enable streaks`
- Settings: `settings/streaks.yml` · `LosPerrisExtras/settings/streaks.yml`

#### Commands

| Command |
|---|
| `/lpa streak` |

## What it does

- Daily login streak with cycle rewards.
- Placeholders for current/best/next.

## What it does not

- Missing a day resets the streak to 1.
- Does not track deeper in-day activity beyond login.

#### Details

Each calendar day the player joins (server timezone) adds +1. Missing a day resets to 1. Per-day rewards in `settings/streaks.yml` · `LosPerrisExtras/settings/streaks.yml`.

**Enable:** `/lpa modules enable streaks`

| Command | Who | What it does |
|---|---|---|
| `/lpa streak` | Player | Current streak, best, and next reward day |

Aliases: `racha`, `streaks`. Also messages on join when the day counts.

---

Back to the [guide](../GUIDE.md).
