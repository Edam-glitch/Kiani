"""Compile the chapter graph to the published Ink JSON format with inklecate."""

import argparse
import json
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory


ROOT = Path(__file__).resolve().parents[2]
CHAPTERS = ROOT / "app/src/main/assets/manga"


def knot(identifier):
    return "panel_" + identifier.replace("-", "_")


def source(chapter):
    lines = [f"-> {knot(chapter['start'])}"]
    for panel in chapter["panels"]:
        lines.extend(["", f"=== {knot(panel['id'])} ===", f"PANEL {panel['id']}"])
        if panel["choices"]:
            for choice in panel["choices"]:
                label = choice["label"]
                if any(character in label for character in "[]#{}\\\n\r"):
                    raise ValueError(f"Unsupported Ink choice text: {label}")
                lines.append(f"* [{label}] -> {knot(choice['target'])}")
        elif panel["next"] is not None:
            lines.append(f"-> {knot(panel['next'])}")
        else:
            lines.append("-> END")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("compiler", nargs="+", help="the inklecate executable, or dotnet and inklecate.dll")
    args = parser.parse_args()
    with TemporaryDirectory() as directory:
        for path in sorted(CHAPTERS.glob("*/chapter.json")):
            chapter = json.loads(path.read_text(encoding="utf-8"))
            ink = Path(directory) / (chapter["id"] + ".ink")
            ink.write_text(source(chapter), encoding="utf-8")
            compiled = ink.with_suffix(".json")
            subprocess.run([*args.compiler, "-o", str(compiled), str(ink)], check=True)
            destination = path.with_name("story.ink.json")
            data = json.loads(compiled.read_text(encoding="utf-8-sig"))
            if args.check:
                if json.loads(destination.read_text(encoding="utf-8")) != data:
                    raise SystemExit(f"Compiled story is outdated: {path}")
            else:
                destination.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
