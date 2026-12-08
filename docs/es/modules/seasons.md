<a id="seasons"></a>

### Temporadas (`seasons`)

English: [English](../../en/modules/seasons.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.seasons: true` · `/lpa modules enable seasons`
- Ajustes: `settings/seasons.yml` · `LosPerrisExtras/settings/seasons.yml`
- Permiso: `losperris.seasons.admin`

#### Comandos

| Comando |
|---|
| `/lpa season [top <tipo>|hall]` |
| `/lpa season end | rename <nombre>` |

## Qué sí hace

- Temporadas con ranking y cierre/anuncio.
- Puede premiar podios por estadística.

## Qué no hace

- Como periods: #1 en varias stats puede recibir varias recompensas.
- No abre/cierra Nether (use portal + calendar).

#### Detalle

Temporada con ranking propio (mensual / semanal / cada N días / manual), premios por puesto y salón de la fama.

**Activar:** `/lpa modules enable seasons`  
**Ajustes:** `settings/seasons.yml` · `LosPerrisExtras/settings/seasons.yml` — configure `rewards` (viene vacío) antes de cerrar una temporada.

#### Comandos jugador

| Comando | Qué hace |
|---|---|
| `/lpa season` | Nombre, tiempo restante, lo que usted lleva y su puesto |
| `/lpa season top <tipo>` | Top de esa estadística en la temporada actual (`player_kills`, `mob_kills`…) |
| `/lpa season hall` | Salón de la fama (temporadas pasadas) |

#### Comandos admin (`losperris.seasons.admin`)

| Comando | Qué hace |
|---|---|
| `/lpa season end` | Cierra la temporada: premios, anuncio, archivo en el salón y empieza la siguiente |
| `/lpa season rename <nombre>` | Cambia el nombre de la temporada actual |

Aliases: `temporada`, `seasons`.

---

Volver a la [guía](../GUIA.md).
