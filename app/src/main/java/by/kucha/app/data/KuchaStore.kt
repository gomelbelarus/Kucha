package by.kucha.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/** Простое локальное хранилище буртов (SharedPreferences + JSON). */
class KuchaStore(private val prefs: SharedPreferences?) {
    constructor(context: Context) : this(context.getSharedPreferences("kucha", Context.MODE_PRIVATE))

    val piles = mutableStateListOf<Pile>()

    init {
        load()
        if (prefs != null && piles.isEmpty() && !prefs.getBoolean("seeded", false)) {
            // Начальный пример: нижний ряд 22×7 (+ верхний 21×6) = 280 конт.
            piles += Pile(name = "Бурт №1", length = "22", width = "7", mass = 1.0)
            prefs.edit().putBoolean("seeded", true).apply()
            save()
        }
    }

    fun get(id: Long?): Pile? = piles.firstOrNull { it.id == id }

    private fun nextName(): String {
        var n = piles.size + 1
        while (piles.any { it.name == "Бурт №$n" }) n++
        return "Бурт №$n"
    }

    fun createPile(): Pile {
        // Порядок — по созданию: первая запись всегда сверху, новая — в конце списка
        val pile = Pile(name = nextName(), mass = 1.0)
        piles.add(pile)
        save()
        return pile
    }

    fun deletePile(id: Long): Pair<Pile, Int>? {
        val idx = piles.indexOfFirst { it.id == id }
        if (idx < 0) return null
        val p = piles.removeAt(idx)
        save()
        return p to idx
    }

    fun restorePile(pile: Pile, index: Int) {
        if (piles.any { it.id == pile.id }) return
        piles.add(index.coerceIn(0, piles.size), pile)
        save()
    }

    fun clearAll(): List<Pile> {
        val old = piles.toList()
        piles.clear()
        save()
        return old
    }

    fun restoreAll(list: List<Pile>) {
        piles.clear()
        piles.addAll(list)
        save()
    }

    private fun update(id: Long, transform: (Pile) -> Pile) {
        val idx = piles.indexOfFirst { it.id == id }
        if (idx < 0) return
        piles[idx] = transform(piles[idx]).copy(updatedAt = System.currentTimeMillis())
        save()
    }

    fun rename(id: Long, name: String) = update(id) { it.copy(name = name.trim().ifEmpty { it.name }) }
    fun setLength(id: Long, v: String) = update(id) { it.copy(length = v) }
    fun setWidth(id: Long, v: String) = update(id) { it.copy(width = v) }
    fun setMass(id: Long, v: Double) = update(id) { it.copy(mass = v) }

    /** Прибавить ([delta] > 0) или вычесть ([delta] < 0) массу; итог не уходит ниже нуля. */
    fun addCorrection(id: Long, delta: Double) = update(id) { p ->
        val next = (p.correction + delta).coerceAtLeast(-p.calcTons)
        p.copy(correction = roundCorrection(next))
    }
    fun resetCorrection(id: Long) = update(id) { it.copy(correction = 0.0) }

    private fun save() {
        if (prefs == null) return
        val arr = JSONArray()
        piles.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("l", p.length)
                put("w", p.width)
                put("m", p.mass)
                put("corr", p.correction)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
            })
        }
        prefs.edit().putString("piles2", arr.toString()).apply()
    }

    private fun load() {
        loadRaw()
        // Первая запись — сверху, дальше по порядку создания (раньше новые шли наверх)
        val sorted = piles.sortedBy { it.createdAt }
        if (sorted != piles.toList()) { piles.clear(); piles.addAll(sorted) }
    }

    private fun loadRaw() {
        val p = prefs ?: return
        runCatching {
            val raw = p.getString("piles2", null)
            if (raw != null) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    piles += Pile(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        length = o.optString("l"),
                        width = o.optString("w"),
                        mass = o.optDouble("m", 1.0),
                        correction = o.optDouble("corr", 0.0).takeIf { it.isFinite() } ?: 0.0,
                        createdAt = o.optLong("createdAt"),
                        updatedAt = o.optLong("updatedAt"),
                    )
                }
            } else {
                // Миграция с версии 1.0 (там были произвольные ряды) — берём первый заполненный ряд как нижний
                val old = p.getString("piles", null) ?: return
                val arr = JSONArray(old)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rows = o.optJSONArray("rows") ?: JSONArray()
                    var l = ""; var w = ""; var m = 1.0
                    for (j in 0 until rows.length()) {
                        val r = rows.getJSONObject(j)
                        val rl = r.optString("l").filter(Char::isDigit)
                        val rw = r.optString("w").filter(Char::isDigit)
                        if ((rl.toLongOrNull() ?: 0) > 0 && (rw.toLongOrNull() ?: 0) > 0) {
                            l = rl; w = rw
                            val rm = r.optString("m").replace(',', '.').toDoubleOrNull() ?: 1.0
                            m = if (rm >= 0.75) 1.0 else 0.5
                            break
                        }
                    }
                    piles += Pile(id = o.getLong("id"), name = o.getString("name"), length = l, width = w, mass = m)
                }
                save()
            }
        }
    }
}
