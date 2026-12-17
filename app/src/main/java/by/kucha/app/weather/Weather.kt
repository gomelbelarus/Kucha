package by.kucha.app.weather

import android.animation.ValueAnimator
import android.content.Context
import android.os.PowerManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import by.kucha.app.ui.theme.LocalAppDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// -------------------------------------------------------------------------------------------------
// Модель
// -------------------------------------------------------------------------------------------------

enum class WeatherKind { UNKNOWN, CLEAR, CLOUDS, RAIN, SNOW, SLEET, FOG, STORM }

data class WeatherSnapshot(
    val kind: WeatherKind,
    val description: String,
    val temperature: Int?,
    val daylight: Boolean,
    val fetchedAt: Long,
    /** Осадки за последние 15 минут, мм (только Open-Meteo; у наблюдений аэропорта количества нет). */
    val precipitation: Double = 0.0,
    /** Сила осадков 0..1: морось и слабые — меньше капель на экране. */
    val intensity: Float = 1f,
    /** Подпись осадков для шапки: «морось», «небольшой снег»; пусто — «без осадков». */
    val precipLabel: String = "",
)

data class WeatherState(
    val enabled: Boolean = true,
    val snapshot: WeatherSnapshot? = null,
    val checking: Boolean = false,
    val failed: Boolean = false,
    val stale: Boolean = false,
) {
    /** Что рисовать: ничего, если эффекты выключены или данные устарели. */
    val effectiveKind: WeatherKind
        get() = if (!enabled || stale) WeatherKind.UNKNOWN else snapshot?.kind ?: WeatherKind.UNKNOWN
    val daylight: Boolean get() = snapshot?.daylight ?: false

    /** Актуальная погода для шапки (независимо от того, включены ли эффекты). */
    val current: WeatherSnapshot? get() = snapshot?.takeIf { !stale }

    /** Подпись в настройках: «Включено · Пасмурно · -1°». */
    val subtitle: String
        get() {
            if (!enabled) return "Выключено"
            val s = snapshot
            val status = when {
                stale -> "данные устарели"
                s != null -> s.description + (s.temperature?.let { " · $it°" } ?: "")
                checking -> "загрузка…"
                else -> "нет данных"
            }
            return "Включено · $status"
        }
}

internal object WeatherPolicy {
    const val REFRESH_MS = 15 * 60_000L
    const val MAX_AGE_MS = 45 * 60_000L
    fun fresh(fetchedAt: Long, now: Long): Boolean = fetchedAt > 0 && now - fetchedAt in 0..MAX_AGE_MS

    /** Коды погоды WMO (Open-Meteo) → тип эффекта и описание по-русски. */
    fun classify(code: Int): Pair<WeatherKind, String> = when (code) {
        0 -> WeatherKind.CLEAR to "Ясно"
        1 -> WeatherKind.CLEAR to "Малооблачно"
        2 -> WeatherKind.CLOUDS to "Переменная облачность"
        3 -> WeatherKind.CLOUDS to "Пасмурно"
        45, 48 -> WeatherKind.FOG to "Туман"
        51, 53, 55 -> WeatherKind.RAIN to "Морось"
        56, 57 -> WeatherKind.SLEET to "Ледяная морось"
        61 -> WeatherKind.RAIN to "Небольшой дождь"
        63 -> WeatherKind.RAIN to "Дождь"
        65 -> WeatherKind.RAIN to "Сильный дождь"
        66, 67 -> WeatherKind.SLEET to "Ледяной дождь"
        71 -> WeatherKind.SNOW to "Небольшой снег"
        73 -> WeatherKind.SNOW to "Снег"
        75 -> WeatherKind.SNOW to "Сильный снег"
        77 -> WeatherKind.SNOW to "Снежная крупа"
        80, 81 -> WeatherKind.RAIN to "Ливень"
        82 -> WeatherKind.RAIN to "Сильный ливень"
        85, 86 -> WeatherKind.SNOW to "Снегопад"
        95 -> WeatherKind.STORM to "Гроза"
        96, 99 -> WeatherKind.STORM to "Гроза с градом"
        else -> WeatherKind.UNKNOWN to ""
    }

