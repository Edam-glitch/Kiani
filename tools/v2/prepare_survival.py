#!/usr/bin/env python3
"""Prepare the pinned ForestWorld source for an isolated offline evaluation."""
import pathlib
import shutil
import subprocess

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "build/v2-upstreams/survival"
DEST = ROOT / "build/v2-survival"
REVISION = "d082f51fbbff5c0c1b130b54bc60327fa3fdebd7"

def patch(path, old, new):
    source = path.read_text()
    if source.count(old) != 1:
        raise RuntimeError("Unexpected upstream source: " + str(path) + " / " + old[:80])
    path.write_text(source.replace(old, new))

def main():
    assert subprocess.check_output(["git", "-C", str(SRC), "rev-parse", "HEAD"], text=True).strip() == REVISION
    assert not subprocess.check_output(["git", "-C", str(SRC), "status", "--porcelain"], text=True).strip()
    assert "MIT License" in (SRC / "LICENSE").read_text()
    if DEST.exists():
        shutil.rmtree(DEST)
    shutil.copytree(SRC, DEST, ignore=shutil.ignore_patterns(".git", ".godot"))
    # Keep the original offline gameplay and Forward+ renderer; remove online
    # entry points rather than replacing any survival mechanics.
    menu = DEST / "scripts/menu.gd"
    text = menu.read_text()
    start = text.index('\tbox.add_child(_button("Single player", _on_single))')
    end = text.index('\n\t_status = Label.new()', start)
    text = text[:start] + '\tbox.add_child(_button("Jugar sin conexión", _on_single))\n' + text[end:]
    start = text.index("func _quick_start() -> void:")
    end = text.index("\n\nfunc _caption", start)
    text = text[:start] + '''func _quick_start() -> void:
	for arg in OS.get_cmdline_user_args():
		if arg == "--single":
			_on_single()
			return
''' + text[end:]
    text = text[:text.index("\n\nfunc _on_host() -> void:")] + "\n"
    text = text.replace('title.text = "FOREST WORLD"', 'title.text = "MOCHI: SUPERVIVENCIA"')
    text = text.replace('sub.text = "Survive the forest. Watch out for the bear."', 'sub.text = "Sobrevive al bosque. Cuidado con el oso."')
    text = text.replace('func _start(mode: String) -> void:', 'func _start(_mode: String) -> void:')
    text = text.replace('Session.mode = mode', 'Session.mode = "single"')
    menu.write_text(text)
    session = DEST / "scripts/session.gd"
    patch(session, 'static var use_upnp := true', 'static var use_upnp := false')
    patch(session, 'return mode != "single"', 'return false')
    patch(session, 'return mode != "client"', 'return true')
    # Keep local bookkeeping APIs used by the original world, but stop all
    # connection setup even if a later menu regression changes Session.mode.
    net = DEST / "scripts/net_sync.gd"
    text = net.read_text()
    start = text.index("func start() -> void:")
    end = text.index("\n\nfunc _set_status", start)
    text = text[:start] + 'func start() -> void:\n\tSession.mode = "single"\n\treturn\n' + text[end:]
    net.write_text(text)
    # Use the same pinned MIT joystick as Obby and the robot arena.
    joystick = ROOT / "build/v2-survival-joystick"
    if joystick.exists():
        shutil.rmtree(joystick)
    subprocess.run(["git","init","-q",str(joystick)],check=True)
    pin = "f573d464f89d8f48eb4569386708464d625791c2"
    subprocess.run(["git","-C",str(joystick),"fetch","--depth","1","https://github.com/Saulo-de-Souza/VirtualJoystick.git",pin],check=True,timeout=180)
    subprocess.run(["git","-C",str(joystick),"checkout","--detach","FETCH_HEAD"],check=True)
    assert subprocess.check_output(["git","-C",str(joystick),"rev-parse","HEAD"],text=True).strip()==pin
    shutil.copytree(joystick/"addons/virtual_joystick_plus",DEST/"addons/virtual_joystick_plus")
    shutil.copy2(joystick/"LICENSE.md",DEST/"JOYSTICK_LICENSE.md")
    shutil.copy2(ROOT/"tools/arcade/overlays/mobile_controls.gd",DEST/"scripts/kiani_mobile_controls.gd")
    shutil.copy2(ROOT/"tools/v2/survival_controls.gd",DEST/"scripts/kiani_survival_controls.gd")
    scene = DEST/"scenes/main.tscn"
    patch(scene,'load_steps=2','load_steps=3')
    patch(scene,'[node name="World" type="Node3D"]','[ext_resource type="Script" path="res://scripts/kiani_survival_controls.gd" id="2_touch"]\n\n[node name="World" type="Node3D"]')
    with scene.open("a") as f:
        f.write('\n[node name="KianiTouch" type="CanvasLayer" parent="."]\nlayer = 10\nscript = ExtResource("2_touch")\n')
    # The original game polls physical keys; add an alternate input path.
    player = DEST/"scripts/player_controller.gd"
    text = player.read_text()
    start = text.index("func _wish_dir() -> Vector3:")
    text = text[:start] + text[start:].replace("var input := Vector3.ZERO",'''var controls = get_tree().get_first_node_in_group("kiani_mobile_controls")
	if is_instance_valid(controls):
		var touch: Vector2 = controls.move_vector()
		if touch.length_squared() > 0.01:
			return Vector3(touch.x, 0.0, touch.y).normalized()
	var input := Vector3.ZERO''',1)
    text = text.replace('var captured := Input.mouse_mode == Input.MOUSE_MODE_CAPTURED','var captured := Input.mouse_mode == Input.MOUSE_MODE_CAPTURED or DisplayServer.is_touchscreen_available() or OS.get_cmdline_user_args().has("--kiani-touch-test")')
    for key,action in [("SHIFT","kiani_sprint"),("C","kiani_crouch"),("SPACE","jump")]:
        text = text.replace("Input.is_physical_key_pressed(KEY_"+key+")","(Input.is_physical_key_pressed(KEY_"+key+") or (InputMap.has_action(\""+action+"\") and Input.is_action_pressed(\""+action+"\")))")
    anchor = "	var wish := _wish_dir() if captured else Vector3.ZERO"
    assert text.count(anchor)==1
    text = text.replace(anchor,'''	var controls = get_tree().get_first_node_in_group("kiani_mobile_controls")
	if is_instance_valid(controls):
		var aim: Vector2 = controls.camera_vector()
		rotate_y(-aim.x * delta * 2.4)
		pitch = clampf(pitch - aim.y * delta * 2.4, -1.45, 1.45)
		head.rotation.x = pitch
''' + anchor)
    player.write_text(text)
    patch(DEST/"scripts/world.gd",'var captured := Input.mouse_mode == Input.MOUSE_MODE_CAPTURED','var captured := Input.mouse_mode == Input.MOUSE_MODE_CAPTURED or DisplayServer.is_touchscreen_available() or OS.get_cmdline_user_args().has("--kiani-touch-test")')
    config = DEST/"project.godot"
    with config.open("a") as f:
        f.write('\n[input]\n\njump={\n"deadzone": 0.5,\n"events": []\n}\n')
    (DEST / "KIANI_PROVENANCE.txt").write_text(
        "ForestWorld — Marc Encar, MIT.\nOriginal revision: " + REVISION +
        "\nOffline entry points and MIT touch controls adapted; original world and mechanics retained.\n"
        "Desktop smoke test only. Android packaging, physical-device touch and Vulkan validation pending.\n")
    print("ForestWorld prepared for single-player evaluation.")

if __name__ == "__main__":
    main()
