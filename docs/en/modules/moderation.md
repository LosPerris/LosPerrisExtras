<a id="moderation"></a>

### Moderation (`moderation`)

Español: [Español](../../es/modules/moderation.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.moderation: true` · `/lpa modules enable moderation`
- Settings: `settings/moderation.yml` · `LosPerrisExtras/settings/moderation.yml`
- Permission: `losperris.moderation`

#### Commands

| Command |
|---|
| `/lpa mod <action> <player> [duration] [reason]` |

## What it does

- Kick/warn/mute/ban with history.
- Can notify on Discord.

## What it does not

- Not an anticheat.
- Does not replace every third-party ban plugin.

#### Details

| Command | What it does |
|---|---|
| `/lpa mod kick <player> [reason]` | Kick (must be online) |
| `/lpa mod warn <player> [reason]` | Warning (logged) |
| `/lpa mod mute <player> <duration> [reason]` | Mute |
| `/lpa mod unmute <player> [reason]` | Unmute |
| `/lpa mod ban <player> <duration> [reason]` | Ban (`perm` allowed) |
| `/lpa mod unban <player> [reason]` | Unban |
| `/lpa mod history <player>` | Sanction history |

Durations: `30s`, `10m`, `1h`, `1h30m`, `7d`, `1w`, `perm`.

---

Back to the [guide](../GUIDE.md).
