<a id="moderation"></a>

### Moderación (`moderation`)

English: [English](../../en/modules/moderation.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.moderation: true` · `/lpa modules enable moderation`
- Ajustes: `settings/moderation.yml` · `LosPerrisExtras/settings/moderation.yml`
- Permiso: `losperris.moderation`

#### Comandos

| Comando |
|---|
| `/lpa mod <acción> <jugador> [duración] [motivo]` |

## Qué sí hace

- Kick/warn/mute/ban con historial.
- Puede avisar por Discord.

## Qué no hace

- No sustituye un anticheat.
- No gestiona todos los ban plugins de terceros.

#### Detalle

Kick, warn, mute, ban (también temporales) e historial.

**Activar:** `/lpa modules enable moderation`  
**Permiso:** `losperris.moderation`  
**Duraciones:** `30s`, `10m`, `1h`, `1h30m`, `7d`, `1w`, `perm` (permanente).

| Comando | Qué hace |
|---|---|
| `/lpa mod kick <jugador> [motivo]` | Expulsa (debe estar online) |
| `/lpa mod warn <jugador> [motivo]` | Advertencia (queda en historial) |
| `/lpa mod mute <jugador> <duración> [motivo]` | Silencia chat/comandos bloqueados |
| `/lpa mod unmute <jugador> [motivo]` | Quita el mute |
| `/lpa mod ban <jugador> <duración> [motivo]` | Banea (puede ser `perm`) |
| `/lpa mod unban <jugador> [motivo]` | Desbanea |
| `/lpa mod history <jugador>` | Historial de sanciones |

**Ejemplo:** `/lpa mod mute Steve 1h Spam en chat`

Aliases: `moderation`, `sanction`.

---

Volver a la [guía](../GUIA.md).
