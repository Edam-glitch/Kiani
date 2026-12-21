extends SceneTree

const Rules = preload("res://expedition.gd")
const Store = preload("res://storage.gd")

var assertions := 0
var failed := false

func require_true(condition: bool, message: String) -> void:
	assertions += 1
	if not condition:
		failed = true
		push_error("FAIL " + message)

func _initialize() -> void:
	call_deferred("run")

func run() -> void:
	var model := Rules.new()
	var store := Store.new()
	var scope := "b".repeat(64)
	require_true(store.path_from([], true).is_empty(), "missing Android namespace")
	require_true(store.path_from(["--kiani-save-scope=" + scope, "--kiani-save-scope=" + scope], true).is_empty(), "duplicate scopes")
	require_true(store.path_from(["--kiani-save-scope=" + scope, "--kiani-guest-save-dir=/tmp/../kiani-guest-arcade-v1"], true).is_empty(), "relative path segments")
	require_true(store.path_from(["--kiani-save-scope=" + scope, "--kiani-guest-save-dir=/games/kiani-guest-arcade-v1"], true).begins_with("/games/"), "guest save directory")
	require_true(store.path_from(["--kiani-save-scope=" + scope], true) != store.path_from(["--kiani-save-scope=" + "c".repeat(64)], true), "profile isolation")
	require_true(not model.take("Unknown", Vector2.ZERO), "unknown capsule")
	require_true(not model.upgrade(-1), "bad upgrade")
	require_true(not model.activate_ward(), "insufficient shells")
	for i in range(6):
		require_true(model.take(Rules.SPECIES[i % 4], Vector2.ZERO), "pick up %d" % i)
		require_true(not model.take(Rules.SPECIES[0], Vector2.ZERO), "one object carried")
		require_true(model.deposit(), "deposit %d" % i)
	require_true(model.stock.size() == 1 and model.journal.size() == 4, "discovery independent from shelter capacity")
	require_true(model.upgrade(0) and model.capacity() == 2, "shelter expansion increases capacity")
	require_true(model.take("Azahar", Vector2.ZERO) and model.deposit() and model.stock.size() == 2, "expansion houses a second species")
	require_true(model.upgrade(1), "ward upgrade")
	require_true(model.activate_ward(), "ward can be acquired")
	require_true(not model.activate_ward(), "no duplicate charge while ward active")
	require_true(model.ready(), "season requirements")
	require_true(model.advance_season(), "season advance")
	require_true(model.journal.size() == 4 and model.stock.is_empty() and model.trail == 1 and model.deliveries == 0 and model.season == 2, "progression retention")
	var base := "user://heist-test-" + str(OS.get_process_id())
	require_true(store.save_run(base, model), "first save")
	require_true(model.take("Bruma", Vector2(3, 6)), "pickup after reset")
	require_true(store.save_run(base, model), "second save")
	var restored := Rules.new()
	require_true(store.load_run(base, restored) == "loaded" and restored.carrying == "Bruma", "resume cargo")
	var private_base := ProjectSettings.globalize_path(base + "-private")
	var partial := FileAccess.open(private_base + ".previous.migrating", FileAccess.WRITE)
	partial.store_string("{")
	partial.close()
	require_true(store.migrate_run(base, private_base), "retry interrupted backup migration")
	require_true(store.load_run(private_base, restored) == "loaded" and restored.carrying == "Bruma", "private cargo")
	DirAccess.remove_absolute(private_base + ".json")
	require_true(store.migrate_run(base, private_base), "reopen after interrupted private save")
	require_true(store.load_run(private_base, restored) == "recovered" and restored.carrying == "", "prefer private backup over legacy cargo")
	DirAccess.remove_absolute(private_base + ".previous")
	var corrupt := FileAccess.open(base + ".json", FileAccess.WRITE)
	corrupt.store_string("{")
	corrupt.close()
	require_true(store.migrate_run(base, private_base), "migrate with truncated primary")
	require_true(not FileAccess.file_exists(private_base + ".json") and store.load_run(private_base, restored) == "recovered", "only valid backup migrated")
	DirAccess.remove_absolute(private_base + ".previous")
	require_true(store.load_run(base, restored) == "recovered" and restored.carrying == "", "corrupt-primary recovery")
	require_true(store.save_run(base, restored, true), "save after recovery")
	var invalid := restored.snapshot()
	invalid.shells = 3.5
	require_true(not restored.restore(invalid) and restored.shells == 0, "no partial mutation")
	for suffix in [".json", ".previous", ".tmp"]:
		DirAccess.remove_absolute(base + suffix)

	# Launch the shipping scene, inject touch movement and trigger the actual interaction controls.
	var scene := load("res://world.tscn") as PackedScene
	var world := scene.instantiate()
	root.add_child(world)
	await process_frame
	world.paused = false
	world.save_file = ""
	world.low_motion = true
	world.expedition.elapsed = 0
	var touch := InputEventScreenTouch.new()
	touch.index = 0
	touch.pressed = true
	touch.position = Vector2(146, 82)
	world._stick_input(touch)
	var initial: Vector3 = world.avatar.position
	world._advance(0.1)
	require_true(world.avatar.position.x > initial.x, "touch moves the actual avatar")
	touch.pressed = false
	world._input(touch)
	require_true(world.hold == Vector2.ZERO, "release clears touch")
	world.avatar.position = world.SITES[0]
	world.action.pressed.emit()
	require_true(world.expedition.carrying == "Lucero" and is_instance_valid(world.cargo_visual), "pickup button and attached model")
	world.avatar.position = Vector3(-8, 0, -3)
	world.expedition.elapsed = 43.0
	for i in range(6):
		world._advance(0.5)
	require_true(world.lost_to_tide == 1 and world.expedition.carrying == "", "storm relocates cargo to deck")
	world.avatar.position = Vector3(-8, 0, 0)
	world.action.pressed.emit()
	require_true(world.expedition.carrying == "Lucero", "recovery at deck")
	world.avatar.position = world.HOME
	world.action.pressed.emit()
	require_true(world.expedition.deliveries == 1 and world.expedition.shells >= 8, "deliver and reward from actual button")
	world._toggle_pause()
	var paused_time: float = world.expedition.elapsed
	world._process(0.5)
	require_true(world.expedition.elapsed == paused_time and world.archive.visible, "pause freezes simulation")
	world._toggle_pause()
	for i in range(620):
		world._advance(0.1)
	require_true(world.rivals_delivered > 0, "autonomous couriers complete a delivery")
	require_true(world.pods.size() <= 18, "bounded spawn count")
	world.avatar.position = world.HOME
	world.expedition.deliveries = 6
	world.expedition.journal.assign(["Lucero", "Bruma", "Marea"])
	world.expedition.upgrades[1] = 1
	world.next_appearance = 12
	world._season()
	require_true(world.expedition.season == 2 and world.next_appearance == 0 and world.rivals_delivered == 0, "new expedition resets spawn and courier counters")
	var initial_pods: int = world.pods.size()
	world._advance(5.1)
	require_true(world.pods.size() > initial_pods, "new capsules spawn during the second expedition")
	# Exercise the production lifecycle after recovering a damaged primary.
	world.save_file = private_base
	require_true(store.save_run(private_base, model), "seed previous expedition")
	DirAccess.rename_absolute(private_base + ".json", private_base + ".previous")
	world.save_status = "recovered"
	world.hold = Vector2.ONE
	world.touch_id = 7
	world.notification(Node.NOTIFICATION_APPLICATION_FOCUS_OUT)
	require_true(world.paused and world.hold == Vector2.ZERO and world.touch_id == -1, "focus loss cancels movement")
	require_true(world.save_status == "loaded" and store.load_run(private_base, restored) == "loaded" and restored.carrying == "", "focus loss repairs primary")
	var repaired := FileAccess.get_file_as_bytes(private_base + ".json")
	require_true(repaired != FileAccess.get_file_as_bytes(private_base + ".previous"), "first save preserves recovery copy")
	world.notification(Node.NOTIFICATION_APPLICATION_PAUSED)
	require_true(FileAccess.get_file_as_bytes(private_base + ".previous") == repaired, "background save rotates repaired primary")
	world.notification(Node.NOTIFICATION_WM_GO_BACK_REQUEST)
	require_true(not world.paused, "back resumes paused expedition")
	world.save_file = ""
	for suffix in [".json", ".previous"]:
		DirAccess.remove_absolute(private_base + suffix)
	world.set_process(false)
	world._release_audio()
	require_true(world.sound.stream == null and not world.sound.playing, "audio released before scene shutdown")
	await create_timer(0.35).timeout
	world.queue_free()
	await process_frame
	await create_timer(0.25).timeout
	require_true(not is_instance_valid(world), "shipping scene released")
	print("MOCHI HEIST checks=", assertions, " status=", "FAIL" if failed else "PASS")
	call_deferred("quit", 1 if failed else 0)