    /** Сила осадков по коду WMO. */
    fun intensity(code: Int): Float = when (code) {
        51, 56, 61, 66, 71, 77, 80, 85 -> 0.4f
        53, 63, 73, 81 -> 0.75f
        else -> 1f
    }

    /** Наблюдение аэропорта считаем актуальным 2 часа (сводки выходят каждые 30 минут). */
    const val METAR_MAX_AGE_MS = 2 * 60 * 60_000L

    data class Observed(val kind: WeatherKind, val description: String, val intensity: Float)

    /**
     * Текущая погода по сводке METAR: явления (wxString, например «-DZ BR», «+SHSN», «TSRA»)
     * и облачность (SKC/FEW/SCT/BKN/OVC). Описание — по-русски.
     */
    fun observed(wx: String, cover: String): Observed {
        val tokens = wx.uppercase().split(' ').filter { it.isNotBlank() && !it.startsWith("VC") && !it.startsWith("RE") }
        var level = 0.75f
        var sh = false; var ts = false; var fz = false
        var dz = false; var ra = false; var sn = false; var pl = false; var gr = false
        var fg = false; var br = false
        for (t in tokens) {
            if (t.startsWith("-")) level = minOf(level, 0.4f)
            if (t.startsWith("+")) level = 1f
            val core = t.trimStart('-', '+')
            if ("SH" in core) sh = true
            if ("TS" in core) ts = true
            if ("FZ" in core) fz = true
            if ("DZ" in core) dz = true
            if ("RA" in core) ra = true
            if ("SN" in core || "SG" in core) sn = true
            if ("PL" in core || "IC" in core) pl = true
            if ("GR" in core || "GS" in core) gr = true
            if ("FG" in core && "MIFG" !in core && "BCFG" !in core && "PRFG" !in core) fg = true
            if ("BR" in core) br = true
        }
        fun adj(light: String, normal: String, heavy: String) = when {
            level <= 0.4f -> light
            level >= 1f -> heavy
            else -> normal
        }
        return when {
            ts -> Observed(WeatherKind.STORM, if (gr) "Гроза с градом" else "Гроза", 1f)
            fz && (dz || ra) -> Observed(WeatherKind.SLEET, if (dz && !ra) "Ледяная морось" else "Ледяной дождь", level)
            pl || (sn && (ra || dz)) -> Observed(WeatherKind.SLEET, "Мокрый снег", level)
            gr -> Observed(WeatherKind.SLEET, "Крупа", level)
            sn -> Observed(WeatherKind.SNOW, if (sh) "Снегопад" else adj("Небольшой снег", "Снег", "Сильный снег"), level)
            ra -> Observed(WeatherKind.RAIN, if (sh) adj("Небольшой ливень", "Ливень", "Сильный ливень") else adj("Небольшой дождь", "Дождь", "Сильный дождь"), level)
            dz -> Observed(WeatherKind.RAIN, "Морось", minOf(level, 0.35f))
            fg -> Observed(WeatherKind.FOG, "Туман", 1f)
            br -> Observed(WeatherKind.FOG, "Дымка", 0.5f)
            else -> when (cover.uppercase()) {
                "CAVOK", "SKC", "CLR", "NSC", "NCD" -> Observed(WeatherKind.CLEAR, "Ясно", 1f)
                "FEW" -> Observed(WeatherKind.CLEAR, "Малооблачно", 1f)
                "SCT" -> Observed(WeatherKind.CLOUDS, "Переменная облачность", 1f)
                "BKN" -> Observed(WeatherKind.CLOUDS, "Облачно", 1f)
                "OVC", "OVX", "VV" -> Observed(WeatherKind.CLOUDS, "Пасмурно", 1f)
                else -> Observed(WeatherKind.UNKNOWN, "", 1f)
            }
        }
    }

    /** Подпись осадков для шапки по типу и описанию. */
    fun precipLabel(kind: WeatherKind, description: String): String = when (kind) {
        WeatherKind.RAIN, WeatherKind.SNOW, WeatherKind.SLEET, WeatherKind.STORM -> description.lowercase()
        else -> ""
    }

