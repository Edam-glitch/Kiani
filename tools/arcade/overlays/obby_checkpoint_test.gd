extends SceneTree
const Checkpoint=preload("res://scripts/kiani_obby_checkpoint.gd")
const Scope=preload("res://scripts/kiani_save_scope.gd")

func _initialize() -> void:
	var a := "a".repeat(64)
	var b := "b".repeat(64)
	var base := Scope.path_for(a,"obby")
	var other := Scope.path_for(b,"obby")
	var pos := Vector3(1.5,2.0,-3.0)
	if base.is_empty() or base==other or not Checkpoint.save_position(base,pos) or Checkpoint.load_position(base)!=pos or Checkpoint.load_position(other)!=null:
		push_error("Obby checkpoint round trip failed")
		quit(1)
		return
	if Checkpoint.save_position(base,Vector3(10001,0,0)) or Checkpoint.load_position(base)!=pos:
		push_error("Obby invalid checkpoint replaced a valid save")
		quit(1)
		return
	var file := FileAccess.open(base+".json",FileAccess.WRITE)
	file.store_string("{\"version\":1,\"position\":[1,2,\"bad\"]}")
	file.close()
	if Checkpoint.load_position(base)!=null:
		push_error("Obby corrupt checkpoint accepted")
		quit(1)
		return
	DirAccess.remove_absolute(base+".json")
	print("Obby checkpoint round trip, profile isolation and invalid data passed")
	quit(0)
