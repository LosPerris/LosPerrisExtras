# -*- coding: utf-8 -*-
"""Split LosPerrisExtras GUIA/GUIDE into docs/{lang}/modules/<id>.md."""
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

MODULES = [
    ("titles", "Títulos", "Titles", "losperris.titles.admin", "settings/titles.yml"),
    ("quests", "Misiones", "Quests", "losperris.inspect", "settings/quests.yml"),
    ("evolution", "Evolución", "Evolution", "losperris.evolution.admin", "settings/evolution.yml"),
    ("streaks", "Rachas", "Streaks", None, "settings/streaks.yml"),
    ("playtime", "Tiempo activo", "Playtime", None, "settings/playtime.yml"),
    ("seasons", "Temporadas", "Seasons", "losperris.seasons.admin", "settings/seasons.yml"),
    ("events", "Eventos", "Events", "losperris.events.admin", "settings/events.yml"),
    ("holograms", "Hologramas", "Holograms", "losperris.holograms.admin", "settings/holograms.yml"),
    ("moderation", "Moderación", "Moderation", "losperris.moderation", "settings/moderation.yml"),
    ("alerts", "Alertas", "Alerts", "losperris.alerts.notify", "settings/alerts.yml"),
    ("portal", "Portales", "Portals", "losperris.portal.admin", "settings/portal.yml"),
    ("calendar", "Calendario", "Calendar", "losperris.calendar.admin", "settings/calendar.yml"),
    ("sandbox", "Sandbox", "Sandbox", "losperris.sandbox.admin", "settings/sandbox.yml"),
    ("usage-limits", "Usage Limits", "Usage Limits", "losperris.usagelimits.admin", "settings/usage-limits.yml"),
    ("custom-commands", "Custom Commands", "Custom Commands", "losperris.customcommands.admin", "settings/custom-commands.yml"),
]

