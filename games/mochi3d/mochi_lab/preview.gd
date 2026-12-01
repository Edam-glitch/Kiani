extends Node3D

const TRANSITION := 0.24
const CLIPS := [
	["mochi_idle_breath", "Respiración y parpadeo", 2.4],
	["mochi_eat_chomp", "Alimentación", 1.4],
	["mochi_clean_bubbles", "Baño", 1.6],
	["mochi_sleep_zzz", "Sueño", 2.0],
	["mochi_toy_play", "Juego", 1.7],
	["mochi_pet", "Caricias", 1.6],
	["mochi_tilt_curious", "Curiosidad", 2.0],
	["mochi_sad", "Tristeza", 2.0],
	["mochi_celebrate_squish", "Celebración", 2.0],
	["mochi_star_dance", "Baile", 2.6],
	["mochi_welcome_back_wave", "Saludo", 2.0],
	["mochi_study_focus", "Concentración", 2.2],
	["mochi_teach", "Narración y sincronización labial", 5.27],
	["mochi_evaluate", "Evaluación", 1.7],
]

var player: AnimationPlayer
var label := Label.new()
var voice := AudioStreamPlayer.new()
var wearables: Array[MeshInstance3D] = []
var clip_index := 0
var elapsed := 0.0
var recording := false
var automated := false

func _ready() -> void:
	automated = "--verify" in OS.get_cmdline_user_args()
	recording = "--demo" in OS.get_cmdline_user_args()
	var scene := load("res://mochi.glb") as PackedScene
	if not check(scene != null, "Import mochi.glb in the Godot editor first"):
		label.free()
		return
	var mochi := scene.instantiate()
	add_child(mochi)
	player = mochi.find_children("*", "AnimationPlayer", true, false)[0]
	for node in mochi.find_children("*", "MeshInstance3D", true, false):
		if str(node.name).begins_with("Wearable"):
			wearables.append(node)
	voice.stream = load("res://lesson.wav")
	add_child(voice)
	if automated:
		add_child(label)
		verify_model(mochi)
		return
	setup_scene()
	if recording:
		$Camera.position = Vector3(0, 1.42, 4.65)
		$Camera.look_at(Vector3(0, .8, 0))
	play_clip(0)

func setup_scene() -> void:
	var camera := Camera3D.new()
	camera.name = "Camera"
	camera.position = Vector3(.43, 1.52, 4.7)
	camera.fov = 34
	add_child(camera)
	camera.look_at(Vector3(0, .75, 0))
	var studio := WorldEnvironment.new()
	studio.environment = Environment.new()
	studio.environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	studio.environment.ambient_light_color = Color(1.0, .97, .94)
	studio.environment.ambient_light_energy = .49
	add_child(studio)
	var key := DirectionalLight3D.new()
	key.rotation_degrees = Vector3(-44, -28, 0)
	key.light_energy = .73
	key.shadow_enabled = true
	add_child(key)
	var ground := MeshInstance3D.new()
	ground.mesh = PlaneMesh.new()
	ground.mesh.size = Vector2(100, 100)
	var mat := StandardMaterial3D.new()
	mat.albedo_color = Color("#d5dbea")
	ground.material_override = mat
	ground.position.y = -.025
	add_child(ground)
	var overlay := CanvasLayer.new()
	add_child(overlay)
	overlay.add_child(label)
	label.position = Vector2(20, 16)
	label.add_theme_color_override("font_color", Color("#33253f"))
	label.add_theme_font_size_override("font_size", 22)
	if not recording:
		var controls := Label.new()
		controls.text = "← → Animación     W Ropa     Espacio Repetir"
		controls.position = Vector2(20, 445)
		controls.add_theme_color_override("font_color", Color("#33253f"))
		overlay.add_child(controls)

func play_clip(index: int) -> void:
	clip_index = index
	elapsed = 0
	var clip: Array = CLIPS[index]
	label.text = clip[1]
	var animation := player.get_animation(clip[0])
	animation.loop_mode = Animation.LOOP_LINEAR if index in [0, 3] else Animation.LOOP_NONE
	player.play(clip[0], TRANSITION)
	voice.stop()
	if clip[0] == "mochi_teach":
		voice.play()

