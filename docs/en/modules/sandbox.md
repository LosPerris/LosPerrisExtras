<a id="sandbox"></a>

### Sandbox (`sandbox`)

Español: [Español](../../es/modules/sandbox.md) · Index: [../GUIDE.md](../GUIDE.md)

#### Enable

- `modules.sandbox: true` · `/lpa modules enable sandbox`
- Settings: `settings/sandbox.yml` · `LosPerrisExtras/settings/sandbox.yml`
- Permission: `losperris.sandbox.admin`

#### Commands

| Command |
|---|
| `/lpa sandbox [list|<player|@a> [on|off]|probe [on|off]|reload]` |

## What it does

- Limited creative with real inventory stored.
- Blocks containers/mods by default (deny-by-default).
- Probe mode to discover mod inventories.

## What it does not

- Does not swap Curios/accessory slots.
- Hybrid Forge+plugins behaviour unproven without probe checks.
- Not a global creative WorldEdit mode.

#### Details

A moderator enables the sandbox for a player: they switch to **creative with an empty inventory** (their real inventory is stored and returns untouched on exit) and with limits. Use it to take items from the creative inventory and build safely, even when the server has mods with backpacks or chests.

**Enable:** `/lpa modules enable sandbox`  
**Settings:** `settings/sandbox.yml` · `LosPerrisExtras/settings/sandbox.yml`  
**Permission:** `losperris.sandbox.admin`

#### Commands (console too)

| Command | What it does |
|---|---|
| `/lpa sandbox` / `list` | Who is in the sandbox |
| `/lpa sandbox <player> [on\|off]` | Enable or remove the sandbox (without `on\|off` it toggles) |
| `/lpa sandbox @a [on\|off]` | Everyone online (moderators are skipped when enabling) |
| `/lpa sandbox probe [on\|off]` | Log which inventories get opened (see "Mods" below) |
| `/lpa sandbox reload` | Reload `sandbox.yml` without removing anyone |

#### What happens on enter and exit

1. The whole inventory (hotbar, main, armor, off-hand) is kept **in memory** and in `plugins/LosPerrisExtras/sandbox/<uuid>.yml`. If the backup cannot be written, the sandbox is **not** enabled.
2. The player becomes creative with an empty inventory, glowing (`glow`) and with the `permissions.grant`/`deny` permissions, and `commands.on-enter` run (handy for a LuckPerms group).
3. On exit (command, disconnect with `end-on-quit`, shutdown with `restore-on-disable`, or a game mode change by another plugin) the inventory comes back from memory — mod data intact — and the backup is deleted. If the server crashes, it is recovered from disk on the next join.
4. With no moderator online (`require-moderator-online`) everybody leaves the sandbox.

#### Mods (backpacks, chests, machines)

You do not need to know each mod: the sandbox **denies by default**.

- **Inventories:** every inventory whose type is not in `allowed-inventories` (default only `PLAYER`, `CRAFTING` and `CREATIVE`) is closed, whether it is vanilla or from a mod. If a mod ignores the cancel, it is force-closed one tick later.
- **Mod items, blocks and entities:** `modded-items: true` rejects everything outside the `minecraft` namespace (except `allowed-mods`): it cannot be taken from the creative menu, placed, used or hit. Mod backpacks are out even if we do not know their name. `deny-items` also blocks by name (`*BACKPACK*`, `ENDER_CHEST`, hoppers, command blocks…).
- **Other leaks closed:** no dropping or picking up items, no spawn eggs, no items carrying block data, no breaking blocks with inventories, no item frames, armor stands or chest minecarts, no PvP. Nothing drops on death.

**To find out what each mod uses:** with a moderator **outside** the sandbox, run `/lpa sandbox probe on`, open one backpack of each mod and read the console: `sandbox[probe] … tipo=CHEST holder=… título="…"`. A mod with its own type is blocked automatically; one that opens `CHEST` too (because `CHEST` is not allowed).

**Known limits:** slots from mods such as Curios or accessories are **not** part of the Bukkit inventory and are not swapped; if a mod offers them, restrict those items with `deny-items` or `modded-items`. The design was built against Paper; on hybrid servers (Mohist, Arclight…) use `probe` and check that every backpack is blocked before opening it to players.

Permissions that skip **one** restriction (nobody has them by default): `losperris.sandbox.containers`, `.dropitems`, `.spawneggs`, `.mods`.

---

Back to the [guide](../GUIDE.md).
