extends CanvasLayer
# Original Kiani integration; joystick math and multitouch jump use existing components.
const Stick = preload("res://addons/virtual_joystick_plus/virtual_joystick_plus.gd")
var movement: Stick
var camera_stick: Stick
var jump_button: TouchScreenButton
var jump_label: Label

func _ready() -> void:
	add_to_group("kiani_mobile_controls")
	movement = _stick()
	camera_stick = _stick()
	jump_button = TouchScreenButton.new()
	jump_button.action = "jump"
	var circle := CircleShape2D.new()
	circle.radius = 48.0
	jump_button.shape = circle
	jump_button.shape_centered = true
	add_child(jump_button)
	jump_label = Label.new()
	jump_label.text = "SALTAR"
	jump_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	jump_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	jump_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var panel := StyleBoxFlat.new()
	panel.bg_color = Color("#6453b3")
	panel.set_corner_radius_all(48)
	jump_label.add_theme_stylebox_override("normal", panel)
	jump_label.add_theme_font_size_override("font_size", 21)
	jump_label.size = Vector2(96, 96)
	jump_button.add_child(jump_label)
	jump_label.position = Vector2(-48, -48)
	get_viewport().size_changed.connect(_layout)
	_layout()
	var controls := HBoxContainer.new()
	controls.position = Vector2(12, 12)
	add_child(controls)
	var save := Button.new()
	save.text = "Guardar posición"
	controls.add_child(save)
	save.pressed.connect(_save_checkpoint)
	var load_button := Button.new()
	load_button.text = "Cargar posición"
	controls.add_child(load_button)
	load_button.pressed.connect(_load_checkpoint)
	checkpoint_status = Label.new()
	controls.add_child(checkpoint_status)

var checkpoint_status: Label

func _save_checkpoint() -> void:
	var player := get_tree().current_scene.get_node_or_null("Player") as Node3D
	var base := preload("res://scripts/kiani_save_scope.gd").save_base("obby")
	if player == null or base.is_empty():
		checkpoint_status.text = "No hay guardado disponible."
		return
	var pos := player.global_position
	var file := FileAccess.open(base + ".tmp", FileAccess.WRITE)
	if file == null:
		checkpoint_status.text = "No se pudo guardar."
		return
	file.store_string(JSON.stringify({"version":1,"position":[pos.x,pos.y,pos.z]}))
	file.flush()
	var written := file.get_error() == OK
	file.close()
	checkpoint_status.text = "Posición guardada." if written and DirAccess.rename_absolute(base + ".tmp",base + ".json") == OK else "No se pudo guardar."

func _load_checkpoint() -> void:
	var player := get_tree().current_scene.get_node_or_null("Player") as Node3D
	var base := preload("res://scripts/kiani_save_scope.gd").save_base("obby")
	if player == null or base.is_empty() or not FileAccess.file_exists(base + ".json"):
		checkpoint_status.text = "No hay posición guardada."
		return
	var file := FileAccess.open(base + ".json",FileAccess.READ)
	if file == null or file.get_length() > 1024:
		return
	var data = JSON.parse_string(file.get_as_text())
	if not data is Dictionary or data.get("version") != 1 or not data.get("position") is Array or data.position.size()!=3:
		return
	for value in data.position:
		if not (value is int or value is float) or not is_finite(float(value)) or absf(float(value))>10000.0:
			return
	player.global_position = Vector3(data.position[0],data.position[1],data.position[2])
	if player is CharacterBody3D:
		player.velocity = Vector3.ZERO
	checkpoint_status.text = "Posición recuperada."

func _stick() -> Stick:
	var stick = Stick.new()
	add_child(stick)
	stick.scale_factor = 0.62
	stick.deadzone = 0.14
	stick.sensitivity = 1.1
	stick.joystick_use_textures = false
	stick.stick_use_textures = false
	stick.joystick_color = Color("#7264b6")
	stick.stick_color = Color("#ede5ff")
	stick.joystick_opacity = 0.65
	return stick

func _layout() -> void:
	var viewport_size := get_viewport().get_visible_rect().size
	movement.size = Vector2(300, 300)
	movement.position = Vector2(12, viewport_size.y - 312)
	camera_stick.size = Vector2(300, 300)
	camera_stick.position = Vector2(viewport_size.x - 312, viewport_size.y - 312)
	jump_button.position = Vector2(viewport_size.x - 84, viewport_size.y - 376)

func move_vector() -> Vector2:
	if not is_instance_valid(movement):
		return Vector2.ZERO
	return movement.get_value()

func camera_vector() -> Vector2:
	if not is_instance_valid(camera_stick):
		return Vector2.ZERO
	return camera_stick.get_value()
