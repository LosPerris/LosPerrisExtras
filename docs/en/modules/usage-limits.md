<a id="usage-limits"></a>

### Usage Limits (`usage-limits`)

Español: [Español](../../es/modules/usage-limits.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.usage-limits: true` · `/lpa modules enable usage-limits`
- Settings: `settings/usage-limits.yml` · `LosPerrisExtras/settings/usage-limits.yml`
- Permission: `losperris.usagelimits.admin`

#### Commands

| Command |
|---|
| `/lpa usagelimits [reload|check <player> <action>|reset <player> <action|all>|info <action>]` |

## What it does

- Reusable period quotas and cooldowns.
- `UsageLimitsService` API + admin `/lpa usagelimits`.
- Can intercept other plugins' commands with `target-command`.

## What it does not

- When intercepting foreign commands it cannot confirm the other plugin succeeded.
- Does not create the command (that is custom-commands).
- Bypass only with the configured permission.

#### Details

Reusable engine for **period quotas** and **cooldowns**. Other modules and plugins use it via API; custom commands consume it with `usage-limit`.

**Enable:** `/lpa modules enable usage-limits`  
**Settings:** `settings/usage-limits.yml` · `LosPerrisExtras/settings/usage-limits.yml`  
**Admin:** `losperris.usagelimits.admin` · **Bypass:** `losperris.usagelimits.bypass`

#### Commands

| Command | What it does |
|---|---|
| `/lpa usagelimits reload` | Reload YAML |
| `/lpa usagelimits check <player> <action>` | Uses, limit and cooldown |
| `/lpa usagelimits reset <player> <action\|all>` | Reset counters |
| `/lpa usagelimits info <action>` | Limit configuration |

#### Limit example

```yaml
timezone: "America/Costa_Rica"
limits:
  levantarme:
    enabled: true
    period: DAILY
    period-amount: 1
    limit: 2
    cooldown: 0
    overrides:
      - permission: losperris.usagelimits.vip
        limit: 4
  home:                    # another plugin's command
    enabled: true
    target-command: home
    period: DAILY
    limit: 10
    cooldown: 30s
```

Priority: bypass → highest matching override `limit` → base limit. Periods use the configured timezone (local midnight for DAILY).

#### API

```java
UsageLimitsService ul = Bukkit.getServicesManager().load(UsageLimitsService.class);
if (ul != null && ul.tryConsume(player, "special_ability")) {
    // run the action
}
```

---

Back to the [guide](../GUIDE.md).
