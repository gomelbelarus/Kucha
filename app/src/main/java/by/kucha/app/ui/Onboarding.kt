package by.kucha.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.text.withStyle
import by.kucha.app.R
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.Add
import by.kucha.app.ui.theme.Kc
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Показываем знакомство с функциями один раз — при первом запуске. */
object Onboarding {
    private const val PREFS = "kucha_onboarding"
    private const val KEY_DONE = "done_v3" // v3: обзор обновлён в 2.15 (настройки) — покажем один раз и после обновления

    fun shouldShow(context: Context): Boolean =
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
    }
}

private class Slide(
    val title: String,
    val text: String,
    val demo: @Composable (active: Boolean) -> Unit,
)

private val slides = listOf(
    Slide(
        "Расчёт за секунды",
        "Введите длину и ширину нижнего ряда — верхний ряд и масса бурта посчитаются сами. Масса контейнера: 0,5 т или 1 т.",
    ) { CalcDemo(it) },
    Slide(
        "Панель «Очистить» и «Новый бурт»",
        "Плавающая панель из матового стекла всегда под рукой. Подсветка перетекает к нажатой кнопке: «Новый бурт» добавляет расчёт, «Очистить» удаляет все бурты после подтверждения.",
    ) { BarDemo(it) },
    Slide(
        "Свайп — удалить",
        "Смахните карточку бурта в сторону, чтобы удалить её. Передумали — нажмите «Отменить» в уведомлении внизу.",
    ) { SwipeDemo(it) },
    Slide(
        "Долгое нажатие — переименовать",
        "Нажмите и удерживайте карточку бурта, выберите «Переименовать?» и введите своё название.",
    ) { RenameDemo(it) },
    Slide(
        "Поделиться расчётом",
        "Кнопка «Поделиться» отправит картинку PNG (1080 × 2340) с расчётом бурта — размеры, контейнеры и массу — в мессенджер, почту или заметки.",
    ) { ShareDemo(it) },
    Slide(
        "Плитка в шторке",
        "Добавьте плитку «Бурт» в шторку — она покажет общий итог и откроет приложение одним нажатием. Пока приложение открыто, плитка подсвечена.",
    ) { TileDemo(it) },
    Slide(
        "Погода и настройки",
        "Слева в шапке — время суток, температура воздуха и осадки. Шестерёнка открывает настройки: тема (системная, светлая, тёмная, AMOLED) и погодные эффекты — снег, дождь, солнце по погоде в Гомеле.",
    ) { SettingsDemo(it) },
    Slide(
        "Обновления",
        "Приложение само проверяет новые версии. В окне обновления — что изменилось, загрузка со скоростью и временем, установка одной кнопкой.",
    ) { UpdateDemo(it) },
)

/** Знакомство с приложением: живые слайды с кнопкой «Далее». */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val last = pager.currentPage == slides.lastIndex

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Surface(color = Kc.listBackground, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val landscape = maxWidth > maxHeight && maxHeight < 600.dp

            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                SlidePage(slides[page], page, landscape, active = pager.currentPage == page)
            }

            // «Пропустить»
            TextButton(
                onClick = { haptics.tap(); onDone() },
                enabled = !last,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .graphicsLayer { alpha = if (last) 0f else 1f },
            ) { Text("Пропустить") }

            // Точки страниц и «Далее»
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(if (landscape) 0.5f else 1f)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PagerDots(slides.size, pager.currentPage)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (last) { haptics.confirm(); onDone() }
                        else { haptics.tap(); scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(start = 28.dp, end = 22.dp),
                    modifier = Modifier.height(56.dp).animateContentSize(),
                ) {
                    AnimatedContent(
                        targetState = last,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.8f)) },
                        label = "next",
                    ) { l ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (l) "Начать" else "Далее", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                if (l) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PagerDots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val w by animateDpAsState(if (i == current) 28.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot")
            Box(
                Modifier
                    .size(width = w, height = 10.dp)
                    .clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun SlidePage(slide: Slide, index: Int, landscape: Boolean, active: Boolean) {
    val text: @Composable (Modifier, TextAlign, Alignment.Horizontal) -> Unit = { m, align, h ->
        Column(m, horizontalAlignment = h) {
            Text(
                "${index + 1} из ${slides.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(slide.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = align)
            Spacer(Modifier.height(8.dp))
            Text(
                slide.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align,
            )
        }
    }
    if (landscape) {
        Row(
            Modifier.fillMaxSize().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            DemoFrame(Modifier.weight(1f).fillMaxHeight(), active) { slide.demo(active) }
            text(Modifier.weight(1f).padding(top = 40.dp, bottom = 80.dp), TextAlign.Start, Alignment.Start)
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DemoFrame(Modifier.weight(1f).fillMaxWidth().widthIn(max = 440.dp), active) { slide.demo(active) }
            Spacer(Modifier.height(24.dp))
            text(Modifier.fillMaxWidth().widthIn(max = 440.dp).padding(horizontal = 8.dp), TextAlign.Center, Alignment.CenterHorizontally)
        }
    }
}

/** Рамка «экрана» демонстрации с медленно вращающейся expressive-фигурой на фоне. */
@Composable
private fun DemoFrame(modifier: Modifier, active: Boolean, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val spin = loopMs(24_000, active) / 24_000f * 360f
    Box(
        modifier
            .clip(RoundedCornerShape(36.dp))
            .background(Kc.detailBackground)
            .then(Kc.cardBorder?.let { Modifier.border(it, RoundedCornerShape(36.dp)) } ?: Modifier),
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-70).dp)
                .size(220.dp)
                .graphicsLayer { rotationZ = spin }
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(scheme.primaryContainer.copy(alpha = 0.35f))
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-50).dp, y = 50.dp)
                .size(150.dp)
                .graphicsLayer { rotationZ = -spin * 1.5f }
                .clip(MaterialShapes.Flower.toShape())
                .background(scheme.tertiaryContainer.copy(alpha = 0.3f))
        )
        content()
    }
}

