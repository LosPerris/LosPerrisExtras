<a id="custom-commands"></a>

### Custom Commands (`custom-commands`)

English: [English](../../en/modules/custom-commands.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.custom-commands: true` · `/lpa modules enable custom-commands`
- Ajustes: `settings/custom-commands.yml` · `LosPerrisExtras/settings/custom-commands.yml`
- Permiso: `losperris.customcommands.admin`
- Depende de: `usage-limits`

#### Comandos

| Comando |
|---|
| `/lpa customcommands [list|reload]` |

## Qué sí hace

- Crea comandos in-game propios desde YAML.
- Consume usage-limits solo si `dispatchCommand` devolvió ok.

## Qué no hace

- Requiere `usage-limits` activo.
- Si otro plugin registra el mismo /nombre, hay conflicto.
- No son slash commands de Discord.

#### Detalle

Crea comandos in-game **vuestros** (p. ej. `/levantarme` → `revive {player}`) y, si quieren cuota, apuntan a un id de `usage-limits`.

**Activar:** `/lpa modules enable custom-commands` (requiere `usage-limits` activo)  
**Ajustes:** `settings/custom-commands.yml` · `LosPerrisExtras/settings/custom-commands.yml`  
**Permiso:** `losperris.customcommands.admin`

#### Flujo

1. El jugador escribe `/levantarme`
2. Si hay `usage-limit`, se comprueba la cuota
3. Se ejecutan las líneas (`run-as: console` o `player`)
4. Solo si todas devolvieron ok se consume un uso

```yaml
commands:
  levantarme:
    enabled: true
    aliases: [up]
    permission: ""
    usage-limit: levantarme
    run-as: console
    commands:
      - "revive {player}"
```

Variables: `{player}`, `{uuid}`, `{world}`, `{x}`, `{y}`, `{z}`.  
Admin: `/lpa customcommands list|reload`.  
Si otro plugin ya registra el mismo nombre, desactívelo allí o cambie el label.

---

---

Volver a la [guía](../GUIA.md).
