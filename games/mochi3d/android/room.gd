extends Node3D

const WARDROBE_MODEL := "res://mochi-wardrobe.glb"
const ACTIONS := {
	"feed_free": "Dar fruta",
	"bathe": "Bañar",
	"sleep": "Dormir",
	"play_park": "Jugar",
	"train_gym": "Ejercicio",
}
var bridge: Object
var last_snapshot := ""
var poll_time := .1
var controls: HFlowContainer
var status: Label
var last_care_attempt := ""
var waiting := 0.0

func _ready() -> void:
	$Camera.look_at(Vector3(0, .72, 0))
	var environment := WorldEnvironment.new()
	environment.environment = Environment.new()
	environment.environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	environment.environment.ambient_light_color = Color("#f7efff")
	environment.environment.ambient_light_energy = .48
	add_child(environment)
	var ground := MeshInstance3D.new()
	ground.mesh = PlaneMesh.new()
	ground.mesh.size = Vector2(26, 26)
	var material := StandardMaterial3D.new()
	material.albedo_color = Color("#e3d7f0")
	ground.material_override = material
	ground.position.y = -.03
	add_child(ground)

	if not $Catalog.attach_model(load(WARDROBE_MODEL) as PackedScene):
		push_error("Mochi catalog asset could not be loaded")
		get_tree().quit(1)
		return
	if "--verify-catalog" in OS.get_cmdline_user_args() and not OS.has_feature("android"):
		run_catalog_checks()
		return
	if "--wardrobe-frames" in OS.get_cmdline_user_args() and not OS.has_feature("android"):
		record_wardrobe()
		return
	bridge = Engine.get_singleton("KianiMochi")
	if bridge == null:
		push_error("KianiMochi Android host is required")
		get_tree().quit(1)
		return
	$Catalog.clip_finished.connect(func(sequence: int): bridge.completeClip(str(sequence)))
	create_controls()

func create_controls() -> void:
	controls = HFlowContainer.new()
	status = Label.new()
	status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	var layer := CanvasLayer.new()
	add_child(layer)
	var panel := PanelContainer.new()
	layer.add_child(panel)
	panel.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
	panel.offset_left = 24
	panel.offset_right = -24
	panel.offset_top = -200
	panel.offset_bottom = -24
	var column := VBoxContainer.new()
	panel.add_child(column)
	column.add_child(status)
	column.add_child(controls)
	for action in ACTIONS:
		var button := Button.new()
		button.text = ACTIONS[action]
		button.custom_minimum_size = Vector2(106, 56)
		button.pressed.connect(func():
			waiting = 20.0
			set_care_enabled(false)
			status.text = "Confirmando el cuidado…"
			bridge.requestCare(action)
		)
		controls.add_child(button)
	var back := Button.new()
	back.text = "Volver a Kiani"
	back.custom_minimum_size.y = 52
	back.pressed.connect(func(): bridge.closeRoom())
	column.add_child(back)

func _process(delta: float) -> void:
	if bridge == null:
		return
	if waiting > 0.0:
		waiting -= delta
		if waiting <= 0.0:
			set_care_enabled(true)
			status.text = "La confirmación tardó más de lo esperado."
	poll_time += delta
	if poll_time < .1:
		return
	poll_time = 0
	var incoming: String = bridge.readSnapshot()
	if incoming.is_empty() or incoming == last_snapshot:
		return
	last_snapshot = incoming
	var data = JSON.parse_string(incoming)
	var available: bool = data is Dictionary and data.get("supported", false)
	if available:
		available = $Catalog.render_snapshot(data["clip"], data["loop"],
			str(data["sequence"]).to_int(), PackedStringArray(data["wardrobe"]))
	$Catalog.visible = available
	controls.visible = available
	if not available:
		status.text = "Vuelve a Kiani para ver el estado actual de Mochi."
		return
	var attempt: String = data.get("careAttempt", "")
	if not attempt.is_empty() and attempt != last_care_attempt:
		last_care_attempt = attempt
		waiting = 0.0
		set_care_enabled(true)
		status.text = data.get("careMessage", "")

func set_care_enabled(enabled: bool) -> void:
	for child in controls.get_children():
		child.disabled = not enabled

func run_catalog_checks() -> void:
	var catalog := $Catalog
	var clips: PackedStringArray = catalog.player.get_animation_list()
	if not require_condition(clips.size() == 22, "Expected 22 approved clips"):
		return
	for index in range(clips.size()):
		for ids: PackedStringArray in [
				PackedStringArray(["ropa_basica", "accesorio_gafas_estudio"]),
				PackedStringArray(["ropa_basica", "accesorio_brote_mochi", "skin_epica", "decoracion_habitacion"])]:
			if not require_condition(catalog.render_snapshot(clips[index], false, index, ids), "Could not apply " + clips[index]):
				return
			catalog.player.seek(catalog.player.current_animation_length * .5, true)
			for id in catalog.pieces:
				for node in catalog.pieces[id]:
					if not require_condition(node.visible == (id in ids), "Incorrect wardrobe visibility for " + id):
						return
			for mesh in catalog.skin_meshes:
				var override := mesh.get_surface_override_material(0) as StandardMaterial3D
				if not require_condition((override != null) == ids.has("skin_epica"), "Incorrect skin material"):
					return
	if not require_condition(not catalog.render_snapshot(clips[0], false, 0, []), "Stale sequence accepted"):
		return
	if not require_condition(not catalog.render_snapshot(clips[0], false, 23, ["unreleased"]), "Unknown item accepted"):
		return
	for skin in catalog.SKINS:
		if not require_condition(catalog.render_snapshot(clips[0], false, 23, [skin]), "Skin could not be applied"):
			return
		for mesh in catalog.skin_meshes:
			if not require_condition(mesh.get_surface_override_material(0).albedo_color == catalog.SKINS[skin], "Skin color mismatch"):
				return
	catalog.player.seek(.4, true)
	catalog.render_snapshot(clips[0], false, 24, [])
	catalog.player.advance(0)
	if not require_condition(catalog.player.current_animation_position < .04, "A new event could not replay the same clip"):
		return
	print("CATALOG_OK: 22 clips, two combined outfits, three skins, room decoration, stale events and replay")
	get_tree().quit(0)

func require_condition(accepted: bool, message: String) -> bool:
	if not accepted:
		push_error(message)
		get_tree().quit(1)
	return accepted

func record_wardrobe() -> void:
	var catalog := $Catalog
	var angles := [0.0, PI / 2.0, PI]
	var sets := [
		["ropa_basica"], ["accesorio_gafas_estudio"], ["accesorio_brote_mochi"],
		["ropa_basica", "accesorio_gafas_estudio", "decoracion_habitacion"],
		["ropa_basica", "accesorio_brote_mochi", "skin_legendaria"],
	]
	for index in range(sets.size()):
		catalog.render_snapshot("mochi_idle_breath", true, index, PackedStringArray(sets[index]))
		for angle in angles:
			$Camera.position = Vector3(5 * sin(angle), 1.43, 5 * cos(angle))
			$Camera.look_at(Vector3(0, .75, 0))
			for frame in range(12):
				await get_tree().process_frame
	get_tree().quit()
