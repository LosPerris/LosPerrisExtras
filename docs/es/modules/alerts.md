<a id="alerts"></a>

### Alertas (`alerts`)

English: [English](../../en/modules/alerts.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.alerts: true` · `/lpa modules enable alerts`
- Ajustes: `settings/alerts.yml` · `LosPerrisExtras/settings/alerts.yml`
- Permiso: `losperris.alerts.notify`

#### Comandos

| Comando |
|---|
| `/lpa alerts` |

## Qué sí hace

- Avisos de TPS, memoria y base de datos al staff/Discord.

## Qué no hace

- No repara el lag automáticamente.
- No es un profiler completo.

#### Detalle

Vigila TPS, memoria y base de datos. Avisa en web, chat (staff) y Discord con **títulos legibles**.

**Activar:** `/lpa modules enable alerts`  
**Ajustes:** `settings/alerts.yml` · `LosPerrisExtras/settings/alerts.yml` — umbrales y `notify.discord-webhook` / `discord-image` opcionales.

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa alerts` | Staff (`alerts.notify`) | Muestra TPS, % memoria y si la DB responde |

Aliases: `alertas`.

---

Volver a la [guía](../GUIA.md).
