extends SceneTree
const Scope = preload("res://scripts/kiani_save_scope.gd")
func _initialize() -> void:
	if not test_migration():
		push_error("Save migration failed")
		quit(1)
		return
	var a = "a".repeat(64)
	var b = "b".repeat(64)
	var valid = Scope.path_for(a, "city")
	var guest_dir = "/data/user/0/example/no_backup/kiani-guest-arcade-v1"
	var guest = Scope.path_for(a, "city", guest_dir)
	if guest != guest_dir + "/kiani-city-" + a + "-v1" or guest == valid or not Scope.path_for(a, "city", "../kiani-guest-arcade-v1").is_empty() or not Scope.path_for(a, "city", "/tmp/../kiani-guest-arcade-v1").is_empty():
		push_error("Guest save directory validation failed")
		quit(1)
		return
	if valid.is_empty() or valid == Scope.path_for(b, "city") or valid == Scope.path_for(a, "farm") or not Scope.path_for("../bad", "city").is_empty() or not Scope.path_for(a, "../bad").is_empty() or not Scope.path_for("A".repeat(64), "city").is_empty() or not Scope.save_base("city").is_empty():
		push_error("Profile save scope validation failed")
		quit(1)
	else:
		print("Profile save scope checks: 0 failures")
		quit(0)

func test_migration() -> bool:
	var source := ProjectSettings.globalize_path("user://migration-%s.json" % OS.get_process_id())
	var target := source + ".private"
	var snapshot := '{"version":1,"cash":42}'
	for invalid in ["", '{"cash":', "[]", " ".repeat(32768) + snapshot]:
		if not write_fixture(source, invalid) or not Scope.migrate_save(source, target) or FileAccess.file_exists(target):
			return false
	if not write_fixture(source, snapshot) or not write_fixture(target + ".migrating", "{"):
		return false
	if not Scope.migrate_save(source, target) or FileAccess.file_exists(target + ".migrating"):
		return false
	if FileAccess.get_file_as_string(source) != snapshot or FileAccess.get_file_as_string(target) != snapshot:
		return false
	if not write_fixture(target, '{"cash":99}') or not Scope.migrate_save(source, target):
		return false
	var preserved := FileAccess.get_file_as_string(target) == '{"cash":99}'
	DirAccess.remove_absolute(source)
	DirAccess.remove_absolute(target)
	return preserved

func write_fixture(path: String, content: String) -> bool:
	var file := FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(content)
	file.close()
	return true
