# -*- coding: utf-8 -*-
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
HELP = {
    "titles": ["title", "title-admin"],
    "quests": ["quests", "quests-other"],
    "evolution": ["evolution", "evolution-admin"],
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
PERMS = {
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
}


def usages(lang: str) -> dict[str, str]:
    text = (ROOT / "src/main/resources/lang" / f"{lang}.yml").read_text(encoding="utf-8")
    return {m.group(1): m.group(2) for m in re.finditer(r'(?m)^    ([a-z0-9-]+):\n      usage: "([^"]+)"', text)}


def main() -> None:
    for lang in ("es", "en"):
        u = usages(lang)
        h = "#### Comandos" if lang == "es" else "#### Commands"
        col = "Comando" if lang == "es" else "Command"
        for mid, keys in HELP.items():
            path = ROOT / "docs" / lang / "modules" / f"{mid}.md"
            text = path.read_text(encoding="utf-8")
            block = h + "\n\n| " + col + " |\n|---|\n" + "\n".join(f"| `{u[k]}` |" for k in keys) + "\n"
            if h in text:
                text = re.sub(rf"{re.escape(h)}\n.*?(?=\n## |\n#### |\Z)", block, text, count=1, flags=re.S)
            else:
                text = re.sub(r"\n## (Qué sí hace|What it does)\n", "\n" + block + "\n## \\1\n", text, count=1)
            for perm in PERMS.get(mid, []):
                if f"`{perm}`" not in text:
                    text = text.replace(
                        "#### Activar\n\n" if lang == "es" else "#### Enable\n\n",
                        ("#### Activar\n\n" if lang == "es" else "#### Enable\n\n") + f"- `{perm}`\n",
                        1,
                    )
            needle = f"LosPerrisExtras/settings/{mid}.yml"
            if needle not in text:
                text = text.replace(f"`settings/{mid}.yml`", f"`settings/{mid}.yml` · `{needle}`")
            path.write_text(text, encoding="utf-8", newline="\n")
            print("fixed", lang, mid)


if __name__ == "__main__":
    main()