// ---------------------------------------------------------------------------------------------
// Таймлайн анимаций
// ---------------------------------------------------------------------------------------------

/** Время внутри бесконечного цикла длиной [duration] мс (0, если слайд не на экране). */
@Composable
private fun loopMs(duration: Int, active: Boolean): Float {
    if (!active) return 0f
    val tr = rememberInfiniteTransition(label = "loop")
    val v by tr.animateFloat(
        initialValue = 0f,
        targetValue = duration.toFloat(),
        animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing)),
        label = "t",
    )
    return v
}

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = FastOutSlowInEasing.transform(x)
private fun easeOut(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

/** «Пружинка» с перелётом. */
private fun back(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val y = x - 1f
    return 1f + c3 * y * y * y + c1 * y * y
}

private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f
private fun lerp(a: Offset, b: Offset, f: Float) = Offset(lerp(a.x, b.x, f), lerp(a.y, b.y, f))

/** Нажатие пальца в момент [at]: 0 → 1 → 0. */
private fun press(t: Float, at: Float): Float = when {
    t < at - 120f || t > at + 220f -> 0f
    t < at -> seg(t, at - 120f, at)
    else -> 1f - seg(t, at, at + 220f)
}

/** Расходящееся кольцо после нажатия в момент [at]. */
private fun ripple(t: Float, at: Float, dur: Float = 450f): Float =
    if (t < at || t > at + dur) 0f else seg(t, at, at + dur)

/** Положение элементов внутри демо (для пальца). */
private class DemoTargets {
    var root by mutableStateOf(Offset.Zero)
    val centers = mutableStateMapOf<String, Offset>()
    operator fun get(key: String): Offset = centers[key]?.minus(root) ?: Offset.Zero
}

@Composable
private fun rememberTargets() = remember { DemoTargets() }

private fun Modifier.demoRoot(t: DemoTargets) = onGloballyPositioned { t.root = it.positionInRoot() }

private fun Modifier.target(t: DemoTargets, key: String) = onGloballyPositioned { c ->
    t.centers[key] = c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f)
}

/** «Палец» — полупрозрачный круг касания с кольцом. */
@Composable
private fun Finger(pos: Offset, alpha: Float, pressed: Float = 0f, ring: Float = 0f, hold: Float = 0f) {
    if (alpha <= 0.01f) return
    val scheme = MaterialTheme.colorScheme
    val half = with(LocalDensity.current) { 26.dp.toPx() }
    Box(
        Modifier
            .offset { IntOffset((pos.x - half).roundToInt(), (pos.y - half).roundToInt()) }
            .size(52.dp)
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center,
    ) {
        if (ring > 0f) {
            Box(
                Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        val s = 0.7f + ring * 0.9f
                        scaleX = s; scaleY = s
                        this.alpha = 1f - ring
                    }
                    .border(3.dp, scheme.primary, CircleShape)
            )
        }
        if (hold > 0f) {
            CircularProgressIndicator(
                progress = { hold },
                modifier = Modifier.size(50.dp),
                color = scheme.primary,
                trackColor = Color.Transparent,
                strokeWidth = 4.dp,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .graphicsLayer { val s = 1f - 0.2f * pressed; scaleX = s; scaleY = s }
                .shadow(6.dp, CircleShape)
                .background(scheme.inverseSurface.copy(alpha = 0.55f), CircleShape)
                .border(2.dp, scheme.inverseOnSurface.copy(alpha = 0.85f), CircleShape)
        )
    }
}

