extends Node3D
## Presents confirmed catalog state from Kiani.
signal clip_finished(sequence: int)

const PREFIXES := {
	"ropa_basica": "Catalog_ropa_basica_",
	"accesorio_gafas_estudio": "Catalog_accesorio_gafas_estudio_",
	"accesorio_brote_mochi": "Catalog_accesorio_brote_mochi_",
}
const SKINS := {
	"skin_especial": Color("#bceed9"),
	"skin_epica": Color("#ffd59e"),
	"skin_legendaria": Color("#d9c8ff"),
}
const DECOR := "decoracion_habitacion"

var avatar: Node3D
var player: AnimationPlayer
var pieces: Dictionary = {}
var skin_meshes: Array[MeshInstance3D] = []
var skin_materials: Dictionary = {}
var current_sequence: int = -1
var current_clip: String = ""

func attach_model(scene: PackedScene) -> bool:
	if avatar != null or scene == null:
		return false
	avatar = scene.instantiate() as Node3D
	if avatar == null:
		return false
	add_child(avatar)
	var players := avatar.find_children("*", "AnimationPlayer", true, false)
	if players.size() != 1:
		discard_model()
		return false
	player = players[0] as AnimationPlayer
	for id in PREFIXES:
		pieces[id] = []
	for node in avatar.find_children("*", "MeshInstance3D", true, false):
		var mesh := node as MeshInstance3D
		var name_string := str(mesh.name)
		if name_string.begins_with("Wearable"):
			mesh.hide()
		var base := mesh.mesh.surface_get_material(0)
		if base != null and str(base.resource_name).begins_with("Mochi crema"):
			skin_meshes.append(mesh)
		for id in PREFIXES:
			if name_string.begins_with(PREFIXES[id]):
				mesh.hide()
				pieces[id].append(mesh)
	for id in PREFIXES:
		if pieces[id].is_empty():
			discard_model()
			return false
	if skin_meshes.size() != 5:
		discard_model()
		return false
	for id in SKINS:
		var material := skin_meshes[0].mesh.surface_get_material(0).duplicate() as StandardMaterial3D
		material.albedo_color = SKINS[id]
		skin_materials[id] = material
	var lamp := make_lamp()
	add_child(lamp)
	lamp.hide()
	pieces[DECOR] = [lamp]
	player.animation_finished.connect(_on_finished)
	return true

func discard_model() -> void:
	avatar.queue_free()
	avatar = null
	player = null
	pieces.clear()
	skin_meshes.clear()

func render_snapshot(clip_id: String, loop: bool, sequence: int,
		wardrobe_ids: PackedStringArray) -> bool:
	if player == null or sequence < current_sequence or not player.has_animation(clip_id):
		return false
	var selected_skin: StandardMaterial3D
	for id in wardrobe_ids:
		if skin_materials.has(id):
			selected_skin = skin_materials[id]
		elif not pieces.has(id):
			return false
	for mesh in skin_meshes:
		mesh.set_surface_override_material(0, selected_skin)
	for id in pieces:
		for node in pieces[id]:
			node.visible = id in wardrobe_ids
	visible = true
	if sequence == current_sequence and clip_id == current_clip:
		return true
	if clip_id == current_clip:
		player.stop(true)
	current_sequence = sequence
	current_clip = clip_id
	var animation := player.get_animation(clip_id)
	animation.loop_mode = Animation.LOOP_LINEAR if loop else Animation.LOOP_NONE
	player.play(clip_id, 0.24)
	return true

func make_lamp() -> Node3D:
	var lamp := Node3D.new()
	lamp.name = "ConstellationLamp"
	lamp.position = Vector3(1.25, 0, -.28)
	var stem := CylinderMesh.new()
	stem.top_radius = .045
	stem.bottom_radius = .14
	stem.height = .54
	add_lamp_mesh(lamp, stem, Vector3(0, .27, 0), Color("#675888"))
	var shade := SphereMesh.new()
	shade.radius = .18
	shade.height = .30
	add_lamp_mesh(lamp, shade, Vector3(0, .64, 0), Color("#ffe1a1"))
	for i in range(5):
		var star := BoxMesh.new()
		star.size = Vector3(.045, .045, .045)
		var angle := TAU * i / 5
		var star_mesh := add_lamp_mesh(lamp, star, Vector3(.16 * cos(angle), .67, .16 * sin(angle)), Color("#7f69b6"))
		star_mesh.rotation.z = PI / 4
	return lamp

func add_lamp_mesh(parent: Node3D, mesh: Mesh, location: Vector3, color: Color) -> MeshInstance3D:
	var instance := MeshInstance3D.new()
	instance.mesh = mesh
	instance.position = location
	var material := StandardMaterial3D.new()
	material.albedo_color = color
	instance.material_override = material
	parent.add_child(instance)
	return instance

func _on_finished(clip_name: StringName) -> void:
	if str(clip_name) == current_clip:
		clip_finished.emit(current_sequence)
