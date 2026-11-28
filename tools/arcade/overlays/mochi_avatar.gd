extends Node3D
# Original lightweight Mochi mesh; preserve upstream physics and squash/stretch.
var _shared_mesh: SphereMesh
var _materials: Dictionary = {}

func _ready() -> void:
	_shared_mesh = SphereMesh.new()
	_shared_mesh.radial_segments = 12
	_shared_mesh.rings = 6
	_shared_mesh.radius = 0.5
	_shared_mesh.height = 1.0
	_blob(Vector3(0, 0.56, 0), Vector3(0.68, 0.88, 0.60), Color("#b8a0ec"))
	_blob(Vector3(0, 0.40, 0.21), Vector3(0.48, 0.48, 0.20), Color("#efe1ff"))
	_blob(Vector3(-0.29, 0.09, 0.06), Vector3(0.30, 0.18, 0.32), Color("#9682cd"))
	_blob(Vector3(0.29, 0.09, 0.06), Vector3(0.30, 0.18, 0.32), Color("#9682cd"))
	_blob(Vector3(-0.38, 0.45, 0), Vector3(0.22, 0.35, 0.22), Color("#b8a0ec"))
	_blob(Vector3(0.38, 0.45, 0), Vector3(0.22, 0.35, 0.22), Color("#b8a0ec"))
	for x in [-0.13, 0.13]:
		_blob(Vector3(x, 0.65, 0.278), Vector3(0.055, 0.09, 0.035), Color("#47374d"))
		_blob(Vector3(x * 1.48, 0.51, 0.263), Vector3(0.09, 0.046, 0.035), Color("#f4a9c1"))
	_blob(Vector3(0, 0.54, 0.305), Vector3(0.07, 0.035, 0.025), Color("#47374d"))

func _blob(center: Vector3, dimensions: Vector3, color: Color) -> void:
	var instance := MeshInstance3D.new()
	instance.mesh = _shared_mesh
	instance.position = center
	instance.scale = dimensions
	if not _materials.has(color):
		var material := StandardMaterial3D.new()
		material.albedo_color = color
		material.roughness = 0.85
		_materials[color] = material
	instance.material_override = _materials[color]
	add_child(instance)