/** Карточка бурта как в списке. */
@Composable
private fun DemoCard(
    name: String,
    sub: String,
    tons: String,
    badge: String,
    shapeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny)
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = Kc.card,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (Kc.light) scheme.outline.copy(alpha = 0.45f) else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 22.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(44.dp).clip(shapes[shapeIndex % shapes.size].toShape()).background(scheme.primaryContainer))
                AnimatedContent(badge, label = "badge") {
                    Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                AnimatedContent(name, label = "name") {
                    Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Text(tons, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 1. Расчёт
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalcDemo(active: Boolean) {
    val t = loopMs(5600, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val lengthText = when { t < 750f -> ""; t < 900f -> "2"; else -> "22" }
    val widthText = if (t < 1650f) "" else "7"
    val lengthFocus = t in 600f..1400f
    val widthFocus = t in 1400f..1900f
    val cursorOn = (t / 350f).toInt() % 2 == 0

    val c = 280f * ease(seg(t, 1900f, 2700f))
    val half = t in 3200f..4300f
    val m = 1f - 0.5f * ease(seg(t, 3250f, 3700f)) + 0.5f * ease(seg(t, 4350f, 4800f))
    val tons = (c * m).roundToInt()
    val pop = if (t < 1900f) 0f else back(seg(t, 1900f, 2300f))

    Box(Modifier.fillMaxSize().demoRoot(tg)) {
        Column(
            Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            // Итог
            Surface(
                shape = RoundedCornerShape(percent = 50),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onPrimaryContainer.copy(alpha = 0.45f)),
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    val s = 0.96f + 0.04f * pop
                    scaleX = s; scaleY = s
                },
            ) {
                Column(Modifier.padding(horizontal = 34.dp, vertical = 16.dp)) {
                    Text("Всего в бурте", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$tons", fontSize = 44.sp, fontWeight = FontWeight.SemiBold, lineHeight = 48.sp)
                        Text(" т", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Text("${c.roundToInt()} контейнеров", style = MaterialTheme.typography.bodyMedium)
                }
            }
            // Нижний ряд
            Surface(
                shape = RoundedCornerShape(percent = 50), color = Kc.card,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                    Text("Нижний ряд", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DemoField("Длина, шт", lengthText, lengthFocus && cursorOn, lengthFocus, Modifier.weight(1f).target(tg, "len"))
                        DemoField("Ширина, шт", widthText, widthFocus && cursorOn, widthFocus, Modifier.weight(1f).target(tg, "wid"))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (widthText.isEmpty()) "Верхний ряд посчитается сам" else "Верхний ряд: 21 × 6 = 126 конт. · авто",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            // Масса контейнера
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Масса", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(end = 4.dp))
                DemoChip("0,5 т", half, Modifier.target(tg, "m05"))
                DemoChip("1 т", !half, Modifier.target(tg, "m1"))
            }
        }

        val pos = when {
            t < 1100f -> tg["len"]
            t < 1400f -> lerp(tg["len"], tg["wid"], ease(seg(t, 1100f, 1400f)))
            t < 2800f -> tg["wid"]
            t < 3100f -> lerp(tg["wid"], tg["m05"], ease(seg(t, 2800f, 3100f)))
            t < 3900f -> tg["m05"]
            else -> lerp(tg["m05"], tg["m1"], ease(seg(t, 3900f, 4200f)))
        }
        val alpha = seg(t, 300f, 500f) * (1f - seg(t, 4700f, 5000f)) *
            (if (t in 1800f..2700f) 1f - seg(t, 1800f, 1950f) + seg(t, 2550f, 2700f) else 1f)
        Finger(
            pos, alpha,
            pressed = press(t, 600f) + press(t, 1500f) + press(t, 3200f) + press(t, 4300f),
            ring = ripple(t, 600f) + ripple(t, 1500f) + ripple(t, 3200f) + ripple(t, 4300f),
        )
    }
}

@Composable
private fun DemoField(label: String, value: String, cursor: Boolean, focused: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .height(52.dp)
            .border(if (focused) 2.dp else 1.dp, if (focused) scheme.primary else scheme.outline, RoundedCornerShape(percent = 50))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (focused) scheme.primary else scheme.onSurfaceVariant)
            Text(value + if (cursor) "|" else "", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DemoChip(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surfaceContainerHighest,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        modifier = modifier.animateContentSize(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Свайп для удаления
// ---------------------------------------------------------------------------------------------

@Composable
private fun SwipeDemo(active: Boolean) {
    val t = loopMs(5200, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val cardW = with(density) { (maxWidth - 36.dp).toPx() }
        val rowStep = with(density) { 82.dp.toPx() }
        val swipe = ease(seg(t, 700f, 1450f))
        val restore = back(seg(t, 3150f, 3750f))
        val dx = when {
            t < 3150f -> -cardW * 1.15f * swipe
            else -> -cardW * 1.15f * (1f - restore)
        }
        val collapse = ease(seg(t, 1450f, 1850f)) * (1f - ease(seg(t, 3050f, 3450f)))
        val armed = abs(dx) > cardW * 0.35f
        val snack = back(seg(t, 1800f, 2200f)) * (1f - ease(seg(t, 3050f, 3350f)))
        val countdown = 1f - seg(t, 2200f, 5200f)

        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Бурты", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            // Карточка, которую смахиваем, и «подложка» удаления
            Box(Modifier.fillMaxWidth().target(tg, "card")) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = if (dx < -4f) (1f - collapse) else 0f }
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (armed) scheme.errorContainer else scheme.surfaceContainerHighest)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = if (armed) scheme.onErrorContainer else scheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { val s = if (armed) 1.25f else 0.9f; scaleX = s; scaleY = s },
                    )
                }
                DemoCard(
                    "Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0,
                    Modifier.graphicsLayer { translationX = dx },
                )
            }
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1, Modifier.graphicsLayer { translationY = -rowStep * collapse })
            DemoCard("Бурт №3", "10 × 5 · 86 конт. · 0,5 т", "43 т", "3", 2, Modifier.graphicsLayer { translationY = -rowStep * collapse })
        }

        // Уведомление с отменой
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.inverseSurface,
            contentColor = scheme.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = (1f - snack) * 160f
                    alpha = snack.coerceIn(0f, 1f)
                },
        ) {
            Row(Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(scheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Delete, contentDescription = null, tint = scheme.onErrorContainer, modifier = Modifier.size(16.dp)) }
                Spacer(Modifier.width(10.dp))
                Text("«Бурт №1» удалён", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    "Отменить",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.inversePrimary,
                    modifier = Modifier.target(tg, "undo").padding(horizontal = 10.dp, vertical = 8.dp),
                )
                CircularProgressIndicator(
                    progress = { countdown },
                    modifier = Modifier.size(24.dp),
                    color = scheme.inversePrimary,
                    trackColor = scheme.inverseOnSurface.copy(alpha = 0.16f),
                    strokeWidth = 3.dp,
                    gapSize = 0.dp,
                )
                Spacer(Modifier.width(6.dp))
            }
        }

        val start = tg["card"] + Offset(cardW * 0.25f, 0f)
        val pos = when {
            t < 2400f -> start + Offset(dx * 0.9f, 0f)
            else -> lerp(start + Offset(-cardW * 0.6f, 0f), tg["undo"], ease(seg(t, 2400f, 2900f)))
        }
        val alpha = seg(t, 200f, 450f) * (1f - seg(t, 1350f, 1600f)) + seg(t, 2400f, 2650f) * (1f - seg(t, 3300f, 3600f))
        val pressed = (if (t in 380f..1450f) seg(t, 380f, 550f) else 0f) + press(t, 3000f)
        Finger(pos, alpha, pressed = pressed.coerceIn(0f, 1f), ring = ripple(t, 3000f))
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Долгое нажатие — переименовать
// ---------------------------------------------------------------------------------------------

