extends Node3D

const Rules = preload("res://expedition.gd")
const Art = preload("res://art.gd")
const Storage = preload("res://storage.gd")
const CABINET = preload("res://assets/storage.gltf")
const HOME := Vector3(-16.0, 0, 0)
const RIVAL_DOCKS := [Vector3(16, 0, -7), Vector3(17, 0, 7)]
const SITES := [Vector3(-9, 0, -3), Vector3(-6, 0, 6), Vector3(1, 0, -7),
	Vector3(6, 0, 4), Vector3(9, 0, -5), Vector3(13, 0, 2)]
const DARK := Color("#132937")
const PAPER := Color("#f0dfbe")
const AMBER := Color("#f2bb77")

var expedition := Rules.new()
var art := Art.new()
var store := Storage.new()
var avatar: Node3D
var camera: Camera3D
var lamps: Node3D
var sun: DirectionalLight3D
var home_glow: Node3D
var cargo_visual: Node3D
var cabins: Array[Node3D] = []
var pods: Array[Dictionary] = []
var rivals: Array[Dictionary] = []
var next_appearance := 0
var rivals_delivered := 0
var lost_to_tide := 0
var paused := false
var low_motion := false
var low_graphics := false
var show_journal := false
var save_file := ""
var save_status := ""
var notice := ""
var notice_until := 0.0
var jog := 0.0
var wash_seconds := 0.0
var hold := Vector2.ZERO
var touch_id := -1
var sound: AudioStreamPlayer
var hud: CanvasLayer
var marks: Label
var ledger: Label
var brief: Label
var toast: Label
var tide: ProgressBar
var action: Button
var archive: PanelContainer
var archive_text: Label
var upgrades_ui: Array[Button] = []
var beacon_button: Button
var next_season_button: Button
var show_time := 0.0
var capture_path := ""
var capture_journal := false

func _ready() -> void:
	low_graphics = OS.has_feature("mobile")
	var options := OS.get_cmdline_user_args()
	for option in options:
		if option.begins_with("--heist-capture=") and OS.is_debug_build():
			capture_path = option.get_slice("=", 1)
	capture_journal = not capture_path.is_empty() and "--heist-capture-journal" in options
	if not capture_path.is_empty() and "--heist-capture-light" in options:
		low_graphics = true
	save_file = store.path_from(options, OS.has_feature("mobile"))
	if not save_file.is_empty():
		save_status = store.load_run(save_file, expedition)
	_build_world()
	_build_hud()
	_spawn_intro()
	if capture_journal:
		show_journal = true
	if not expedition.carrying.is_empty():
		_show_cargo()
	if save_status == "damaged":
		_announce("El cuaderno anterior está dañado. Esta salida funciona sin sobrescribirlo.")
	elif save_status == "blocked":
		_announce("Las entregas funcionarán durante esta sesión. El guardado no está disponible.")
	else:
		_announce("Cruza el muelle, recoge una luz y llévala de vuelta al círculo ámbar.")
	get_tree().auto_accept_quit = false

func _build_world() -> void:
	var ambient := WorldEnvironment.new()
	ambient.environment = Environment.new()
	ambient.environment.background_mode = Environment.BG_COLOR
	ambient.environment.background_color = Color("#153442")
	ambient.environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	ambient.environment.ambient_light_color = Color("#bdd8dc")
	ambient.environment.ambient_light_energy = 0.72
	add_child(ambient)
	sun = DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-55.0, -38.0, 0.0)
	sun.light_color = Color("#ffe4ba")
	sun.light_energy = 1.24
	sun.shadow_enabled = not low_graphics
	sun.directional_shadow_max_distance = 52
	add_child(sun)
	art.landscape(self)
	lamps = art.harbor(self, HOME, AMBER)
	home_glow = art.ring(lamps, Vector3(0, 0.27, 0), 2.31, 2.43, Color("#b9efdf"))
	home_glow.hide()
	for i in range(3):
		var structure := Node3D.new()
		lamps.add_child(structure)
		structure.position = Vector3(-2.2 + i * 2.2, 0.34, 1.52)
		art.post(structure, Vector3(0, -0.05, 0), 0.52, 0.27, Color("#65777b"))
		var cabinet := CABINET.instantiate() as Node3D
		structure.add_child(cabinet)
		cabinet.rotation.y = -0.5
		cabinet.scale = Vector3.ONE * 1.38
		cabins.append(cabinet)
	for i in range(RIVAL_DOCKS.size()):
		var hue: Color = Color("#88d5cf") if i == 0 else Color("#c19dc9")
		art.harbor(self, RIVAL_DOCKS[i], hue)
		var rival := art.courier(self, hue)
		rival.position = RIVAL_DOCKS[i]
		rivals.append({"body": rival, "cargo": "", "next": float(i * 2 + 5), "tide": 0.0, "visual": null})
	for i in range(SITES.size()):
		var site: Vector3 = SITES[i]
		art.post(self, site + Vector3(0, -0.19, 0), 0.88, 0.46, Color("#68817d"), 9)
		art.ring(self, site + Vector3(0, 0.07, 0), 0.55, 0.63, Color("#d7d799"))
	avatar = art.courier(self, Color("#df8765"))
	avatar.position = HOME
	camera = Camera3D.new()
	camera.fov = 48.0
	camera.far = 125
	add_child(camera)
	camera.make_current()
	_camera_follow(1.0)
	sound = AudioStreamPlayer.new()
	sound.volume_db = -9
	add_child(sound)
	_refresh_structures()

