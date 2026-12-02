extends RefCounted

const WATER := """
shader_type spatial;
render_mode cull_disabled, unshaded;
uniform vec4 deep : source_color = vec4(0.045,0.20,0.27,1.0);
uniform vec4 shallow : source_color = vec4(0.10,0.42,0.42,1.0);
uniform float motion = 1.0;
varying vec3 world;
void vertex(){world=(MODEL_MATRIX*vec4(VERTEX,1.0)).xyz;}
void fragment(){
	vec2 p=world.xz;
	float t=TIME*motion;
	float ripples=sin(p.x*0.85+p.y*0.8-t*1.1)+sin(p.y*1.4-p.x*0.33+t*1.23)*0.33;
	float stripes=smoothstep(1.05,1.27,ripples)*0.15;
	float broad=sin(p.x*0.16+p.y*0.21)*0.23+0.48;
	ALBEDO=mix(deep.rgb,shallow.rgb,clamp(broad+stripes,0.,1.))+vec3(stripes*0.4);
}
"""
const KIND_COLORS := [Color("#f5c15c"), Color("#ad9bdc"), Color("#73d7d8"), Color("#ee9e88")]
const NODE_TONES := [Color("#f4ad75"), Color("#77d2d4"), Color("#cc9ac8"), Color("#ece3a1")]
var materials: Dictionary = {}
var sea: ShaderMaterial

func painted(color: Color, luminous: bool = false) -> Material:
	var key := color.to_html() + str(luminous)
	if not materials.has(key):
		var material := StandardMaterial3D.new()
		material.albedo_color = color
		material.roughness = 0.81
		material.emission_enabled = luminous
		if luminous:
			material.emission = color
			material.emission_energy_multiplier = 0.29
		materials[key] = material
	return materials[key]

func shape(parent: Node3D, mesh: PrimitiveMesh, point: Vector3, color: Color, glow: bool = false) -> MeshInstance3D:
	var node := MeshInstance3D.new()
	node.mesh = mesh
	node.material_override = painted(color, glow)
	parent.add_child(node)
	node.position = point
	return node

func box(parent: Node3D, point: Vector3, dimensions: Vector3, color: Color, glow: bool = false) -> MeshInstance3D:
	var mesh := BoxMesh.new()
	mesh.size = dimensions
	return shape(parent, mesh, point, color, glow)

func orb(parent: Node3D, point: Vector3, dimensions: Vector3, color: Color, glow: bool = false, sides: int = 18) -> MeshInstance3D:
	var mesh := SphereMesh.new()
	mesh.radial_segments = sides
	mesh.rings = 9
	var node := shape(parent, mesh, point, color, glow)
	node.scale = dimensions
	return node

func post(parent: Node3D, point: Vector3, radius: float, height: float, color: Color, edges: int = 10) -> MeshInstance3D:
	var mesh := CylinderMesh.new()
	mesh.top_radius = radius * 0.84
	mesh.bottom_radius = radius
	mesh.height = height
	mesh.radial_segments = edges
	return shape(parent, mesh, point, color)

func ring(parent: Node3D, point: Vector3, inner: float, outer: float, color: Color) -> MeshInstance3D:
	var mesh := TorusMesh.new()
	mesh.inner_radius = inner
	mesh.outer_radius = outer
	mesh.rings = 32
	mesh.ring_segments = 8
	return shape(parent, mesh, point, color, true)

func batch_shapes(root: Node3D) -> void:
	var surfaces: Dictionary = {}
	for node in root.get_children():
		var mesh := node as MeshInstance3D
		if not mesh or not mesh.material_override:
			continue
		var material := mesh.material_override
		if not surfaces.has(material):
			var surface := SurfaceTool.new()
			surface.begin(Mesh.PRIMITIVE_TRIANGLES)
			surfaces[material] = surface
		var surface: SurfaceTool = surfaces[material]
		surface.append_from(mesh.mesh, 0, mesh.transform)
		mesh.free()
	for material in surfaces:
		var surface: SurfaceTool = surfaces[material]
		var instance := MeshInstance3D.new()
		instance.mesh = surface.commit()
		instance.material_override = material
		root.add_child(instance)

