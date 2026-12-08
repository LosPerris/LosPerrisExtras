<a id="alerts"></a>

### Alerts (`alerts`)

Español: [Español](../../es/modules/alerts.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.alerts: true` · `/lpa modules enable alerts`
- Settings: `settings/alerts.yml` · `LosPerrisExtras/settings/alerts.yml`
- Permission: `losperris.alerts.notify`

#### Commands

| Command |
|---|
| `/lpa alerts` |

## What it does

- TPS, memory and database alerts to staff/Discord.

## What it does not

- Does not auto-fix lag.
- Not a full profiler.

#### Details

Watches TPS, memory and database. Notifies web, staff chat and Discord with **readable titles**.

| Command | Who | What it does |
|---|---|---|
| `/lpa alerts` | Staff (`alerts.notify`) | Shows TPS, memory % and DB status |

Optional: `notify.discord-webhook` / `discord-image` in `settings/alerts.yml` · `LosPerrisExtras/settings/alerts.yml`.

---

Back to the [guide](../GUIDE.md).
