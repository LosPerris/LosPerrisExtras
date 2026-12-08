<a id="custom-commands"></a>

### Custom Commands (`custom-commands`)

Español: [Español](../../es/modules/custom-commands.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.custom-commands: true` · `/lpa modules enable custom-commands`
- Settings: `settings/custom-commands.yml` · `LosPerrisExtras/settings/custom-commands.yml`
- Permission: `losperris.customcommands.admin`
- Requires: `usage-limits`

#### Commands

| Command |
|---|
| `/lpa customcommands [list|reload]` |

## What it does

- Creates your own in-game commands from YAML.
- Consumes usage-limits only if every `dispatchCommand` returned ok.

## What it does not

- Requires `usage-limits` enabled.
- Conflicts if another plugin registers the same /name.
- Not Discord slash commands.

#### Details

Create **your own** in-game commands (e.g. `/levantarme` → `revive {player}`) and optionally point them at a `usage-limits` id.

**Enable:** `/lpa modules enable custom-commands` (requires `usage-limits`)  
**Settings:** `settings/custom-commands.yml` · `LosPerrisExtras/settings/custom-commands.yml`  
**Permission:** `losperris.customcommands.admin`

Flow: check quota → run command lines → consume only if every `dispatchCommand` returned ok.

```yaml
commands:
  levantarme:
    enabled: true
    aliases: [up]
    usage-limit: levantarme
    run-as: console
    commands:
      - "revive {player}"
```

Variables: `{player}`, `{uuid}`, `{world}`, `{x}`, `{y}`, `{z}`. Admin: `/lpa customcommands list|reload`.

---

---

Back to the [guide](../GUIDE.md).
