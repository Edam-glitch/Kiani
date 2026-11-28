extends "res://scripts/kiani_mobile_controls.gd"
## Adapter only: ForestWorld continues to own movement, vitals, crafting and combat.
var world: Node
var actions: Array[TouchScreenButton] = []
var held_actions: Array[StringName] = [&"kiani_sprint", &"kiani_crouch"]
const KEYS = [KEY_E, KEY_TAB, KEY_B, KEY_R, KEY_Q, KEY_X, KEY_Z, KEY_ENTER]
const LABELS = ["USAR", "CREAR", "CONSTRUIR", "REPARAR", "COMER", "BEBER", "CURAR", "REINICIAR"]
var hotbar: Array[Button] = []

func _ready() -> void:
	world = get_parent()
	if not DisplayServer.is_touchscreen_available() and not OS.get_cmdline_user_args().has("--kiani-touch-test"):
		queue_free()
		return
	super._ready()
	for action in held_actions:
		if not InputMap.has_action(action):
			InputMap.add_action(action)
	for i in range(KEYS.size()):
		var key: int = KEYS[i]
		var button := _make_button(LABELS[i])
		button.pressed.connect(func(): _key(key))
		actions.append(button)
	var use_tool := _make_button("ACCIÓN")
	use_tool.pressed.connect(_tool)
	actions.append(use_tool)
	for i in range(held_actions.size()):
		var button := _make_button("CORRER" if i == 0 else "AGACHAR")
		button.action = held_actions[i]
		actions.append(button)
	for i in range(9):
		var key: int = KEY_1 + i
		var button := Button.new()
		button.text = str(i + 1)
		button.focus_mode = Control.FOCUS_NONE
		button.pressed.connect(func(): _key(key))
		add_child(button)
		hotbar.append(button)
	_layout()

func _make_button(caption: String) -> TouchScreenButton:
	var button := TouchScreenButton.new()
	var shape := RectangleShape2D.new()
	shape.size = Vector2(110, 52)
	button.shape = shape
	button.shape_centered = true
	add_child(button)
	var label := Label.new()
	label.text = caption
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	label.add_theme_font_size_override("font_size", 16)
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.08, 0.13, 0.12, 0.84)
	style.set_corner_radius_all(10)
	label.add_theme_stylebox_override("normal", style)
	button.add_child(label)
	label.size = Vector2(110, 52)
	label.position = Vector2(-55, -26)
	return button

func _layout() -> void:
	super._layout()
	if actions.is_empty():
		return
	var size := get_viewport().get_visible_rect().size
	var factor := clampf(minf(size.x / 1000.0, size.y / 600.0), 0.45, 1.0)
	movement.size = Vector2(250, 250) * factor
	movement.position = Vector2(10, size.y - movement.size.y - 10)
	camera_stick.size = movement.size
	camera_stick.position = Vector2(size.x - movement.size.x - 10, movement.position.y)
	jump_button.scale = Vector2.ONE * factor
	jump_button.position = Vector2(size.x - 58 * factor, movement.position.y - 52 * factor)
	for i in range(actions.size()):
		var column := i % 4
		var row := i / 4
		actions[i].scale = Vector2.ONE * factor
		actions[i].position = Vector2(size.x * .5 + (column - 1.5) * 115 * factor, size.y - (64 + row * 58) * factor)
	for i in range(hotbar.size()):
		hotbar[i].size = Vector2(34, 34) * factor
		hotbar[i].position = Vector2(size.x * .5 + (i - 4.5) * 37 * factor, size.y - 35 * factor)

func _key(key: int) -> void:
	if not is_instance_valid(world):
		return
	var event := InputEventKey.new()
	event.keycode = key
	event.pressed = true
	# Invoke the same action handlers as the original keyboard.
	if is_instance_valid(world.player):
		world.player._unhandled_input(event)
	world._unhandled_input(event)

func _tool() -> void:
	if not is_instance_valid(world) or world.game_over or not is_instance_valid(world.player) or not world.player.alive:
		return
	if world.build.active:
		world._place_piece()
	else:
		world._use_tool()

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_APPLICATION_FOCUS_OUT:
		_release()

func _exit_tree() -> void:
	_release()

func _release() -> void:
	for action in held_actions + [&"jump"]:
		if InputMap.has_action(action):
			Input.action_release(action)
