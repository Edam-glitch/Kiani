extends CanvasLayer
# Uses Kenney's actual builder, GridMap, selector and camera.
# Explicit buttons avoid accidental building while manipulating camera.
var builder
var view
var hud: Control
var status: Label
var selection: Label
var mission: Label
const Stick = preload("res://addons/virtual_joystick_plus/virtual_joystick_plus.gd")
var stick: Stick
const NAMES = ["Vía recta", "Vía iluminada", "Curva", "Cruce en T", "Intersección", "Pavimento", "Fuente", "Casa A", "Casa B", "Casa C", "Casa D", "Garaje", "Césped", "Árboles", "Árboles altos"]

func _ready() -> void:
	builder = get_parent().get_node("Builder")
	view = get_parent().get_node("View")
	get_parent().get_node("CanvasLayer/Bottom").hide()
	hud = Control.new()
	hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(hud)
	var panel = PanelContainer.new()
	panel.position = Vector2(12, 85)
	hud.add_child(panel)
	var column = VBoxContainer.new()
	panel.add_child(column)
	selection = Label.new()
	column.add_child(selection)
	status = Label.new()
	status.text = "Mueve la cámara para elegir una casilla"
	column.add_child(status)
	mission = Label.new()
	mission.add_theme_font_size_override("font_size", 16)
	column.add_child(mission)
	var row = HBoxContainer.new()
	column.add_child(row)
	_button(row, "Anterior", func(): _select(-1))
	_button(row, "Siguiente", func(): _select(1))
	_button(row, "Girar", func(): builder.selector.rotate_y(PI / 2.0))
	var tools = HBoxContainer.new()
	column.add_child(tools)
	_button(tools, "Construir", func(): _report(builder.kiani_build()))
	_button(tools, "Quitar", func(): _report(builder.kiani_remove()))
	_button(tools, "Guardar", func(): status.text = builder.kiani_save())
	_button(tools, "Cargar", func(): _report(builder.kiani_load()))
	_button(column, "Siguiente turno · calcular ingresos y gastos", func(): _report(builder.kiani_next_turn()))
	var zoom = HBoxContainer.new()
	column.add_child(zoom)
	_button(zoom, "Acercar", func(): view.zoom = maxf(15, view.zoom - 5))
	_button(zoom, "Alejar", func(): view.zoom = minf(60, view.zoom + 5))
	_button(zoom, "Centrar", func(): view.camera_position = Vector3.ZERO)
	stick = Stick.new()
	stick.scale_factor = 0.62
	stick.deadzone = 0.14
	stick.joystick_use_textures = false
	stick.stick_use_textures = false
	hud.add_child(stick)
	get_viewport().size_changed.connect(_layout)
	_layout()
	_refresh()
	_refresh_mission()

func _button(parent: Control, title: String, action: Callable) -> void:
	var button = Button.new()
	button.text = title
	button.custom_minimum_size = Vector2(100, 52)
	button.pressed.connect(action)
	parent.add_child(button)

func _select(step: int) -> void:
	builder.index = wrapi(builder.index + step, 0, builder.structures.size())
	builder.update_structure()
	_refresh()

func _refresh() -> void:
	selection.text = "%s · %d créditos de simulación" % [NAMES[builder.index], builder.structures[builder.index].price]

func _report(message: String) -> void:
	status.text = message
	_refresh_mission()

func _refresh_mission() -> void:
	var report: Dictionary = builder.kiani_report()
	mission.text = "Casas conectadas %d/2 · Negocios %d/1\nZonas verdes %d/2 · Espacio público %d/1" % [report.connected_homes, report.connected_businesses, report.green, report.public]
	if report.balanced:
		mission.text += "\n¡Ciudad equilibrada! Objetivo alcanzado."

func _layout() -> void:
	stick.size = Vector2(300, 300)
	stick.position = Vector2(12, maxf(300, get_viewport().get_visible_rect().size.y - 312))

func _process(delta: float) -> void:
	if not is_instance_valid(stick):
		return
	var input: Vector2 = stick.get_value()
	var direction = Vector3(input.x, 0, input.y).rotated(Vector3.UP, view.rotation.y)
	view.camera_position += direction * delta * 12.0
	view.camera_position.x = clampf(view.camera_position.x, -12, 12)
	view.camera_position.z = clampf(view.camera_position.z, -12, 12)
