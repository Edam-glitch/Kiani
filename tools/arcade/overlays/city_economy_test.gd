extends SceneTree
const Economy = preload("res://scripts/kiani_city_economy.gd")

func _initialize() -> void:
	var failures: Array[String] = []
	var empty = Economy.next_turn(10000, 0, [])
	if empty.cash != 10000 or empty.turn != 1 or empty.customers != 0:
		failures.append("empty map")
	var city = [[0,0,0,0], [1,0,7,0], [-1,0,8,0], [0,1,11,0], [2,2,13,0], [3,2,12,0], [4,2,6,0]]
	var report = Economy.next_turn(500, 4, city)
	if report.connected_homes != 2 or report.connected_businesses != 1 or report.customers != 8 or report.revenue != 96 or report.expenses != 20 or report.cash != 576 or report.turn != 5 or not report.balanced:
		failures.append("connected balanced city")
	var disconnected = Economy.summarize([[0,0,0,0], [3,0,7,0], [3,1,11,0]])
	if disconnected.customers != 0 or disconnected.balanced:
		failures.append("disconnected houses and business")
	var loss = Economy.next_turn(5, 0, [[0,0,11,0]])
	if loss.cash != 0 or loss.change != -5:
		failures.append("budget floor")
	if Economy.next_turn(9990, 998, city).cash != 10000:
		failures.append("budget ceiling")
	for message in failures:
		push_error(message)
	print("City economy checks: %d failures" % failures.size())
	quit(0 if failures.is_empty() else 1)