func landscape(root: Node3D) -> void:
	var level := PlaneMesh.new()
	level.size = Vector2(190, 190)
	var water := shape(root, level, Vector3(0, -0.32, 0), Color("#216462"))
	var shade := Shader.new()
	shade.code = WATER
	sea = ShaderMaterial.new()
	sea.shader = shade
	water.material_override = sea
	water.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var terrain := Node3D.new()
	root.add_child(terrain)
	var rng := RandomNumberGenerator.new()
	rng.seed = 4021
	for i in range(12):
		var a := TAU * float(i) / 12.0
		var p := Vector3(cos(a) * 26.0, -0.55, sin(a) * 19.0)
		orb(terrain, p, Vector3(12, 0.9, 6), Color("#976563"), false, 14)
	for entry in [[Vector3(-17, -0.43, 0), Vector3(17, 1.15, 31)],
		[Vector3(5, -0.43, 0), Vector3(24, 1.1, 28)],
		[Vector3(20, -0.43, -2), Vector3(13, 1.0, 22)]]:
		orb(terrain, entry[0], entry[1], Color("#cdae80"), false, 24)
	# Purpose-built deck sections mark raised crossings over the tidal strips.
	for i in range(39):
		var tone := Color("#946451") if i % 3 == 0 else Color("#a9775c")
		box(terrain, Vector3(-19.0 + i, -0.12, 0), Vector3(0.96, 0.27, 2.5), tone)
		if i % 4 == 0:
			for z in [-1.36, 1.36]:
				post(terrain, Vector3(-19.0 + i, 0.02, z), 0.11, 0.48, Color("#59443f"))
	for i in range(33):
		var x := rng.randf_range(-21, 21)
		var z := rng.randf_range(-12, 11)
		if absf(z) < 2 or (absf(x) > 13 and absf(z) < 5):
			continue
		var h := rng.randf_range(0.35, 1.28)
		orb(terrain, Vector3(x, -0.17, z), Vector3(h * 1.5, h * 0.58, h), Color("#746a65"), false, 9)
		if i % 2 == 0:
			for j in range(4):
				var stem := post(terrain, Vector3(x + j * 0.16, 0.16, z + 0.24), 0.045, 0.53, Color("#698e73"), 5)
				stem.rotation.z = float(j - 2) * 0.22
				orb(terrain, stem.position + Vector3(0, 0.28, 0), Vector3(0.15, 0.28, 0.16), Color("#a7b57c"), false, 7)
	for i in range(19):
		var a := TAU * float(i) / 19.0
		var p := Vector3(cos(a) * rng.randf_range(37, 54), -0.2, sin(a) * rng.randf_range(30, 43))
		post(terrain, p, rng.randf_range(1.7, 3.9), rng.randf_range(1.0, 3.6), Color("#426875"), 7)
	batch_shapes(terrain)

func harbor(parent: Node3D, point: Vector3, tint: Color) -> Node3D:
	var dock := Node3D.new()
	parent.add_child(dock)
	dock.position = point
	post(dock, Vector3(0, -0.02, 0), 3.7, 0.37, Color("#5b706b"), 12)
	post(dock, Vector3(0, 0.08, 0), 3.35, 0.23, Color("#8ba38a"), 12)
	ring(dock, Vector3(0, 0.22, 0), 2.12, 2.21, tint)
	for entry in [[-2.15, -2.15], [2.15, -2.15], [0.0, 2.75]]:
		var v := Vector3(entry[0], 0.62, entry[1])
		post(dock, v, 0.17, 1.1, Color("#4e5a61"), 8)
		orb(dock, v + Vector3(0, 0.61, 0), Vector3.ONE * 0.32, tint, true)
	var pillar := post(dock, Vector3(0, 1.02, -1.74), 0.33, 1.52, Color("#566f7a"), 8)
	pillar.rotation.z = 0.06
	orb(dock, Vector3(0, 1.86, -1.74), Vector3(0.75, 0.46, 0.75), tint, true)
	ring(dock, Vector3(0, 1.86, -1.74), 0.48, 0.55, Color("#57434c"))
	batch_shapes(dock)
	return dock

func courier(parent: Node3D, accent: Color) -> Node3D:
	var character := Node3D.new()
	parent.add_child(character)
	orb(character, Vector3(0, 0.53, 0), Vector3(1.23, 1.06, 1.0), Color("#f0ead4"))
	orb(character, Vector3(0, 0.19, 0), Vector3(1.12, 0.28, 1.0), accent)
	for x in [-0.26, 0.26]:
		orb(character, Vector3(x, 0.04, 0.16), Vector3(0.38, 0.24, 0.49), accent)
		orb(character, Vector3(x, 0.59, 0.44), Vector3(0.12, 0.21, 0.09), Color("#233549"))
		orb(character, Vector3(x * 1.65, 0.47, 0.35), Vector3(0.2, 0.092, 0.102), Color("#e3a596"))
	var scarf := ring(character, Vector3(0, 0.31, 0), 0.45, 0.55, accent)
	scarf.rotation.z = 0.11
	box(character, Vector3(0.41, 0.26, -0.12), Vector3(0.35, 0.14, 0.4), accent).rotation.z = -0.29
	orb(character, Vector3(-0.16, 1.045, 0), Vector3(0.46, 0.18, 0.48), accent)
	orb(character, Vector3(0, 0.63, -0.50), Vector3(0.69, 0.61, 0.37), Color("#31566a"))
	batch_shapes(character)
	return character

func capsule(parent: Node3D, kind: int) -> Node3D:
	var root := Node3D.new()
	parent.add_child(root)
	var color: Color = KIND_COLORS[kind]
	orb(root, Vector3(0, 0.43, 0), Vector3(0.72, 1.02, 0.72), color, true)
	orb(root, Vector3(0, 0.34, 0), Vector3(0.75, 0.27, 0.75), Color("#4b5359"))
	ring(root, Vector3(0, 0.43, 0), 0.345, 0.40, color)
	for x in [-0.12, 0.12]:
		orb(root, Vector3(x, 0.53, 0.32), Vector3(0.081, 0.13, 0.049), Color("#403754"))
	batch_shapes(root)
	return root