func _box_style(fill: Color, outline: Color) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = fill
	style.border_color = outline
	style.set_border_width_all(1)
	style.set_corner_radius_all(12)
	for side in range(4):
		style.set_content_margin(side as Side, 10)
	return style

func _text(label_text: String, position: Vector2, size_hint: int, tint: Color = PAPER) -> Label:
	var label := Label.new()
	label.text = label_text
	label.position = position
	label.add_theme_font_size_override("font_size", size_hint)
	label.add_theme_color_override("font_color", tint)
	label.add_theme_color_override("font_outline_color", DARK)
	label.add_theme_constant_override("outline_size", 4)
	hud.add_child(label)
	return label

func _button(label_text: String, position: Vector2, dimensions: Vector2, handler: Callable) -> Button:
	var button := Button.new()
	button.text = label_text
	button.position = position
	button.custom_minimum_size = dimensions
	button.add_theme_font_size_override("font_size", 19)
	button.add_theme_color_override("font_color", PAPER)
	button.add_theme_color_override("font_hover_color", Color.WHITE)
	button.add_theme_stylebox_override("normal", _box_style(Color("#173140e8"), Color("#51747c")))
	button.add_theme_stylebox_override("hover", _box_style(Color("#294450f5"), AMBER))
	button.add_theme_stylebox_override("pressed", _box_style(Color("#4f4550"), AMBER))
	button.add_theme_stylebox_override("disabled", _box_style(Color("#263541"), Color("#40515c")))
	hud.add_child(button)
	button.pressed.connect(handler)
	return button

