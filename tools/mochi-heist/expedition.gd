extends RefCounted

const SPECIES := ["Lucero", "Bruma", "Marea", "Azahar"]
const FEATURES := ["Refugio", "Cobertizo", "Baliza"]
const STATE_VERSION := 1
const CYCLE := 58.0

var shells := 0
var deliveries := 0
var season := 1
var trail := 0
var journal: Array[String] = []
var stock: Array[String] = []
var upgrades: Array[int] = [0, 0, 0]
var elapsed := 0.0
var timer := 0.0
var shelter_until := 0.0
var carrying := ""
var carried_from := Vector2.ZERO

func storm() -> bool:
	return fmod(elapsed, CYCLE) >= 43.0

func ward() -> bool:
	return elapsed < shelter_until

func activate_ward() -> bool:
	if ward() or shells < 6:
		return false
	shells -= 6
	shelter_until = elapsed + 14.0 + upgrades[1] * 4.0
	return true

func step(delta: float) -> void:
	elapsed += delta
	timer += delta
	if timer >= 11.0:
		timer -= 11.0
		shells = mini(100000, shells + 1 + upgrades[2])

func capacity() -> int:
	return 1 + upgrades[0]

func take(kind: String, position: Vector2) -> bool:
	if not carrying.is_empty() or not kind in SPECIES:
		return false
	carrying = kind
	carried_from = position
	return true

func delivery_value(kind: String) -> int:
	return [8, 11, 14, 18][SPECIES.find(kind)]

func deposit() -> bool:
	if carrying.is_empty():
		return false
	deliveries += 1
	shells = mini(100000, shells + delivery_value(carrying) + mini(trail, 9))
	if not carrying in journal:
		journal.append(carrying)
	if not carrying in stock and stock.size() < capacity():
		stock.append(carrying)
	carrying = ""
	return true

func cost(slot: int) -> int:
	return [16, 24, 32][slot] + 14 * upgrades[slot]

func upgrade(slot: int) -> bool:
	if slot not in [0, 1, 2] or upgrades[slot] >= 3 or shells < cost(slot):
		return false
	shells -= cost(slot)
	upgrades[slot] += 1
	return true

func ready() -> bool:
	return deliveries >= 5 + season and journal.size() >= 3 and upgrades[1] >= 1 and carrying.is_empty()

func advance_season() -> bool:
	if not ready():
		return false
	season = mini(season + 1, 999)
	trail = mini(trail + 1, 999)
	deliveries = 0
	stock.clear()
	shells = 0
	elapsed = 0.0
	timer = 0.0
	shelter_until = 0.0
	upgrades = [0, 0, 0]
	return true

func snapshot() -> Dictionary:
	return {
		"version": STATE_VERSION, "shells": shells, "deliveries": deliveries, "season": season,
		"trail": trail, "journal": journal.duplicate(), "stock": stock.duplicate(), "upgrades": upgrades.duplicate(),
		"carrying": carrying, "origin": [carried_from.x, carried_from.y],
		"phase": fmod(elapsed, CYCLE), "grace": maxf(0.0, shelter_until - elapsed), "passive": timer
	}

func restore(data: Dictionary) -> bool:
	var values: Array[int] = []
	for key in ["version", "shells", "deliveries", "season", "trail"]:
		var value: Variant = data.get(key)
		if not number_in(value, 0, 100000) or float(value) != floorf(float(value)):
			return false
		values.append(int(value))
	if values[0] != STATE_VERSION or values[3] < 1 or values[3] > 999 or values[4] > 999:
		return false
	var saved_upgrades: Variant = data.get("upgrades")
	if not saved_upgrades is Array or saved_upgrades.size() != 3:
		return false
	for value in saved_upgrades:
		if not number_in(value, 0, 3) or float(value) != floorf(float(value)):
			return false
	var saved_journal: Variant = data.get("journal")
	var saved_stock: Variant = data.get("stock")
	if not species_list(saved_journal) or not species_list(saved_stock):
		return false
	if saved_stock.size() > 1 + int(saved_upgrades[0]):
		return false
	for kind in saved_stock:
		if not kind in saved_journal:
			return false
	var hand: Variant = data.get("carrying")
	var origin: Variant = data.get("origin")
	if not hand is String or (not hand.is_empty() and not hand in SPECIES):
		return false
	if not origin is Array or origin.size() != 2 or not number_in(origin[0], -30, 30) or not number_in(origin[1], -30, 30):
		return false
	if not number_in(data.get("phase"), 0, CYCLE) or not number_in(data.get("grace"), 0, 26) or not number_in(data.get("passive"), 0, 11):
		return false
	shells = values[1]
	deliveries = values[2]
	season = values[3]
	trail = values[4]
	upgrades.assign(saved_upgrades.map(func(value): return int(value)))
	journal.assign(saved_journal)
	stock.assign(saved_stock)
	carrying = hand
	carried_from = Vector2(float(origin[0]), float(origin[1]))
	elapsed = float(data.phase)
	shelter_until = elapsed + float(data.grace)
	timer = float(data.passive)
	return true

static func number_in(value: Variant, minimum: float, maximum: float) -> bool:
	return (value is float or value is int) and is_finite(float(value)) and float(value) >= minimum and float(value) <= maximum

static func species_list(value: Variant) -> bool:
	if not value is Array or value.size() > SPECIES.size():
		return false
	var seen: Array = []
	for kind in value:
		if not kind is String or not kind in SPECIES or kind in seen:
			return false
		seen.append(kind)
	return true
