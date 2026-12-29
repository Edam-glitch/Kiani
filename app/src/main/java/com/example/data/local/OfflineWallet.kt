package com.example.data.local

import com.example.data.model.CoinTransaction
import com.example.data.model.InventoryItem
import com.example.data.model.ShopCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Device-local play currency with no remote or legacy wallet authority. */
internal class OfflineWallet private constructor(
    private val state: JSONObject, private val stock: JSONObject,
    private val rewards: JSONObject, private val history: JSONArray
) {
    private var balance: Long
        get() = state.getLong("balance")
        set(value) { state.put("balance", value) }

    private fun quantity(item: String) = stock.optInt(item)
    private fun change(item: String, count: Int) {
        if (count == 0) stock.remove(item) else stock.put(item, count)
    }

    fun buy(item: String, operation: String) {
        require(id.matches(operation) && !operation.startsWith("practice-"))
        require((0 until history.length()).none { history.getJSONObject(it).getString("id") == operation })
        val offer = requireNotNull(ShopCatalog.byId(item))
        val count = quantity(item)
        val rejection = com.example.data.resilience.EduCoinLedgerGuard
            .validatePurchase(balance, offer, count.toLong())
        require(rejection == null) { rejection.orEmpty() }
        change(item, count + 1)
        transact(operation, "spend", item, offer.price)
    }

    fun consume(item: String) {
        val offer = requireNotNull(ShopCatalog.byId(item))
        val count = quantity(item)
        require(offer.consumable && count > 0)
        change(item, count - 1)
    }

    fun alreadyRewarded(topic: String): Boolean = rewards.has(topic)

    fun reward(topic: String, amount: Long): Long {
        require(id.matches(topic) && id.matches("practice-$topic") && amount in 1L..2500L)
        if (alreadyRewarded(topic) || rewards.length() >= 5000 || amount > maxBalance - balance) return 0
        rewards.put(topic, true)
        transact("practice-$topic", "earn", topic, amount)
        return amount
    }

    private fun transact(id: String, kind: String, reference: String, amount: Long) {
        balance += if (kind == "earn") amount else -amount
        history.put(JSONObject().put("id", id).put("kind", kind).put("reference", reference)
            .put("amount", amount).put("balance", balance))
        if (history.length() > 100) history.remove(0)
    }

    fun encode(): String = state.toString()

    fun display(account: String): LocalWallet {
        val inventory = stock.keys().asSequence().map { id ->
            val offer = requireNotNull(ShopCatalog.byId(id))
            InventoryItem(id = id, userId = account, catalogId = id, name = offer.name,
                category = offer.category.key, quantity = stock.getLong(id))
        }.toList()
        val ledger = (history.length() - 1 downTo 0).map { index ->
            val row = history.getJSONObject(index)
            val kind = row.getString("kind")
            val reference = row.getString("reference")
            val name = if (kind == "spend") requireNotNull(ShopCatalog.byId(reference)).name else ""
            CoinTransaction(id = row.getString("id"), userId = account, txType = kind,
                amount = row.getLong("amount"), balanceAfter = row.getLong("balance"),
                reason = if (kind == "spend") "Compra: $name" else "Recompensa de práctica local",
                referenceKey = reference)
        }
        return LocalWallet(balance, inventory, ledger, hints = state.optLong("hints"),
            multipliers = state.optLong("boost"), protectors = state.optLong("protectors"), xp = state.optLong("xp"),
            streak = state.optLong("streak"), day = state.optString("lastDay"), dayCompleted = state.optLong("dayCompleted"))
    }

    fun applyPerk(item: String) {
        val (field, amount) = when (item) {
            "ventaja_pistas" -> "hints" to 3
            "ventaja_xp_2x" -> "boost" to 3
            "ventaja_protector_racha" -> "protectors" to 1
            else -> return
        }
        require(state.optInt(field) <= 10_000 - amount)
        consume(item)
        state.put(field, state.optInt(field) + amount)
    }

    fun recordXp(isLesson: Boolean, nowMillis: Long): Long {
        val boost = if (isLesson) state.optInt("boost") else 0
        val previous = state.optLong("xp")
        val gained = minOf(maxBalance - previous, if (boost > 0) 60L else 30L)
        if (boost > 0) state.put("boost", boost - 1)
        state.put("xp", previous + gained)
        val calendar = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = calendar.format(Date(nowMillis))
        calendar.timeZone = TimeZone.getTimeZone("UTC")
        val last = state.optString("lastDay")
        if (last.isEmpty() || today > last) {
            val days = if (last.isEmpty()) 0L else
                (requireNotNull(calendar.parse(today)).time - requireNotNull(calendar.parse(last)).time) / 86_400_000L
            val shield = state.optInt("protectors")
            val consecutive = days == 1L || days == 2L && shield > 0
            if (days == 2L && shield > 0) state.put("protectors", shield - 1)
            state.put("lastDay", today).put("dayCompleted", 1)
                .put("streak", if (consecutive) (state.optLong("streak") + 1).coerceAtMost(maxBalance) else 1)
        } else if (today == last) {
            state.put("dayCompleted", (state.optLong("dayCompleted") + 1).coerceAtMost(maxBalance))
        }
        return gained
    }

    fun useHint(): Boolean {
        val count = state.optInt("hints")
        if (count <= 0) return false
        state.put("hints", count - 1)
        return true
    }

    companion object {
        private const val maxBalance = 10_000_000L
        private val id = Regex("[A-Za-z0-9_-]{1,128}")

        fun read(raw: JSONObject? = null): OfflineWallet {
            val state = raw ?: JSONObject().put("balance", 0).put("stock", JSONObject())
                .put("rewards", JSONObject()).put("history", JSONArray())
            require(state.keys().asSequence().all { it in setOf("balance", "stock", "rewards", "history", "hints", "boost", "protectors", "xp", "lastDay", "dayCompleted", "streak") })
            require(state.getLong("balance") in 0..maxBalance)
            require(listOf("hints", "boost", "protectors").all { !state.has(it) || state.getLong(it) in 0..10_000L })
            require(listOf("xp", "dayCompleted", "streak").all { !state.has(it) || state.getLong(it) in 0..maxBalance })
            require(!state.has("lastDay") || Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(state.getString("lastDay")))
            val stock = state.getJSONObject("stock")
            require(stock.keys().asSequence().all { key ->
                val item = ShopCatalog.byId(key)
                item != null && stock.getInt(key) in 1..(if (item.consumable) 999 else 1)
            })
            val rewards = state.getJSONObject("rewards")
            require(rewards.length() <= 5000 && rewards.keys().asSequence().all { id.matches(it) && rewards.getBoolean(it) })
            val history = state.getJSONArray("history")
            require(history.length() <= 100)
            val seen = mutableSetOf<String>()
            var previous: Long? = null
            for (index in 0 until history.length()) {
                val row = history.getJSONObject(index)
                require(row.keys().asSequence().toSet() == setOf("id", "kind", "reference", "amount", "balance"))
                val key = row.getString("id")
                val kind = row.getString("kind")
                val reference = row.getString("reference")
                val amount = row.getLong("amount")
                val balance = row.getLong("balance")
                require(id.matches(key) && seen.add(key) && balance in 0..maxBalance && amount in 1..2500)
                val delta = when (kind) {
                    "spend" -> { require(ShopCatalog.byId(reference)?.price == amount); -amount }
                    "earn" -> { require(rewards.has(reference) && key == "practice-$reference"); amount }
                    else -> throw IllegalArgumentException("Unknown local wallet transaction")
                }
                require(previous == null || previous + delta == balance)
                previous = balance
            }
            require((previous ?: 0) == state.getLong("balance"))
            return OfflineWallet(state, stock, rewards, history)
        }
    }
}
