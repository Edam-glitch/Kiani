extends SceneTree

func _initialize() -> void:
	call_deferred("test_effects")

func effect_paths(folder: String) -> PackedStringArray:
	var paths := PackedStringArray()
	for name in DirAccess.get_files_at(folder):
		if name.get_extension() == "efkefc":
			paths.append(folder.path_join(name))
	for name in DirAccess.get_directories_at(folder):
		paths.append_array(effect_paths(folder.path_join(name)))
	return paths

func test_effects() -> void:
	var expected := 316
	for arg in OS.get_cmdline_user_args():
		if arg.begins_with("--expected="):
			expected = arg.get_slice("=", 1).to_int()
	var paths := effect_paths("res://effects")
	if paths.size() != expected:
		push_error("Expected %s effects, got %s" % [expected, paths.size()])
		quit(1)
		return
	for path in paths:
		var effect := load(path)
		if effect == null or effect.get_class() != "EffekseerEffect":
			push_error("Failed to import " + path)
			quit(1)
			return
		var emitter := ClassDB.instantiate("EffekseerEmitter3D") as Node3D
		emitter.set("autoplay", false)
		emitter.set("effect", effect)
		root.add_child(emitter)
		emitter.call("play")
		await process_frame
		emitter.call("stop")
		emitter.free()
	print("EFFEKSEER_OK: %s imported effects called through the native emitter" % paths.size())
	quit()