func _build_hud() -> void:
	hud = CanvasLayer.new()
	add_child(hud)
	var header := ColorRect.new()
	header.color = Color("#102433f4")
	header.size = Vector2(1280, 106)
	header.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.add_child(header)
	_text("MOCHI HEIST", Vector2(28, 11), 34, AMBER)
	_text("ESTUARIO DE LAS LUCES", Vector2(31, 60), 15)
	marks = _text("", Vector2(330, 18), 23)
	ledger = _text("", Vector2(330, 56), 18)
	tide = ProgressBar.new()
	tide.position = Vector2(768, 69)
	tide.size = Vector2(280, 12)
	tide.max_value = Rules.CYCLE
	tide.show_percentage = false
	tide.add_theme_stylebox_override("fill", _box_style(Color("#74aea6"), Color("#74aea6")))
	tide.add_theme_stylebox_override("background", _box_style(Color("#243f4b"), Color("#415c64")))
	hud.add_child(tide)
	brief = _text("", Vector2(768, 25), 19, AMBER)
	_button("Pausa", Vector2(1080, 22), Vector2(171, 56), _toggle_pause)
	toast = _text("", Vector2(28, 110), 19)
	var stick := Panel.new()
	stick.position = Vector2(31, 518)
	stick.size = Vector2(164, 164)
	stick.add_theme_stylebox_override("panel", _box_style(Color("#102634d9"), Color("#7a9f9f")))
	hud.add_child(stick)
	stick.gui_input.connect(_stick_input)
	var center := Label.new()
	center.text = "↑\n←    →\n↓"
	center.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	center.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	center.size = Vector2(164, 164)
	center.add_theme_font_size_override("font_size", 25)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	stick.add_child(center)
	_text("Mover  ·  WASD", Vector2(205, 638), 15)
	action = _button("Recoger", Vector2(999, 596), Vector2(249, 76), _interact)
	beacon_button = _button("Abrigo · 6", Vector2(999, 528), Vector2(249, 56), _shield)
	_button("Cuaderno", Vector2(999, 458), Vector2(249, 56), _toggle_journal)
	archive = PanelContainer.new()
	archive.position = Vector2(309, 147)
	archive.custom_minimum_size = Vector2(665, 425)
	archive.add_theme_stylebox_override("panel", _box_style(Color("#162e3cfb"), Color("#a89377")))
	var content := VBoxContainer.new()
	content.add_theme_constant_override("separation", 12)
	archive.add_child(content)
	hud.add_child(archive)
	archive_text = Label.new()
	archive_text.add_theme_font_size_override("font_size", 21)
	archive_text.add_theme_color_override("font_color", PAPER)
	content.add_child(archive_text)
	var line := HBoxContainer.new()
	content.add_child(line)
	for i in range(Rules.FEATURES.size()):
		var upgrade_button := Button.new()
		upgrade_button.custom_minimum_size = Vector2(205, 62)
		line.add_child(upgrade_button)
		upgrades_ui.append(upgrade_button)
		upgrade_button.pressed.connect(_upgrade.bind(i))
	next_season_button = Button.new()
	next_season_button.text = "Preparar otra expedición"
	next_season_button.custom_minimum_size.y = 52.0
	content.add_child(next_season_button)
	next_season_button.pressed.connect(_season)
	var accessibility := HBoxContainer.new()
	content.add_child(accessibility)
	var motion := CheckButton.new()
	motion.text = "Movimiento reducido"
	motion.toggled.connect(func(on: bool): low_motion = on)
	accessibility.add_child(motion)
	var graphics := CheckButton.new()
	graphics.text = "Gráficos ligeros"
	graphics.button_pressed = low_graphics
	graphics.toggled.connect(func(on: bool): low_graphics = on; sun.shadow_enabled = not on)
	accessibility.add_child(graphics)
	var mute := CheckButton.new()
	mute.text = "Silenciar"
	mute.toggled.connect(func(on: bool): sound.volume_db = -80.0 if on else -9.0)
	accessibility.add_child(mute)
	var footer := HBoxContainer.new()
	content.add_child(footer)
	var close := Button.new()
	close.text = "Volver al estuario"
	close.custom_minimum_size = Vector2(300, 52)
	close.pressed.connect(func(): paused = false; show_journal = false)
	footer.add_child(close)
	var exit := Button.new()
	exit.text = "Guardar y salir"
	exit.custom_minimum_size = Vector2(300, 52)
	exit.pressed.connect(_exit_game)
	footer.add_child(exit)
	archive.hide()

func _process(delta: float) -> void:
	if not capture_path.is_empty():
		show_time += delta
		if show_time > 2.3:
			var image := get_viewport().get_texture().get_image()
			var status := image.save_png(capture_path)
			print("CAPTURE path=", capture_path, " status=", status, " fps=", Engine.get_frames_per_second(),
				" draw_calls=", Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME))
			get_tree().quit(status)
			capture_path = ""
	if not paused and not show_journal:
		_advance(delta)
	_refresh_hud()

