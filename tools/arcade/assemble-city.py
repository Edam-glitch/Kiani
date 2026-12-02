#!/usr/bin/env python3
"""Adapt pinned Kenney City Builder without replacing its existing GridMap engine."""
import pathlib
import shutil
import sys

workspace = pathlib.Path(sys.argv[1]).resolve()
project = workspace / "city-builder"
overlays = pathlib.Path(__file__).resolve().parent / "overlays"
addons = project / "addons" / "virtual_joystick_plus"
if addons.exists():
    raise SystemExit("Use a fresh workspace")
shutil.copytree(workspace / "virtual-joystick" / "addons" / "virtual_joystick_plus", addons)
notices = project / "kiani-notices"
notices.mkdir()
shutil.copy2(workspace / "virtual-joystick" / "LICENSE.md", notices / "virtual-joystick-mit.txt")
shutil.copy2(project / "LICENSE.md", notices / "kenney-mit.txt")
shutil.copy2(project / "README.md", notices / "kenney-readme.md")
shutil.copy2(workspace / "PROVENANCE.txt", notices / "PROVENANCE.txt")
for name in ("city_controls.gd", "city_economy.gd", "city_economy_test.gd", "save_scope.gd", "save_scope_test.gd", "smoke_lifecycle.gd"):
    shutil.copy2(overlays / name, project / "scripts" / ("kiani_" + name))

def patch(path, old, new):
    file = project / path
    content = file.read_text()
    if content.count(old) != 1:
        raise ValueError(f"Unexpected upstream anchor: {path}: {old[:90]}")
    file.write_text(content.replace(old, new))

patch("project.godot", 'config/name="Starter Kit City Builder"', 'config/name="Ciudad Kiani Prototype"')
patch("project.godot", '"4.6", "Forward Plus"', '"4.6", "GL Compatibility"')
patch("project.godot", "[editor]", '[display]\n\nwindow/size/viewport_width=1280\nwindow/size/viewport_height=720\nwindow/stretch/mode="canvas_items"\nwindow/stretch/aspect="expand"\n\n[editor]')
patch("project.godot", "anti_aliasing/quality/msaa_3d=2", 'renderer/rendering_method="gl_compatibility"\nrenderer/rendering_method.mobile="gl_compatibility"\nanti_aliasing/quality/msaa_3d=0')
patch("scenes/main-environment.tres", "ssao_enabled = true", "ssao_enabled = false")
patch("scripts/builder.gd", "func _process(delta):", """const KianiEconomy = preload("res://scripts/kiani_city_economy.gd")
var kiani_cell := Vector3i.ZERO
var kiani_turn: int = 0

func _process(delta):
	# Select the ground tile at the screen center, not the HUD or touch point.
	var target = get_viewport().get_visible_rect().size * 0.5
	var world = plane.intersects_ray(view_camera.project_ray_origin(target), view_camera.project_ray_normal(target))
	if world != null:
		kiani_cell = Vector3i(clampi(roundi(world.x), -12, 12), 0, clampi(roundi(world.z), -12, 12))
		selector.position = selector.position.lerp(Vector3(kiani_cell), minf(delta * 40, 1.0))
	
func _original_desktop_process(delta):""")
# Keep existing mesh previews, map and placement resources, but only update on selection.
patch("scripts/builder.gd", "func _ready():", """func _ready():
	get_parent().call_deferred("add_child", load("res://scripts/kiani_city_controls.gd").new())""")
