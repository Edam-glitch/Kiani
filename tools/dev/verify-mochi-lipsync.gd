extends SceneTree

func _initialize() -> void:
	var runner := preload("res://addons/baked_lipsync/oven/rhubarb_runner.gd").new()
	var cues: Array = runner.convert_tsv_to_array(runner.invoke("res://lesson.wav"))
	if cues.size() <= 10 or cues[0] != [0.0, "X"] or cues[-1][0] <= 5.0:
		push_error("Baked Lipsync did not produce the expected TSV cues")
		quit(1)
		return
	print("BAKED_LIPSYNC_RHUBARB_OK ", cues.size(), " TSV cues")
	quit()
