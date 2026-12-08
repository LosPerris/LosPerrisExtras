<a id="quests"></a>

### Quests (`quests`)

Español: [Español](../../es/modules/quests.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.quests: true` · `/lpa modules enable quests`
- Settings: `settings/quests.yml` · `LosPerrisExtras/settings/quests.yml`
- Permission: `losperris.inspect`

#### Commands

| Command |
|---|
| `/lpa quests` |
| `/lpa quests <player>` |

## What it does

- Daily/weekly quests with progress and rewards.
- Staff can view other players' quests.

## What it does not

- Not an NPC story quest system.
- Review rewards before enabling in production.

#### Details

Daily and weekly quests with rewards. **Review rewards** in `settings/quests.yml` · `LosPerrisExtras/settings/quests.yml` before enabling.

**Enable:** `/lpa modules enable quests`

| Command | Who | What it does |
|---|---|---|
| `/lpa quests` | Player | Daily/weekly list, progress and reset timers |
| `/lpa quests <player>` | Staff (`losperris.inspect`) | Same for another player |

Aliases: `misiones`.

---

Back to the [guide](../GUIDE.md).