@Composable
private fun RenameDemo(active: Boolean) {
    val t = loopMs(7000, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current

    val hold = seg(t, 450f, 1300f).let { if (t > 1450f) 0f else it }
    val menuOpen = back(seg(t, 1300f, 1650f)) * (1f - seg(t, 2200f, 2380f))
    val cardScale = 1f - 0.04f * (seg(t, 1100f, 1300f) * (1f - seg(t, 2200f, 2400f)))
    val dialog = back(seg(t, 2300f, 2700f)) * (1f - ease(seg(t, 4800f, 5050f)))
    val typed = "Ангар 2"
    val chars = (seg(t, 3200f, 4200f) * typed.length).toInt()
    val fieldText = when {
        t < 3200f -> "Бурт №1"
        else -> typed.take(chars)
    }
    val selectedAll = t in 2700f..3200f
    val renamed = t > 4900f
    val cursorOn = (t / 350f).toInt() % 2 == 0

    Box(Modifier.fillMaxSize().demoRoot(tg)) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Бурты", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            Box {
                DemoCard(
                    if (renamed) typed else "Бурт №1",
                    "22 × 7 · 280 конт. · 1 т", "280 т",
                    if (renamed) "А" else "1", 0,
                    Modifier.target(tg, "card").graphicsLayer { scaleX = cardScale; scaleY = cardScale },
                )
            }
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1, Modifier.graphicsLayer { alpha = 1f - menuOpen.coerceIn(0f, 1f) * 0.4f })
        }

        // Контекстное меню — поверх списка, под карточкой (не сдвигает остальные карточки)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surfaceContainer,
            shadowElevation = 8.dp,
            modifier = Modifier
                .offset { IntOffset(with(density) { 90.dp.roundToPx() }, (tg["card"].y + with(density) { 22.dp.toPx() }).roundToInt()) }
                .width(210.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    val s = 0.6f + 0.4f * menuOpen
                    scaleX = s; scaleY = s
                    alpha = menuOpen.coerceIn(0f, 1f)
                },
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                MenuRow(Icons.Filled.Edit, "Переименовать?", Modifier.target(tg, "rename"), bold = true, iconTilt = (1f - menuOpen.coerceIn(0f, 1f)) * -40f)
                MenuRow(Icons.Filled.Delete, "Удалить", Modifier)
            }
        }

        // Затемнение и диалог
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dialog.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.32f))
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 22.dp)
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.85f + 0.15f * dialog
                    scaleX = s; scaleY = s
                    alpha = dialog.coerceIn(0f, 1f)
                },
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = scheme.secondary)
                Spacer(Modifier.height(10.dp))
                Text("Название бурта", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .border(2.dp, scheme.primary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        fieldText + if (!selectedAll && cursorOn) "|" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = if (selectedAll) Modifier.background(scheme.primary.copy(alpha = 0.3f)) else Modifier,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Отмена", style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(10.dp))
                    Text(
                        "Сохранить",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.target(tg, "save").padding(10.dp),
                    )
                }
            }
        }

        val pos = when {
            t < 1600f -> tg["card"]
            t < 2400f -> lerp(tg["card"], tg["rename"], ease(seg(t, 1600f, 2000f)))
            t < 4300f -> tg["save"]
            else -> tg["save"]
        }
        val alpha = seg(t, 200f, 450f) * (1f - seg(t, 2300f, 2500f)) + seg(t, 4250f, 4500f) * (1f - seg(t, 5000f, 5300f))
        val pressed = (if (t in 450f..1500f) 1f - seg(t, 1350f, 1500f) else 0f) + press(t, 2100f) + press(t, 4700f)
        Finger(pos, alpha, pressed = pressed.coerceIn(0f, 1f), ring = ripple(t, 2100f) + ripple(t, 4700f), hold = hold)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, modifier: Modifier, bold: Boolean = false, iconTilt: Float = 0f) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = iconTilt })
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal)
    }
}

