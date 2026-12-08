<a id="playtime"></a>

### Tiempo activo (`playtime`)

English: [English](../../en/modules/playtime.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.playtime: true` · `/lpa modules enable playtime`
- Ajustes: `settings/playtime.yml` · `LosPerrisExtras/settings/playtime.yml`

#### Comandos

| Comando |
|---|
| `/lpa playtime` |

## Qué sí hace

- Tiempo activo con opción de excluir AFK (núcleo).
- Recompensas cada N horas.

## Qué no hace

- Sin módulo `afk` del núcleo, `exclude-afk` no tiene efecto real.
- No sustituye `/lpa top` de horas del núcleo.

#### Detalle

Cuenta segundos de juego **activo** (si `exclude-afk: true` y el módulo `afk` del núcleo está on, el AFK no suma). Cada `every-hours` da la recompensa de `settings/playtime.yml` · `LosPerrisExtras/settings/playtime.yml`.

**Activar:** `/lpa modules enable playtime`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa playtime` | Jugador | Horas activas acumuladas y tiempo hasta el próximo premio |

Aliases: `tiempo`, `tiempoactivo`.

Placeholders: `%losperrisapi_playtime_active%`, `playtime_next`.

---

## 4. Competición

---

Volver a la [guía](../GUIA.md).
