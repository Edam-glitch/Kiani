package com.example.data.preferences

/** Lightweight farm fallback; local only. Matches the 3D prototype's crop and boost rules. */
internal data class GuestFarm(
    val day: Int = 1,
    val water: Int = 24,
    val credits: Int = 120,
    val plots: List<Plot> = List(6) { Plot() },
    val harvested: Int = 0,
    val kinds: Set<Int> = emptySet(),
    val restoredSoil: Boolean = false,
    val growthPurchases: Int = 0,
    val waterPurchases: Int = 0,
    val revision: Int = 0
) {
    data class Crop(val title: String, val seed: Int, val days: Int, val sale: Int, val water: Int, val nutrients: Int)
    data class Plot(val crop: Int = -1, val growth: Int = 0, val wet: Boolean = false, val soil: Int = 6)
    val missionComplete get() = harvested >= 5 && kinds.size >= 3 && restoredSoil
    val spent get() = growthPurchases * GROWTH_PRICE + waterPurchases * WATER_PRICE
    private fun update(index: Int, plot: Plot) = copy(plots = plots.toMutableList().apply { set(index, plot) }, revision = revision + 1)
    fun plant(index: Int, crop: Int): GuestFarm {
        val p = plots.getOrNull(index) ?: return this
        val c = CROPS.getOrNull(crop) ?: return this
        if (p.crop != -1 || credits < c.seed || p.soil < c.nutrients || revision >= MAX_REVISION) return this
        return update(index, p.copy(crop = crop)).copy(credits = credits - c.seed)
    }
    fun irrigate(index: Int): GuestFarm {
        val p = plots.getOrNull(index) ?: return this
        val c = CROPS.getOrNull(p.crop) ?: return this
        if (p.wet || p.growth >= c.days || water < c.water || revision >= MAX_REVISION) return this
        return update(index, p.copy(wet = true)).copy(water = water - c.water)
    }
    fun nextDay(): GuestFarm {
        if (day >= 999 || revision >= MAX_REVISION) return this
        return copy(day = day + 1, water = 24, revision = revision + 1, plots = plots.map { p ->
            if (p.crop >= 0 && p.wet) p.copy(growth = (p.growth + 1).coerceAtMost(CROPS[p.crop].days), wet = false)
            else p.copy(wet = false)
        })
    }
    fun harvest(index: Int): GuestFarm {
        val p = plots.getOrNull(index) ?: return this
        val c = CROPS.getOrNull(p.crop) ?: return this
        if (p.growth < c.days || revision >= MAX_REVISION) return this
        val soil = (p.soil - c.nutrients + if (p.crop == 3) 2 else 0).coerceIn(0, 6)
        return update(index, Plot(soil = soil)).copy(credits = (credits + c.sale).coerceAtMost(10000),
            harvested = (harvested + 1).coerceAtMost(9999), kinds = kinds + p.crop,
            restoredSoil = restoredSoil || (p.crop == 3 && soil > p.soil))
    }
    fun canGrow(index: Int): Boolean {
        val p = plots.getOrNull(index) ?: return false
        val c = CROPS.getOrNull(p.crop) ?: return false
        return p.wet && p.growth < c.days && revision < MAX_REVISION
    }
    fun buyGrowth(index: Int, expectedRevision: Int, availableKoins: Int): GuestFarm {
        if (expectedRevision != revision || availableKoins < GROWTH_PRICE || !canGrow(index)) return this
        val p = plots[index]
        return update(index, p.copy(growth = p.growth + 1, wet = false)).copy(growthPurchases = growthPurchases + 1)
    }
    fun buyWater(expectedRevision: Int, availableKoins: Int): GuestFarm {
        if (expectedRevision != revision || availableKoins < WATER_PRICE || water >= 24 || revision >= MAX_REVISION) return this
        return copy(water = (water + 8).coerceAtMost(24), waterPurchases = waterPurchases + 1, revision = revision + 1)
    }
    fun valid(): Boolean = day in 1..999 && water in 0..24 && credits in 0..10000 &&
        plots.size == 6 && harvested in 0..9999 && kinds.all { it in CROPS.indices } &&
        kinds.size <= harvested && (!restoredSoil || 3 in kinds) &&
        growthPurchases in 0..MAX_PURCHASES && waterPurchases in 0..MAX_PURCHASES && revision in 0..MAX_REVISION &&
        growthPurchases + waterPurchases <= revision && plots.all { p ->
            p.soil in 0..6 && (if (p.crop == -1) p.growth == 0 && !p.wet
            else p.crop in CROPS.indices && p.growth in 0..CROPS[p.crop].days && (!p.wet || p.growth < CROPS[p.crop].days))
        }
    companion object {
        const val GROWTH_PRICE = 15
        const val WATER_PRICE = 10
        const val MAX_PURCHASES = 18
        const val MAX_REVISION = 100000
        val CROPS = listOf(Crop("Lechuga",12,2,24,1,1), Crop("Tomate",20,3,48,2,2), Crop("Maíz",25,4,65,2,3), Crop("Fríjol",16,3,38,1,0))
    }
}
