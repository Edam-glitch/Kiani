extends RefCounted
## Local profile namespace; not authentication or a server security boundary.
static func valid_scope(scope: String) -> bool:
	if scope.length() != 64:
		return false
	for character in scope:
		if not character in "0123456789abcdef":
			return false
	return true

static func path_for(scope: String, name: String) -> String:
	if not valid_scope(scope):
		return ""
	if name not in ["city", "farm", "tycoon"]:
		return ""
	return "user://kiani-%s-%s-v1" % [name, scope]

static func save_base(name: String) -> String:
	var prefix = "--kiani-save-scope="
	var scope = ""
	var count = 0
	for arg in OS.get_cmdline_user_args():
		if arg.begins_with(prefix):
			count += 1
			scope = arg.substr(prefix.length())
	if count != 1:
		return ""
	return path_for(scope, name)
