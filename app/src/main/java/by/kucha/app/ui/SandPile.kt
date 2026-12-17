package by.kucha.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** Сколько длится насыпание бурта, мс. */
const val SAND_FILL_MS = 2600f

private const val EMIT_MS = 12f        // струя: новая песчинка каждые 12 мс
private const val SLOPE = 0.58f        // tg угла естественного откоса KCl ≈ 30°
private const val TOP = 0.42f          // площадка сверху: полуширина в долях заложения откоса (бурт «тупой»)
private const val ROLL_MS = 620f       // скатывание песчинки по откосу
private const val IDLE_PERIOD = 2100f  // после насыпания — изредка скатываются песчинки

/** «Зёрна» на поверхности бурта: (u — поперёк, −1…1; v — по высоте, 0…1). */
private val specks: List<Pair<Float, Float>> = Random(28).let { r -> List(70) { (r.nextFloat() * 2f - 1f) to r.nextFloat() } }
private val jitter: FloatArray = Random(5).let { r -> FloatArray(512) { r.nextFloat() * 2f - 1f } }

/**
 * Рисует насыпание сыпучего продукта: сверху бежит струя песчинок, внизу растёт бурт с плоской площадкой
 * сверху и углом естественного откоса; часть песчинок, ударившись о вершину, скатывается по склонам.
 *
 * @param t время от начала анимации, мс.
 * @param color цвет песка (как кружки на шапке контейнеров: белый в тёмной теме, основной в светлой).
 * @param speck цвет «зёрен» и скатывающихся песчинок на поверхности бурта.
 */
