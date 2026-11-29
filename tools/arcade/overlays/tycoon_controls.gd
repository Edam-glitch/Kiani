extends CanvasLayer
const Rules = preload("res://scripts/kiani_tycoon_rules.gd")
const Mochi = preload("res://scripts/kiani_mochi_avatar.gd")
# Real third-party low-poly furniture. Display only; does not grant Koins or ownership.
const FURNITURE = [
	preload("res://kiani_assets/furniture/armchair.gltf"),
	preload("res://kiani_assets/furniture/bed_single_A.gltf"),
	preload("res://kiani_assets/furniture/chair_A.gltf"),
	preload("res://kiani_assets/furniture/lamp_table.gltf"),
	preload("res://kiani_assets/furniture/couch.gltf"),
	preload("res://kiani_assets/furniture/cabinet_small.gltf")
]
var business = Rules.new()
var builder
var view
var mascot: Node3D
var dancing: Tween
var stock_nodes: Array[Node3D] = []
var product_index: int = 0
var status: Label
var selection: Label
var summary: Label
var mission: Label
var reward: Button
var price_down: Button
var price_up: Button

func _ready() -> void:
	builder = get_parent().get_node("Builder")
	view = get_parent().get_node("View")
	get_parent().get_node("CanvasLayer").hide()
	builder.selector.hide()
	# Reuse existing licensed GridMap models for three small storefronts, road and landscaping.
	for x in range(-4,5):
		builder.gridmap.set_cell_item(Vector3i(x,0,2),0)
	for i in range(3):
		builder.gridmap.set_cell_item(Vector3i(i*3-3,0,0),7+i)
		builder.gridmap.set_cell_item(Vector3i(i*3-3,0,-2),13)
		var node = Node3D.new()
		node.position = Vector3(i*3-3+0.5,0,1.1)
		get_parent().add_child(node)
		stock_nodes.append(node)
	# Showcase outside the stock markers; use original imported geometry.
	for i in range(FURNITURE.size()):
		var display = FURNITURE[i].instantiate() as Node3D
		display.scale = Vector3.ONE * 0.65
		display.position = Vector3((i % 3) * 3.0 - 3.0 + (0.25 if i < 3 else 0.85), 0.05, -0.85 if i < 3 else -1.5)
		get_parent().add_child(display)
	mascot = Mochi.new()
	mascot.position = Vector3(0.5,0,3.4)
	get_parent().add_child(mascot)
	var hud = Control.new()
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(hud)
	var panel = PanelContainer.new()
	panel.position = Vector2(12,16)
	hud.add_child(panel)
	var column = VBoxContainer.new()
	panel.add_child(column)
	var title = Label.new()
	title.text = "MOCHI TYCOON · Mi primer negocio"
	title.add_theme_font_size_override("font_size",24)
	column.add_child(title)
	summary = Label.new()
	column.add_child(summary)
	mission = Label.new()
	column.add_child(mission)
	selection = Label.new()
	column.add_child(selection)
	var products = HBoxContainer.new()
	column.add_child(products)
	for i in range(Rules.PRODUCTS.size()):
		_button(products, Rules.PRODUCTS[i].name, func(): _select(i))
	var pricing = HBoxContainer.new()
	column.add_child(pricing)
	price_down = _button(pricing,"Precio −1",func(): _apply(business.set_price(product_index,business.prices[product_index]-1),"Precio actualizado"))
	price_up = _button(pricing,"Precio +1",func(): _apply(business.set_price(product_index,business.prices[product_index]+1),"Precio actualizado"))
	_button(pricing,"Comprar 1",func(): _apply(business.buy(product_index,1),"Inventario actualizado"))
	_button(pricing,"Comprar 5",func(): _apply(business.buy(product_index,5),"Inventario actualizado"))
	_button(column,"Abrir negocio · siguiente día",_next_day)
	_button(column,"Ampliar almacén +10 · 60 créditos",func(): _apply(business.upgrade(),"Almacén ampliado"))
	var files = HBoxContainer.new()
	column.add_child(files)
	_button(files,"Guardar",_save)
	_button(files,"Cargar",_load)
	reward = _button(column,"Baile de fundador · Bloqueado",_dance)
	status = Label.new()
	status.text = "Compra inventario, fija precios y atiende clientes."
	column.add_child(status)
	_refresh()

