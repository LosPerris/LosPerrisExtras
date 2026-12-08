<a id="usage-limits"></a>

### Usage Limits (`usage-limits`)

English: [English](../../en/modules/usage-limits.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.usage-limits: true` · `/lpa modules enable usage-limits`
- Ajustes: `settings/usage-limits.yml` · `LosPerrisExtras/settings/usage-limits.yml`
- Permiso: `losperris.usagelimits.admin`

#### Comandos

| Comando |
|---|
| `/lpa usagelimits [reload|check <jugador> <accion>|reset <jugador> <accion|all>|info <accion>]` |

## Qué sí hace

- Cuotas por período y cooldowns reutilizables.
- API `UsageLimitsService` + admin `/lpa usagelimits`.
- Puede interceptar comandos ajenos con `target-command`.

## Qué no hace

- Al interceptar comandos ajenos no confirma si el otro plugin tuvo éxito.
- No crea el comando (eso es custom-commands).
- Bypass solo con el permiso configurado.

#### Detalle

Motor reutilizable de **cuotas por período** y **cooldowns**. Otros módulos y plugins lo usan vía API; los comandos propios lo consumen con `usage-limit`.

**Activar:** `/lpa modules enable usage-limits`  
**Ajustes:** `settings/usage-limits.yml` · `LosPerrisExtras/settings/usage-limits.yml`  
**Permiso admin:** `losperris.usagelimits.admin` · **Bypass:** `losperris.usagelimits.bypass`

#### Comandos

| Comando | Qué hace |
|---|---|
| `/lpa usagelimits reload` | Recarga el YAML |
| `/lpa usagelimits check <jugador> <accion>` | Usos, límite y cooldown |
| `/lpa usagelimits reset <jugador> <accion\|all>` | Reinicia contadores |
| `/lpa usagelimits info <accion>` | Configuración del límite |

#### Ejemplo de límite

```yaml
timezone: "America/Costa_Rica"
limits:
  levantarme:
    enabled: true
    period: DAILY          # SECONDLY|MINUTELY|HOURLY|DAILY|WEEKLY|MONTHLY
    period-amount: 1
    limit: 2
    cooldown: 0            # p. ej. 30s, 5m, 1h
    overrides:
      - permission: losperris.usagelimits.vip
        limit: 4
  home:                    # comando de OTRO plugin
    enabled: true
    target-command: home
    period: DAILY
    limit: 10
    cooldown: 30s
```

Prioridad: bypass → mayor `limit` entre overrides cuyo permiso tenga el jugador → límite base. Los períodos se calculan con la zona horaria (medianoche local para DAILY); no hace falta un timer a las 00:00.

#### API (plugins / módulos)

```java
UsageLimitsService ul = Bukkit.getServicesManager().load(UsageLimitsService.class);
if (ul != null && ul.tryConsume(player, "special_ability")) {
    // ejecutar la acción
}
```

Métodos: `check`, `tryConsume`, `consume`, `refund`, `remaining` vía `snapshot`, `reset`, `resetAll`.

---

Volver a la [guía](../GUIA.md).
