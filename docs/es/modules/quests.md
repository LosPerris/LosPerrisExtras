<a id="quests"></a>

### Misiones (`quests`)

English: [English](../../en/modules/quests.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.quests: true` · `/lpa modules enable quests`
- Ajustes: `settings/quests.yml` · `LosPerrisExtras/settings/quests.yml`
- Permiso: `losperris.inspect`

#### Comandos

| Comando |
|---|
| `/lpa quests` |
| `/lpa quests <jugador>` |

## Qué sí hace

- Misiones diarias/semanales con progreso y recompensas.
- Staff puede ver misiones de otros.

## Qué no hace

- No crea misiones de NPC ni quests de story.
- Revise recompensas antes de activarlo en producción.

#### Detalle

Misiones diarias y semanales con recompensas. **Revise las recompensas** en `settings/quests.yml` · `LosPerrisExtras/settings/quests.yml` antes de activarlo.

**Activar:** `/lpa modules enable quests`

#### Comandos

| Comando | Quién | Qué hace |
|---|---|---|
| `/lpa quests` | Jugador | Muestra diarias/semanales, progreso y cuándo se renuevan |
| `/lpa quests <jugador>` | Staff (`losperris.inspect`) | Igual, pero de otro jugador |

Aliases: `misiones`.

**Qué ve el jugador:** nombre de cada misión, avance (`3/10`), objetivos múltiples si los hay, y recompensa al completar.

---

Volver a la [guía](../GUIA.md).