    /** Солнце над горизонтом (с учётом рефракции) — день/ночь без запроса в сеть. */
    fun isDaylight(lat: Double, lon: Double, timeMs: Long): Boolean {
        val d = timeMs / 86_400_000.0 + 2440587.5 - 2451545.0 // дни от J2000
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360)
        val q = (280.459 + 0.98564736 * d) % 360
        val l = Math.toRadians(q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g))
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val dec = Math.asin(Math.sin(e) * Math.sin(l))
        val ra = Math.atan2(Math.cos(e) * Math.sin(l), Math.cos(l))
        val gmst = (18.697374558 + 24.06570982441908 * d) % 24
        val ha = Math.toRadians(((gmst * 15 + lon) - Math.toDegrees(ra) + 720) % 360)
        val phi = Math.toRadians(lat)
        val alt = Math.asin(Math.sin(phi) * Math.sin(dec) + Math.cos(phi) * Math.cos(dec) * Math.cos(ha))
        return Math.toDegrees(alt) > -0.833
    }
}

// -------------------------------------------------------------------------------------------------
// Источник погоды: Open-Meteo, текущие условия в Гомеле (без ключа, без лишних библиотек)
// -------------------------------------------------------------------------------------------------

class WeatherRepository private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("weather_effects", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private var lastAttempt = 0L

    private val cached: WeatherSnapshot? = runCatching {
        val fetchedAt = prefs.getLong("fetched_at", 0L)
        val kind = WeatherKind.valueOf(prefs.getString("kind", null) ?: return@runCatching null)
        val description = prefs.getString("description", null)
        // Кэш старого формата (до 2.27, только модель) не используем — сразу запросим фактическую погоду
        if (!prefs.contains("precip_label")) return@runCatching null
        if (kind == WeatherKind.UNKNOWN || description.isNullOrBlank() ||
            !WeatherPolicy.fresh(fetchedAt, System.currentTimeMillis())
        ) null
        else WeatherSnapshot(
            kind, description,
            prefs.getInt("temperature", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
            prefs.getBoolean("daylight", false), fetchedAt,
            prefs.getFloat("precipitation", 0f).toDouble(),
            prefs.getFloat("intensity", 1f),
            prefs.getString("precip_label", null) ?: "",
        )
    }.getOrNull()

    private val mutable = MutableStateFlow(
        // По умолчанию эффекты включены
        WeatherState(enabled = prefs.getBoolean("enabled", true), snapshot = cached)
    )
    val state: StateFlow<WeatherState> = mutable.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
        mutable.update { it.copy(enabled = enabled) }
        expire()
    }

    fun expire() {
        val now = System.currentTimeMillis()
        mutable.update { s -> s.copy(stale = s.snapshot?.let { !WeatherPolicy.fresh(it.fetchedAt, now) } ?: false) }
    }

    suspend fun refresh(force: Boolean = false) = mutex.withLock {
        expire()
        val before = mutable.value
        val now = System.currentTimeMillis()
        val age = before.snapshot?.let { now - it.fetchedAt } ?: Long.MAX_VALUE
        if (!force && age in 0 until WeatherPolicy.REFRESH_MS) return@withLock
        if (!force && now - lastAttempt in 0..59_999L) return@withLock
        lastAttempt = now
        mutable.update { it.copy(checking = true) }
        try {
            val result = withContext(Dispatchers.IO) { fetch() }
            prefs.edit()
                .putString("kind", result.kind.name)
                .putString("description", result.description)
                .putInt("temperature", result.temperature ?: Int.MIN_VALUE)
                .putBoolean("daylight", result.daylight)
                .putLong("fetched_at", result.fetchedAt)
                .putFloat("precipitation", result.precipitation.toFloat())
                .putFloat("intensity", result.intensity)
                .putString("precip_label", result.precipLabel)
                .apply()
            mutable.update { it.copy(snapshot = result, failed = false, stale = false) }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            mutable.update { it.copy(failed = true) }
            expire()
        } finally {
            mutable.update { it.copy(checking = false) }
        }
    }

    /**
     * Сначала — фактическая погода: сводка METAR аэропорта Гомель (UMGG), измерения каждые 30 минут.
     * Если сводки нет или она устарела — модель Open-Meteo.
     */
    private fun fetch(): WeatherSnapshot =
        runCatching { fetchObserved() }.getOrNull() ?: fetchModel()

    private fun readJson(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Burt-Android (github.com/gomelbelarus/Kucha)")
        }
        try {
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchObserved(): WeatherSnapshot {
        val arr = org.json.JSONArray(readJson(METAR_URL))
        check(arr.length() > 0) { "no METAR" }
        val m = arr.getJSONObject(0)
        val obsMs = m.optLong("obsTime", 0L) * 1000L
        val now = System.currentTimeMillis()
        check(obsMs > 0 && now - obsMs in -600_000L..WeatherPolicy.METAR_MAX_AGE_MS) { "stale METAR" }
        check(m.has("temp") && !m.isNull("temp")) { "no temp" }
        val temperature = m.getDouble("temp").roundToInt()
        val o = WeatherPolicy.observed(m.optString("wxString", ""), m.optString("cover", ""))
        check(o.kind != WeatherKind.UNKNOWN) { "unknown METAR weather" }
        return WeatherSnapshot(
            o.kind, o.description, temperature,
            WeatherPolicy.isDaylight(LAT, LON, now), now,
            precipitation = 0.0,
            intensity = o.intensity,
            precipLabel = WeatherPolicy.precipLabel(o.kind, o.description),
        )
    }

    private fun fetchModel(): WeatherSnapshot {
        val current = JSONObject(readJson(SOURCE_URL)).getJSONObject("current")
        val code = current.getInt("weather_code")
        var (kind, description) = WeatherPolicy.classify(code)
        check(kind != WeatherKind.UNKNOWN) { "unknown weather code" }
        val temperature = current.optDouble("temperature_2m", Double.NaN)
            .takeIf { !it.isNaN() }?.roundToInt()
        val daylight = current.optInt("is_day", 0) == 1
        val precipitation = current.optDouble("precipitation", 0.0).takeIf { !it.isNaN() } ?: 0.0
        // Код погоды модели почасовой: «морось» при 0 мм осадков сейчас — на деле просто пасмурно
        if (kind in setOf(WeatherKind.RAIN, WeatherKind.SNOW, WeatherKind.SLEET) && precipitation < 0.02) {
            kind = WeatherKind.CLOUDS; description = "Пасмурно"
        }
        return WeatherSnapshot(
            kind, description, temperature, daylight, System.currentTimeMillis(), precipitation,
            intensity = WeatherPolicy.intensity(code),
            precipLabel = WeatherPolicy.precipLabel(kind, description),
        )
    }

    companion object {
        const val LAT = 52.4345
        const val LON = 30.9754

        /** Фактическая погода: METAR аэропорта Гомель (UMGG), JSON без ключа. */
        const val METAR_URL = "https://aviationweather.gov/api/data/metar?ids=UMGG&format=json"

        /** Запасной источник — модель Open-Meteo (Гомель): температура, код погоды, день/ночь. */
        const val SOURCE_URL = "https://api.open-meteo.com/v1/forecast?latitude=52.4345&longitude=30.9754" +
            "&current=temperature_2m,weather_code,is_day,precipitation&timezone=Europe%2FMinsk"

        @Volatile private var instance: WeatherRepository? = null
        fun get(context: Context): WeatherRepository = instance ?: synchronized(this) {
            instance ?: WeatherRepository(context).also { instance = it }
        }
    }
}

/** Подпись осадков: «без осадков», «морось», «снег 0,3 мм» … */
fun WeatherSnapshot.precipitationLabel(): String {
    val name = precipLabel.ifBlank {
        when (kind) {
            WeatherKind.RAIN -> "дождь"
            WeatherKind.SNOW -> "снег"
            WeatherKind.SLEET -> "мокрый снег"
            WeatherKind.STORM -> "гроза"
            else -> return "без осадков"
        }
    }
    return if (precipitation >= 0.05) name + " " + String.format(java.util.Locale.forLanguageTag("ru"), "%.1f", precipitation) + " мм" else name
}

/** Температура: «+3°», «0°», «-1°». */
fun WeatherSnapshot.temperatureLabel(): String? = temperature?.let { if (it > 0) "+$it°" else "$it°" }

// -------------------------------------------------------------------------------------------------
// Оттенок и анимации
// -------------------------------------------------------------------------------------------------

fun weatherTint(kind: WeatherKind, daylight: Boolean, dark: Boolean): Color = when (kind) {
    WeatherKind.CLEAR -> if (daylight) Color(0xFFE8BD6E) else Color(0xFF7B8AB0)
    WeatherKind.RAIN, WeatherKind.SLEET -> Color(0xFF7896B3)
    WeatherKind.SNOW -> Color(0xFFA9CBDD)
    WeatherKind.FOG, WeatherKind.CLOUDS -> if (dark) Color(0xFF8C99A4) else Color(0xFFB5BEC4)
    WeatherKind.STORM -> Color(0xFF707B9E)
    else -> Color.Transparent
}

/**
 * Обновление погоды только пока приложение на экране; фонового опроса нет.
 * Погода нужна и шапке (температура, осадки), поэтому загружается и при выключенных эффектах.
 */
@Composable
fun WeatherRuntime() {
    val repository = WeatherRepository.get(LocalContext.current)
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                repository.expire()
                repository.refresh()
                delay(60_000L)
            }
        }
    }
}

