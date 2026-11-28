extends "res://scripts/kiani_mobile_controls.gd"
## The original movement, aiming and blaster systems are unchanged.
var fire_button: TouchScreenButton
var switch_button: TouchScreenButton

func _ready() -> void:
	super._ready()
	fire_button = _action_button("shoot", "DISPARAR", Color("#A04D58"))
	switch_button = _action_button("weapon_toggle", "CAMBIAR", Color("#6453B3"))
	_layout()

func _action_button(action: String, caption: String, color: Color) -> TouchScreenButton:
	var button := TouchScreenButton.new()
	button.action = action
	var circle := CircleShape2D.new()
	circle.radius = 44.0
	button.shape = circle
	button.shape_centered = true
	add_child(button)
	var label := Label.new()
	label.text = caption
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.add_theme_font_size_override("font_size", 15)
	var style := StyleBoxFlat.new()
	style.bg_color = color
	style.set_corner_radius_all(44)
	label.add_theme_stylebox_override("normal", style)
	button.add_child(label)
	label.size = Vector2(88, 88)
	label.position = Vector2(-44, -44)
	return button

func _layout() -> void:
	super._layout()
	if not is_instance_valid(fire_button) or not is_instance_valid(switch_button):
		return
	var size := get_viewport().get_visible_rect().size
	var factor := clampf(size.x / 850.0, 0.5, 1.0)
	# Keep all action buttons above the aiming stick.
	fire_button.scale = Vector2.ONE * factor
	switch_button.scale = Vector2.ONE * factor
	jump_button.scale = Vector2.ONE * factor
	fire_button.position = Vector2(size.x - 68, maxf(48, size.y - 430))
	switch_button.position = fire_button.position - Vector2(100 * factor, 0)
	jump_button.position = switch_button.position - Vector2(100 * factor, 0)

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_FOCUS_OUT or what == NOTIFICATION_APPLICATION_PAUSED:
		_release_actions()

func _exit_tree() -> void:
	_release_actions()

func _release_actions() -> void:
	for action in ["shoot", "weapon_toggle", "jump"]:
		Input.action_release(action)
