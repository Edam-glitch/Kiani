extends RefCounted

static func valid_position(pos: Vector3) -> bool:
	return pos.is_finite() and absf(pos.x) <= 10000 and absf(pos.y) <= 10000 and absf(pos.z) <= 10000

static func save_position(base: String, pos: Vector3) -> bool:
	if base.is_empty() or not valid_position(pos):
		return false
	var file := FileAccess.open(base + ".tmp", FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(JSON.stringify({"version":1,"position":[pos.x,pos.y,pos.z]}))
	file.flush()
	var written := file.get_error() == OK
	file.close()
	return written and DirAccess.rename_absolute(base + ".tmp",base + ".json") == OK

static func load_position(base: String):
	if base.is_empty():
		return null
	var file := FileAccess.open(base + ".json",FileAccess.READ)
	if file == null or file.get_length() > 1024:
		return null
	var data = JSON.parse_string(file.get_as_text())
	if not data is Dictionary or data.get("version") != 1 or not data.get("position") is Array or data.position.size()!=3:
		return null
	for value in data.position:
		if not (value is int or value is float) or not is_finite(float(value)):
			return null
	var pos := Vector3(data.position[0],data.position[1],data.position[2])
	return pos if valid_position(pos) else null
