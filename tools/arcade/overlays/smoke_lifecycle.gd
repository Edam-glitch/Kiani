extends SceneTree
## Exercise the real main scene, including audio, then close it deliberately.
## Do not hide or filter import, runtime or resource-leak errors.

func _initialize() -> void:
	call_deferred("_exercise")

func _exercise() -> void:
	var scene_path: String = ProjectSettings.get_setting("application/run/main_scene", "")
	if scene_path.is_empty() or change_scene_to_file(scene_path) != OK:
		push_error("Kiani smoke test could not load main scene")
		quit(1)
		return
	await scene_changed
	for frame in range(120):
		await process_frame
	var scene := current_scene
	if not is_instance_valid(scene):
		push_error("Kiani smoke test lost main scene unexpectedly")
		quit(1)
		return
	# Disconnect every player before the scene is released. AudioServer may retain a decoded
	# stream until the following mixer cycles even after stop(), so remove the players first.
	_dispose_audio(root)
	scene.process_mode = Node.PROCESS_MODE_DISABLED
	for frame in range(4):
		await process_frame
	await create_timer(0.5).timeout
	unload_current_scene()
	for frame in range(4):
		await process_frame
	await create_timer(0.5).timeout
	print("Kiani main scene lifecycle completed")
	quit(0)

func _dispose_audio(node: Node) -> void:
	for child in node.get_children():
		_dispose_audio(child)
	if node is AudioStreamPlayer or node is AudioStreamPlayer2D or node is AudioStreamPlayer3D:
		node.stop()
		node.stream = null
		node.queue_free()