func _process(delta: float) -> void:
	if not recording:
		return
	elapsed += delta
	if elapsed < CLIPS[clip_index][2] + TRANSITION:
		return
	if clip_index == CLIPS.size() - 1:
		get_tree().quit()
	else:
		play_clip(clip_index + 1)

func _unhandled_key_input(event: InputEvent) -> void:
	if recording or automated or not event.is_pressed() or event.is_echo():
		return
	match event.keycode:
		KEY_RIGHT:
			play_clip(posmod(clip_index + 1, CLIPS.size()))
		KEY_LEFT:
			play_clip(posmod(clip_index - 1, CLIPS.size()))
		KEY_SPACE:
			player.stop()
			play_clip(clip_index)
		KEY_W:
			for wearable in wearables:
				wearable.visible = not wearable.visible

func verify_model(mochi: Node) -> void:
	var skeleton := mochi.find_children("*", "Skeleton3D", true, false)[0] as Skeleton3D
	# Imported wearable parts share the armature and contain the embedded fabric texture.
	var textured := 0
	for garment in wearables:
		var mat := garment.mesh.surface_get_material(0) as StandardMaterial3D
		if mat != null and mat.albedo_texture != null and mat.albedo_texture.get_width() == 64:
			textured += 1
	if not check(skeleton.get_bone_count() == 13 and wearables.size() == 5 and textured == 4,
			"Expected 13 bones, 5 wearables and 4 textured garments"):
		return
	if not check(voice.stream.get_length() > 5.0, "Lesson audio unavailable"):
		return
	var root := skeleton.find_bone("root")
	var mouth := skeleton.find_bone("mouth")
	for clip in CLIPS:
		if not check(player.has_animation(clip[0]), "Missing animation " + clip[0]):
			return
		var animation := player.get_animation(clip[0])
		if not check(animation.length > 1.0 and animation.get_track_count() >= 39,
				"Missing animation data " + clip[0]):
			return
		player.play(clip[0])
		player.seek(0, true)
		var start_root := skeleton.get_bone_pose(root)
		var start_mouth := skeleton.get_bone_pose(mouth)
		var root_moves := false
		var mouth_moves := false
		for step in range(1, 12):
			player.seek(animation.length * step / 12.0, true)
			var current_root := skeleton.get_bone_pose(root)
			var current_mouth := skeleton.get_bone_pose(mouth)
			if not check(current_root.is_finite() and current_mouth.is_finite(),
					"Invalid deformation transform " + clip[0]):
				return
			root_moves = root_moves or not current_root.is_equal_approx(start_root)
			mouth_moves = mouth_moves or not current_mouth.is_equal_approx(start_mouth)
		if clip[0] in ["mochi_celebrate_squish", "mochi_star_dance"]:
			if not check(root_moves, "Root animation did not move"):
				return
		if clip[0] in ["mochi_teach", "mochi_eat_chomp"]:
			if not check(mouth_moves, "Mouth animation did not move"):
				return
	player.play(CLIPS[0][0])
	player.advance(.38)
	var body_bone := skeleton.find_bone("body")
	var before := skeleton.get_bone_pose(body_bone)
	player.play("mochi_sleep_zzz", TRANSITION)
	for _step in range(6):
		player.advance(.03)
	var during := skeleton.get_bone_pose(body_bone)
	player.advance(TRANSITION)
	var after := skeleton.get_bone_pose(body_bone)
	if not check(during.basis.y.length() < before.basis.y.length()
			and during.basis.y.length() > after.basis.y.length(), "Crossfade did not blend body scale"):
		return
	print("MOCHI_OK: 14 clips, 13 joints, 5 wearables, embedded PNG, 5.26s audio and crossfade")
	get_tree().quit(0)

func check(passed: bool, failure: String) -> bool:
	if not passed:
		push_error(failure)
		get_tree().quit(1)
	return passed
