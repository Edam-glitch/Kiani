extends RefCounted
## Local profile namespace; not authentication or a server security boundary.
static func valid_scope(scope: String) -> bool:
	if scope.length() != 64:
		return false
	for character in scope:
		if not character in "0123456789abcdef":
			return false
	return true

static func path_for(scope: String, name: String, guest_dir: String = "") -> String:
	if not valid_scope(scope):
		return ""
	if name not in ["obby", "city", "farm", "tycoon"]:
		return ""
	var base = "user://"
	if not guest_dir.is_empty():
		if not guest_dir.begins_with("/") or not guest_dir.ends_with("/kiani-guest-arcade-v1") or ".." in guest_dir.split("/"):
			return ""
		base = guest_dir + "/"
	return base + "kiani-%s-%s-v1" % [name, scope]

static func save_base(name: String) -> String:
	var prefix = "--kiani-save-scope="
	var scope = ""
	var count = 0
	var guest_prefix = "--kiani-guest-save-dir="
	var guest_dir = ""
	var guest_count = 0
	for arg in OS.get_cmdline_user_args():
		if arg.begins_with(prefix):
			count += 1
			scope = arg.substr(prefix.length())
		if arg.begins_with(guest_prefix):
			guest_count += 1
			guest_dir = arg.substr(guest_prefix.length())
	if count != 1 or guest_count > 1 or (guest_count == 1 and guest_dir.is_empty()):
		return ""
	var target := path_for(scope, name, guest_dir)
	if not target.is_empty() and not guest_dir.is_empty():
		var original := path_for(scope, name)
		if not FileAccess.file_exists(target + ".json") and FileAccess.file_exists(original + ".json"):
			if DirAccess.copy_absolute(ProjectSettings.globalize_path(original + ".json"), target + ".json") != OK:
				return ""
	return target
