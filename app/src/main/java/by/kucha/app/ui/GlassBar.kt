package by.kucha.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import by.kucha.app.ui.theme.Kc
import kotlinx.coroutines.launch
import kotlin.math.ceil

// -------------------------------------------------------------------------------------------------
// Матовое стекло: размытая копия содержимого под панелью (только GPU, без снимков экрана)
// -------------------------------------------------------------------------------------------------

/** Запись содержимого страницы, поверх которой «плавает» стеклянная панель. */
@Stable
class GlassBackdropState internal constructor(internal val source: GraphicsLayer, internal val blurred: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var ready by mutableStateOf(false)
}

@Composable
fun rememberGlassBackdropState(): GlassBackdropState {
    val source = rememberGraphicsLayer()
    val blurred = rememberGraphicsLayer()
    return remember(source, blurred) { GlassBackdropState(source, blurred) }
}

/** Ставится на содержимое страницы (без самой панели): записывает его для размытия. */
fun Modifier.glassBackdropSource(state: GlassBackdropState): Modifier =
    onGloballyPositioned { state.origin = it.positionInRoot() }
        .drawWithContent {
            state.source.record { this@drawWithContent.drawContent() }
            drawLayer(state.source)
            state.ready = true
        }

/** Размытая копия страницы под панелью + молочная подложка. Иконки и подписи рисуются поверх, чёткими. */
@Composable
private fun Modifier.frostedGlass(state: GlassBackdropState?, tint: Color): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val radius = with(LocalDensity.current) { 22.dp.toPx() }
    val blur = remember(radius) { BlurEffect(radius, radius, TileMode.Clamp) }
    return onGloballyPositioned { origin = it.positionInRoot() }
        .drawWithContent {
            clipRect {
                if (state != null && state.ready && state.source.size.width > 0 && state.source.size.height > 0) {
                    // Размываем только область размером с панель (+ запас под радиус размытия)
                    val pad = ceil(radius * 2f).toInt()
                    val w = size.width.toInt().coerceAtLeast(1) + 2 * pad
                    val h = size.height.toInt().coerceAtLeast(1) + 2 * pad
                    state.blurred.renderEffect = blur
                    state.blurred.clip = true
                    state.blurred.record(size = IntSize(w, h)) {
                        translate(state.origin.x - origin.x + pad, state.origin.y - origin.y + pad) { drawLayer(state.source) }
                    }
                    translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(state.blurred) }
                    drawRect(tint)
                } else {
                    // Первый кадр: не показывать резкий текст под панелью
                    drawRect(tint.copy(alpha = 0.96f))
                }
            }
            drawContent()
        }
}

// -------------------------------------------------------------------------------------------------
// Плавающая панель-пилюля
// -------------------------------------------------------------------------------------------------

class GlassAction(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Плавающая панель-пилюля из «матового жидкого стекла» с контурной обводкой.
 * Выделение — капсула с обводкой — «перетекает» к выбранной кнопке: передний край
 * обгоняет задний, капсула вытягивается и догоняет себя, как капля жидкости.
 *
 * @param selected индекс подсвеченной кнопки.
 */
@Composable
fun GlassPillBar(
    actions: List<GlassAction>,
    selected: Int,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdropState? = null,
    /** Меняется при нажатии на уже выбранную кнопку — капсула «пружинит» на месте. */
    pulseKey: Int = 0,
) {
    val scheme = MaterialTheme.colorScheme
    val light = Kc.light
    val count = actions.size.coerceAtLeast(1)
    val gap = 6.dp
    val shape = RoundedCornerShape(24.dp)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .requiredHeight(64.dp)
            // Тень вокруг всей пилюли, а не полоской снизу
            .shadow(12.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.28f), spotColor = Color.Transparent)
            .clip(shape)
            .frostedGlass(
                state = backdrop,
                tint = if (light) scheme.surfaceContainerLowest.copy(alpha = 0.72f) else scheme.surfaceContainerHigh.copy(alpha = 0.78f),
            )
            .border(1.dp, if (light) scheme.outline.copy(alpha = 0.45f) else scheme.outlineVariant.copy(alpha = 0.5f), shape),
    ) {
        val cell = ((maxWidth - gap * 2) / count).coerceAtLeast(0.dp)

        // «Жидкое» перетекание: края капсулы едут с разной жёсткостью пружины
        val start = remember { Animatable(selected.toFloat()) }
        val end = remember { Animatable(selected + 1f) }
        val pulse = remember { Animatable(1f) }
        var previous by remember { mutableStateOf(selected) }
        LaunchedEffect(selected) {
            if (selected == previous) return@LaunchedEffect
            val forward = selected > previous
            previous = selected
            val fast = spring<Float>(dampingRatio = 0.72f, stiffness = 520f)
            val slow = spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)
            launchAll(
                { start.animateTo(selected.toFloat(), if (forward) slow else fast) },
                { end.animateTo(selected + 1f, if (forward) fast else slow) },
                {
                    pulse.animateTo(1f, keyframes {
                        durationMillis = 460
                        1f at 0
                        1.06f at 160
                        1f at 460
                    })
                },
            )
        }

        LaunchedEffect(pulseKey) {
            if (pulseKey == 0) return@LaunchedEffect
            pulse.animateTo(1f, keyframes {
                durationMillis = 420
                1f at 0
                1.08f at 140
                1f at 420
            })
        }

        if (cell > 0.dp) {
            val inset = 3.dp
            val x = gap + cell * start.value + inset
            val w = (cell * (end.value - start.value) - inset * 2).coerceAtLeast(24.dp)
            Box(
                Modifier
                    .offset(x = x, y = 8.dp)
                    .width(w)
                    .height(48.dp)
                    .graphicsLayer { scaleY = 1f / pulse.value; scaleX = pulse.value }
                    .clip(RoundedCornerShape(18.dp))
                    .background(scheme.primaryContainer.copy(alpha = if (light) 0.9f else 0.68f))
                    .border(1.5.dp, scheme.onPrimaryContainer.copy(alpha = if (light) 0.45f else 0.55f), RoundedCornerShape(18.dp)),
            )
        }

        Row(Modifier.fillMaxSize().padding(gap), verticalAlignment = Alignment.CenterVertically) {
            actions.forEachIndexed { i, a ->
                val isSel = i == selected
                val fg by animateColorAsState(
                    when {
                        !a.enabled -> scheme.onSurfaceVariant.copy(alpha = 0.38f)
                        isSel -> scheme.onPrimaryContainer
                        else -> scheme.onSurfaceVariant
                    },
                    label = "fg",
                )
                val scale by animateFloatAsState(if (isSel) 1.03f else 0.98f, tween(240), label = "scale")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            enabled = a.enabled,
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = a.onClick,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(a.icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            a.label,
                            color = fg,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Запустить несколько анимаций параллельно и дождаться всех. */
private suspend fun launchAll(vararg blocks: suspend () -> Unit) {
    kotlinx.coroutines.coroutineScope { blocks.forEach { b -> launch { b() } } }
}