func _advance(delta: float) -> void:
	expedition.step(delta)
	var direction := _keys()
	jog = maxf(0.0, jog - delta)
	if direction.length_squared() > 0.005:
		var speed := 5.6 if expedition.carrying.is_empty() else 4.6
		if jog > 0.0:
			speed *= 1.75
		if _wet(avatar.position) and expedition.storm() and not expedition.ward():
			speed *= 0.45
		_move_body(avatar, direction, speed, delta)
	else:
		avatar.scale = Vector3.ONE
	if expedition.storm() and _wet(avatar.position) and not expedition.ward() and not expedition.carrying.is_empty():
		wash_seconds += delta
		if wash_seconds >= 2.7:
			var dropped := Rules.SPECIES.find(expedition.carrying)
			_spawn(dropped, Vector3(avatar.position.x, 0, 0))
			expedition.carrying = ""
			_show_cargo()
			lost_to_tide += 1
			wash_seconds = 0.0
			_announce("La corriente dejó la luz en el puente. Puedes recuperarla allí.")
	else:
		wash_seconds = 0.0
	var desired := int(expedition.elapsed / 5.0)
	if desired > next_appearance and pods.size() < 10:
		next_appearance = desired
		_spawn((desired + expedition.season) % 4, SITES[(desired * 5) % SITES.size()])
	for pod in pods:
		var node: Node3D = pod.node
		node.position.y = 0.03 if low_motion else 0.05 + sin(expedition.elapsed * 2.4 + int(pod.kind)) * 0.12
		if not low_motion:
			node.rotation.y += delta * 0.68
	for i in range(rivals.size()):
		_run_rival(i, delta)
	home_glow.visible = expedition.ward()
	art.sea.set_shader_parameter("motion", 0.0 if low_motion else 1.0)
	sun.light_energy = lerpf(sun.light_energy, 0.78 if expedition.storm() else 1.24, delta * 2.0)
	_camera_follow(1.0 if low_motion else 1.0 - exp(-delta * 3.8))

func _keys() -> Vector2:
	var k := Vector2(
		float(Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT)) - float(Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT)),
		float(Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN)) - float(Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP)))
	return (k + hold).limit_length()

func _stick_input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed and touch_id == -1:
			touch_id = event.index
			hold = ((event.position - Vector2(82, 82)) / 56.0).limit_length()
		elif event.index == touch_id and not event.pressed:
			touch_id = -1
			hold = Vector2.ZERO
	elif event is InputEventScreenDrag and event.index == touch_id:
		hold = ((event.position - Vector2(82, 82)) / 56.0).limit_length()
	elif OS.has_feature("pc") and event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		hold = ((event.position - Vector2(82, 82)) / 56.0).limit_length() if event.pressed else Vector2.ZERO
	elif OS.has_feature("pc") and event is InputEventMouseMotion and event.button_mask & MOUSE_BUTTON_MASK_LEFT:
		hold = ((event.position - Vector2(82, 82)) / 56.0).limit_length()

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch and not event.pressed and event.index == touch_id:
		hold = Vector2.ZERO
		touch_id = -1
	elif event is InputEventMouseButton and not event.pressed and event.button_index == MOUSE_BUTTON_LEFT and touch_id == -1:
		hold = Vector2.ZERO
	elif event is InputEventKey and event.pressed and not event.echo:
		match event.physical_keycode:
			KEY_E: _interact()
			KEY_Q: _shield()
			KEY_TAB: _toggle_journal()
			KEY_ESCAPE: _toggle_pause()

func _notification(what: int) -> void:
	if not is_node_ready():
		return
	match what:
		NOTIFICATION_APPLICATION_PAUSED, NOTIFICATION_APPLICATION_FOCUS_OUT:
			hold = Vector2.ZERO
			touch_id = -1
			paused = true
			_save()
		NOTIFICATION_WM_CLOSE_REQUEST: _exit_game()
		NOTIFICATION_WM_GO_BACK_REQUEST: _toggle_pause()

func _camera_follow(blend: float) -> void:
	var center := avatar.position
	camera.position = camera.position.lerp(center + Vector3(5, 15.4, 20.5), blend)
	camera.look_at(center + Vector3(0, 0.1, -1.5))

func _move_body(body: Node3D, direction: Vector2, speed: float, delta: float) -> void:
	body.position.x = clampf(body.position.x + direction.x * speed * delta, -22, 21)
	body.position.z = clampf(body.position.z + direction.y * speed * delta, -11, 11)
	body.rotation.y = lerp_angle(body.rotation.y, atan2(direction.x, direction.y), minf(1.0, delta * 14))
	if not low_motion:
		var bounce := absf(sin(expedition.elapsed * 12.0)) * 0.12 * direction.length()
		body.position.y = bounce
		body.scale = Vector3(1.0 + bounce * 0.3, 1.0 - bounce * 0.4, 1.0 + bounce * 0.3)
	else:
		body.position.y = 0
		body.scale = Vector3.ONE

func _wet(position: Vector3) -> bool:
	return absf(position.z) > 1.3 and (absf(position.x + 8.1) < 1.55 or absf(position.x - 11.8) < 1.5)

