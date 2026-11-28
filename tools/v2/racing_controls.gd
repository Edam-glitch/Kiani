extends CanvasLayer
## Input overlay for the unmodified Kenney vehicle controller.
var buttons: Array[TouchScreenButton] = []
var directions: Array[StringName] = [&"left", &"right", &"forward", &"back"]
var captions: Array[String] = ["◀", "▶", "ACELERAR", "FRENAR"]
var labels: Array[Label] = []

func _ready() -> void:
	for i in range(directions.size()):
		var button := TouchScreenButton.new()
		button.action = directions[i]
		var shape := RectangleShape2D.new()
		shape.size = Vector2(108, 80)
		button.shape = shape
		button.shape_centered = true
		add_child(button)
		buttons.append(button)
		var caption := Label.new()
		caption.text = captions[i]
		caption.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		caption.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		caption.mouse_filter = Control.MOUSE_FILTER_IGNORE
		caption.add_theme_font_size_override("font_size", 18)
		var style := StyleBoxFlat.new()
		style.bg_color = Color(0.14, 0.16, 0.24, 0.78)
		style.set_corner_radius_all(18)
		caption.add_theme_stylebox_override("normal", style)
		button.add_child(caption)
		caption.size = Vector2(108, 80)
		caption.position = Vector2(-54, -40)
		labels.append(caption)
	get_viewport().size_changed.connect(_layout)
	_layout()

func _layout() -> void:
	var area := get_viewport().get_visible_rect().size
	var scale_factor := clampf(area.x / 620.0, 0.45, 1.0)
	var gap := 120.0 * scale_factor
	var edge := 68.0 * scale_factor
	var y := area.y - 60.0 * scale_factor
	var positions: Array[Vector2] = [Vector2(edge, y), Vector2(edge + gap, y), Vector2(area.x - edge, y - gap), Vector2(area.x - edge, y)]
	for i in range(buttons.size()):
		buttons[i].position = positions[i]
		buttons[i].scale = Vector2.ONE * scale_factor

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_FOCUS_OUT or what == NOTIFICATION_APPLICATION_PAUSED:
		_release_actions()

func _exit_tree() -> void:
	_release_actions()

func _release_actions() -> void:
	for action in directions:
		Input.action_release(action)
