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
	p.soil = clampi(p.soil - int(info.nutrient) + (2 if p.crop == 3 else 0), 0, 6)
	p.crop = -1
	p.growth = 0
	p.wet = false
	harvested = mini(harvested + 1, 9999)
	return "Cosecha vendida por %d créditos simulados." % info.price

func report() -> String:
	return "Día %d · Agua %d/%d · Créditos %d · Cosechas %d/5" % [day, water, WATER_PER_DAY, cash, harvested]

func snapshot() -> Dictionary:
	var rows: Array = []
	for tile in plots:
		var p: Dictionary = plots[tile]
		rows.append([tile.x, tile.y, p.crop, p.growth, p.wet, p.soil])
	return {"version": 1, "cash": cash, "day": day, "water": water, "harvested": harvested, "plots": rows}

static func integer(value, lower: int, upper: int) -> bool:
	return (value is int or value is float) and value == floor(value) and value >= lower and value <= upper

func restore(data) -> bool:
	if not data is Dictionary or data.get("version") != 1:
		return false
	if not integer(data.get("cash"), 0, MAX_CASH) or not integer(data.get("day"), 1, 999) or not integer(data.get("water"), 0, WATER_PER_DAY) or not integer(data.get("harvested"), 0, 9999):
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
	plots = validated
	return true
