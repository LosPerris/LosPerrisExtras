<a id="portal"></a>

### Portals (`portal`)

Español: [Español](../../es/modules/portal.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.portal: true` · `/lpa modules enable portal`
- Settings: `settings/portal.yml` · `LosPerrisExtras/settings/portal.yml`
- Permission: `losperris.portal.admin`

#### Commands

| Command |
|---|
| `/lpa portal [status|nether|end|overworld-nether|overworld-end|list|create|link|unlink|remove|info|tp|bypass|reload]` |

## What it does

- Official portals with fixed destinations.
- Open/close Nether/End and access tickets.
- Can block creation/auto-gen.

## What it does not

- A ticket does not bypass a closed portal.
- Does not manage foreign mod portals outside Bukkit API.

#### Details

Only **registered** portals work. Players may place obsidian but cannot light or travel through unofficial ones. Travel uses a **fixed destination** (no 8:1). Minecraft will not generate portals on travel.

#### Recommended setup (spawn ↔ Nether)

1. Build and **light** the spawn portal (admin or bypass ON).
2. Stand in it: `/lpa portal create spawn`
3. Light the Nether arrival portal: `/lpa portal create nether_hub`
4. Link: `/lpa portal link spawn nether_hub`

#### Access per dimension: open/closed + ticket

Each dimension is a "gate" with **two independent switches** in `settings/portal.yml` · `LosPerrisExtras/settings/portal.yml`:

| Gate | Command | YAML section | Controls |
|---|---|---|---|
| Nether | `nether` | `nether` | Entering the Nether |
| End | `end` | `end` | Entering the End |
| Return from Nether | `overworld-nether` | `overworld-from-nether` | Going back from the Nether to the Overworld |
| Return from End | `overworld-end` | `overworld-from-end` | Going back from the End to the Overworld |

- **Open / closed** (`enabled`, command `<gate> on|off`): driven by the calendar. **Closed = nobody gets in, not even with a ticket.** Closing always wins.
- **Ticket** (`bypass.enabled`, command `<gate> bypass on|off`): when ON, with the gate open only holders of `bypass.permission` pass (e.g. via LuckPerms). When OFF, the open portal is public.

| Gate open | Ticket required | Player has permission | Result |
|---|---|---|---|
| Yes | Yes | Yes | Allowed |
| Yes | Yes | No | Denied (`bypass.deny-message`) |
| Yes | No | Anyone | Allowed |
| No | Anyone | Anyone | Denied (`deny-message`) |

The ticket does **not** allow entering out of hours, lighting unofficial portals, breaking official ones, or skipping the fixed destination. Opening/closing never touches registered portals or their links. Closing the Nether does not stop players coming back (different gate: `overworld-nether`).

```yaml
nether:
  enabled: true                 # open (driven by the calendar)
  deny-message: "&cThe Nether is closed."
  bypass:
    enabled: true               # require ticket
    permission: "losperris.extras.portal.nether"
    deny-message: "&cYou do not have access to the Nether portal."
```

Grant the ticket with LuckPerms (the group is only an example): `/lp group velociraptor permission set losperris.extras.portal.nether true`. Permissions: `losperris.extras.portal.nether`, `.end`, `.overworld` (default: **nobody**, operators included).

**General (admin) bypass:** `/lpa portal bypass on|off` and the global `bypass.enabled` (**off by default**). It is a different thing: with `losperris.extras.portal.bypass` it lets staff light, break and travel outside official portals and skips closing and tickets. Do not give it to players. Having `losperris.portal.admin` does **not** grant a ticket nor skip the schedule.

**Upgrading from 1.5:** if `nether`/`end` in your `portal.yml` have no `bypass:` block, it is added on start with the ticket **required** (as in the template). To keep it public for now: `/lpa portal nether bypass off` and `/lpa portal end bypass off`. The old `bypass-permission` key is honored as the permission. "The permission opens a closed End" no longer exists: closing wins.

#### Commands (all admin; console and calendar work too)

| Command | What it does |
|---|---|
| `/lpa portal` / `status` | Summary: Nether/End open or closed, tickets, returns, portal count, locks, protection, general bypass |
| `/lpa portal nether on\|off` | Open/close entering the Nether (only `nether.enabled`) |
| `/lpa portal end on\|off` | Open/close entering the End (only `end.enabled`) |
| `/lpa portal overworld-nether on\|off` | Open/close the Nether → Overworld return |
| `/lpa portal overworld-end on\|off` | Open/close the End → Overworld return |
| `/lpa portal <gate> bypass on\|off` | Require the ticket of **that** gate or not (does not change opening) |
| `/lpa portal <gate>` | Show that gate's state and ticket |
| `/lpa portal list` | All portals |
| `/lpa portal create <id> [radius]` | Register at **your location** |
| `/lpa portal link <a> <b>` | Two-way fixed link |
| `/lpa portal unlink <id>` | Clear destination |
| `/lpa portal remove <id>` | Unregister (does not break world blocks) |
| `/lpa portal info <id>` | Details |
| `/lpa portal tp <id>` | Teleport there |
| `/lpa portal bypass on\|off` | General admin bypass (not the ticket); when OFF, `portal.bypass` does **nothing** |
| `/lpa portal reload` | Reload YAML |

Open/ticket changes apply **instantly**, are saved to `portal.yml` **only in their own block** (comments and portals untouched) and are logged: `portal: nether → ABIERTO (por CONSOLE)`.

**Validation order when crossing:** 1) the source portal is registered, 2) it has a valid destination, 3) the target dimension is open, 4) the ticket is held if required, 5) travel is allowed. A registered, linked portal does **not** skip the dimension rules.

---

Back to the [guide](../GUIDE.md).