fun DrawScope.drawSandPile(t: Float, color: Color, speck: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val bottom = h - 1.dp.toPx()
    val grainR = 1.15.dp.toPx()

    // Предельные размеры бурта: не шире холста и с запасом сверху под струю
    var hMax = h * 0.74f
    var halfMax = hMax / SLOPE * (1f + TOP)
    if (halfMax > w * 0.47f) { halfMax = w * 0.47f; hMax = halfMax / (1f + TOP) * SLOPE }

    // Расход постоянный: объём (площадь сечения) растёт линейно, значит высота — как корень
    val f = (t / SAND_FILL_MS).coerceIn(0f, 1f)
    val height = hMax * sqrt(f)
    val run = height / SLOPE  // заложение откоса
    val top = run * TOP       // полуширина площадки сверху
    val half = run + top
    val apexY = bottom - height

    // --- Бурт -------------------------------------------------------------------------------
    if (height > 0.5f) {
        // Трапеция со скруглёнными бровками: плоская площадка сверху, откосы по углу естественного откоса
        val r = min(run * 0.16f, 5.dp.toPx())
        val pile = Path().apply {
            moveTo(cx - half, bottom)
            lineTo(cx - top - r, apexY + r * SLOPE)
            quadraticTo(cx - top, apexY, cx - top + r, apexY)
            lineTo(cx + top - r, apexY)
            quadraticTo(cx + top, apexY, cx + top + r, apexY + r * SLOPE)
            lineTo(cx + half, bottom)
            close()
        }
        drawPath(
            pile,
            Brush.verticalGradient(
                0f to color,
                1f to color.copy(alpha = color.alpha * 0.8f),
                startY = apexY,
                endY = bottom,
            ),
        )
        clipPath(pile) {
            // Правый склон в тени — объём, как у иконки с кубиками
            val shade = Path().apply {
                moveTo(cx, apexY - 2f); lineTo(cx + top, apexY - 2f); lineTo(cx + half + 2f, bottom + 2f); lineTo(cx, bottom + 2f); close()
            }
            drawPath(shade, Color.Black.copy(alpha = 0.10f))
            // Зёрна на поверхности
            val sr = 0.9.dp.toPx()
            for ((u, v) in specks) {
                if (v > 0.93f) continue
                val y = bottom - v * height
                val x = cx + u * (top + run * (1f - v)) * 0.94f
                drawCircle(speck, sr, Offset(x, y))
            }
        }
    }

    // --- Струя ------------------------------------------------------------------------------
    val g = 2f * h / (0.36f * 0.36f) / 1_000_000f // за 0,36 с песчинка пролетает весь холст (px/мс²)
    val v0 = 0.02f * h / 100f
    fun fallTime(dist: Float) = (-v0 + sqrt(v0 * v0 + 2f * g * dist)) / g
    val last = (min(t, SAND_FILL_MS) / EMIT_MS).toInt()
    // Перебираем песчинки, которые ещё могут быть в полёте или катиться
    val horizon = (fallTime(h) + ROLL_MS + 50f) / EMIT_MS
    val first = (last - horizon.toInt()).coerceAtLeast(0)
    for (i in first..last) {
        val spawn = i * EMIT_MS
        val tau = t - spawn
        if (tau < 0f) break
        val y = v0 * tau + 0.5f * g * tau * tau
        val j = jitter[i % jitter.size]
        if (y < apexY) {
            val spread = 0.5.dp.toPx() + 1.8.dp.toPx() * (y / h)
            val fade = (y / (6.dp.toPx())).coerceIn(0f, 1f) // струя мягко появляется сверху
            drawCircle(color.copy(alpha = color.alpha * 0.95f * fade), grainR, Offset(cx + j * spread, y))
        } else if (i % 3 == 0 && height > 2.dp.toPx()) {
            // Ударилась о вершину — скатывается по склону
            val hit = fallTime(apexY)
            val p = ((tau - hit) / ROLL_MS).coerceIn(0f, 1f)
            if (p in 0.001f..0.999f) {
                val dir = if (i % 2 == 0) 1f else -1f
                val e = 1f - (1f - p) * (1f - p) // разгоняется, затем «увязает»
                val reach = 0.55f + 0.4f * ((j + 1f) / 2f)
                val d = e * (top + run * reach)               // по площадке, затем по откосу
                val x = cx + dir * d
                val yy = apexY + max(0f, d - top) * SLOPE - grainR
                drawCircle(speck.copy(alpha = speck.alpha * (1f - p * p) * 1.6f), grainR, Offset(x, yy))
            }
        }
    }

    // --- После насыпания: изредка скатываются песчинки с вершины -------------------------------
    val idle = t - SAND_FILL_MS - 500f
    if (idle > 0f && height > 2.dp.toPx()) {
        val n = (idle / IDLE_PERIOD).toInt()
        val phase = idle - n * IDLE_PERIOD
        for (k in 0 until 3) {
            val p = ((phase - k * 140f) / (ROLL_MS * 1.2f)).coerceIn(0f, 1f)
            if (p <= 0.001f || p >= 0.999f) continue
            val j = jitter[(n * 3 + k) % jitter.size]
            val dir = if (j >= 0f) 1f else -1f
            val e = 1f - (1f - p) * (1f - p)
            val reach = 0.5f + 0.45f * kotlin.math.abs(j)
            drawCircle(
                speck.copy(alpha = speck.alpha * (1f - p * p) * 1.6f),
                grainR,
                Offset(cx + dir * e * (top + run * reach), apexY + max(0f, e * (top + run * reach) - top) * SLOPE - grainR),
            )
        }
    }
}

/**
 * Шапка режима «Сыпучий продукт»: вместо пирамиды из кружков песок сыплется струёй и собирается
 * в бурт-пирамиду. Тап — насыпать заново.
 */
@Composable
fun SandPyramidHeader(modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val color = if (dark) Color.White else MaterialTheme.colorScheme.primary
    val speck = if (dark) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.38f)
    val preview = LocalInspectionMode.current

    var replay by remember { mutableIntStateOf(0) }
    var t by remember { mutableFloatStateOf(if (preview) SAND_FILL_MS else 0f) }
    LaunchedEffect(replay) {
        if (preview) return@LaunchedEffect
        val start = withFrameMillis { it }
        var landed = false
        while (true) {
            withFrameMillis { now -> t = (now - start).toFloat() }
            if (!landed && t >= SAND_FILL_MS) {
                landed = true
                if (replay > 0) haptics.tick()
            }
        }
    }

    Canvas(
        modifier
            .size(232.dp, 72.dp)
            .semantics { contentDescription = "Бурт сыпучего продукта" }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                haptics.confirm()
                replay++
            }
    ) {
        drawSandPile(t, color, speck)
    }
}
