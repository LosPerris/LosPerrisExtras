<a id="events"></a>

### Eventos (`events`)

English: [English](../../en/modules/events.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.events: true` · `/lpa modules enable events`
- Ajustes: `settings/events.yml` · `LosPerrisExtras/settings/events.yml`
- Permiso: `losperris.events.admin`

#### Comandos

| Comando |
|---|
| `/lpa event [list]` |
| `/lpa event start <preset|tipo> [duración] [nombre] | stop | cancel` |

## Qué sí hace

- Eventos temporales con presets, bossbar y ranking.
- Un solo evento a la vez.

## Qué no hace

- No programa aperturas de portales (calendar).
- No es un sistema de minijuegos externo.

#### Detalle

Competición corta (ej. “más bloques en 1 hora”) con bossbar, ranking en vivo y presets.

**Activar:** `/lpa modules enable events`  
**Ajustes:** `settings/events.yml` · `LosPerrisExtras/settings/events.yml` — `presets` (ej. `mineria`, `cazadores`).

#### Comandos jugador

| Comando | Qué hace |
|---|---|
| `/lpa event` | Evento activo: nombre, tiempo, su puntuación y puesto |
| `/lpa event list` | Presets disponibles |

#### Comandos admin (`losperris.events.admin`)

| Comando | Qué hace |
|---|---|
| `/lpa event start <preset\|stat> [duración] [nombre]` | Inicia un evento. Ej: `/lpa event start mineria` · `/lpa event start mob_kills 30m Caza` |
| `/lpa event stop` | Termina con premios y anuncio |
| `/lpa event cancel` | Cancela **sin** premios |

Aliases: `evento`, `events`. Solo puede haber **un** evento a la vez.

---

Volver a la [guía](../GUIA.md).
