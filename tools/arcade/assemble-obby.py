#!/usr/bin/env python3
"""Assemble the pinned Kenney platformer and mobile controls; never run external scripts."""
import pathlib
import shutil
import sys

workspace = pathlib.Path(sys.argv[1]).resolve()
project = workspace / "platformer"
overlays = pathlib.Path(__file__).resolve().parent / "overlays"
addons = project / "addons" / "virtual_joystick_plus"
if addons.exists():
    raise SystemExit("Use a fresh fetched workspace.")
shutil.copytree(workspace / "virtual-joystick" / "addons" / "virtual_joystick_plus", addons)
notices = project / "kiani-notices"
notices.mkdir()
shutil.copy2(workspace / "virtual-joystick" / "LICENSE.md", notices / "virtual-joystick-mit.txt")
shutil.copy2(project / "LICENSE.md", notices / "kenney-mit.txt")
shutil.copy2(project / "README.md", notices / "kenney-readme.md")
shutil.copy2(workspace / "PROVENANCE.txt", notices / "PROVENANCE.txt")
for name in ("mobile_controls.gd", "mochi_avatar.gd", "save_scope.gd", "obby_checkpoint.gd"):
    source = overlays / name
    shutil.copy2(source, project / "scripts" / ("kiani_" + source.name))

def replace_exact(path, old, new):
    file = project / path
    data = file.read_text()
    if data.count(old) != 1:
        raise ValueError(f"Unexpected upstream source: {path}, {old[:80]}")
    file.write_text(data.replace(old, new))

replace_exact("project.godot", 'config/name="Starter Kit 3D Platformer"', 'config/name="Mochi Obby Prototype"')
replace_exact("project.godot", '"4.6", "Forward Plus"', '"4.6", "GL Compatibility"')
replace_exact("project.godot", "[rendering]", '[rendering]\n\nrenderer/rendering_method="gl_compatibility"\nrenderer/rendering_method.mobile="gl_compatibility"')
replace_exact("scripts/main.gd", 'func _ready() -> void:', '''func _ready() -> void:
	# Mobile overlay also available for touch simulation in the prototype.
	var controls = load("res://scripts/kiani_mobile_controls.gd").new()
	add_child(controls)
	var character = $Player/Character
	for child in character.get_children():
		if child is Node3D:
			child.hide()
	var mochi = load("res://scripts/kiani_mochi_avatar.gd").new()
	character.add_child(mochi)''')
replace_exact("scripts/player.gd", 'input.z = Input.get_axis("move_forward", "move_back")', '''input.z = Input.get_axis("move_forward", "move_back")
	var controls = get_tree().get_first_node_in_group("kiani_mobile_controls")
	if controls != null:
		var touch_move: Vector2 = controls.move_vector()
		if touch_move.length_squared() > 0.0:
			input.x = touch_move.x
			input.z = touch_move.y''')
replace_exact("scripts/view.gd", 'input.x = Input.get_axis("camera_up", "camera_down")', '''input.x = Input.get_axis("camera_up", "camera_down")
	var controls = get_tree().get_first_node_in_group("kiani_mobile_controls")
	if controls != null:
		var touch_camera: Vector2 = controls.camera_vector()
		if touch_camera.length_squared() > 0.0:
			input.y = touch_camera.x
			input.x = touch_camera.y''')
# Keep the brick's embedded material instead of asking the Godot importer
# to extract a nonexistent named colormap. Geometry, scale and scene UID stay intact.
replace_exact("models/brick.glb.import", "materials/extract=1", "materials/extract=0")
# Compatibility mode omits expensive Forward+ effects in the original environment.
replace_exact("scenes/main-environment.tres", "ssao_enabled = true", "ssao_enabled = false")
replace_exact("scenes/main-environment.tres", "glow_enabled = true", "glow_enabled = false")
print("Mochi Obby source assembled. Godot import, asset/license audit and device test still required.")