// ---------------------------------------------------------------------------------------------
// 4. Поделиться
// ---------------------------------------------------------------------------------------------

@Composable
private fun ShareDemo(active: Boolean) {
    val t = loopMs(6400, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val sheet = easeOut(seg(t, 800f, 1250f)) * (1f - ease(seg(t, 2100f, 2450f)))
    val sent = back(seg(t, 2400f, 2850f)) * (1f - seg(t, 5600f, 5950f))
    val shareTap = press(t, 700f)

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val sheetH = with(LocalDensity.current) { maxHeight.toPx() }
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Бурт №1", style = MaterialTheme.typography.titleLarge)
                    Text("Бурт в 2 яруса", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.Edit, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp).size(22.dp))
                Box(
                    Modifier
                        .target(tg, "share")
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.25f * shareTap + 0.12f * sheet)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(22.dp))
                }
                Icon(Icons.Filled.Delete, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp).size(22.dp))
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(percent = 50), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onPrimaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 34.dp, vertical = 16.dp)) {
                    Text("Всего в бурте", style = MaterialTheme.typography.bodyMedium)
                    Text("280 т", fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 44.sp)
                    Text("280 контейнеров", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Системное окно «Поделиться»
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = sheet }
                .background(Color.Black.copy(alpha = 0.3f))
        )
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = (1f - sheet) * sheetH },
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 32.dp, height = 4.dp).clip(CircleShape).background(scheme.outline))
                Spacer(Modifier.height(10.dp))
                Text("Бурт №1", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = scheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        MiniShareImage(Modifier.width(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Бурт_1.png", style = MaterialTheme.typography.labelLarge)
                            Text("Картинка PNG · 1080 × 2340", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ShareApp(Icons.AutoMirrored.Filled.Send, "Мессенджер", scheme.primary, scheme.onPrimary, Modifier.target(tg, "app"), pressed = press(t, 2000f))
                    ShareApp(Icons.Filled.Email, "Почта", scheme.tertiary, scheme.onTertiary)
                    ShareApp(Icons.Filled.Edit, "Заметки", scheme.secondary, scheme.onSecondary)
                    ShareApp(Icons.Filled.Person, "Контакт", scheme.error, scheme.onError)
                }
            }
        }

        // Отправленное сообщение
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 6.dp),
            color = scheme.primary,
            contentColor = scheme.onPrimary,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp)
                .widthIn(max = 160.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.9f, 1f)
                    val s = 0.5f + 0.5f * sent
                    scaleX = s; scaleY = s
                    alpha = sent.coerceIn(0f, 1f)
                },
        ) {
            Column(Modifier.padding(8.dp)) {
                // Отправленная картинка с расчётом
                MiniShareImage(Modifier.width(100.dp).align(Alignment.CenterHorizontally))
                Row(Modifier.align(Alignment.End).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Отправлено", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.Done, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }

        val startPos = tg["share"] + Offset(0f, 220f)
        val pos = when {
            t < 600f -> lerp(startPos, tg["share"], ease(seg(t, 150f, 600f)))
            t < 1500f -> tg["share"]
            else -> lerp(tg["share"], tg["app"], ease(seg(t, 1500f, 1900f)))
        }
        val alpha = seg(t, 100f, 350f) * (1f - seg(t, 2200f, 2450f))
        Finger(pos, alpha, pressed = press(t, 700f) + press(t, 2000f), ring = ripple(t, 700f) + ripple(t, 2000f))
    }
}

@Composable
private fun ShareApp(icon: ImageVector, label: String, bg: Color, fg: Color, modifier: Modifier = Modifier, pressed: Float = 0f) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier
                .size(48.dp)
                .graphicsLayer { val s = 1f - 0.12f * pressed; scaleX = s; scaleY = s }
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}


// ---------------------------------------------------------------------------------------------
// 2. Плавающая панель «Очистить» / «Новый бурт»
// ---------------------------------------------------------------------------------------------

