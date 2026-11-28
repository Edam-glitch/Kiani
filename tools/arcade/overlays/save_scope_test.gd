extends SceneTree
const Scope = preload("res://scripts/kiani_save_scope.gd")
func _initialize() -> void:
	var a = "a".repeat(64)
	var b = "b".repeat(64)
	var valid = Scope.path_for(a, "city")
	if valid.is_empty() or valid == Scope.path_for(b, "city") or valid == Scope.path_for(a, "farm") or not Scope.path_for("../bad", "city").is_empty() or not Scope.path_for(a, "../bad").is_empty() or not Scope.path_for("A".repeat(64), "city").is_empty() or not Scope.save_base("city").is_empty():
		push_error("Profile save scope validation failed")
		quit(1)
	else:
		print("Profile save scope checks: 0 failures")
		quit(0)
