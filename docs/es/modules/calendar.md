<a id="calendar"></a>

### Calendario (`calendar`)

English: [English](../../en/modules/calendar.md) · Índice: [../GUIA.md](../GUIA.md)

#### Activar

- `modules.calendar: true` · `/lpa modules enable calendar`
- Ajustes: `settings/calendar.yml` · `LosPerrisExtras/settings/calendar.yml`
- Permiso: `losperris.calendar.admin`

#### Comandos

| Comando |
|---|
| `/lpa calendar [list|run <id>|sync|reload]` |

## Qué sí hace

- Ejecuta mensajes/comandos a horas programadas.
- Catch-up y sync-group tras reinicios.

## Qué no hace

- No es un calendario visual in-game.
- Si un comando falla con announce-after-commands, no anuncia.

#### Detalle

A una hora y días: mensaje de chat, título en pantalla, Discord y/o comandos de consola.

**Activar:** `/lpa modules enable calendar`  
**Ajustes:** `settings/calendar.yml` · `LosPerrisExtras/settings/calendar.yml`  
**Permiso:** `losperris.calendar.admin`

#### Comandos

| Comando | Qué hace |
|---|---|
| `/lpa calendar` / `list` | Lista entradas (id, hora, on/off, si usa Discord) |
| `/lpa calendar run <id>` | Ejecuta esa entrada **ahora** (prueba) |
| `/lpa calendar sync` | Recupera el estado programado: ejecuta solo los comandos de la última entrada de cada `sync-group` |
| `/lpa calendar reload` | Recarga el YAML |

#### Abrir y cerrar dimensiones (Nether / End)

El calendario **solo abre y cierra**; no toca los tickets. Los comandos se ejecutan con la consola:

```yaml
announce-after-commands: true   # primero los comandos; el aviso sale solo si funcionaron
catch-up:
  enabled: true                 # al arrancar, recupera el estado correcto (ver abajo)
  delay-seconds: 10
entries:
  apertura_manana:
    time: "08:00"
    sync-group: dimensiones     # entradas que gobiernan el mismo estado comparten grupo
    message:
      chat: "&aNether y End abiertos para los jugadores autorizados."
      discord: true
      discord-title: "Portales abiertos"
    commands: ["lpa portal nether on", "lpa portal end on"]
  cierre_manana:
    time: "14:00"
    sync-group: dimensiones
    message:
      chat: "&cNether y End cerrados."
    commands: ["lpa portal nether off", "lpa portal end off"]
```

Anuncie «para los jugadores **autorizados**» cuando el ticket esté activo, y no diga que unos rangos pueden seguir entrando tras el cierre: el ticket no salta el horario. Con `timezone: "America/Costa_Rica"` las horas son locales.

**Registro en consola:** cada comando deja `calendar: [id] /lpa portal nether on → ejecutado` (o `FALLÓ`), y el portal confirma `portal: nether → ABIERTO (por CONSOLE)`. Con `announce-after-commands: true`, si un comando no existe o da error, **no se anuncia**.

**Reinicios fuera de horario (`catch-up`):** si el servidor se apaga a las 13:00 y vuelve a las 15:00, el Nether se quedaría abierto. Con `catch-up.enabled: true`, al arrancar (tras `delay-seconds`) se ejecutan **solo los comandos**, sin avisos, de la entrada más reciente de cada `sync-group` (aquí `cierre_manana`). También a mano: `/lpa calendar sync`.

#### Cómo configurar una entrada

```yaml
discord:
  webhook: ""                 # vacío = webhook del núcleo
  image: ""
  title: "Aviso del servidor" # título por defecto del embed

entries:
  cierre_manana:              # id interno (no se muestra en Discord)
    enabled: true
    time: "20:00"
    days: [FRI]
    message:
      chat: "&cEl servidor cierra mañana."
      discord: true
      discord-title: "Cierre del servidor"   # ← título bonito en Discord
      discord-image: "https://cdn.ejemplo.com/cierre.png"
      # discord-webhook: "https://discord.com/api/webhooks/..."  # otro canal
      title: "&cCierre"
      subtitle: "&7Mañana 10:00"
    commands:
      - "say Recuerden el cierre"
```

**Prioridad del título Discord:** `discord-title` → `title` del mensaje → `discord.title` global. **Nunca** se usa el id feo (`cierre_manana`).

**Prioridad webhook / imagen:** campo de la entrada → `discord.*` global → webhook del núcleo.

---

Volver a la [guía](../GUIA.md).
