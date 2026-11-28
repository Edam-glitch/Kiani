extends CanvasLayer
# Farm prototype reuses the Kenney GridMap camera/reticle and existing joystick.
# Crop meshes here are temporary original low-poly markers; asset pack integration is pending.
const Rules = preload("res://scripts/kiani_farm_rules.gd")
const Mochi = preload("res://scripts/kiani_mochi_avatar.gd")
const Stick = preload("res://addons/virtual_joystick_plus/virtual_joystick_plus.gd")
var farm = Rules.new()
var builder
var view
var stick: Stick
var selection: Label
var report: Label
var status: Label
var mission: Label
var dance_button: Button
var mascot: Node3D
var dancing: Tween
var plots_root: Node3D
var crop_index: int = 0
var soil_mesh: BoxMesh
var plant_mesh: CylinderMesh
var soil_dry: StandardMaterial3D
var soil_wet: StandardMaterial3D
var crop_materials: Array[StandardMaterial3D] = []
var tile_nodes: Dictionary = {}

func _ready() -> void:
	builder = get_parent().get_node("Builder")
	view = get_parent().get_node("View")
	get_parent().get_node("CanvasLayer").hide()
	builder.selector_container.hide()
	plots_root = Node3D.new()
	get_parent().add_child(plots_root)
	var field = MeshInstance3D.new()
	var field_mesh = PlaneMesh.new()
	field_mesh.size = Vector2(13.2, 13.2)
	field.mesh = field_mesh
	field.material_override = _material(Color("#a4c78d"))
	field.position = Vector3(0.5, -0.01, 0.5)
	plots_root.add_child(field)
	mascot = Mochi.new()
	mascot.position = Vector3(0.5, 0.15, -2.0)
	mascot.rotation.y = PI / 4.0
	plots_root.add_child(mascot)
	soil_mesh = BoxMesh.new()
	soil_mesh.size = Vector3(0.94, 0.12, 0.94)
	plant_mesh = CylinderMesh.new()
	plant_mesh.top_radius = 0.07
	plant_mesh.bottom_radius = 0.14
	plant_mesh.height = 0.65
	plant_mesh.radial_segments = 6
	soil_dry = _material(Color("#9c7857"))
	soil_wet = _material(Color("#68513d"))
	for color in [Color("#92bb58"), Color("#dd7469"), Color("#e5bc52"), Color("#7eaa83")]:
		crop_materials.append(_material(color))
	var hud = Control.new()
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(hud)
	var panel = PanelContainer.new()
	panel.position = Vector2(12, 16)
	hud.add_child(panel)
	var column = VBoxContainer.new()
	panel.add_child(column)
	var heading = Label.new()
	heading.text = "GRANJA MOCHI"
	heading.add_theme_font_size_override("font_size", 24)
	column.add_child(heading)
	report = Label.new()
	column.add_child(report)
	mission = Label.new()
	column.add_child(mission)
	selection = Label.new()
	column.add_child(selection)
	status = Label.new()
	status.text = "Elige una parcela con el joystick."
	column.add_child(status)
	var seeds = HBoxContainer.new()
	column.add_child(seeds)
	_button(seeds, "Anterior", func(): _select(-1))
	_button(seeds, "Siguiente", func(): _select(1))
	var actions = HBoxContainer.new()
	column.add_child(actions)
	_button(actions, "Sembrar", func(): _apply(farm.plant(_tile(), crop_index)))
	_button(actions, "Regar", func(): _apply(farm.irrigate(_tile())))
	_button(actions, "Cosechar", func(): _apply(farm.harvest(_tile())))
	_button(column, "Avanzar un día", func(): _apply(farm.advance_day()))
	dance_button = Button.new()
	dance_button.text = "Baile de la cosecha · Bloqueado"
	dance_button.pressed.connect(_dance)
	column.add_child(dance_button)
	var boost = Button.new()
	boost.text = "Acelerador de crecimiento · %d Koins" % Rules.BOOST_COST_KOINS
	boost.disabled = true # Enabled only after host transaction integration.
	column.add_child(boost)
	var water_boost = Button.new()
	water_boost.text = "Reserva de agua +8 · %d Koins" % Rules.WATER_BOOST_COST_KOINS
	water_boost.disabled = true
	column.add_child(water_boost)
	var note = Label.new()
	note.text = "Acelerador opcional: +1 etapa en un cultivo regado. Compra aún no habilitada."
	note.add_theme_font_size_override("font_size", 14)
	column.add_child(note)
	var files = HBoxContainer.new()
	column.add_child(files)
	_button(files, "Guardar", _save)
	_button(files, "Cargar", _load)
	stick = Stick.new()
	stick.scale_factor = 0.62
	stick.deadzone = 0.14
	stick.joystick_use_textures = false
	stick.stick_use_textures = false
	hud.add_child(stick)
	get_viewport().size_changed.connect(_layout)
	_layout()
	_refresh()

