#!/usr/bin/env python3
"""Reuse the pinned, assembled city engine for a separate retail game."""
import pathlib
import shutil
import sys

workspace = pathlib.Path(sys.argv[1]).resolve()
project = workspace / "tycoon"
overlays = pathlib.Path(__file__).resolve().parent / "overlays"
if project.exists():
    raise SystemExit("Use a fresh workspace")
shutil.copytree(workspace / "city-builder", project, ignore=shutil.ignore_patterns(".git", ".godot"))
# Bundle pinned, licensed external models in the existing Godot project.
vendor = pathlib.Path(__file__).resolve().parent / "vendor" / "kaykit_furniture"
destination = project / "kiani_assets" / "furniture"
destination.mkdir(parents=True, exist_ok=True)
for name in ("armchair", "bed_single_A", "chair_A", "lamp_table", "couch", "cabinet_small"):
    shutil.copy2(vendor / (name + ".gltf"), destination / (name + ".gltf"))
for name in ("LICENSE.txt", "manifest.json"):
    shutil.copy2(vendor / name, destination / name)

for name in ("tycoon_rules.gd", "tycoon_controls.gd", "tycoon_rules_test.gd", "mochi_avatar.gd"):
    shutil.copy2(overlays / name, project / "scripts" / ("kiani_" + name))

def patch(path, old, new):
    file = project / path
    data = file.read_text()
    if data.count(old) != 1:
        raise ValueError(f"Unexpected anchor: {path}: {old}")
    file.write_text(data.replace(old, new))

patch("project.godot", 'config/name="Ciudad Kiani Prototype"', 'config/name="Mochi Tycoon Prototype"')
patch("scripts/builder.gd", 'load("res://scripts/kiani_city_controls.gd")', 'load("res://scripts/kiani_tycoon_controls.gd")')
print("Mochi Tycoon source assembled; runtime validation required.")
