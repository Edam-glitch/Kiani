extends SceneTree
const Rules = preload("res://scripts/kiani_farm_rules.gd")

func _initialize() -> void:
	var failures: Array[String] = []
	var farm = Rules.new()
	var tile = Vector2i.ZERO
	farm.plant(tile, 0)
	if farm.cash != 108 or farm.plots[tile].crop != 0:
		failures.append("seed cost")
	farm.plant(tile, 1)
	farm.harvest(tile)
	if farm.cash != 108 or farm.plots[tile].crop != 0:
		failures.append("no double planting or premature harvest")
	farm.advance_day()
	if farm.plots[tile].growth != 0:
		failures.append("dry crops do not grow")
	farm.irrigate(tile)
	farm.irrigate(tile)
	if farm.water != 23:
		failures.append("no duplicate watering")
	farm.advance_day()
	farm.irrigate(tile)
	farm.advance_day()
	farm.harvest(tile)
	if farm.cash != 132 or farm.harvested != 1 or farm.plots[tile].soil != 5:
		failures.append("harvest and nutrient use")
	farm.plant(tile, 3)
	for i in range(3):
		farm.irrigate(tile)
		farm.advance_day()
	farm.harvest(tile)
	if farm.plots[tile].soil != 6:
		failures.append("legume nutrient recovery")
	var copy = Rules.new()
	if not copy.restore(farm.snapshot()) or copy.snapshot() != farm.snapshot():
		failures.append("save roundtrip")
	var broken = farm.snapshot()
	broken.cash = -1
	var before = copy.snapshot()
	if copy.restore(broken) or copy.snapshot() != before:
		failures.append("invalid save leaves state unchanged")
	var goal = Rules.new()
	var field = Vector2i.ZERO
	if goal.mission_complete():
		failures.append("mission starts locked")
	for crop in [0, 3, 1, 0, 3]:
		goal.plant(field, crop)
		for i in range(Rules.CROPS[crop].days):
			goal.irrigate(field)
			goal.advance_day()
		goal.harvest(field)
	if not goal.mission_complete():
		failures.append("diverse harvest and soil recovery unlock reward")
	var reopened = Rules.new()
	if not reopened.restore(goal.snapshot()) or not reopened.mission_complete():
		failures.append("mission unlock persists")
	var boost = Rules.new()
	boost.plant(field, 0)
	if boost.apply_authorized_growth(field):
		failures.append("dry crop rejects booster")
	boost.irrigate(field)
	if not boost.apply_authorized_growth(field) or boost.plots[field].growth != 1 or boost.apply_authorized_growth(field):
		failures.append("boost advances exactly one watered stage")
	if not boost.apply_authorized_water() or boost.water != Rules.WATER_PER_DAY or boost.apply_authorized_water():
		failures.append("water boost bounded and no waste")
	for failure in failures:
		push_error(failure)
	print("Farm rule checks: %d failures" % failures.size())
	quit(0 if failures.is_empty() else 1)
