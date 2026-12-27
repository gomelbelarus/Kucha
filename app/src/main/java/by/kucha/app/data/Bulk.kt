package by.kucha.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan
import kotlin.random.Random

/**
 * Сыпучий продукт и его насыпная плотность ρ, т/м³ — по данным ОАО «Беларуськалий»
 * (насыпная плотность без уплотнения; в приложении — середина диапазона):
 *  - гранулированный — 1,1…1,3 (физико-механические свойства продукции СОФ «Беларуськалия») → 1,2;
 *  - мелкий — 0,9…1,2 (там же) → 1,05;
 *  - мелкий флотационный — 900…1100 кг/м³ (флотационная фабрика «Беларуськалия») → 1,0;
 *  - галургический белый, марка «М» СТО СПЭКС 001-98, продукт 4РУ — 1,0…1,07 (kali.by) → 1,04.
 * Для точного расчёта по паспорту партии можно ввести своё значение ρ.
 */
enum class BulkProduct(val key: String, val title: String, val rho: Double, val range: String) {
    KCL_GRANULAR("granular", "KCL гранулированный", 1.20, "1,1–1,3"),
    KCL_FINE("fine", "KCL мелкий", 1.05, "0,9–1,2"),
    KCL_FINE_FLOTATION("flotation", "KCL мелкий флотационный", 1.00, "0,9–1,1"),
    KCL_WHITE("white", "KCL галургический белый", 1.04, "1,0–1,07"),
    CUSTOM("custom", "введите своё значение ρ", 0.0, "");

    companion object {
        // Храним стабильный ключ, а не имя константы (имена переименовывает R8)
        fun of(key: String?): BulkProduct = entries.firstOrNull { it.key == key } ?: KCL_GRANULAR
    }
}

/**
 * Бурт сыпучего продукта: основание длина × ширина, высота H, сверху — плоская площадка (бурт «тупой»).
 *
 * Откосы со всех четырёх сторон — под углом естественного откоса KCl α = 30° (по данным «Беларуськалия»:
 * гранулированный 29–32°, мелкий 23–32°, марка «М» 25–34°). Заложение откоса r = H / tg α, площадка
 * сверху l × b = (L − 2r) × (B − 2r). Объём — по формуле призматоида (для такого тела она точная):
 *   V = H/6 · (L·B + l·b + (L + l)(B + b)) = H · (L·B − r·(L + B) + 4r²/3).
 * Если при такой высоте площадки не получается (B ≤ 2r, т. е. H ≥ B/2 · tg α), значит откосы круче 30°,
 * и бурт считается с гребнем: V = H · B · (3L − B) / 6 (L ≥ B). При B = 2r обе формулы совпадают.
 * Масса = V × ρ.
 */
data class BulkPile(
    val id: Long = Random.nextLong(),
    val name: String,
    val length: String = "",
    val width: String = "",
    val height: String = "",
    val product: BulkProduct = BulkProduct.KCL_GRANULAR,
    val customRho: String = "",
    /** Корректировка массы, т: «+» — прибавлено, «−» — вычтено. */
    val correction: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val lengthValue: Double get() = parseDecimal(length)
    val widthValue: Double get() = parseDecimal(width)
    val heightValue: Double get() = parseDecimal(height)

    /** Заполнены ли все три размера. */
    val complete: Boolean get() = lengthValue > 0 && widthValue > 0 && heightValue > 0

    /** Насыпная плотность, т/м³. */
    val rho: Double get() = if (product == BulkProduct.CUSTOM) parseDecimal(customRho) else product.rho

    /** Объём, м³. */
    val volume: Double get() = bulkVolume(lengthValue, widthValue, heightValue)

    /** Площадка сверху (null — размеры не заполнены). */
    val shape: BulkShape? get() = bulkShape(lengthValue, widthValue, heightValue)

    /** Масса по расчёту V × ρ (без корректировки), т. */
    val calcTons: Double get() = volume * rho
    val corrected: Boolean get() = correction != 0.0
    /** Итоговая масса с учётом корректировки, т (не меньше нуля). */
    val tons: Double get() = (calcTons + correction).coerceAtLeast(0.0)

    /** Короткое название продукта для карточек: «KCL гранулированный» или «ρ 1,2 т/м³». */
    val productLabel: String get() =
        if (product == BulkProduct.CUSTOM) "ρ ${fmtDec(rho)} т/м³" else product.title
}

/** Угол естественного откоса KCl, градусы. */
const val REPOSE_DEG = 30.0

/** Форма бурта: размеры площадки сверху (м), `plateau = false` — площадки нет, бурт с гребнем. */
data class BulkShape(val topLength: Double, val topWidth: Double, val plateau: Boolean)

fun bulkShape(length: Double, width: Double, height: Double): BulkShape? {
    if (length <= 0 || width <= 0 || height <= 0) return null
    val l = max(length, width)
    val b = min(length, width)
    val r = height / tan(Math.toRadians(REPOSE_DEG))
    val tb = b - 2 * r
    return if (tb > 0) BulkShape(l - 2 * r, tb, true) else BulkShape(l - b, 0.0, false)
}

/** Объём бурта, м³: усечённая пирамида с откосами 30°, а если площадки нет — бурт с гребнем. */
fun bulkVolume(length: Double, width: Double, height: Double): Double {
    if (length <= 0 || width <= 0 || height <= 0) return 0.0
    val l = max(length, width)
    val b = min(length, width)
    val r = height / tan(Math.toRadians(REPOSE_DEG))
    return if (b > 2 * r) height * (l * b - r * (l + b) + 4 * r * r / 3)
    else height * b * (3 * l - b) / 6.0
}