func _spawn_intro() -> void:
	for i in range(SITES.size()):
		_spawn(i % 4, SITES[i])
	next_appearance = int(expedition.elapsed / 5.0)

func _spawn(kind: int, position: Vector3) -> void:
	if pods.size() >= 18:
		return
	var node := art.capsule(self, kind)
	node.position = position
	pods.append({"kind": kind, "node": node})

func _nearest(position: Vector3, distance: float) -> int:
	var best := -1
	for i in range(pods.size()):
		var point: Node3D = pods[i].node
		var d := Vector2(position.x - point.position.x, position.z - point.position.z).length()
		if d < distance:
			best = i
			distance = d
	return best

func _grab(index: int) -> int:
	var pod := pods[index]
	pods.remove_at(index)
	pod.node.queue_free()
	return pod.kind

func _run_rival(i: int, delta: float) -> void:
	var bot := rivals[i]
	if expedition.elapsed < bot.next:
		return
	var body: Node3D = bot.body
	var target: Vector3 = RIVAL_DOCKS[i]
	var nearest := -1
	if str(bot.cargo).is_empty():
		nearest = _nearest(body.position, 48.0)
		if nearest < 0:
			return
		target = pods[nearest].node.position
	# Couriers choose the longer deck route if a storm makes a loaded crossing unsafe.
	if expedition.storm() and not str(bot.cargo).is_empty() and absf(body.position.x - target.x) > 2.0 and absf(body.position.z) > 0.9:
		target = Vector3(body.position.x, 0, 0)
	var towards := Vector2(target.x - body.position.x, target.z - body.position.z)
	if towards.length() > 0.8:
		_move_body(body, towards.normalized(), 2.7 if nearest < 0 else 3.6, delta)
		if not str(bot.cargo).is_empty() and _wet(body.position) and expedition.storm():
			bot.tide += delta
			if bot.tide > 1.15:
				_spawn(Rules.SPECIES.find(bot.cargo), Vector3(body.position.x, 0, 0))
				bot.cargo = ""
				bot.tide = 0.0
				bot.next = expedition.elapsed + 4.0
				if is_instance_valid(bot.visual):
					bot.visual.queue_free()
					bot.visual = null
		else:
			bot.tide = 0.0
	elif nearest >= 0:
		var kind := _grab(nearest)
		bot.cargo = Rules.SPECIES[kind]
		var payload := art.capsule(body, kind)
		payload.position.y = 0.97
		payload.scale *= 0.64
		bot.visual = payload
	elif body.position.distance_to(RIVAL_DOCKS[i]) <= 1.5:
		bot.cargo = ""
		if is_instance_valid(bot.visual):
			bot.visual.queue_free()
			bot.visual = null
		bot.next = expedition.elapsed + 2.0
		rivals_delivered += 1

func _interact() -> void:
	if paused or show_journal:
		return
	if expedition.carrying.is_empty():
		var index := _nearest(avatar.position, 1.75)
		if index < 0:
			jog = 0.60
			return
		var node: Node3D = pods[index].node
		var kind := _grab(index)
		expedition.take(Rules.SPECIES[kind], Vector2(node.position.x, node.position.z))
		_show_cargo()
		_play("pickup")
		_announce("Llevas %s. Vuelve al refugio ámbar." % expedition.carrying)
		_save()
	elif avatar.position.distance_to(HOME) < 2.7:
		var kind := expedition.carrying
		expedition.deposit()
		_show_cargo()
		_refresh_structures()
		_play("arrival")
		_announce("%s está a salvo. Abre el cuaderno para mejorar el refugio." % kind)
		_save()
	else:
		jog = 0.60

func _show_cargo() -> void:
	if is_instance_valid(cargo_visual):
		cargo_visual.queue_free()
		cargo_visual = null
	if not expedition.carrying.is_empty():
		cargo_visual = art.capsule(avatar, Rules.SPECIES.find(expedition.carrying))
		cargo_visual.position.y = 1.0
		cargo_visual.scale *= 0.68

func _refresh_structures() -> void:
	for i in range(cabins.size()):
		cabins[i].visible = i < expedition.stock.size() or expedition.upgrades[i] > 0

