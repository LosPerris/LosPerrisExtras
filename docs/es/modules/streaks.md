<a id="streaks"></a>

### Rachas (`streaks`)

English: [English](../../en/modules/streaks.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.streaks: true` · `/lpa modules enable streaks`
- Ajustes: `settings/streaks.yml` · `LosPerrisExtras/settings/streaks.yml`

#### Comandos

| Comando |
|---|
| `/lpa streak` |

## Qué sí hace

- Racha diaria de conexión con premios por ciclo.
- Placeholders de racha actual/mejor/próximo.

## Qué no hace

- Si falla un día, la racha vuelve a 1.
- No cuenta actividad dentro del día más allá del login.

#### Detalle

Cada día que el jugador entra (zona horaria del servidor) suma +1 a la racha. Si falta un día, vuelve a 1. Premios por día del ciclo en `settings/streaks.yml` · `LosPerrisExtras/settings/streaks.yml`.

**Activar:** `/lpa modules enable streaks`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa streak` | Jugador | Racha actual, mejor racha y día del próximo premio |

Aliases: `racha`, `streaks`.

También recibe un mensaje al entrar el día (y la recompensa si toca). Placeholders: `%losperrisapi_streak_current%`, `streak_best`, `streak_next_reward`.

---

Volver a la [guía](../GUIA.md).
