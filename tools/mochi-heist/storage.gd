extends RefCounted

func path_from(args: PackedStringArray, mobile: bool) -> String:
	var scope := ""
	var guest := ""
	var scopes := 0
	var guests := 0
	for arg in args:
		if arg.begins_with("--kiani-save-scope="):
			scopes += 1
			scope = arg.get_slice("=", 1)
		if arg.begins_with("--kiani-guest-save-dir="):
			guests += 1
			guest = arg.get_slice("=", 1)
	if scopes == 0 and guests == 0 and not mobile:
		return "user://heist-desktop-v1"
	if scopes != 1 or scope.length() != 64 or guests > 1:
		return ""
	for letter in scope:
		if not letter in "0123456789abcdef":
			return ""
	if guests > 0:
		if not guest.begins_with("/") or not guest.ends_with("/kiani-guest-arcade-v1") or ".." in guest.split("/"):
			return ""
		var target := guest + "/kiani-heist-" + scope + "-v1"
		var original := "user://kiani-heist-" + scope + "-v1"
		for suffix in [".json", ".previous"]:
			if not FileAccess.file_exists(target + suffix) and FileAccess.file_exists(original + suffix):
				if DirAccess.copy_absolute(ProjectSettings.globalize_path(original + suffix), target + suffix) != OK:
					return ""
		return target
	return "user://kiani-heist-" + scope + "-v1"

func load_run(base: String, run: RefCounted) -> String:
	var existed := false
	for name in [base + ".json", base + ".previous"]:
		if not FileAccess.file_exists(name):
			continue
		existed = true
		var file := FileAccess.open(name, FileAccess.READ)
		if file == null:
			return "blocked"
		if file.get_length() > 16384:
			continue
		var parser := JSON.new()
		if parser.parse(file.get_as_text()) == OK and parser.data is Dictionary and run.restore(parser.data):
			return "recovered" if name.ends_with(".previous") else "loaded"
	return "damaged" if existed else "new"

func save_run(base: String, run: RefCounted, preserve_previous: bool = false) -> bool:
	var temporary := base + ".tmp"
	var current := base + ".json"
	var previous := base + ".previous"
	var file := FileAccess.open(temporary, FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(JSON.stringify(run.snapshot()))
	file.flush()
	var written := file.get_error() == OK
	file.close()
	if not written:
		return false
	if FileAccess.file_exists(current) and not preserve_previous:
		if DirAccess.rename_absolute(current, previous) != OK:
			return false
	return DirAccess.rename_absolute(temporary, current) == OK
