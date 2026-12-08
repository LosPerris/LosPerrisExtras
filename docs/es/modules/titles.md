<a id="titles"></a>

### Títulos (`titles`)

English: [English](../../en/modules/titles.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `losperris.title.staff`
- `modules.titles: true` · `/lpa modules enable titles`
- Ajustes: `settings/titles.yml` · `LosPerrisExtras/settings/titles.yml`
- Permiso: `losperris.titles.admin`

#### Comandos

| Comando |
|---|
| `/lpa title [set <id>|clear]` |
| `/lpa title give|take <jugador> <id>` |

## Qué sí hace

- Desbloquea y equipa títulos por progreso o permiso.
- Admin puede dar/quitar títulos.

## Qué no hace

- No es un prefijo de chat completo (depende de cómo muestre el título el scoreboard/otros).
- No gestiona LuckPerms prefixes por sí solo.

#### Detalle

Títulos que se ganan por estadísticas, top de temporada o permiso. El jugador elige cuál mostrar (`%losperrisapi_title%`).

**Activar:** `/lpa modules enable titles`  
**Ajustes:** `settings/titles.yml` · `LosPerrisExtras/settings/titles.yml`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa title` | Jugador | Lista títulos conseguidos y bloqueados (con progreso si aplica) |
| `/lpa title set <id>` | Jugador | Equipa ese título (solo si lo tiene) |
| `/lpa title clear` | Jugador | Quita el título activo |
| `/lpa title give <jugador> <id>` | Admin (`titles.admin`) | Se lo da aunque no lo haya desbloqueado |
| `/lpa title take <jugador> <id>` | Admin | Se lo quita |

**Ejemplo:** `/lpa title set veteran` · `/lpa title give Steve staff`

Aliases: `titulo`, `titles`, `titulos`.

---

Volver a la [guía](../GUIA.md).