CAN = {
    "titles": {
        "es": (["Desbloquea y equipa títulos por progreso o permiso.", "Admin puede dar/quitar títulos."],
               ["No es un prefijo de chat completo (depende de cómo muestre el título el scoreboard/otros).", "No gestiona LuckPerms prefixes por sí solo."]),
        "en": (["Unlocks and equips titles by progress or permission.", "Admins can give/take titles."],
               ["Not a full chat prefix system by itself.", "Does not manage LuckPerms prefixes alone."]),
    },
    "quests": {
        "es": (["Misiones diarias/semanales con progreso y recompensas.", "Staff puede ver misiones de otros."],
               ["No crea misiones de NPC ni quests de story.", "Revise recompensas antes de activarlo en producción."]),
        "en": (["Daily/weekly quests with progress and rewards.", "Staff can view other players' quests."],
               ["Not an NPC story quest system.", "Review rewards before enabling in production."]),
    },
    "evolution": {
        "es": (["Rangos de por vida con requisitos y recompensas una vez.", "Sube rango a rango (no salta)."],
               ["Catch-up al entrar puede subir varios rangos de golpe si ya cumplía requisitos.", "No es un sistema de jobs/skills de otro plugin."]),
        "en": (["Lifetime ranks with requirements and one-time rewards.", "Ranks up one by one (no skipping)."],
               ["Join catch-up may grant several ranks at once if requirements were already met.", "Not a jobs/skills plugin."]),
    },
    "streaks": {
        "es": (["Racha diaria de conexión con premios por ciclo.", "Placeholders de racha actual/mejor/próximo."],
               ["Si falla un día, la racha vuelve a 1.", "No cuenta actividad dentro del día más allá del login."]),
        "en": (["Daily login streak with cycle rewards.", "Placeholders for current/best/next."],
               ["Missing a day resets the streak to 1.", "Does not track deeper in-day activity beyond login."]),
    },
    "playtime": {
        "es": (["Tiempo activo con opción de excluir AFK (núcleo).", "Recompensas cada N horas."],
               ["Sin módulo `afk` del núcleo, `exclude-afk` no tiene efecto real.", "No sustituye `/lpa top` de horas del núcleo."]),
        "en": (["Active playtime with optional AFK exclusion (core).", "Rewards every N hours."],
               ["Without core `afk`, `exclude-afk` has no real effect.", "Does not replace core hours `/lpa top`."]),
    },
    "seasons": {
        "es": (["Temporadas con ranking y cierre/anuncio.", "Puede premiar podios por estadística."],
               ["Como periods: #1 en varias stats puede recibir varias recompensas.", "No abre/cierra Nether (use portal + calendar)."]),
        "en": (["Seasons with ranking and end announcements.", "Can reward podiums per stat."],
               ["Like periods: #1 on several stats may get several rewards.", "Does not open/close Nether (use portal + calendar)."]),
    },
    "events": {
        "es": (["Eventos temporales con presets, bossbar y ranking.", "Un solo evento a la vez."],
               ["No programa aperturas de portales (calendar).", "No es un sistema de minijuegos externo."]),
        "en": (["Timed events with presets, bossbar and ranking.", "Only one event at a time."],
               ["Does not schedule portal openings (calendar).", "Not an external minigame framework."]),
    },
    "holograms": {
        "es": (["Hologramas de ranking con DecentHolograms o FancyHolograms."],
               ["Sin uno de esos plugins no funciona.", "No crea hologramas decorativos arbitrarios fuera de sus tipos."]),
        "en": (["Ranking holograms via DecentHolograms or FancyHolograms."],
               ["Does nothing without one of those plugins.", "Does not create arbitrary decorative holograms outside its types."]),
    },
    "moderation": {
        "es": (["Kick/warn/mute/ban con historial.", "Puede avisar por Discord."],
               ["No sustituye un anticheat.", "No gestiona todos los ban plugins de terceros."]),
        "en": (["Kick/warn/mute/ban with history.", "Can notify on Discord."],
               ["Not an anticheat.", "Does not replace every third-party ban plugin."]),
    },
    "alerts": {
        "es": (["Avisos de TPS, memoria y base de datos al staff/Discord."],
               ["No repara el lag automáticamente.", "No es un profiler completo."]),
        "en": (["TPS, memory and database alerts to staff/Discord."],
               ["Does not auto-fix lag.", "Not a full profiler."]),
    },
    "portal": {
        "es": (["Portales oficiales con destinos fijos.", "Abre/cierra Nether/End y tickets de acceso.", "Bloquea creación/auto-gen si se configura."],
               ["El ticket no salta un portal cerrado.", "No gestiona portales de mods ajenos fuera del API Bukkit."]),
        "en": (["Official portals with fixed destinations.", "Open/close Nether/End and access tickets.", "Can block creation/auto-gen."],
               ["A ticket does not bypass a closed portal.", "Does not manage foreign mod portals outside Bukkit API."]),
    },
    "calendar": {
        "es": (["Ejecuta mensajes/comandos a horas programadas.", "Catch-up y sync-group tras reinicios."],
               ["No es un calendario visual in-game.", "Si un comando falla con announce-after-commands, no anuncia."]),
        "en": (["Runs messages/commands on a schedule.", "Catch-up and sync-group after restarts."],
               ["Not a visual in-game calendar UI.", "If a command fails with announce-after-commands, nothing is announced."]),
    },
    "sandbox": {
        "es": (["Creativo limitado con inventario real guardado.", "Bloquea contenedores/mods por defecto (deny-by-default).", "Modo probe para descubrir inventarios de mods."],
               ["No intercambia ranuras Curios/accesorios.", "Comportamiento en híbridos Forge+plugins no garantizado sin probar probe.", "No es un worldedit creativo global."]),
        "en": (["Limited creative with real inventory stored.", "Blocks containers/mods by default (deny-by-default).", "Probe mode to discover mod inventories."],
               ["Does not swap Curios/accessory slots.", "Hybrid Forge+plugins behaviour unproven without probe checks.", "Not a global creative WorldEdit mode."]),
    },
    "usage-limits": {
        "es": (["Cuotas por período y cooldowns reutilizables.", "API `UsageLimitsService` + admin `/lpa usagelimits`.", "Puede interceptar comandos ajenos con `target-command`."],
               ["Al interceptar comandos ajenos no confirma si el otro plugin tuvo éxito.", "No crea el comando (eso es custom-commands).", "Bypass solo con el permiso configurado."]),
        "en": (["Reusable period quotas and cooldowns.", "`UsageLimitsService` API + admin `/lpa usagelimits`.", "Can intercept other plugins' commands with `target-command`."],
               ["When intercepting foreign commands it cannot confirm the other plugin succeeded.", "Does not create the command (that is custom-commands).", "Bypass only with the configured permission."]),
    },
    "custom-commands": {
        "es": (["Crea comandos in-game propios desde YAML.", "Consume usage-limits solo si `dispatchCommand` devolvió ok."],
               ["Requiere `usage-limits` activo.", "Si otro plugin registra el mismo /nombre, hay conflicto.", "No son slash commands de Discord."]),
        "en": (["Creates your own in-game commands from YAML.", "Consumes usage-limits only if every `dispatchCommand` returned ok."],
               ["Requires `usage-limits` enabled.", "Conflicts if another plugin registers the same /name.", "Not Discord slash commands."]),
    },
}