private data class Particle(val x: Float, val y: Float, val speed: Float, val size: Float, val phase: Float)

/**
 * Декоративный слой поверх приложения: снег, дождь, солнце, облака, туман, гроза.
 * Только рисование — без касаний и семантики; при каждом кадре перерисовывается лишь Canvas.
 * Уважает «Отключить анимацию» и режим энергосбережения (30 → 15 кадров/с).
 *
 * @param forced тип погоды для демонстрации (обзор функций); null — реальная погода.
 */
@Composable
fun WeatherEffectsLayer(modifier: Modifier = Modifier, forced: WeatherKind? = null, forcedDaylight: Boolean = true) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val weather by WeatherRepository.get(context).state.collectAsState()
    val kind = forced ?: weather.effectiveKind
    val daylight = if (forced != null) forcedDaylight else weather.daylight
    val dark = LocalAppDark.current

    val weights = WeatherKind.entries.associateWith { entry ->
        animateFloatAsState(
            if (kind == entry && entry != WeatherKind.UNKNOWN) 1f else 0f,
            tween(1800), label = "weather-$entry",
        )
    }
    val drift by animateFloatAsState(if (kind == WeatherKind.STORM) 1f else 0f, tween(2400), label = "wind")
    // Морось и слабые осадки — реже и прозрачнее
    val intensity by animateFloatAsState(
        if (forced != null) 1f else (weather.snapshot?.intensity ?: 1f).coerceIn(0.2f, 1f),
        tween(1800), label = "intensity",
    )
    val tint by animateColorAsState(weatherTint(kind, daylight, dark), tween(1800), label = "tint")
    val foreground = MaterialTheme.colorScheme.onSurfaceVariant
    val seconds = remember { mutableFloatStateOf(0f) }
    var moving by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    val particles = remember {
        val random = Random(64021)
        List(64) {
            Particle(random.nextFloat(), random.nextFloat(), 0.6f + random.nextFloat(), 0.6f + random.nextFloat(), random.nextFloat() * 6.28f)
        }
    }

    LaunchedEffect(owner, kind) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            moving = ValueAnimator.areAnimatorsEnabled()
            if (!moving || kind == WeatherKind.UNKNOWN) return@repeatOnLifecycle
            val saver = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val interval = if (saver?.isPowerSaveMode == true) 66_000_000L else 33_000_000L
            val start = withFrameNanos { it } - (seconds.floatValue * 1_000_000_000f).toLong()
            var previous = 0L
            while (isActive) {
                withFrameNanos { now ->
                    if (now - previous >= interval) {
                        seconds.floatValue = (now - start) / 1_000_000_000f
                        previous = now
                    }
                }
            }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        var strength = 0f
        weights.forEach { (entry, w) -> if (entry != WeatherKind.UNKNOWN) strength = maxOf(strength, w.value.coerceIn(0f, 1f)) }
        if (strength <= 0.001f) return@Canvas
        drawRect(
            Brush.verticalGradient(listOf(tint.copy(alpha = 0.05f * strength), Color.Transparent, tint.copy(alpha = 0.025f * strength)))
        )
        if (!moving) return@Canvas
        val t = seconds.floatValue
        fun weight(type: WeatherKind) = weights.getValue(type).value.coerceIn(0f, 1f)

        val rain = (weight(WeatherKind.RAIN) + weight(WeatherKind.STORM) + 0.5f * weight(WeatherKind.SLEET)).coerceIn(0f, 1f) * (0.45f + 0.55f * intensity)
        val snow = (weight(WeatherKind.SNOW) + 0.65f * weight(WeatherKind.SLEET)).coerceIn(0f, 1f) * (0.5f + 0.5f * intensity)
        val drops = (particles.size * (0.3f + 0.7f * intensity)).toInt().coerceIn(12, particles.size)
        val flakes = (34 * (0.4f + 0.6f * intensity)).toInt().coerceIn(10, 34)
        if (rain > 0.001f) {
            particles.take(drops).forEachIndexed { index, p ->
                val y = ((p.y + t * 0.22f * p.speed) % 1f) * (size.height + 24.dp.toPx()) - 12.dp.toPx()
                val x = ((p.x + t * (0.012f + drift * 0.008f)) % 1f) * size.width
                val length = (6f + p.size * 5f).dp.toPx()
                drawLine(
                    foreground.copy(alpha = (if (dark) 0.22f else 0.14f) * rain),
                    Offset(x, y), Offset(x + (1.6f + drift * 1.5f).dp.toPx(), y + length),
                    strokeWidth = (0.55f + (index % 3) * 0.12f).dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
        if (snow > 0.001f) {
            particles.take(flakes).forEach { p ->
                val y = ((p.y + t * 0.028f * p.speed) % 1f) * (size.height + 12.dp.toPx()) - 6.dp.toPx()
                val x = (p.x * size.width + sin(t * 0.35f + p.phase) * (8f + p.size * 7f).dp.toPx() + size.width) % size.width
                drawCircle(
                    (if (dark) Color(0xFFD9E8F0) else Color(0xFF8DA8BD)).copy(alpha = (0.14f + p.size * 0.09f) * snow),
                    radius = (0.8f + p.size * 1.2f).dp.toPx(), center = Offset(x, y),
                )
            }
        }
        val fog = (weight(WeatherKind.FOG) + weight(WeatherKind.CLOUDS) * 0.28f).coerceIn(0f, 1f)
        if (fog > 0.001f) {
            repeat(3) { index ->
                val center = Offset(
                    size.width * (0.2f + index * 0.32f) + sin(t * 0.045f + index) * size.width * 0.18f,
                    size.height * (0.23f + index * 0.26f),
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf((if (dark) Color(0xFFC8D2DB) else Color.White).copy(alpha = 0.09f * fog), Color.Transparent),
                        center, size.width * 0.78f,
                    ),
                    radius = size.width * 0.78f, center = center,
                )
            }
        }
        val sun = weight(WeatherKind.CLEAR)
        if (sun > 0.001f) {
            val center = Offset(size.width * 0.88f, size.height * 0.08f)
            val glow = if (daylight) Color(0xFFFFD479) else Color(0xFFBCCEF1)
            drawCircle(
                Brush.radialGradient(listOf(glow.copy(alpha = 0.105f * sun), Color.Transparent), center, size.width * 0.72f),
                radius = size.width * 0.72f, center = center,
            )
            if (daylight) repeat(7) { i ->
                val angle = (i * 0.34 + 1.25 + sin(t * 0.06) * 0.025).toFloat()
                drawLine(
                    glow.copy(alpha = 0.028f * sun), center,
                    center + Offset(cos(angle), sin(angle)) * (size.height * 0.8f),
                    strokeWidth = (8f + i * 3f).dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
        val storm = weight(WeatherKind.STORM)
        if (storm > 0.001f) {
            // Слабое медленное мерцание молнии, без вспышек на весь экран
            val pulse = max(0f, sin(t * (2f * PI.toFloat() / 22f))).let { it * it * it * it }
            val path = Path().apply {
                moveTo(size.width * 0.82f, size.height * 0.05f)
                lineTo(size.width * 0.79f, size.height * 0.10f)
                lineTo(size.width * 0.82f, size.height * 0.095f)
                lineTo(size.width * 0.78f, size.height * 0.15f)
            }
            drawPath(path, Color(0xFFD6DCEE).copy(alpha = 0.16f * pulse * storm), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
