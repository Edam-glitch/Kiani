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
    (DEST / "KIANI_PROVENANCE.txt").write_text(
        "ForestWorld — Marc Encar, MIT.\nOriginal revision: " + REVISION +
        "\nOffline entry points adapted; original world and mechanics retained.\n"
        "Desktop smoke test only. Android packaging, touch and Vulkan validation pending.\n")
    print("ForestWorld prepared for single-player evaluation.")

if __name__ == "__main__":
    main()