@Composable
private fun BarDemo(active: Boolean) {
    val t = loopMs(7600, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme
    val glass = rememberGlassBackdropState()

    val dialog = back(seg(t, 1250f, 1600f)) * (1f - ease(seg(t, 2900f, 3150f)))
    val selected = if (t in 1000f..3150f) 0 else 1
    val added = back(seg(t, 4300f, 4800f))
    val pulseKey = if (t >= 4150f) 1 else 0

    Box(Modifier.fillMaxSize().demoRoot(tg)) {
        Column(
            Modifier.fillMaxSize().glassBackdropSource(glass).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Бурты", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            if (added > 0.01f) DemoCard(
                "Бурт №3", "22 × 7 · 280 конт. · 1 т", "280 т", "3", 2,
                Modifier.graphicsLayer {
                    val sc = 0.8f + 0.2f * added
                    scaleX = sc; scaleY = sc; alpha = added.coerceIn(0f, 1f)
                },
            )
            DemoCard("Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0)
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1)
            DemoCard("Бурт №4", "10 × 5 · 86 конт. · 0,5 т", "43 т", "4", 0)
        }

        // Сама панель — настоящий компонент приложения
        Box(Modifier.align(Alignment.BottomCenter).padding(14.dp)) {
            GlassPillBar(
                actions = listOf(
                    GlassAction(Icons.Filled.Delete, "Очистить") {},
                    GlassAction(Icons.Filled.Add, "Новый бурт") {},
                ),
                selected = selected,
                backdrop = glass,
                pulseKey = pulseKey,
            )
            Row(Modifier.fillMaxWidth().height(64.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().target(tg, "clear"))
                Box(Modifier.weight(1f).fillMaxHeight().target(tg, "add"))
            }
        }

        // Вопрос «Очистить всё?»
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = dialog.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.32f)))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 26.dp)
                .widthIn(max = 320.dp)
                .graphicsLayer {
                    val sc = 0.85f + 0.15f * dialog
                    scaleX = sc; scaleY = sc; alpha = dialog.coerceIn(0f, 1f)
                },
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = scheme.secondary)
                Spacer(Modifier.height(10.dp))
                Text("Очистить всё?", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Будут удалены все бурты (3).", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Отмена", style = MaterialTheme.typography.labelLarge, color = scheme.primary, fontWeight = FontWeight.Bold,
                        modifier = Modifier.target(tg, "cancel").padding(10.dp))
                    Text("Очистить", style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.padding(10.dp))
                }
            }
        }

        val pos = when {
            t < 1000f -> lerp(tg["add"], tg["clear"], ease(seg(t, 300f, 850f)))
            t < 2300f -> lerp(tg["clear"], tg["cancel"], ease(seg(t, 1800f, 2300f)))
            t < 3300f -> tg["cancel"]
            else -> lerp(tg["cancel"], tg["add"], ease(seg(t, 3300f, 3950f)))
        }
        val alpha = seg(t, 100f, 350f) * (1f - seg(t, 4600f, 4900f))
        Finger(
            pos, alpha,
            pressed = press(t, 950f) + press(t, 2700f) + press(t, 4150f),
            ring = ripple(t, 950f) + ripple(t, 2700f) + ripple(t, 4150f),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 6. Плитка в шторке
// ---------------------------------------------------------------------------------------------

@Composable
private fun TileDemo(active: Boolean) {
    val t = loopMs(7000, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val shade = ease(seg(t, 300f, 900f)) * (1f - ease(seg(t, 2300f, 2700f)))
    val appOpen = ease(seg(t, 2400f, 2900f)) * (1f - ease(seg(t, 4800f, 5200f)))
    val shade2 = ease(seg(t, 5300f, 5800f)) * (1f - ease(seg(t, 6600f, 6950f)))
    val lit = t in 2100f..5300f // плитка подсвечена, пока приложение открыто
    val shown = maxOf(shade, shade2)

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        // Рабочий стол
        Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ic_launcher_monochrome), null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(64.dp)) }
            Spacer(Modifier.height(8.dp))
            Text("Бурт", style = MaterialTheme.typography.labelLarge)
        }
        // Приложение открывается из плитки
        Surface(
            color = Kc.listBackground,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val sc = 0.6f + 0.4f * appOpen
                scaleX = sc; scaleY = sc; alpha = appOpen
            },
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Бурт", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Surface(
                    shape = RoundedCornerShape(percent = 50), color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onTertiaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 36.dp, vertical = 18.dp)) {
                        Text("Всего в 2 буртах", style = MaterialTheme.typography.bodyMedium)
                        Text("429 т", fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 44.sp)
                    }
                }
                DemoCard("Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0)
                DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1)
            }
        }
        // Шторка с плитками
        Surface(
            color = scheme.surfaceContainerHighest,
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().graphicsLayer { translationY = -(1f - shown) * h * 0.7f; alpha = if (shown > 0.01f) 1f else 0f },
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ярлыки приложений", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QsTile("Wi-Fi", "Дом", Icons.Filled.Done, on = true, modifier = Modifier.weight(1f))
                    QsTile("Фонарик", "Выкл.", Icons.Filled.Edit, on = false, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QsTile("Бурт", "Всего 429 т", null, on = lit, modifier = Modifier.weight(1f).target(tg, "tile"))
                    QsTile("Не беспокоить", "Выкл.", Icons.Filled.Person, on = false, modifier = Modifier.weight(1f))
                }
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(scheme.outline))
            }
        }

        val pos = tg["tile"]
        val alpha = seg(t, 1100f, 1350f) * (1f - seg(t, 2300f, 2500f))
        Finger(pos, alpha, pressed = press(t, 1900f), ring = ripple(t, 1900f))
    }
}