patch("scripts/builder.gd", 'cash_display.text = "$" + str(map.cash)', 'cash_display.text = str(map.cash) + " créditos"')
# Local data-only save, no arbitrary .res resource loading and no external economy.
with (project / "scripts/builder.gd").open("a") as out:
    out.write("""
func kiani_build() -> String:
	if gridmap.get_cell_item(kiani_cell) != -1:
		return "Primero retira la construcción existente."
	var cost: int = structures[index].price
	if cost < 0 or cost > map.cash:
		return "No tienes suficientes créditos de simulación."
	if gridmap.get_used_cells().size() >= 240:
		return "Ciudad al límite de 240 construcciones."
	gridmap.set_cell_item(kiani_cell, index, gridmap.get_orthogonal_index_from_basis(selector.basis))
	map.cash -= cost
	update_cash()
	return "Construcción realizada."

func kiani_remove() -> String:
	if gridmap.get_cell_item(kiani_cell) == -1:
		return "No hay una construcción aquí."
	gridmap.set_cell_item(kiani_cell, -1)
	return "Casilla liberada (sin devolución de créditos)."

func kiani_cells() -> Array:
	var cells: Array = []
	for cell in gridmap.get_used_cells():
		cells.append([cell.x, cell.z, gridmap.get_cell_item(cell), gridmap.get_cell_item_orientation(cell)])
	return cells

func kiani_report() -> Dictionary:
	return KianiEconomy.summarize(kiani_cells())

func kiani_next_turn() -> String:
	if kiani_turn >= KianiEconomy.MAX_TURN:
		return "Has completado el máximo de turnos de esta ciudad."
	var report = KianiEconomy.next_turn(map.cash, kiani_turn, kiani_cells())
	map.cash = report.cash
	kiani_turn = report.turn
	update_cash()
	return "Turno %d · Ingresos %d · Gastos %d · Cambio %d" % [kiani_turn, report.revenue, report.expenses, report.change]

func kiani_save() -> String:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("city")
	if save_base.is_empty():
		return "Perfil no disponible; guardado deshabilitado."
	# Write a complete temp file before replacing the last valid save.
	var file = FileAccess.open(save_base + ".tmp", FileAccess.WRITE)
	if file == null:
		return "No se pudo guardar."
	file.store_string(JSON.stringify({"version": 1, "cash": map.cash, "turn": kiani_turn, "cells": kiani_cells()}))
	file.flush()
	var result = file.get_error()
	file.close()
	if result != OK:
		return "No se pudo escribir el mapa."
	if DirAccess.rename_absolute(save_base + ".tmp", save_base + ".json") != OK:
		return "No se pudo actualizar el guardado."
	return "Ciudad guardada en este dispositivo."

func kiani_load() -> String:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("city")
	if save_base.is_empty():
		return "Perfil no disponible; guardado deshabilitado."
	var file = FileAccess.open(save_base + ".json", FileAccess.READ)
	if file == null or file.get_length() > 32768:
		return "No hay un guardado válido."
	var data = JSON.parse_string(file.get_as_text())
	file.close()
	if not data is Dictionary or data.get("version") != 1:
		return "Guardado incompatible."
	var cash = data.get("cash")
	var cells = data.get("cells")
	var turn = data.get("turn", 0)
	if not (turn is int or turn is float) or turn != floor(turn) or turn < 0 or turn > KianiEconomy.MAX_TURN:
		return "Turno inválido."
	if not (cash is int or cash is float) or cash != floor(cash) or cash < 0 or cash > 10000:
		return "Presupuesto inválido."
	if not cells is Array or cells.size() > 240:
		return "Mapa inválido."
	var seen = {}
	for cell in cells:
		if not cell is Array or cell.size() != 4:
			return "Casilla inválida."
		for value in cell:
			if not (value is int or value is float) or value != floor(value):
				return "Valor inválido."
		if abs(cell[0]) > 12 or abs(cell[1]) > 12 or cell[2] < 0 or cell[2] >= structures.size() or cell[3] < 0 or cell[3] >= 24:
			return "Casilla fuera de límites."
		var position_key = Vector2i(int(cell[0]), int(cell[1]))
		if seen.has(position_key):
			return "Casilla duplicada."
		seen[position_key] = true
	# Validate all data before replacing current city.
	gridmap.clear()
	map.cash = int(cash)
	kiani_turn = int(turn)
	for cell in cells:
		gridmap.set_cell_item(Vector3i(int(cell[0]), 0, int(cell[1])), int(cell[2]), int(cell[3]))
	update_cash()
	return "Ciudad recuperada."
""")
print("Ciudad Kiani source assembled; runtime and touch QA required.")
