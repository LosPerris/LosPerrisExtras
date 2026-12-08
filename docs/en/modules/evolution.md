<a id="evolution"></a>

### Evolution (`evolution`)

Español: [Español](../../es/modules/evolution.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.evolution: true` · `/lpa modules enable evolution`
- Settings: `settings/evolution.yml` · `LosPerrisExtras/settings/evolution.yml`
- Permission: `losperris.evolution.admin`

#### Commands

| Command |
|---|
| `/lpa evolucion [ranks]` |
| `/lpa evolucion <player> | set <player> <rank> | reset <player>` |

## What it does

- Lifetime ranks with requirements and one-time rewards.
- Ranks up one by one (no skipping).

## What it does not

- Join catch-up may grant several ranks at once if requirements were already met.
- Not a jobs/skills plugin.

#### Details

Lifetime ranks. Completing the next rank’s objectives promotes **one step at a time** and grants rewards once.

**Enable:** `/lpa modules enable evolution`  
**Settings:** `settings/evolution.yml` · `LosPerrisExtras/settings/evolution.yml` — sample generic ranks. Edit before opening the server.

| Command | Who | What it does |
|---|---|---|
| `/lpa evolucion` | Player | Current rank, next, % and each requirement |
| `/lpa evolucion ranks` | Player | Lists every rank |
| `/lpa evolucion <player>` | Admin | View another player |
| `/lpa evolucion set <player> <rank>` | Admin | Sets rank **without** rewards |
| `/lpa evolucion reset <player>` | Admin | Back to start; clears `event:` counters |

Aliases: `evolution`, `evo`.

**Note:** on first enable, players who already meet several ranks may climb multiple steps on join (each reward once).

---

Back to the [guide](../GUIDE.md).