@Composable
private fun QsTile(label: String, sub: String, icon: ImageVector?, on: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val bg by androidx.compose.animation.animateColorAsState(if (on) scheme.primary else scheme.surfaceContainer, label = "qs")
    val fg by androidx.compose.animation.animateColorAsState(if (on) scheme.onPrimary else scheme.onSurface, label = "qsfg")
    Row(
        modifier.height(60.dp).clip(RoundedCornerShape(30.dp)).background(bg).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        else Icon(painterResource(R.drawable.ic_tile), null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(sub, color = fg.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 7. Обновления
// ---------------------------------------------------------------------------------------------

@Composable
private fun UpdateDemo(active: Boolean) {
    val t = loopMs(9000, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val sheet = easeOut(seg(t, 300f, 800f)) * (1f - ease(seg(t, 8300f, 8700f)))
    val phase = when {
        t < 3600f -> 0 // доступно
        t < 6400f -> 1 // загрузка
        else -> 2 // загружено
    }
    val heading = "ДОСТУПНО ОБНОВЛЕНИЕ"
    val reveal = seg(t, 800f, 2600f) * 1800f
    val progress = ease(seg(t, 3800f, 6200f))

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Бурты", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
            DemoCard("Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0)
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = sheet }.background(Color.Black.copy(alpha = 0.32f)))
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = scheme.surfaceContainerLow,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = (1f - sheet) * h },
        ) {
            Column(
                Modifier.padding(horizontal = 18.dp, vertical = 12.dp).animateContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(width = 32.dp, height = 4.dp).clip(CircleShape).background(scheme.outline))
                when (phase) {
                    0 -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainerHighest) {
                            Icon(painterResource(R.drawable.ic_launcher_monochrome), null, tint = scheme.onSurface, modifier = Modifier.size(44.dp))
                        }
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                heading.forEachIndexed { i, ch ->
                                    val start = i.toFloat() / (heading.length - 1) * 1400f
                                    val a = ((reveal - start) / 400f).coerceIn(0f, 1f)
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = scheme.onSurface.copy(alpha = a))) { append(ch) }
                                }
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Surface(shape = RoundedCornerShape(22.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("УСТАНОВЛЕНО", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    Text("2.15", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("НОВОЕ", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                                    Text("2.16", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        Text("ИЗМЕНЕНИЯ В НОВОЙ ВЕРСИИ:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Text("- Исправление ошибок", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                        Surface(
                            shape = CircleShape, color = scheme.primary, contentColor = scheme.onPrimary,
                            modifier = Modifier.fillMaxWidth().height(48.dp).target(tg, "update"),
                        ) { Box(contentAlignment = Alignment.Center) { Text("Обновить", style = MaterialTheme.typography.titleSmall) } }
                    }
                    1 -> {
                        Text("ЗАГРУЗКА ОБНОВЛЕНИЯ…", style = MaterialTheme.typography.titleLarge)
                        Text("Бурт 2.16", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(22.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text("${"%.1f".format(2.7f * progress)} МБ из 2,7 МБ", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text("${(progress * 100).toInt()} %", style = MaterialTheme.typography.titleLarge, color = scheme.primary)
                                }
                                androidx.compose.material3.LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                                Text("1,2 МБ/с · Осталось ${(3 - (progress * 3).toInt()).coerceAtLeast(1)} с", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("Отмена", color = scheme.primary, style = MaterialTheme.typography.titleSmall) }
                        }
                    }
                    else -> {
                        Text("ОБНОВЛЕНИЕ ЗАГРУЖЕНО", style = MaterialTheme.typography.titleLarge)
                        Text("Бурт 2.16", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        Surface(
                            shape = CircleShape, color = scheme.primary, contentColor = scheme.onPrimary,
                            modifier = Modifier.fillMaxWidth().height(48.dp).target(tg, "install"),
                        ) { Box(contentAlignment = Alignment.Center) { Text("Установить", style = MaterialTheme.typography.titleSmall) } }
                    }
                }
            }
        }
        val pos = if (t < 5000f) tg["update"] else tg["install"]
        val alpha = seg(t, 2600f, 2850f) * (1f - seg(t, 3600f, 3800f)) + seg(t, 6900f, 7150f) * (1f - seg(t, 7900f, 8100f))
        Finger(pos, alpha, pressed = press(t, 3400f) + press(t, 7600f), ring = ripple(t, 3400f) + ripple(t, 7600f))
    }
}


// ---------------------------------------------------------------------------------------------
// 8. Настройки: тема и погодные эффекты
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsDemo(active: Boolean) {
    val t = loopMs(9400, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val sheet = easeOut(seg(t, 1000f, 1500f)) * (1f - ease(seg(t, 5400f, 5900f)))
    val weatherPage = t >= 2650f && t < 5900f
    val enabled = t >= 3700f
    val snowing = t in 3700f..8200f
    val gear = back(seg(t, 900f, 1400f)) * 180f

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Шапка как в приложении: время суток, температура и осадки слева
                Row(Modifier.weight(1f).padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(R.drawable.ic_tod_evening), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                    Column {
                        Text("ВЕЧЕР", fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.Light, color = scheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (enabled) Icon(painterResource(R.drawable.ic_precip_snow), null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Text(if (enabled) "-3° · снег 0,3 мм" else "-3° · без осадков", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(shape = CircleShape, color = scheme.secondaryContainer, modifier = Modifier.size(40.dp).target(tg, "gear")) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Settings, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = gear })
                    }
                }
            }
            DemoCard("Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0)
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1)
            DemoCard("Бурт №3", "10 × 5 · 86 конт. · 0,5 т", "43 т", "3", 2)
        }
        // Настоящий слой погодных эффектов приложения — здесь «снег»
        by.kucha.app.weather.WeatherEffectsLayer(
            Modifier.fillMaxSize(),
            forced = if (snowing) by.kucha.app.weather.WeatherKind.SNOW else by.kucha.app.weather.WeatherKind.UNKNOWN,
        )

        Box(Modifier.fillMaxSize().graphicsLayer { alpha = sheet.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.32f)))
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = scheme.surfaceContainerLow,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = (1f - sheet) * h },
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 32.dp, height = 4.dp).clip(CircleShape).background(scheme.outline))
                AnimatedContent(weatherPage, label = "page") { wp ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!wp) {
                            Text("НАСТРОЙКИ", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 10.dp))
                            Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainerHigh) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                                    DemoSettingsRow("Тема приложения", "Системная")
                                    HorizontalDivider(color = scheme.outlineVariant)
                                    DemoSettingsRow("Погодные эффекты", if (enabled) "Включено · Снег · -3°" else "Выключено", Modifier.target(tg, "weatherRow"))
                                    HorizontalDivider(color = scheme.outlineVariant)
                                    DemoSettingsRow("Проверить обновления", "Версия 2.15")
                                }
                            }
                        } else {
                            Text("ПОГОДНЫЕ ЭФФЕКТЫ", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 10.dp))
                            DemoChoice("Включены", "Живая атмосфера по погоде в городе.", enabled, Modifier.target(tg, "on"))
                            DemoChoice("Выключены", "Спокойный интерфейс без погодных эффектов.", !enabled)
                        }
                    }
                }
            }
        }

        val pos = when {
            t < 1600f -> tg["gear"]
            t < 2700f -> lerp(tg["gear"], tg["weatherRow"], ease(seg(t, 1700f, 2250f)))
            else -> lerp(tg["weatherRow"], tg["on"], ease(seg(t, 2900f, 3400f)))
        }
        val alpha = seg(t, 200f, 450f) * (1f - seg(t, 4100f, 4400f))
        Finger(
            pos, alpha,
            pressed = press(t, 900f) + press(t, 2500f) + press(t, 3650f),
            ring = ripple(t, 900f) + ripple(t, 2500f) + ripple(t, 3650f),
        )
    }
}

