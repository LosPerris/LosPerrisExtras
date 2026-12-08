<a id="portal"></a>

### Portales (`portal`)

English: [English](../../en/modules/portal.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.portal: true` · `/lpa modules enable portal`
- Ajustes: `settings/portal.yml` · `LosPerrisExtras/settings/portal.yml`
- Permiso: `losperris.portal.admin`

#### Comandos

| Comando |
|---|
| `/lpa portal [status|nether|end|overworld-nether|overworld-end|list|create|link|unlink|remove|info|tp|bypass|reload]` |

## Qué sí hace

- Portales oficiales con destinos fijos.
- Abre/cierra Nether/End y tickets de acceso.
- Bloquea creación/auto-gen si se configura.

## Qué no hace

- El ticket no salta un portal cerrado.
- No gestiona portales de mods ajenos fuera del API Bukkit.

#### Detalle

Solo funcionan los portales **registrados**. Los jugadores pueden poner obsidiana, pero no encender ni viajar por portales no oficiales. El viaje usa **destino fijo** (sin ratio 8:1). Minecraft no genera portales al cruzar.

**Activar:** `/lpa modules enable portal`  
**Permiso gestión:** `losperris.portal.admin`

#### Setup recomendado (spawn ↔ Nether)

1. Construya el marco de obsidiana en el spawn y **enciéndalo** (hace falta admin o bypass ON).
2. Párese en el portal: `/lpa portal create spawn`
3. Vaya al Nether, encienda el portal de llegada: `/lpa portal create nether_hub`
4. Vincúlelos: `/lpa portal link spawn nether_hub`
5. Pruebe: al entrar en spawn → llega a `nether_hub`; al volver → spawn.

#### Acceso por dimensión: abierto/cerrado + ticket

Cada dimensión es una «puerta» con **dos interruptores independientes** en `settings/portal.yml` · `LosPerrisExtras/settings/portal.yml`:

| Puerta | Comando | Sección YAML | Qué controla |
|---|---|---|---|
| Nether | `nether` | `nether` | Entrar al Nether |
| End | `end` | `end` | Entrar al End |
| Retorno del Nether | `overworld-nether` | `overworld-from-nether` | Volver del Nether al Overworld |
| Retorno del End | `overworld-end` | `overworld-from-end` | Volver del End al Overworld |

- **Abierta / cerrada** (`enabled`, comando `<puerta> on|off`): la maneja el calendario. **Cerrada = no entra nadie, ni con ticket.** El cierre manda siempre.
- **Ticket** (`bypass.enabled`, comando `<puerta> bypass on|off`): si está ON, con la puerta abierta solo pasa quien tenga el permiso `bypass.permission` (p. ej. con LuckPerms). Si está OFF, el portal abierto es público.

| Puerta abierta | Ticket exigido | Jugador con permiso | Resultado |
|---|---|---|---|
| Sí | Sí | Sí | Pasa |
| Sí | Sí | No | Denegado (`bypass.deny-message`) |
| Sí | No | Cualquiera | Pasa |
| No | Cualquiera | Cualquiera | Denegado (`deny-message`) |

El ticket **no** permite entrar fuera de horario, ni encender portales no oficiales, ni romper los oficiales, ni saltarse el destino fijo. Abrir o cerrar **no toca** los portales registrados ni sus vínculos. Cerrar el Nether no impide volver al Overworld (es otra puerta: `overworld-nether`).

```yaml
nether:
  enabled: true                 # abierta (la maneja el calendario)
  deny-message: "&cEl Nether está cerrado."
  bypass:
    enabled: true               # exigir ticket
    permission: "losperris.extras.portal.nether"
    deny-message: "&cNo tienes acceso al portal del Nether."
```

Dar el ticket con LuckPerms (el grupo es solo un ejemplo): `/lp group velociraptor permission set losperris.extras.portal.nether true`. Permisos: `losperris.extras.portal.nether`, `.end` y `.overworld` (por defecto **nadie**, ni los operadores).

**Bypass general (admin):** `/lpa portal bypass on|off` y `bypass.enabled` global (**apagado por defecto**). Es otra cosa: con el permiso `losperris.extras.portal.bypass` permite encender, romper y viajar fuera de portales oficiales y salta cierre y ticket. No lo dé a jugadores. Tener `losperris.portal.admin` **no** da ticket ni salta el horario.

**Actualizar desde la 1.5:** si su `portal.yml` no tiene `bypass:` dentro de `nether`/`end`, se añade al arrancar con el ticket **activado** (como en la plantilla). Si no quiere exigir ticket todavía: `/lpa portal nether bypass off` y `/lpa portal end bypass off`. La clave antigua `bypass-permission` se respeta como permiso. Ya **no** existe «el permiso abre el End cerrado»: el cierre manda.

#### Comandos (todos admin; también desde la consola y el calendario)

| Comando | Qué hace |
|---|---|
| `/lpa portal` / `status` | Resumen: Nether/End abiertos o cerrados, tickets, retornos, nº de portales, bloqueos, protección y bypass general |
| `/lpa portal nether on\|off` | Abre o cierra la entrada al Nether (solo `nether.enabled`) |
| `/lpa portal end on\|off` | Abre o cierra la entrada al End (solo `end.enabled`) |
| `/lpa portal overworld-nether on\|off` | Abre o cierra el retorno Nether → Overworld |
| `/lpa portal overworld-end on\|off` | Abre o cierra el retorno End → Overworld |
| `/lpa portal <puerta> bypass on\|off` | Exige o no el ticket de **esa** puerta (no cambia su apertura) |
| `/lpa portal <puerta>` | Muestra el estado y el ticket de esa puerta |
| `/lpa portal list` | Lista ids, mundo, coords y destino |
| `/lpa portal create <id> [radio]` | Registra un portal en **su posición** (radio por defecto = `default-radius`) |
| `/lpa portal link <a> <b>` | Vincula ida y vuelta (destino fijo) |
| `/lpa portal unlink <id>` | Quita el destino de ese portal (y el vínculo inverso si apunta aquí) |
| `/lpa portal remove <id>` | Elimina el registro (no rompe bloques del mundo) |
| `/lpa portal info <id>` | Detalle de un portal |
| `/lpa portal tp <id>` | Se teletransporta a ese portal |
| `/lpa portal bypass on\|off` | Bypass general de admin (no es el ticket); si OFF, `portal.bypass` **no hace nada** |
| `/lpa portal reload` | Recarga `settings/portal.yml` · `LosPerrisExtras/settings/portal.yml` |

Los cambios de apertura y ticket se aplican **al instante**, se guardan en `portal.yml` **solo en su bloque** (comentarios y portales intactos) y quedan en la consola: `portal: nether → ABIERTO (por CONSOLE)`.

**Protección:** con `protect-official: true`, los jugadores sin admin/bypass no rompen obsidiana/`NETHER_PORTAL` cerca de un portal registrado.

**Orden de validación al cruzar:** 1) el portal de origen está registrado, 2) tiene destino válido, 3) la dimensión de destino está abierta, 4) hay ticket si se exige, 5) se permite el viaje. Un portal registrado y vinculado **no** salta las restricciones de la dimensión.

---

Volver a la [guía](../GUIA.md).
