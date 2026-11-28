extends RefCounted
# Local business sandbox, no real-money or Koins authority.
const PRODUCTS = [
	{"name":"Jugo natural","cost":4,"base_price":9,"demand":12},
	{"name":"Pan artesanal","cost":3,"base_price":7,"demand":10},
	{"name":"Cuaderno","cost":5,"base_price":12,"demand":7}
]
const REWARD_ID = "tycoon_founder_dance_v1"
var cash: int = 120
var day: int = 1
var capacity: int = 20
var stock: Array[int] = [0,0,0]
var prices: Array[int] = [9,7,12]
var total_sold: int = 0
var sold_kinds: Array[int] = []
var profitable_days: int = 0
var last_revenue: int = 0
var last_cost: int = 0
var last_sold: int = 0

func buy(id: int, quantity: int) -> bool:
	if id < 0 or id >= PRODUCTS.size() or quantity < 1 or quantity > 10:
		return false
	var cost: int = PRODUCTS[id].cost * quantity
	if cash < cost or stock[0] + stock[1] + stock[2] + quantity > capacity:
		return false
	cash -= cost
	stock[id] += quantity
	return true

func set_price(id: int, price: int) -> bool:
	if id < 0 or id >= PRODUCTS.size() or price < PRODUCTS[id].cost or price > PRODUCTS[id].base_price * 2:
		return false
	prices[id] = price
	return true

func upgrade() -> bool:
	if capacity >= 60 or cash < 60:
		return false
	cash -= 60
	capacity += 10
	return true

func next_day() -> bool:
	if day >= 999:
		return false
	last_revenue = 0
	last_cost = 0
	last_sold = 0
	for id in PRODUCTS.size():
		var product = PRODUCTS[id]
		# Demand reacts to price. Simple illustrative model, not economic prediction.
		var demand = clampi(product.demand + (product.base_price-prices[id])*2 + ((day + id)%3)-1, 0, 25)
		var sold = mini(demand, stock[id])
		stock[id] -= sold
		last_revenue += sold * prices[id]
		last_cost += sold * product.cost
		last_sold += sold
		if sold > 0 and not sold_kinds.has(id):
			sold_kinds.append(id)
	cash = mini(cash + last_revenue, 10000)
	total_sold = mini(total_sold + last_sold, 99999)
	if last_revenue > last_cost:
		profitable_days = mini(profitable_days+1, 998)
	day += 1
	return true

func mission_complete() -> bool:
	return total_sold >= 30 and sold_kinds.size() == 3 and profitable_days >= 3 and capacity >= 30

func snapshot() -> Dictionary:
	return {"version":1,"cash":cash,"day":day,"capacity":capacity,"stock":stock.duplicate(),"prices":prices.duplicate(),"sold":total_sold,"kinds":sold_kinds.duplicate(),"profitable":profitable_days}

static func integer(value, lo: int, hi: int) -> bool:
	return (value is int or value is float) and value == floor(value) and value >= lo and value <= hi

func restore(data) -> bool:
	if not data is Dictionary or data.get("version") != 1:
		return false
	if not integer(data.get("cash"),0,10000) or not integer(data.get("day"),1,999) or not integer(data.get("capacity"),20,60) or int(data.capacity)%10 != 0:
		return false
	if not integer(data.get("sold"),0,99999) or not integer(data.get("profitable"),0,int(data.day)-1):
		return false
	var s = data.get("stock")
	var p = data.get("prices")
	var k = data.get("kinds")
	if not s is Array or not p is Array or not k is Array or s.size()!=3 or p.size()!=3 or k.size()>3:
		return false
	var new_stock: Array[int] = []
	var new_prices: Array[int] = []
	var new_kinds: Array[int] = []
	for id in PRODUCTS.size():
		if not integer(s[id],0,60) or not integer(p[id],PRODUCTS[id].cost,PRODUCTS[id].base_price*2):
			return false
		new_stock.append(int(s[id]))
		new_prices.append(int(p[id]))
	if new_stock[0]+new_stock[1]+new_stock[2]>int(data.capacity):
		return false
	for id in k:
		if not integer(id,0,2) or new_kinds.has(int(id)):
			return false
		new_kinds.append(int(id))
	if new_kinds.size()>int(data.sold):
		return false
	cash=int(data.cash)
	day=int(data.day)
	capacity=int(data.capacity)
	total_sold=int(data.sold)
	profitable_days=int(data.profitable)
	stock=new_stock
	prices=new_prices
	sold_kinds=new_kinds
	last_revenue=0
	last_cost=0
	last_sold=0
	return true
