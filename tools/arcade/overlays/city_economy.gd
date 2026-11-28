extends RefCounted
# Deterministic sandbox economy, separate from real money, academic grades and Koins.
# One deliberate turn per tap. No background timers or passive losses.
const MAX_CASH = 10000
const MAX_TURN = 999
const MAX_BUILDINGS = 240
const ROAD_IDS = [0, 1, 2, 3, 4]
const HOME_IDS = [7, 8, 9, 10]
const BUSINESS_IDS = [11]
const GREEN_IDS = [12, 13, 14]
const PUBLIC_IDS = [5, 6]

static func summarize(cells: Array) -> Dictionary:
	var counts = {"roads": 0, "homes": 0, "businesses": 0, "green": 0, "public": 0}
	var roads = {}
	for cell in cells:
		if cell[2] in ROAD_IDS:
			roads[Vector2i(int(cell[0]), int(cell[1]))] = true
	var connected_homes = 0
	var connected_businesses = 0
	for cell in cells:
		var id = int(cell[2])
		var tile = Vector2i(int(cell[0]), int(cell[1]))
		var connected = false
		for offset in [Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN]:
			if roads.has(tile + offset):
				connected = true
				break
		if id in ROAD_IDS:
			counts.roads += 1
		elif id in HOME_IDS:
			counts.homes += 1
			if connected:
				connected_homes += 1
		elif id in BUSINESS_IDS:
			counts.businesses += 1
			if connected:
				connected_businesses += 1
		elif id in GREEN_IDS:
			counts.green += 1
		elif id in PUBLIC_IDS:
			counts.public += 1
	counts["connected_homes"] = connected_homes
	counts["connected_businesses"] = connected_businesses
	# A simple planning model, not a prediction of real business profit.
	var customers = mini(connected_homes * 4, connected_businesses * 8)
	var revenue = customers * 12
	var expenses = counts.businesses * 18 + counts.roads * 2
	counts["customers"] = customers
	counts["revenue"] = revenue
	counts["expenses"] = expenses
	counts["net"] = revenue - expenses
	counts["balanced"] = connected_homes >= 2 and connected_businesses >= 1 and counts.green >= 2 and counts.public >= 1
	return counts

static func next_turn(cash: int, turn: int, cells: Array) -> Dictionary:
	var report = summarize(cells)
	var result = clampi(cash + int(report.net), 0, MAX_CASH)
	report["cash"] = result
	report["change"] = result - cash
	report["turn"] = mini(turn + 1, MAX_TURN)
	return report
