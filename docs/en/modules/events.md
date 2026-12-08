<a id="events"></a>

### Events (`events`)

Español: [Español](../../es/modules/events.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.events: true` · `/lpa modules enable events`
- Settings: `settings/events.yml` · `LosPerrisExtras/settings/events.yml`
- Permission: `losperris.events.admin`

#### Commands

| Command |
|---|
| `/lpa event [list]` |
| `/lpa event start <preset|type> [duration] [name] | stop | cancel` |

## What it does

- Timed events with presets, bossbar and ranking.
- Only one event at a time.

## What it does not

- Does not schedule portal openings (calendar).
- Not an external minigame framework.

#### Details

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

---

Back to the [guide](../GUIDE.md).