func _shield() -> void:
	if paused or show_journal:
		return
	if expedition.activate_ward():
		_announce("Abrigo activo. Las luces están protegidas del agua durante el cruce.")
		_play("arrival")
		_save()

func _upgrade(slot: int) -> void:
	if avatar.position.distance_to(HOME) < 3.8 and expedition.upgrade(slot):
		_refresh_structures()
		_play("arrival")
		_save()

func _season() -> void:
	if avatar.position.distance_to(HOME) < 3.8 and expedition.advance_season():
		next_appearance = 0
		rivals_delivered = 0
		for pod in pods:
			pod.node.queue_free()
		pods.clear()
		for i in range(rivals.size()):
			var bot := rivals[i]
			bot.body.position = RIVAL_DOCKS[i]
			bot.cargo = ""
			bot.next = expedition.elapsed + float(5 + i * 2)
			bot.tide = 0.0
			if is_instance_valid(bot.visual):
				bot.visual.queue_free()
				bot.visual = null
		_spawn_intro()
		_refresh_structures()
		_save()

func _toggle_pause() -> void:
	show_journal = false
	paused = not paused
	hold = Vector2.ZERO
	_save()

func _toggle_journal() -> void:
	paused = false
	show_journal = not show_journal
	hold = Vector2.ZERO
	_save()

func _announce(message: String) -> void:
	notice = message
	notice_until = expedition.elapsed + 10.5

func _release_audio() -> void:
	if is_instance_valid(sound):
		sound.stop()
		sound.stream = null

func _exit_tree() -> void:
	_release_audio()

func _play(key: String) -> void:
	_release_audio()
	sound.stream = load("res://assets/%s.wav" % key)
	if sound.stream != null:
		sound.play()

func _save() -> void:
	if save_status in ["damaged", "blocked"]:
		return
	if save_file.is_empty():
		return
	if store.save_run(save_file, expedition, save_status == "recovered"):
		# The repaired primary can now rotate into the backup on the next save.
		save_status = "loaded"
	else:
		save_status = "blocked"
		_announce("No se pudo guardar. La salida sigue disponible en esta sesión.")

func _exit_game() -> void:
	_save()
	_release_audio()
	get_tree().quit()

func _refresh_hud() -> void:
	marks.text = "%d conchas   ·   %d/%d rescates" % [expedition.shells, expedition.deliveries, 5 + expedition.season]
	ledger.text = "Salida %02d      Especies %d/4      Otros correos %d" % [expedition.season, expedition.journal.size(), rivals_delivered]
	var phase := fmod(expedition.elapsed, Rules.CYCLE)
	tide.value = phase
	brief.text = "Temporal · usa el puente" if expedition.storm() else "Temporal en %02d s" % int(ceilf(43.0 - phase))
	if expedition.ward():
		brief.text = "Abrigo activo · %02d s" % int(ceilf(expedition.shelter_until - expedition.elapsed))
	toast.text = notice if expedition.elapsed < notice_until else ""
	var at_home := avatar.position.distance_to(HOME) < 2.7
	action.text = "Entregar [E]" if at_home and not expedition.carrying.is_empty() else ("Recoger [E]" if expedition.carrying.is_empty() and _nearest(avatar.position, 1.75) >= 0 else "Acelerar [E]")
	beacon_button.disabled = expedition.ward() or expedition.shells < 6
	archive.visible = paused or show_journal
	if archive.visible:
		var journal_line := " · ".join(expedition.journal) if not expedition.journal.is_empty() else "Sin especies rescatadas"
		archive_text.text = "%s\n\n%s\nRefugio  %d/%d · Salidas de exploración %d\n\nCompleta %d rescates, registra tres especies y mejora el cobertizo." % [
			"Partida en pausa" if paused else "Cuaderno del estuario",
			journal_line, expedition.stock.size(), expedition.capacity(), expedition.trail, 5 + expedition.season]
		var here := avatar.position.distance_to(HOME) < 3.8
		for i in range(upgrades_ui.size()):
			upgrades_ui[i].text = "%s · %d/3\n%d conchas" % [Rules.FEATURES[i], expedition.upgrades[i], expedition.cost(i)]
			upgrades_ui[i].disabled = not here or expedition.upgrades[i] >= 3 or expedition.shells < expedition.cost(i)
		next_season_button.disabled = not here or not expedition.ready()
