#!/usr/bin/env python3
"""Build a separate farm prototype from the assembled, pinned city-builder base."""
import pathlib
import shutil
import sys

workspace = pathlib.Path(sys.argv[1]).resolve()
source = workspace / "city-builder"
project = workspace / "farm"
overlays = pathlib.Path(__file__).resolve().parent / "overlays"
if project.exists():
    raise SystemExit("Use a fresh workspace")
shutil.copytree(source, project, ignore=shutil.ignore_patterns(".git", ".godot"))
for name in ("farm_rules.gd", "farm_controls.gd", "farm_rules_test.gd", "mochi_avatar.gd"):
    shutil.copy2(overlays / name, project / "scripts" / ("kiani_" + name))

def patch(path, old, new):
    file = project / path
    text = file.read_text()
    if text.count(old) != 1:
        raise ValueError(f"Unexpected city assembly anchor: {path}: {old}")
    file.write_text(text.replace(old, new))

patch("project.godot", 'config/name="Ciudad Kiani Prototype"', 'config/name="Granja Mochi Prototype"')
patch("scripts/builder.gd", 'load("res://scripts/kiani_city_controls.gd")', 'load("res://scripts/kiani_farm_controls.gd")')
# Farm save is separate from city save; the farm controls never call city save/load.
print("Granja Mochi source assembled; asset, device and runtime validation required.")
