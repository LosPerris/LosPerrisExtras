<a id="titles"></a>

### Titles (`titles`)

Español: [Español](../../es/modules/titles.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `losperris.title.staff`
- `modules.titles: true` · `/lpa modules enable titles`
- Settings: `settings/titles.yml` · `LosPerrisExtras/settings/titles.yml`
- Permission: `losperris.titles.admin`

#### Commands

| Command |
|---|
| `/lpa title [set <id>|clear]` |
| `/lpa title give|take <player> <id>` |

## What it does

- Unlocks and equips titles by progress or permission.
- Admins can give/take titles.

## What it does not

- Not a full chat prefix system by itself.
- Does not manage LuckPerms prefixes alone.

#### Details

Titles earned by stats, season top, or permission. The player picks which one to show (`%losperrisapi_title%`).

**Enable:** `/lpa modules enable titles`  
**Settings:** `settings/titles.yml` · `LosPerrisExtras/settings/titles.yml`

| Command | Who | What it does |
|---|---|---|
| `/lpa title` | Player | Lists owned and locked titles (with progress when applicable) |
| `/lpa title set <id>` | Player | Equips that title (only if owned) |
| `/lpa title clear` | Player | Clears the active title |
| `/lpa title give <player> <id>` | Admin (`titles.admin`) | Grants it even if not unlocked |
| `/lpa title take <player> <id>` | Admin | Removes it |

Aliases: `titulo`, `titles`, `titulos`.

---

Back to the [guide](../GUIDE.md).
