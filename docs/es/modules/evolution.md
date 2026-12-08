<a id="evolution"></a>

### Evolución (`evolution`)

English: [English](../../en/modules/evolution.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.evolution: true` · `/lpa modules enable evolution`
- Ajustes: `settings/evolution.yml` · `LosPerrisExtras/settings/evolution.yml`
- Permiso: `losperris.evolution.admin`

#### Comandos

| Comando |
|---|
| `/lpa evolucion [ranks]` |
| `/lpa evolucion <jugador> | set <jugador> <rango> | reset <jugador>` |

## Qué sí hace

- Rangos de por vida con requisitos y recompensas una vez.
- Sube rango a rango (no salta).

## Qué no hace

- Catch-up al entrar puede subir varios rangos de golpe si ya cumplía requisitos.
- No es un sistema de jobs/skills de otro plugin.

#### Detalle

Rangos de por vida. Al cumplir los objetivos del rango siguiente, sube **uno a uno** (no salta) y recibe recompensas una sola vez.

**Activar:** `/lpa modules enable evolution`  
**Ajustes:** `settings/evolution.yml` · `LosPerrisExtras/settings/evolution.yml` — rangos genéricos de ejemplo (`novice` → …). Cámbielos antes de abrir el servidor.

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa evolucion` | Jugador | Rango actual, siguiente, % y cada requisito |
| `/lpa evolucion ranks` | Jugador | Lista todos los rangos |
| `/lpa evolucion <jugador>` | Admin | Ver la evolución de otro |
| `/lpa evolucion set <jugador> <rango>` | Admin | Lo pone en ese rango **sin** dar recompensas |
| `/lpa evolucion reset <jugador>` | Admin | Vuelve al rango inicial y limpia contadores `event:` |

Aliases: `evolution`, `evo`.

**Importante:** al activar el módulo, jugadores que ya cumplen varios rangos pueden subir varios de golpe al entrar (reciben cada recompensa una vez).

---

Volver a la [guía](../GUIA.md).
