extends RefCounted
# Small deterministic agricultural model. Growth advances only on deliberate turns.
const CROPS = [
	{"name": "Lechuga", "cost": 12, "days": 2, "price": 24, "water": 1, "nutrient": 1},
	{"name": "Tomate", "cost": 20, "days": 3, "price": 48, "water": 2, "nutrient": 2},
	{"name": "Maíz", "cost": 25, "days": 4, "price": 65, "water": 2, "nutrient": 3},
	{"name": "Fríjol", "cost": 16, "days": 3, "price": 38, "water": 1, "nutrient": 0}
]
const LIMIT = 36
const MAX_CASH = 10000
const WATER_PER_DAY = 24
var cash: int = 120
var day: int = 1
var water: int = WATER_PER_DAY
var harvested: int = 0
var harvested_kinds: Array[int] = []
var restored_soil: bool = false
const REWARD_ID = "farm_harvest_dance_v1"
const BOOST_COST_KOINS = 15
const WATER_BOOST_COST_KOINS = 10
var plots: Dictionary = {}

func plant(tile: Vector2i, crop: int) -> String:
	if abs(tile.x) > 6 or abs(tile.y) > 6 or crop < 0 or crop >= CROPS.size():
		return "Parcela fuera de límites."
	var p: Dictionary = plots.get(tile, {"crop": -1, "growth": 0, "wet": false, "soil": 6})
	if p.crop != -1:
		return "Esta parcela ya está sembrada."
	if not plots.has(tile) and plots.size() >= LIMIT:
		return "Límite de parcelas alcanzado."
	var info = CROPS[crop]
	if cash < info.cost or p.soil < info.nutrient:
		return "Revisa el presupuesto o alterna el cultivo."
	cash -= info.cost
	p.crop = crop
	p.growth = 0
	p.wet = false
	plots[tile] = p
	return "Sembraste " + info.name

func irrigate(tile: Vector2i) -> String:
	if not plots.has(tile) or plots[tile].crop == -1:
		return "Primero siembra."
	var p: Dictionary = plots[tile]
	var info = CROPS[p.crop]
	if p.growth >= info.days or p.wet:
		return "No necesita más agua hoy."
	if water < info.water:
		return "No queda suficiente agua para esta parcela."
	water -= info.water
	p.wet = true
	return "Riego realizado."

func advance_day() -> String:
	if day >= 999:
		return "Alcanzaste el último día."
	day += 1
	water = WATER_PER_DAY
	for tile in plots:
		var p: Dictionary = plots[tile]
		if p.crop >= 0 and p.wet:
			p.growth = mini(p.growth + 1, CROPS[p.crop].days)
		p.wet = false
	return "Día %d · El agua se renovó; los cultivos regados crecieron." % day

func harvest(tile: Vector2i) -> String:
	if not plots.has(tile) or plots[tile].crop == -1:
		return "No hay cultivo."
	var p: Dictionary = plots[tile]
	var info = CROPS[p.crop]
	if p.growth < info.days:
		return "El cultivo aún está creciendo."
	cash = mini(MAX_CASH, cash + int(info.price))
	var old_soil: int = p.soil
	p.soil = clampi(p.soil - int(info.nutrient) + (2 if p.crop == 3 else 0), 0, 6)
	if p.crop == 3 and p.soil > old_soil:
		restored_soil = true
	if not harvested_kinds.has(p.crop):
		harvested_kinds.append(p.crop)
	p.crop = -1
	p.growth = 0
	p.wet = false
	harvested = mini(harvested + 1, 9999)
	return "Cosecha vendida por %d créditos simulados." % info.price

func mission_complete() -> bool:
	return harvested >= 5 and harvested_kinds.size() >= 3 and restored_soil

func mission_report() -> String:
	return "Cosechas %d/5 · Variedades %d/3 · Recuperar suelo %s" % [mini(harvested, 5), mini(harvested_kinds.size(), 3), "✓" if restored_soil else "pendiente"]

func can_accelerate(tile: Vector2i) -> bool:
	if not plots.has(tile):
		return false
	var p: Dictionary = plots[tile]
	return p.crop >= 0 and p.wet and p.growth < CROPS[p.crop].days

# Gameplay effect only. Production host must authorize/debit and commit a grant atomically.
# Never connect this directly to a purchase button or accept a client balance as authority.
func apply_authorized_growth(tile: Vector2i) -> bool:
	if not can_accelerate(tile):
		return false
	var p: Dictionary = plots[tile]
	p.growth = mini(p.growth + 1, CROPS[p.crop].days)
	p.wet = false
	return true

func can_refill_water() -> bool:
	return water < WATER_PER_DAY

# Only called by host after a committed purchase grant.
func apply_authorized_water() -> bool:
	if not can_refill_water():
		return false
	water = mini(WATER_PER_DAY, water + 8)
	return true

func report() -> String:
	return "Día %d · Agua %d/%d · Créditos %d · Cosechas %d/5" % [day, water, WATER_PER_DAY, cash, harvested]

func snapshot() -> Dictionary:
	var rows: Array = []
	for tile in plots:
		var p: Dictionary = plots[tile]
		rows.append([tile.x, tile.y, p.crop, p.growth, p.wet, p.soil])
	return {"version": 1, "cash": cash, "day": day, "water": water, "harvested": harvested, "harvested_kinds": harvested_kinds.duplicate(), "restored_soil": restored_soil, "plots": rows}

static func integer(value, lower: int, upper: int) -> bool:
	return (value is int or value is float) and value == floor(value) and value >= lower and value <= upper

func restore(data) -> bool:
	if not data is Dictionary or data.get("version") != 1:
		return false
	if not integer(data.get("cash"), 0, MAX_CASH) or not integer(data.get("day"), 1, 999) or not integer(data.get("water"), 0, WATER_PER_DAY) or not integer(data.get("harvested"), 0, 9999):
		return false
	var kinds = data.get("harvested_kinds", [])
	var recovered = data.get("restored_soil", false)
	if not kinds is Array or kinds.size() > CROPS.size() or not recovered is bool:
		return false
	var validated_kinds: Array[int] = []
	for id in kinds:
		if not integer(id, 0, CROPS.size()-1) or validated_kinds.has(int(id)):
			return false
		validated_kinds.append(int(id))
	if validated_kinds.size() > int(data.harvested) or (recovered and not validated_kinds.has(3)):
		return false
	var rows = data.get("plots")
	if not rows is Array or rows.size() > LIMIT:
		return false
	var validated = {}
	for row in rows:
		if not row is Array or row.size() != 6:
			return false
		if not integer(row[0], -6, 6) or not integer(row[1], -6, 6) or not integer(row[2], -1, CROPS.size()-1) or not integer(row[3], 0, 4) or not row[4] is bool or not integer(row[5], 0, 6):
			return false
		var crop = int(row[2])
		if (crop == -1 and (row[3] != 0 or row[4])) or (crop >= 0 and row[3] > CROPS[crop].days):
			return false
		var tile = Vector2i(int(row[0]), int(row[1]))
		if validated.has(tile):
			return false
		validated[tile] = {"crop": crop, "growth": int(row[3]), "wet": row[4], "soil": int(row[5])}
	cash = int(data.cash)
	day = int(data.day)
	water = int(data.water)
	harvested = int(data.harvested)
	harvested_kinds = validated_kinds
	restored_soil = recovered
	plots = validated
	return true