# help.cmd keys per module (ExtrasCatalog help keys)
HELP_KEYS = {
    "titles": ["title", "title-admin"],
    "quests": ["quests", "quests-other"],
    "evolution": ["evolucion", "evolution-admin"],
    "streaks": ["streak"],
    "playtime": ["playtime"],
    "seasons": ["season", "season-admin"],
    "events": ["event", "event-admin"],
    "holograms": ["holo"],
    "moderation": ["mod"],
    "alerts": ["alerts"],
    "portal": ["portal"],
    "calendar": ["calendar"],
    "sandbox": ["sandbox"],
    "usage-limits": ["usagelimits"],
    "custom-commands": ["customcommands"],
}


def extract_section(text: str, mid: str) -> str:
    marker = f"(`{mid}`)"
    i = text.find(marker)
    if i < 0:
        return ""
    start = text.rfind("<a id=", 0, i)
    if start < 0:
        start = text.rfind("\n### ", 0, i)
    end = text.find("\n<a id=", i + 1)
    if end < 0:
        end = text.find("\n## ", i + 1)
    if end < 0:
        end = len(text)
    return text[start:end].strip()


def load_usages(lang: str) -> dict[str, str]:
    text = (ROOT / "src/main/resources/lang" / f"{lang}.yml").read_text(encoding="utf-8")
    out = {}
    for m in re.finditer(r"(?m)^    ([a-z0-9-]+):\n      usage: \"([^\"]+)\"", text):
        out[m.group(1)] = m.group(2)
    return out


def build(lang: str, mid: str, title: str, perm: str | None, settings: str, body: str, usages: dict[str, str]) -> str:
    es = lang == "es"
    sib = f"../{'en' if es else 'es'}/modules/{mid}.md"
    index = "../GUIA.md" if es else "../GUIDE.md"
    can, cannot = CAN[mid][lang]
    lines = [
        f'<a id="{mid}"></a>',
        "",
        f"### {title} (`{mid}`)",
        "",
        f"{'English' if es else 'Español'}: [{('English' if es else 'Español')}]({sib}) · "
        f"{'Índice' if es else 'Index'}: [{index}]({index})",
        "",
        "#### " + ("Activar" if es else "Enable"),
        "",
        f"- `modules.{mid}: true` · `/lpa modules enable {mid}`",
        f"- " + ("Ajustes" if es else "Settings") + f": `{settings}`",
        f"- " + ("También" if es else "Also") + f": `LosPerrisExtras/settings/{mid}.yml`",
    ]
    # all catalog permissions are injected by the test helper below via EXTRA_PERMS
    extra_perms = {
        "titles": ["losperris.titles.admin", "losperris.title.staff"],
        "quests": ["losperris.inspect"],
        "evolution": ["losperris.evolution.admin"],
        "seasons": ["losperris.seasons.admin"],
        "events": ["losperris.events.admin"],
        "holograms": ["losperris.holograms.admin"],
        "moderation": ["losperris.moderation"],
        "alerts": ["losperris.alerts.notify"],
        "portal": ["losperris.portal.admin"],
        "calendar": ["losperris.calendar.admin"],
        "sandbox": ["losperris.sandbox.admin"],
        "usage-limits": ["losperris.usagelimits.admin"],
        "custom-commands": ["losperris.customcommands.admin"],
    }.get(mid, [perm] if perm else [])
    if extra_perms:
        lines.append(f"- " + ("Permisos" if es else "Permissions") + f": " + ", ".join(f"`{p}`" for p in extra_perms if p))
    if mid == "custom-commands":
        lines.append(f"- " + ("Depende de" if es else "Requires") + ": `usage-limits`")
    if mid == "holograms":
        lines.append(f"- " + ("Requiere" if es else "Requires") + ": DecentHolograms / FancyHolograms")
    lines.append("")
    keys = HELP_KEYS.get(mid, [])
    if keys:
        lines.append("#### " + ("Comandos" if es else "Commands"))
        lines.append("")
        lines.append("| " + ("Comando" if es else "Command") + " |")
        lines.append("|---|")
        for k in keys:
            u = usages.get(k)
            if u:
                lines.append(f"| `{u}` |")
        lines.append("")
    lines += [
        "## " + ("Qué sí hace" if es else "What it does"),
        "",
        "\n".join(f"- {x}" for x in can),
        "",
        "## " + ("Qué no hace" if es else "What it does not"),
        "",
        "\n".join(f"- {x}" for x in cannot),
        "",
        "#### " + ("Detalle" if es else "Details"),
        "",
    ]
    cleaned = []
    for line in body.splitlines():
        if line.startswith("<a id=") or line.startswith("### "):
            continue
        cleaned.append(line)
    lines.append("\n".join(cleaned).strip())
    lines += ["", "---", "", ("Volver a la" if es else "Back to the") + f" [{('guía' if es else 'guide')}]({index}).", ""]
    return "\n".join(lines)


