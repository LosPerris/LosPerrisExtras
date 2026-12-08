<a id="holograms"></a>

### Hologramas (`holograms`)

English: [English](../../en/modules/holograms.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.holograms: true` · `/lpa modules enable holograms`
- Ajustes: `settings/holograms.yml` · `LosPerrisExtras/settings/holograms.yml`
- Permiso: `losperris.holograms.admin`
- Requiere: DecentHolograms / FancyHolograms

#### Comandos

| Comando |
|---|
| `/lpa holo create|remove|move|list|refresh` |

## Qué sí hace

- Hologramas de ranking con DecentHolograms o FancyHolograms.

## Qué no hace

- Sin uno de esos plugins no funciona.
- No crea hologramas decorativos arbitrarios fuera de sus tipos.

#### Detalle

Tops flotantes en el mundo. **Requiere** DecentHolograms o FancyHolograms.

**Activar:** `/lpa modules enable holograms`  
**Permiso:** `losperris.holograms.admin`

| Comando | Qué hace |
|---|---|
| `/lpa holo create <id> <stat\|event> [periodo] [tamaño]` | Crea el holograma **donde usted está**. Periodo: `alltime` (defecto), `weekly`, `monthly`, `season`. Con `event` muestra el evento activo. |
| `/lpa holo remove <id>` | Lo borra |
| `/lpa holo move <id>` | Lo mueve a su posición actual |
| `/lpa holo list` | Lista ids |
| `/lpa holo refresh` / `refresh <id>` | Fuerza actualización del texto |

**Ejemplo:** de pie en el spawn → `/lpa holo create top_kills player_kills weekly 10`

Aliases: `holograma`, `hologram`, `holograms`.

---

## 5. Staff

---

Volver a la [guía](../GUIA.md).