fun parseDecimal(s: String): Double = s.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: 0.0

/**
 * Фильтр ввода десятичного числа: цифры и один разделитель (запятая), до [intDigits] цифр до запятой
 * и до [fracDigits] после. Точка заменяется запятой — как принято в русской записи.
 */
fun filterDecimal(raw: String, intDigits: Int = 4, fracDigits: Int = 2): String {
    val sb = StringBuilder()
    var sep = false
    var i = 0
    var f = 0
    for (ch in raw) {
        when {
            ch.isDigit() && !sep && i < intDigits -> { sb.append(ch); i++ }
            ch.isDigit() && sep && f < fracDigits -> { sb.append(ch); f++ }
            (ch == ',' || ch == '.') && !sep && fracDigits > 0 -> {
                if (i == 0) { sb.append('0'); i = 1 }
                sb.append(','); sep = true
            }
        }
    }
    return sb.toString()
}

private val ruSymbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU")).apply { groupingSeparator = '\u202F' }

/** Число с точностью до сотых: «237,48», «1 205,5», «7». */
fun fmtDec(value: Double): String = DecimalFormat("#,##0.##", ruSymbols).format(value)

/** Масса до десятых долей тонны: «237,5». */
fun fmtTons(value: Double): String = DecimalFormat("#,##0.#", ruSymbols).format(value)

/** Режим приложения: контейнеры (по умолчанию) или сыпучий продукт. Запоминается между запусками. */
class AppModeStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_mode", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(prefs.getBoolean("bulk", false))
    val bulk: StateFlow<Boolean> = mutable.asStateFlow()

    fun setBulk(value: Boolean) {
        prefs.edit().putBoolean("bulk", value).apply()
        mutable.value = value
    }

    companion object {
        @Volatile private var instance: AppModeStore? = null
        fun get(context: Context): AppModeStore = instance ?: synchronized(this) {
            instance ?: AppModeStore(context).also { instance = it }
        }
    }
}

/** Хранилище буртов сыпучего продукта (отдельно от буртов из контейнеров). */
class BulkStore(private val prefs: SharedPreferences?) {
    constructor(context: Context) : this(context.applicationContext.getSharedPreferences("bulk", Context.MODE_PRIVATE))

    val piles = mutableStateListOf<BulkPile>()

    init { load() }

    fun get(id: Long?): BulkPile? = piles.firstOrNull { it.id == id }

    private fun nextName(): String {
        var n = piles.size + 1
        while (piles.any { it.name == "Бурт №$n" }) n++
        return "Бурт №$n"
    }

    fun createPile(): BulkPile {
        // Новый бурт берёт продукт последнего созданного — обычно в складе один продукт
        val last = piles.lastOrNull()
        val pile = BulkPile(
            name = nextName(),
            product = last?.product ?: BulkProduct.KCL_GRANULAR,
            customRho = last?.customRho.orEmpty(),
        )
        // Первая запись сверху, новая — в конце списка
        piles.add(pile)
        save()
        return pile
    }

    fun deletePile(id: Long): Pair<BulkPile, Int>? {
        val idx = piles.indexOfFirst { it.id == id }
        if (idx < 0) return null
        val p = piles.removeAt(idx)
        save()
        return p to idx
    }

    fun restorePile(pile: BulkPile, index: Int) {
        if (piles.any { it.id == pile.id }) return
        piles.add(index.coerceIn(0, piles.size), pile)
        save()
    }

    fun clearAll(): List<BulkPile> {
        val old = piles.toList()
        piles.clear()
        save()
        return old
    }

    fun restoreAll(list: List<BulkPile>) {
        piles.clear()
        piles.addAll(list)
        save()
    }

    private fun update(id: Long, transform: (BulkPile) -> BulkPile) {
        val idx = piles.indexOfFirst { it.id == id }
        if (idx < 0) return
        piles[idx] = transform(piles[idx]).copy(updatedAt = System.currentTimeMillis())
        save()
    }

    fun rename(id: Long, name: String) = update(id) { it.copy(name = name.trim().ifEmpty { it.name }) }
    fun setLength(id: Long, v: String) = update(id) { it.copy(length = v) }
    fun setWidth(id: Long, v: String) = update(id) { it.copy(width = v) }
    fun setHeight(id: Long, v: String) = update(id) { it.copy(height = v) }
    fun setProduct(id: Long, p: BulkProduct) = update(id) { it.copy(product = p) }
    fun setCustomRho(id: Long, v: String) = update(id) { it.copy(customRho = v) }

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
                put("h", p.height)
                put("p", p.product.key)
                put("rho", p.customRho)
                put("corr", p.correction)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
            })
        }
        prefs.edit().putString("bulk1", arr.toString()).apply()
    }

    private fun load() {
        val raw = prefs?.getString("bulk1", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                piles += BulkPile(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    length = o.optString("l"),
                    width = o.optString("w"),
                    height = o.optString("h"),
                    product = BulkProduct.of(o.optString("p")),
                    customRho = o.optString("rho"),
                    correction = o.optDouble("corr", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt"),
                )
            }
        }
        val sorted = piles.sortedBy { it.createdAt }
        if (sorted != piles.toList()) { piles.clear(); piles.addAll(sorted) }
    }

    companion object {
        @Volatile private var instance: BulkStore? = null
        fun get(context: Context): BulkStore = instance ?: synchronized(this) {
            instance ?: BulkStore(context).also { instance = it }
        }
    }
}