def short_guide(lang: str) -> str:
    es = lang == "es"
    rows = []
    for mid, es_t, en_t, *_ in MODULES:
        t = es_t if es else en_t
        rows.append(f"| `{mid}` | [{t}](modules/{mid}.md) |")
    table = "\n".join(rows)
    if es:
        return f"""# Guía de LosPerrisExtras

English: [GUIDE.md](../en/GUIDE.md)

Addon de [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI) **1.6.2+** (JAR Extras **1.7.0**).

Esta guía es el **índice**. Cada módulo tiene su página con qué sí / qué no hace.

## Instalar

1. Instale **LosPerrisStatsAPI 1.6.2+**.
2. Copie `LosPerrisExtras-1.7.0.jar` en `plugins/`.
3. Active módulos: `/lpa modules enable <id>` (interruptores en el `config.yml` del núcleo).
4. Ajustes: `plugins/LosPerrisExtras/settings/<módulo>.yml`.

## Permisos

| Permiso | Para qué |
|---|---|
| `losperris.extras.admin` | Admin del addon |
| `losperris.titles.admin` | Títulos |
| `losperris.inspect` | Ver misiones de otros |
| `losperris.evolution.admin` | Evolución |
| `losperris.seasons.admin` | Temporadas |
| `losperris.events.admin` | Eventos |
| `losperris.holograms.admin` | Hologramas |
| `losperris.moderation` | Moderación |
| `losperris.alerts.notify` | Alertas |
| `losperris.portal.admin` | Portales |
| `losperris.calendar.admin` | Calendario |
| `losperris.sandbox.admin` | Sandbox |
| `losperris.usagelimits.admin` | Usage limits |
| `losperris.usagelimits.bypass` | Bypass de cuotas |
| `losperris.customcommands.admin` | Custom commands |

## Módulos

| Id | Página |
|---|---|
{table}

## Más

- [API Reference](API_REFERENCE.md)
"""
    return f"""# LosPerrisExtras Guide

Español: [GUIA.md](../es/GUIA.md)

Addon for [LosPerrisStatsAPI](https://github.com/LosPerris/LosPerrisStatsAPI) **1.6.2+** (Extras JAR **1.7.0**).

This guide is the **index**. Each module has its own page with what it does / does not.

## Install

1. Install **LosPerrisStatsAPI 1.6.2+**.
2. Put `LosPerrisExtras-1.7.0.jar` in `plugins/`.
3. Enable modules: `/lpa modules enable <id>` (switches in the core `config.yml`).
4. Settings: `plugins/LosPerrisExtras/settings/<module>.yml`.

## Permissions

| Permission | Purpose |
|---|---|
| `losperris.extras.admin` | Addon admin |
| `losperris.titles.admin` | Titles |
| `losperris.inspect` | View others' quests |
| `losperris.evolution.admin` | Evolution |
| `losperris.seasons.admin` | Seasons |
| `losperris.events.admin` | Events |
| `losperris.holograms.admin` | Holograms |
| `losperris.moderation` | Moderation |
| `losperris.alerts.notify` | Alerts |
| `losperris.portal.admin` | Portals |
| `losperris.calendar.admin` | Calendar |
| `losperris.sandbox.admin` | Sandbox |
| `losperris.usagelimits.admin` | Usage limits |
| `losperris.usagelimits.bypass` | Quota bypass |
| `losperris.customcommands.admin` | Custom commands |

## Modules

| Id | Page |
|---|---|
{table}

## More

- [API Reference](API_REFERENCE.md)
"""


def main() -> None:
    for lang, guide_name in (("es", "GUIA.md"), ("en", "GUIDE.md")):
        guide_path = ROOT / "docs" / lang / guide_name
        guide = guide_path.read_text(encoding="utf-8")
        usages = load_usages(lang)
        out = ROOT / "docs" / lang / "modules"
        out.mkdir(parents=True, exist_ok=True)
        for mid, es_t, en_t, perm, settings in MODULES:
            title = es_t if lang == "es" else en_t
            body = extract_section(guide, mid)
            page = build(lang, mid, title, perm, settings, body, usages)
            (out / f"{mid}.md").write_text(page, encoding="utf-8", newline="\n")
            print("wrote", lang, mid)
        guide_path.write_text(short_guide(lang), encoding="utf-8", newline="\n")
        print("wrote", guide_name)

    # YAML links
    for lang in ("es", "en"):
        for path in (ROOT / "src/main/resources/defaults" / lang).rglob("*.yml"):
            text = path.read_text(encoding="utf-8")
            n = re.sub(
                r"\{\{DOCS_URL\}\}/" + lang + r"/(GUIA|GUIDE)\.md#([a-z0-9-]+)",
                "{{DOCS_URL}}/" + lang + r"/modules/\2.md",
                text,
            )
            if n != text:
                path.write_text(n, encoding="utf-8", newline="\n")
                print("yaml", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
