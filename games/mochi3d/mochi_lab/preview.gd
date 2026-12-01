extends Node3D

const TRANSITION := 0.24
const CLIPS := [
	["mochi_idle_breath", "Respiración y parpadeo", true],
	["mochi_idle_happy", "Alegría tranquila", true],
	["mochi_bounce_joy", "Saltos de alegría", true],
	["mochi_eat_chomp", "Alimentación", false],
	["mochi_clean_bubbles", "Baño", false],
	["mochi_drowsy_sway", "Somnolencia", true],
	["mochi_sleep_zzz", "Sueño", true],
	["mochi_toy_play", "Juego", false],
	["mochi_pet", "Caricias", false],
	["mochi_tummy_wiggle", "Reacción de bienestar", true],
	["mochi_tilt_curious", "Curiosidad", true],
	["mochi_sad", "Tristeza", false],
	["mochi_gift_unwrap", "Abrir un regalo", false],
	["mochi_equip_sparkle", "Mostrar accesorio", false],
	["mochi_gym_hop", "Ejercicio", false],
	["mochi_proud_sparkle", "Orgullo", false],
	["mochi_celebrate_squish", "Celebración", false],
	["mochi_star_dance", "Baile", false],
	["mochi_welcome_back_wave", "Saludo", false],
	["mochi_study_focus", "Concentración", true],
	["mochi_teach", "Narración en español", false],
	["mochi_evaluate", "Evaluación", false],
]

var player: AnimationPlayer
var label := Label.new()
var voice := AudioStreamPlayer.new()
var wearables: Array[MeshInstance3D] = []
var clip_index := 0
var elapsed := 0.0
var clip_duration := 0.0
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
	voice.stream = load("res://lesson-es.wav")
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
	animation.loop_mode = Animation.LOOP_LINEAR if clip[2] else Animation.LOOP_NONE
	clip_duration = animation.length
	# Start the teaching pose on the same tick as the narration.
	player.play(clip[0], 0.0 if clip[0] == "mochi_teach" else TRANSITION)
	voice.stop()
	if clip[0] == "mochi_teach":
		voice.play()

func _process(delta: float) -> void:
	if not recording:
		return
	elapsed += delta
	if elapsed < clip_duration + TRANSITION:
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
	if not check(voice.stream != null and voice.stream.get_length() > 3.0, "Lesson audio unavailable"):
		return
	var root := skeleton.find_bone("root")
	var mouth := skeleton.find_bone("mouth")
	for clip in CLIPS:
		if not check(player.has_animation(clip[0]), "Missing animation " + clip[0]):
			return
		var animation := player.get_animation(clip[0])
		if not check(animation.length >= 1.0 and animation.get_track_count() >= 39,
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
		if clip[2]:
			player.seek(0, true)
			var first_pose := joint_poses(skeleton)
			player.seek(animation.length, true)
			if not check(poses_match(first_pose, joint_poses(skeleton)), "Loop seam: " + clip[0]):
				return
		if clip[0] in ["mochi_celebrate_squish", "mochi_star_dance", "mochi_bounce_joy", "mochi_gym_hop"]:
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
	if not verify_speech(skeleton, mouth) or not verify_transitions(skeleton):
		return
	print("MOCHI_OK: %s clips, 13 joints, 5 wearables, embedded PNG, %.2fs Spanish audio" %
		[CLIPS.size(), voice.stream.get_length()])
	get_tree().quit(0)

func joint_poses(skeleton: Skeleton3D) -> Array[Transform3D]:
	var poses: Array[Transform3D] = []
	for bone in range(skeleton.get_bone_count()):
		poses.append(skeleton.get_bone_pose(bone))
	return poses

func poses_match(first: Array[Transform3D], second: Array[Transform3D]) -> bool:
	for i in range(first.size()):
		if not first[i].is_equal_approx(second[i]):
			return false
	return true

func verify_transitions(skeleton: Skeleton3D) -> bool:
	for index in range(CLIPS.size()):
		var source: String = CLIPS[index][0]
		var target: String = CLIPS[(index + 1) % CLIPS.size()][0]
		player.stop()
		player.play(source)
		player.seek(player.current_animation_length * .3, true)
		player.play(target, TRANSITION)
		player.advance(.08)
		player.advance(.08)
		for pose in joint_poses(skeleton):
			if not check(pose.is_finite(), "Invalid blend into " + target):
				return false
		# The mixer applies the blend weight from the beginning of each tick.
		for _step in range(4):
			player.advance(.04)
		var elapsed_target := player.current_animation_position
		var blended := joint_poses(skeleton)
		player.stop()
		player.play(target)
		player.seek(elapsed_target, true)
		if not check(poses_match(blended, joint_poses(skeleton)), "Stale joint after transition into " + target):
			return false
	print("TRANSITIONS_OK: %s transitions; all loop poses close" % CLIPS.size())
	return true

func verify_speech(skeleton: Skeleton3D, mouth: int) -> bool:
	var marks: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://lesson-es-cues.json"))
	var cues: Array = marks["mouthCues"]
	var animation := player.get_animation("mochi_teach")
	if not check(absf(voice.stream.get_length() - animation.length) <= .08,
			"Speech and animation lengths diverge"):
		return false
	player.stop()
	player.play("mochi_teach")
	var open_count := 0
	var closed_count := 0
	for cue in cues:
		if cue["end"] - cue["start"] < .10:
			continue
		player.seek((cue["start"] + cue["end"]) / 2.0, true)
		var opening := skeleton.get_bone_pose(mouth).basis.y.length()
		if cue["value"] in ["C", "D", "E", "F", "H"]:
			if not check(opening > .46, "Expected open mouth at cue %s" % cue):
				return false
			open_count += 1
		elif cue["value"] in ["X", "A", "B"]:
			if not check(opening < .46, "Expected closed mouth at cue %s" % cue):
				return false
			closed_count += 1
	if not check(open_count >= 3 and closed_count >= 3, "Insufficient tested mouth cues"):
		return false
	print("SPANISH_LIPSYNC_OK: %s open cues, %s closed cues" % [open_count, closed_count])
	return true

func check(passed: bool, failure: String) -> bool:
	if not passed:
		push_error(failure)
		get_tree().quit(1)
	return passed
