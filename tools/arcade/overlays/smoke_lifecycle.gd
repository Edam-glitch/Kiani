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
	# Stop all actual scene players before releasing their resources.
	# Keep the mixer alive briefly to process the stop commands.
	_stop_audio(root)
	scene.process_mode = Node.PROCESS_MODE_DISABLED
	await create_timer(0.35).timeout
	_stop_audio(root)
	unload_current_scene()
	await process_frame
	await create_timer(0.25).timeout
	print("Kiani main scene lifecycle completed")
	quit(0)

func _stop_audio(node: Node) -> void:
	if node is AudioStreamPlayer or node is AudioStreamPlayer2D or node is AudioStreamPlayer3D:
		node.stop()
		node.stream = null
	for child in node.get_children():
		_stop_audio(child)
