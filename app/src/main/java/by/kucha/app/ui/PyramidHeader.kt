package by.kucha.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private const val BOTTOM = 8
private const val TOP = 7
private const val ROW_STEP = 1.0f // расстояние между ярусами (как на иконке)

/**
 * Эскиз бурта: пирамида из белых кружков в 2 яруса (8 снизу, 7 сверху).
 * При появлении кружки «падают» с пружинкой, затем по ним бежит лёгкая волна.
 * Тап по пирамиде — повторить анимацию.
 */
@Composable
fun PyramidHeader(modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // В тёмной теме — белые кружки, в светлой (где белое не видно) — основной цвет темы
    val color = if (dark) Color.White else MaterialTheme.colorScheme.primary

    var replay by remember { mutableIntStateOf(0) }
    val preview = LocalInspectionMode.current
    val drops = remember { List(BOTTOM + TOP) { Animatable(if (preview) 1f else 0f) } }

    LaunchedEffect(replay) {
        if (preview) return@LaunchedEffect
        drops.forEachIndexed { i, a ->
            launch {
                a.snapTo(0f)
                delay(i * 55L)
                a.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 260f))
            }
        }
        // лёгкий «стук» при приземлении верхнего ряда
        delay(BOTTOM * 55L + 180)
        if (replay > 0) haptics.tick()
    }

    val phase = if (preview) 0f else {
        val wave = rememberInfiniteTransition(label = "wave")
        val p by wave.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        )
        p
    }

    val d = 22.dp
    val gap = 8.dp
    val width = d * BOTTOM + gap * (BOTTOM - 1)
    val height = d + (d + gap) * ROW_STEP

    Canvas(
        modifier
            .size(width, height)
            .semantics { contentDescription = "Бурт" }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                haptics.confirm()
                replay++
            }
    ) {
        val dPx = d.toPx()
        val step = dPx + gap.toPx()
        val r = dPx / 2
        val bottomY = size.height - r
        val topY = bottomY - step * ROW_STEP
        val fall = 72.dp.toPx()

        for (k in 0 until BOTTOM + TOP) {
            val isTop = k >= BOTTOM
            val i = if (isTop) k - BOTTOM else k
            val cx = r + i * step + if (isTop) step / 2 else 0f
            val cy = if (isTop) topY else bottomY
            val p = drops[k].value
            val scale = 1f + 0.07f * sin(phase - k * 0.45f)
            drawCircle(
                color = color.copy(alpha = p.coerceIn(0f, 1f)),
                radius = r * scale,
                center = Offset(cx, cy - (1f - p) * fall),
            )
        }
    }
}