func _button(parent: Control, title: String, action: Callable) -> Button:
	var button = Button.new()
	button.text = title
	button.custom_minimum_size.y = 48
	button.pressed.connect(action)
	parent.add_child(button)
	return button

func _select(id: int) -> void:
	product_index = id
	view.camera_position = Vector3(id*3-3,0,0)
	_refresh()

func _apply(ok: bool, message: String) -> void:
	status.text = message if ok else "Revisa saldo, capacidad o precio."
	_refresh()

func _next_day() -> void:
	if business.next_day():
		status.text = "Ventas %d · Ingresos %d · Coste mercancía %d · Margen %d" % [business.last_sold,business.last_revenue,business.last_cost,business.last_revenue-business.last_cost]
	else:
		status.text = "Llegaste al último día."
	_refresh()

func _refresh() -> void:
	var product = Rules.PRODUCTS[product_index]
	summary.text = "Día %d · Créditos %d · Almacén %d/%d" % [business.day,business.cash,business.stock[0]+business.stock[1]+business.stock[2],business.capacity]
	selection.text = "%s · Compra %d · Venta %d · Existencias %d" % [product.name,product.cost,business.prices[product_index],business.stock[product_index]]
	mission.text = "Meta: ventas %d/30 · variedad %d/3 · días con margen %d/3 · almacén %d/30" % [mini(business.total_sold,30),business.sold_kinds.size(),mini(business.profitable_days,3),mini(business.capacity,30)]
	reward.disabled = not business.mission_complete()
	reward.text = "Baile de fundador · Desbloqueado" if business.mission_complete() else "Baile de fundador · Bloqueado"
	price_down.disabled = business.prices[product_index] <= product.cost
	price_up.disabled = business.prices[product_index] >= product.base_price*2
	# Simple visible inventory markers, bounded by warehouse capacity. Shared mesh/material per refresh.
	var box = BoxMesh.new()
	box.size = Vector3(.24,.24,.24)
	var colors = [Color("#e5ad55"),Color("#b87c55"),Color("#79b8cf")]
	for i in range(stock_nodes.size()):
		var root = stock_nodes[i]
		for child in root.get_children():
			root.remove_child(child)
			child.queue_free()
		var mat = StandardMaterial3D.new()
		mat.albedo_color = colors[i]
		for k in range(mini(business.stock[i],20)):
			var item = MeshInstance3D.new()
			item.mesh = box
			item.material_override = mat
			item.position = Vector3((k%5)*.28-.56, .12+int(k/5)*.26,0)
			root.add_child(item)

func _dance() -> void:
	if not business.mission_complete() or (dancing != null and dancing.is_running()):
		return
	var base = mascot.position
	var start_angle = mascot.rotation.y
	dancing = create_tween()
	for i in range(3):
		dancing.tween_property(mascot,"position:y",base.y+.55,.22)
		dancing.parallel().tween_property(mascot,"rotation:y",start_angle+(i+1)*TAU/3.0,.44)
		dancing.tween_property(mascot,"position:y",base.y,.22)
	dancing.tween_callback(func(): mascot.rotation.y = start_angle)

func _save() -> void:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("tycoon")
	if save_base.is_empty():
		status.text = "Perfil no disponible; guardado deshabilitado."
		return
	var file = FileAccess.open(save_base + ".tmp",FileAccess.WRITE)
	if file == null:
		status.text = "No se pudo guardar."
		return
	file.store_string(JSON.stringify(business.snapshot()))
	file.flush()
	var result = file.get_error()
	file.close()
	status.text = "Negocio guardado." if result == OK and DirAccess.rename_absolute(save_base + ".tmp",save_base + ".json") == OK else "No se pudo actualizar el guardado."

func _load() -> void:
	var save_base = preload("res://scripts/kiani_save_scope.gd").save_base("tycoon")
	if save_base.is_empty():
		status.text = "Perfil no disponible; guardado deshabilitado."
		return
	var file = FileAccess.open(save_base + ".json",FileAccess.READ)
	if file == null or file.get_length() > 4096:
		status.text = "No hay guardado válido."
		return
	var data = JSON.parse_string(file.get_as_text())
	file.close()
	if business.restore(data):
		_refresh()
		status.text = "Negocio recuperado."
	else:
		status.text = "Guardado incompatible; estado actual intacto."
