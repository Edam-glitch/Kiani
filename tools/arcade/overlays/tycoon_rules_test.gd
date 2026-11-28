extends SceneTree
const Rules = preload("res://scripts/kiani_tycoon_rules.gd")

func _initialize() -> void:
	var errors: Array[String] = []
	var b = Rules.new()
	if b.mission_complete() or b.buy(-1,1) or b.set_price(0,1) or b.buy(0,11):
		errors.append("reject invalid actions and locked reward")
	if not b.buy(0,10) or b.cash!=80 or b.stock[0]!=10:
		errors.append("buy inventory")
	b.next_day()
	if b.last_sold!=10 or b.last_revenue!=90 or b.last_cost!=40 or b.cash!=170:
		errors.append("sales accounting")
	b.upgrade()
	for i in range(3):
		b.buy(0,5)
		b.buy(1,5)
		b.buy(2,5)
		b.next_day()
	if not b.mission_complete():
		errors.append("free mission path")
	var restored = Rules.new()
	if not restored.restore(b.snapshot()) or restored.snapshot()!=b.snapshot():
		errors.append("save roundtrip")
	var invalid = b.snapshot()
	invalid.stock = [60,60,60]
	var before = restored.snapshot()
	if restored.restore(invalid) or restored.snapshot()!=before:
		errors.append("invalid inventory rejected")
	for error in errors:
		push_error(error)
	print("Tycoon rule checks: %d failures" % errors.size())
	quit(0 if errors.is_empty() else 1)