func _material(color: Color) -> StandardMaterial3D:
	var m = StandardMaterial3D.new()
	m.albedo_color = color
	m.roughness = 0.9
	return m

func _button(parent: Control, title: String, action: Callable) -> void:
	var b = Button.new()
	b.text = title
	b.custom_minimum_size = Vector2(104, 52)
	b.pressed.connect(action)
	parent.add_child(b)

func _tile() -> Vector2i:
	return Vector2i(builder.kiani_cell.x, builder.kiani_cell.z)

func _select(delta: int) -> void:
	crop_index = wrapi(crop_index + delta, 0, Rules.CROPS.size())
	_refresh()

func _refresh() -> void:
	var crop = Rules.CROPS[crop_index]
	selection.text = "%s · Semilla %d · Riego %d · %d días de crecimiento" % [crop.name, crop.cost, crop.water, crop.days]
	report.text = farm.report()
	mission.text = farm.mission_report()
	dance_button.disabled = not farm.mission_complete()
	dance_button.text = "Baile de la cosecha · Desbloqueado" if farm.mission_complete() else "Baile de la cosecha · Bloqueado"

func _dance() -> void:
	if not farm.mission_complete() or (dancing != null and dancing.is_running()):
		return
	var base = mascot.position
	var angle = mascot.rotation.y
	dancing = create_tween()
	for step in range(3):
		dancing.tween_property(mascot, "position:y", base.y + 0.45, 0.20)
		dancing.parallel().tween_property(mascot, "rotation:y", angle + (step + 1) * TAU / 3.0, 0.40)
		dancing.tween_property(mascot, "position:y", base.y, 0.20)
	dancing.tween_callback(func(): mascot.rotation.y = angle)

func _apply(message: String) -> void:
	status.text = message
	_render_plots()
	_refresh()

func _render_plots() -> void:
	# The number of plots is bounded. Rebuild only on a discrete action/load, never every frame.
	for node in tile_nodes.values():
		plots_root.remove_child(node)
		node.queue_free()
	tile_nodes.clear()
	for tile in farm.plots:
		var p = farm.plots[tile]
		var root = Node3D.new()
		root.position = Vector3(tile.x + 0.5, 0, tile.y + 0.5)
		plots_root.add_child(root)
		tile_nodes[tile] = root
		var soil = MeshInstance3D.new()
		soil.mesh = soil_mesh
		soil.material_override = soil_wet if p.wet else soil_dry
		soil.position.y = 0.06
		root.add_child(soil)
		if p.crop >= 0:
			var fraction = float(p.growth) / Rules.CROPS[p.crop].days
			for offset in [Vector2(-0.23,-0.23),Vector2(0.23,-0.23),Vector2(-0.23,0.23),Vector2(0.23,0.23)]:
				var plant = MeshInstance3D.new()
				plant.mesh = plant_mesh
				plant.material_override = crop_materials[p.crop]
				plant.scale = Vector3.ONE * lerpf(0.22, 0.85, fraction)
				plant.position = Vector3(offset.x, 0.12 + plant.scale.y * 0.325, offset.y)
				root.add_child(plant)

func _save() -> void:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("farm")
	if save_base.is_empty():
		status.text = "Perfil no disponible; guardado deshabilitado."
		return
	var file = FileAccess.open(save_base + ".tmp", FileAccess.WRITE)
	if file == null:
		status.text = "No se pudo guardar."
		return
	file.store_string(JSON.stringify(farm.snapshot()))
	file.flush()
	var result = file.get_error()
	file.close()
	if result != OK or DirAccess.rename_absolute(save_base + ".tmp", save_base + ".json") != OK:
		status.text = "No se pudo actualizar el guardado."
	else:
		status.text = "Granja guardada en este dispositivo."

func _load() -> void:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("farm")
	if save_base.is_empty():
		status.text = "Perfil no disponible; guardado deshabilitado."
		return
	var file = FileAccess.open(save_base + ".json", FileAccess.READ)
	if file == null or file.get_length() > 16384:
		status.text = "No hay un guardado válido."
		return
	var data = JSON.parse_string(file.get_as_text())
	file.close()
	if farm.restore(data):
		_apply("Granja recuperada.")
	else:
		status.text = "El archivo no es compatible. Tu granja actual sigue intacta."

func _layout() -> void:
	stick.size = Vector2(300, 300)
	stick.position = Vector2(12, maxf(350, get_viewport().get_visible_rect().size.y - 312))

func _process(delta: float) -> void:
	if not is_instance_valid(stick):
		return
	var input: Vector2 = stick.get_value()
	var direction = Vector3(input.x, 0, input.y).rotated(Vector3.UP, view.rotation.y)
	view.camera_position += direction * delta * 10.0
	view.camera_position.x = clampf(view.camera_position.x, -6, 6)
	view.camera_position.z = clampf(view.camera_position.z, -6, 6)
