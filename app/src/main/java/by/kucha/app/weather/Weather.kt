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
    /** Осадки за последние 15 минут, мм. */
    val precipitation: Double = 0.0,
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
        if (kind == WeatherKind.UNKNOWN || description.isNullOrBlank() ||
            !WeatherPolicy.fresh(fetchedAt, System.currentTimeMillis())
        ) null
        else WeatherSnapshot(
            kind, description,
            prefs.getInt("temperature", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
            prefs.getBoolean("daylight", false), fetchedAt,
            prefs.getFloat("precipitation", 0f).toDouble(),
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

    private fun fetch(): WeatherSnapshot {
        val conn = (URL(SOURCE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Burt-Android")
        }
        try {
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val current = json.getJSONObject("current")
            val (kind, description) = WeatherPolicy.classify(current.getInt("weather_code"))
            check(kind != WeatherKind.UNKNOWN) { "unknown weather code" }
            val temperature = current.optDouble("temperature_2m", Double.NaN)
                .takeIf { !it.isNaN() }?.roundToInt()
            val daylight = current.optInt("is_day", 0) == 1
            val precipitation = current.optDouble("precipitation", 0.0).takeIf { !it.isNaN() } ?: 0.0
            return WeatherSnapshot(kind, description, temperature, daylight, System.currentTimeMillis(), precipitation)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        /** Гомель: текущая температура, код погоды, день/ночь. */
        const val SOURCE_URL = "https://api.open-meteo.com/v1/forecast?latitude=52.4345&longitude=30.9754" +
            "&current=temperature_2m,weather_code,is_day,precipitation&timezone=Europe%2FMinsk"

        @Volatile private var instance: WeatherRepository? = null
        fun get(context: Context): WeatherRepository = instance ?: synchronized(this) {
            instance ?: WeatherRepository(context).also { instance = it }
        }
    }
}

/** Подпись осадков: «без осадков», «снег 0,3 мм» … */
fun WeatherSnapshot.precipitationLabel(): String {
    val name = when (kind) {
        WeatherKind.RAIN -> "дождь"
        WeatherKind.SNOW -> "снег"
        WeatherKind.SLEET -> "мокрый снег"
        WeatherKind.STORM -> "гроза"
        else -> return "без осадков"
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

        val rain = (weight(WeatherKind.RAIN) + weight(WeatherKind.STORM) + 0.5f * weight(WeatherKind.SLEET)).coerceIn(0f, 1f)
        val snow = (weight(WeatherKind.SNOW) + 0.65f * weight(WeatherKind.SLEET)).coerceIn(0f, 1f)
        if (rain > 0.001f) {
            particles.forEachIndexed { index, p ->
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
            particles.take(34).forEach { p ->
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