@Composable
private fun DemoSettingsRow(title: String, sub: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            AnimatedContent(sub, label = "sub") { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoChoice(title: String, sub: String, selected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val border by androidx.compose.animation.animateColorAsState(if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.18f), label = "b")
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(if (selected) 3.dp else 1.dp, border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(22.dp).background(if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Icons.Filled.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(14.dp)) }
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}


/** Миниатюра картинки «Поделиться» (1080 × 2340): заголовок, пирамида, пилюля итога, пилюли строк. */
@Composable
private fun MiniShareImage(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = !Kc.light
    androidx.compose.foundation.Canvas(modifier.aspectRatio(1080f / 2340f).clip(RoundedCornerShape(6.dp))) {
        val w = size.width
        val u = w / 1080f
        drawRect(if (dark) scheme.surfaceContainer else scheme.surfaceContainerHigh)
        drawRoundRect(scheme.onSurface.copy(alpha = 0.8f), Offset(72 * u, 250 * u), androidx.compose.ui.geometry.Size(520 * u, 70 * u), androidx.compose.ui.geometry.CornerRadius(20 * u))
        drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.5f), Offset(72 * u, 350 * u), androidx.compose.ui.geometry.Size(700 * u, 34 * u), androidx.compose.ui.geometry.CornerRadius(17 * u))
        for (i in 0 until 8) drawCircle(scheme.onSurface, 30 * u, Offset(w / 2 - 86 * u * 3.5f + i * 86 * u, 600 * u))
        for (i in 0 until 7) drawCircle(scheme.onSurface, 28 * u, Offset(w / 2 - 86 * u * 3f + i * 86 * u, 533 * u))
        val heroColor = if (dark) scheme.primaryContainer else scheme.primary
        drawRoundRect(heroColor, Offset(60 * u, 720 * u), androidx.compose.ui.geometry.Size(960 * u, 460 * u), androidx.compose.ui.geometry.CornerRadius(230 * u))
        val heroFg = if (dark) scheme.onPrimaryContainer else scheme.onPrimary
        drawRoundRect(heroFg, Offset(210 * u, 900 * u), androidx.compose.ui.geometry.Size(380 * u, 150 * u), androidx.compose.ui.geometry.CornerRadius(30 * u))
        repeat(3) { i ->
            val top = (1250 + i * 236) * u
            drawRoundRect(if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest, Offset(60 * u, top), androidx.compose.ui.geometry.Size(960 * u, 200 * u), androidx.compose.ui.geometry.CornerRadius(100 * u))
            drawRoundRect(scheme.outlineVariant, Offset(60 * u, top), androidx.compose.ui.geometry.Size(960 * u, 200 * u), androidx.compose.ui.geometry.CornerRadius(100 * u), style = androidx.compose.ui.graphics.drawscope.Stroke(3 * u))
            drawCircle(scheme.secondaryContainer, 52 * u, Offset(170 * u, top + 100 * u))
            drawRoundRect(scheme.primary, Offset(780 * u, top + 70 * u), androidx.compose.ui.geometry.Size(150 * u, 60 * u), androidx.compose.ui.geometry.CornerRadius(30 * u))
        }
    }
}
