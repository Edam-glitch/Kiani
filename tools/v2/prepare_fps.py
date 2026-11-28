#!/usr/bin/env python3
"""Patch only Android integration boundaries of the pinned Kenney FPS starter."""
import pathlib
import shutil
import sys

root = pathlib.Path(__file__).resolve().parents[2]
work = pathlib.Path(sys.argv[1])
project = work / "zombie"
notices = project / "kiani-notices"
notices.mkdir()
readme = (project / "README.md").read_text()
assert "MIT License" in readme and "CC0 licensed" in readme
shutil.copy2(project / "README.md", notices / "kenney-readme.md")
shutil.copy2(work / "virtual-joystick/LICENSE.md", notices / "virtual-joystick-mit.txt")
(notices / "PROVENANCE.txt").write_text("Kenney FPS 185fd2326d74a5cf858cffc616f87cf9696f9cc0\nVirtualJoystick f573d464f89d8f48eb4569386708464d625791c2\n")
shutil.copytree(work / "virtual-joystick/addons/virtual_joystick_plus", project / "addons/virtual_joystick_plus", dirs_exist_ok=False)
shutil.copy2(root / "tools/arcade/overlays/mobile_controls.gd", project / "scripts/kiani_mobile_controls.gd")
shutil.copy2(root / "tools/v2/fps_controls.gd", project / "scripts/kiani_fps_controls.gd")

def patch(path, old, new):
    p = project / path
    text = p.read_text()
    if text.count(old) != 1:
        raise SystemExit("Unexpected upstream source: " + path + " / " + old[:80])
    p.write_text(text.replace(old, new))

patch("project.godot", 'config/name="Starter Kit FPS"', 'config/name="Mochi Robot Arena"')
# Do not preload the joystick through an autoload: Godot creates autoloads
# before importing PNG resources on a fresh checkout. Instantiate it in the
# original main scene, just as the working Obby integration does.

# Current native host uses Compatibility on Android. Retain models and combat.
patch("project.godot", '"4.6", "Forward Plus"', '"4.6", "GL Compatibility"')
patch("project.godot", "[rendering]", '[rendering]\n\nrenderer/rendering_method="gl_compatibility"\nrenderer/rendering_method.mobile="gl_compatibility"')
for effect in ("ssao", "glow"):
    patch("scenes/main-environment.tres", effect + "_enabled = true", effect + "_enabled = false")
patch("objects/player.gd", "func _ready():\n\tInput.mouse_mode = Input.MOUSE_MODE_CAPTURED", "func _ready():\n\tif not DisplayServer.is_touchscreen_available():\n\t\tInput.mouse_mode = Input.MOUSE_MODE_CAPTURED\n\telse:\n\t\tmouse_captured = false")
patch("objects/player.gd", "var input := Input.get_vector(\"move_left\", \"move_right\", \"move_forward\", \"move_back\")", """var input := Input.get_vector("move_left", "move_right", "move_forward", "move_back")
	var controls = get_tree().get_first_node_in_group("kiani_mobile_controls")
	if controls != null:
		var touch: Vector2 = controls.move_vector()
		if touch.length_squared() > 0.0:
			input = touch""")
patch("objects/player.gd", 'var rotation_input := Input.get_vector("camera_right", "camera_left", "camera_down", "camera_up")', '''var rotation_input := Input.get_vector("camera_right", "camera_left", "camera_down", "camera_up")
	if controls != null:
		var touch_aim: Vector2 = controls.camera_vector()
		if touch_aim.length_squared() > 0.0:
			rotation_input = -touch_aim''')
patch("objects/player.gd", "container.remove_child(n)", "container.remove_child(n)\n\t\tn.queue_free()")
# The bundled font lacks its original OFL notice in this repository.
# Use the Godot default font until the exact original font can be verified.
scene = project / "scenes/main.tscn"
lines = scene.read_text().splitlines()
scene.write_text("\n".join(line for line in lines if not ('path="res://fonts/lilita_one_regular.ttf"' in line or line == 'font = ExtResource("3_w27de")')) + "\n")
scene_text = scene.read_text()
first_resource = scene_text.index("[ext_resource ")
scene_text = scene_text[:first_resource] + '[ext_resource type="Script" path="res://scripts/kiani_fps_controls.gd" id="99_kiani_controls"]\n' + scene_text[first_resource:]
assert '[node name="Main" type="Node3D"' in scene_text
scene_text += '\n[node name="KianiFPSControls" type="CanvasLayer" parent="."]\nlayer = 5\nscript = ExtResource("99_kiani_controls")\n'
scene.write_text(scene_text)
for path in project.glob("fonts/lilita_one_regular.ttf*"):
    path.unlink()
print("Original robot arena staged. Not a finished zombie game.")
