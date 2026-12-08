<a id="sandbox"></a>

### Sandbox (`sandbox`)

English: [English](../../en/modules/sandbox.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.sandbox: true` · `/lpa modules enable sandbox`
- Ajustes: `settings/sandbox.yml` · `LosPerrisExtras/settings/sandbox.yml`
- Permiso: `losperris.sandbox.admin`

#### Comandos

| Comando |
|---|
| `/lpa sandbox [list|<jugador|@a> [on|off]|probe [on|off]|reload]` |

## Qué sí hace

- Creativo limitado con inventario real guardado.
- Bloquea contenedores/mods por defecto (deny-by-default).
- Modo probe para descubrir inventarios de mods.

## Qué no hace

- No intercambia ranuras Curios/accesorios.
- Comportamiento en híbridos Forge+plugins no garantizado sin probar probe.
- No es un worldedit creativo global.

#### Detalle

Un moderador activa el sandbox a un jugador: pasa a **creativo con el inventario vacío** (su inventario real queda guardado y vuelve intacto al salir) y con límites. Sirve para sacar objetos del inventario creativo y construir sin riesgo, aunque el servidor tenga mods con mochilas o baúles.

**Activar:** `/lpa modules enable sandbox`  
**Ajustes:** `settings/sandbox.yml` · `LosPerrisExtras/settings/sandbox.yml`  
**Permiso:** `losperris.sandbox.admin`

#### Comandos (consola incluida)

| Comando | Qué hace |
|---|---|
| `/lpa sandbox` / `list` | Quién está en sandbox |
| `/lpa sandbox <jugador> [on\|off]` | Activa o quita el sandbox (sin `on\|off` lo alterna) |
| `/lpa sandbox @a [on\|off]` | A todos los conectados (los moderadores se excluyen al activar) |
| `/lpa sandbox probe [on\|off]` | Registra qué inventarios se abren (ver «Mods» abajo) |
| `/lpa sandbox reload` | Recarga `sandbox.yml` sin sacar a nadie |

#### Qué pasa al entrar y salir

1. El inventario completo (hotbar, mochila, armadura, mano secundaria) se guarda **en memoria** y en `plugins/LosPerrisExtras/sandbox/<uuid>.yml`. Si no se puede escribir la copia, el sandbox **no se activa**.
2. El jugador pasa a creativo, con inventario vacío, brillo (`glow`) y los permisos de `permissions.grant`/`deny`, y se ejecutan los `commands.on-enter` (útil para un grupo de LuckPerms).
3. Al salir (comando, desconexión con `end-on-quit`, apagado con `restore-on-disable`, o cambio de modo de juego por otro plugin) se devuelve el inventario desde la memoria —con los datos de mods intactos— y se borra la copia. Si el servidor se cae, al reconectar se recupera desde el disco.
4. Sin moderadores conectados (`require-moderator-online`) todos salen del sandbox.

#### Mods (mochilas, baúles, máquinas)

No hace falta conocer cada mod: el sandbox **deniega por defecto**.

- **Inventarios:** se cierra todo inventario cuyo tipo no esté en `allowed-inventories` (por defecto solo `PLAYER`, `CRAFTING` y `CREATIVE`), sea de Minecraft o de un mod. Si el mod cancela el cierre, se fuerza un tick después.
- **Objetos, bloques y entidades de mods:** `modded-items: true` rechaza todo lo que no sea del espacio de nombres `minecraft` (salvo `allowed-mods`): no se sacan del menú creativo, ni se colocan, ni se usan, ni se golpean. Las mochilas de mods quedan fuera aunque no sepamos su nombre. Además `deny-items` bloquea por nombre (`*BACKPACK*`, `ENDER_CHEST`, hoppers, bloques de comandos…).
- **Más fugas cerradas:** no se puede tirar ni recoger objetos, ni usar huevos de aparición, ni poner objetos con bloques con datos, ni romper bloques con inventario, ni tocar marcos, soportes de armadura o vagonetas con cofre, ni hacer PvP. Al morir no se suelta nada.

**Para descubrir qué usa cada mod:** con un moderador **fuera** del sandbox, `/lpa sandbox probe on`, abra una mochila de cada mod y mire la consola: `sandbox[probe] … tipo=CHEST holder=… título="…"`. Si un mod abre un tipo propio, queda bloqueado solo; si abre `CHEST`, también (porque `CHEST` no está permitido).

**Límites conocidos:** las ranuras de mods como Curios o accesorios **no** forman parte del inventario de Bukkit y no se intercambian; si un mod las ofrece, restrinja esos objetos con `deny-items` o `modded-items`. Probado el diseño en Paper; en servidores híbridos (Mohist, Arclight…) use `probe` y compruebe que cada mochila queda bloqueada antes de abrirlo a jugadores.

Permisos que saltan **una** restricción (nadie los tiene por defecto): `losperris.sandbox.containers`, `.dropitems`, `.spawneggs`, `.mods`.

---

Volver a la [guía](../GUIA.md).
