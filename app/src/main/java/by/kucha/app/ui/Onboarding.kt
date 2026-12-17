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
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
    private const val KEY_DONE = "done_v6" // v6: 2.28 — режим «Сыпучий продукт»; покажем обзор ещё раз

    fun shouldShow(context: Context): Boolean =
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
    }
}

/** Сцена внутри экрана: короткая живая демонстрация одной функции. */
private class Scene(
    val label: String,
    val icon: ImageVector,
    val durationMs: Int,
    val demo: @Composable (active: Boolean) -> Unit,
)

private class Slide(
    val title: String,
    val text: String,
    val scenes: List<Scene>,
)

private val slides = listOf(
    Slide(
        "Обзор функций",
        "Введите длину и ширину нижнего ряда — верхний ряд и масса посчитаются сами. Смахните карточку, чтобы удалить бурт, а долгим нажатием дайте ему своё имя. Кнопка с буртом под настройками — режим «Сыпучий продукт».",
        listOf(
            Scene("Расчёт за секунды", Icons.Filled.Create, 5600) { CalcDemo(it) },
            Scene("Сыпучий продукт", Icons.Filled.Build, 8600) { BulkDemo(it) },
            Scene("Свайп — удалить", Icons.Filled.Delete, 5200) { SwipeDemo(it) },
            Scene("Долгое нажатие — переименовать", Icons.Filled.Edit, 7000) { RenameDemo(it) },
        ),
    ),
    Slide(
        "Кнопка «Поделиться»",
        "Одно нажатие рядом с настройками — и все бурты собираются на белый лист A4: таблица с размерами, контейнерами и массой. Картинка уходит в мессенджер, почту или заметки.",
        listOf(
            Scene("Лист A4 со всеми буртами", Icons.Filled.Share, 9800) { SharePaperDemo(it) },
        ),
    ),
    Slide(
        "Обзор интерфейса",
        "Стеклянная панель «Очистить» и «Новый бурт», погода и время суток в шапке, темы и погодные эффекты в настройках, плитка в шторке и обновления в одно касание.",
        listOf(
            Scene("Стеклянная панель", Icons.Filled.Add, 7600) { BarDemo(it) },
            Scene("Погода и настройки", Icons.Filled.Settings, 9400) { SettingsDemo(it) },
            Scene("Плитка в шторке", Icons.Filled.Notifications, 7000) { TileDemo(it) },
            Scene("Обновления", Icons.Filled.Refresh, 9000) { UpdateDemo(it) },
        ),
    ),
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
                // Перелистывание с глубиной: соседний экран чуть меньше и прозрачнее
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val o = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        alpha = 1f - 0.55f * o
                        val sc = 1f - 0.08f * o
                        scaleX = sc; scaleY = sc
                    }
                ) {
                    SlidePage(slides[page], page, landscape, active = pager.currentPage == page)
                }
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
    // Каскадное появление текста при открытии экрана
    val enter = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            enter.snapTo(0f)
            enter.animateTo(1f, tween(900, easing = LinearEasing))
        }
    }
    val density = LocalDensity.current
    fun Modifier.stagger(start: Float) = graphicsLayer {
        val v = ease(((enter.value - start) / 0.45f).coerceIn(0f, 1f))
        alpha = v
        translationY = (1f - v) * with(density) { 22.dp.toPx() }
    }
    var scene by remember { mutableIntStateOf(0) }

    val text: @Composable (Modifier, TextAlign, Alignment.Horizontal) -> Unit = { m, align, h ->
        Column(m, horizontalAlignment = h) {
            Text(
                "${index + 1} из ${slides.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.stagger(0f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                slide.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = align,
                modifier = Modifier.stagger(0.12f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                slide.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align,
                modifier = Modifier.stagger(0.26f),
            )
        }
    }
    val demo: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            SceneBar(slide.scenes, scene, active, onPick = { scene = it }, onNext = { scene = (scene + 1) % slide.scenes.size })
            Spacer(Modifier.height(10.dp))
            DemoFrame(Modifier.weight(1f).fillMaxWidth(), active) {
                AnimatedContent(
                    targetState = scene,
                    transitionSpec = {
                        val dir = if (targetState > initialState || (initialState == slide.scenes.lastIndex && targetState == 0)) 1 else -1
                        (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 260f)) { w -> dir * w / 2 } +
                            fadeIn(tween(320)) + scaleIn(initialScale = 0.92f))
                            .togetherWith(androidx.compose.animation.slideOutHorizontally(tween(280)) { w -> -dir * w / 3 } + fadeOut(tween(220)) + scaleOut(targetScale = 0.94f))
                    },
                    label = "scene",
                ) { i -> Box(Modifier.fillMaxSize()) { slide.scenes[i].demo(active && i == scene) } }
            }
        }
    }
    if (landscape) {
        Row(
            Modifier.fillMaxSize().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            demo(Modifier.weight(1f).fillMaxHeight())
            text(Modifier.weight(1f).padding(top = 40.dp, bottom = 80.dp), TextAlign.Start, Alignment.Start)
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 52.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            demo(Modifier.weight(1f).fillMaxWidth().widthIn(max = 440.dp))
            Spacer(Modifier.height(20.dp))
            text(Modifier.fillMaxWidth().widthIn(max = 440.dp).padding(horizontal = 8.dp), TextAlign.Center, Alignment.CenterHorizontally)
        }
    }
}

/**
 * Полоски сцен в стиле «историй»: текущая заполняется за время сцены, затем — следующая сцена.
 * Под ними — пилюля с названием и значком текущей сцены. Полоски нажимаются.
 */
@Composable
private fun SceneBar(scenes: List<Scene>, current: Int, active: Boolean, onPick: (Int) -> Unit, onNext: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(current, active) {
        progress.snapTo(0f)
        if (!active) return@LaunchedEffect
        progress.animateTo(1f, tween(scenes[current].durationMs, easing = LinearEasing))
        onNext()
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (scenes.size > 1) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                scenes.forEachIndexed { i, _ ->
                    val fill = when {
                        i < current -> 1f
                        i == current -> progress.value
                        else -> 0f
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) { if (i != current) { haptics.tap(); onPick(i) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(scheme.outlineVariant.copy(alpha = 0.7f))) {
                            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(scheme.primary))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (androidx.compose.animation.slideInVertically { it } + fadeIn() + scaleIn(initialScale = 0.85f))
                    .togetherWith(androidx.compose.animation.slideOutVertically { -it } + fadeOut())
                    .using(androidx.compose.animation.SizeTransform(clip = false))
            },
            label = "sceneChip",
        ) { i ->
            Surface(
                shape = CircleShape,
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, scheme.onSecondaryContainer.copy(alpha = 0.25f)),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(scenes[i].icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(scenes[i].label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Рамка «экрана» демонстрации: скруглённые углы с контуром, две медленно вращающиеся
 * expressive-фигуры и плавающие цветные «облака» на фоне.
 */
@Composable
private fun DemoFrame(modifier: Modifier, active: Boolean, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val loop = loopMs(24_000, active) / 24_000f
    val spin = loop * 360f
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .clip(shape)
            .background(Kc.detailBackground)
            .border(1.dp, if (Kc.light) scheme.outline.copy(alpha = 0.45f) else scheme.outlineVariant, shape),
    ) {
        // Плавающие цветные облака
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val a = loop * 2f * Math.PI.toFloat()
            val blobs = listOf(
                Triple(scheme.primary, Offset(0.25f + 0.12f * kotlin.math.sin(a), 0.3f + 0.08f * kotlin.math.cos(a * 2)), 0.55f),
                Triple(scheme.tertiary, Offset(0.8f + 0.1f * kotlin.math.cos(a), 0.75f + 0.1f * kotlin.math.sin(a)), 0.5f),
                Triple(scheme.secondary, Offset(0.55f + 0.15f * kotlin.math.sin(a * 2 + 1f), 0.55f + 0.12f * kotlin.math.cos(a + 2f)), 0.4f),
            )
            blobs.forEach { (color, pos, r) ->
                val center = Offset(size.width * pos.x, size.height * pos.y)
                val radius = size.minDimension * r
                drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(listOf(color.copy(alpha = 0.10f), Color.Transparent), center, radius),
                    radius, center,
                )
            }
        }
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
        shape = RoundedCornerShape(24.dp),
        color = Kc.card,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (Kc.light) scheme.outline.copy(alpha = 0.45f) else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 18.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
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
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onPrimaryContainer.copy(alpha = 0.45f)),
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    val s = 0.96f + 0.04f * pop
                    scaleX = s; scaleY = s
                },
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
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
                shape = RoundedCornerShape(24.dp), color = Kc.card,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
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

// ---------------------------------------------------------------------------------------------
// 1б. Сыпучий продукт
// ---------------------------------------------------------------------------------------------

@Composable
private fun BulkDemo(active: Boolean) {
    val t = loopMs(8600, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme
    val dark = !Kc.light

    val lText = when { t < 900f -> ""; t < 1050f -> "2"; else -> "22" }
    val wText = if (t < 1750f) "" else "7"
    val hText = when { t < 2450f -> ""; t < 2600f -> "2"; t < 2750f -> "2,"; else -> "2,4" }
    val lFocus = t in 750f..1500f
    val wFocus = t in 1500f..2200f
    val hFocus = t in 2200f..3000f
    val cursorOn = (t / 350f).toInt() % 2 == 0

    // Продукт: гранулированный → в меню выбираем «мелкий»
    val menu = ease(seg(t, 4300f, 4550f)) * (1f - ease(seg(t, 5500f, 5750f)))
    val fine = t >= 5450f
    val volume = 165.2f // 22 × 7 × 2,4 м: откосы круче 30° — площадки нет, бурт с гребнем
    val m = volume * ease(seg(t, 2800f, 3500f)) * (1.2f - 0.15f * ease(seg(t, 5500f, 6100f)))
    val pop = if (t < 2800f) 0f else back(seg(t, 2800f, 3200f))
    val needBase = wText.isEmpty()

    Box(Modifier.fillMaxSize().demoRoot(tg)) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Песок сыплется и собирается в бурт
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(58.dp)) {
                drawSandPile(t, if (dark) Color.White else scheme.primary, if (dark) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.38f))
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onPrimaryContainer.copy(alpha = 0.45f)),
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().graphicsLayer { val s = 0.96f + 0.04f * pop; scaleX = s; scaleY = s },
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text("Всего в бурте", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(by.kucha.app.data.fmtTons(m.toDouble()), fontSize = 36.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
                        Text(" т", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Text(if (t < 2800f) "укажите размеры бурта" else "165,2 м³ × ${if (fine) "1,05" else "1,2"} т/м³", style = MaterialTheme.typography.bodySmall)
                }
            }
            Surface(
                shape = RoundedCornerShape(24.dp), color = Kc.card,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(needBase, label = "hint") { nb ->
                        Text(
                            if (nb) "укажите параметры бурта в метрах" else "Размеры бурта",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DemoField("длина", lText, lFocus && cursorOn, lFocus, Modifier.weight(1f).target(tg, "l"))
                        DemoField("ширина", wText, wFocus && cursorOn, wFocus, Modifier.weight(1f).target(tg, "w"))
                        DemoField("высота", hText, hFocus && cursorOn, hFocus, Modifier.weight(1f).target(tg, "h"))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            // Кнопка с выпадающим меню продукта
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth().height(52.dp).target(tg, "prod"),
            ) {
                Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    SandGlyph(scheme.onSecondaryContainer, Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (fine) "KCL мелкий" else "KCL гранулированный", style = MaterialTheme.typography.titleSmall)
                        Text(if (fine) "ρ = 1,05 т/м³" else "ρ = 1,2 т/м³", style = MaterialTheme.typography.labelSmall)
                    }
                    Icon(Icons.Filled.KeyboardArrowDown, null, modifier = Modifier.graphicsLayer { rotationZ = 180f * menu })
                }
            }
        }

        // Выпадающее меню над кнопкой
        if (menu > 0.01f) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceContainerHigh,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 18.dp, end = 18.dp, bottom = 76.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = menu
                        scaleY = 0.85f + 0.15f * menu
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
            ) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    val items = listOf("KCL гранулированный", "KCL мелкий", "KCL мелкий флотационный", "KCL галургический белый", "введите своё значение ρ")
                    items.forEachIndexed { i, label ->
                        val sel = if (fine) i == 1 else i == 0
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .then(if (i == 1) Modifier.target(tg, "fine") else Modifier)
                                .background(if (i == 1 && t in 5150f..5500f) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                if (sel) Icon(Icons.Filled.Check, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        val pos = when {
            t < 1300f -> tg["l"]
            t < 1500f -> lerp(tg["l"], tg["w"], ease(seg(t, 1300f, 1500f)))
            t < 2000f -> tg["w"]
            t < 2200f -> lerp(tg["w"], tg["h"], ease(seg(t, 2000f, 2200f)))
            t < 3600f -> tg["h"]
            t < 4100f -> lerp(tg["h"], tg["prod"], ease(seg(t, 3600f, 4100f)))
            t < 4700f -> tg["prod"]
            else -> lerp(tg["prod"], tg["fine"], ease(seg(t, 4700f, 5150f)))
        }
        val alpha = seg(t, 400f, 600f) * (1f - seg(t, 5900f, 6200f))
        Finger(
            pos, alpha,
            pressed = press(t, 750f) + press(t, 1550f) + press(t, 2250f) + press(t, 4250f) + press(t, 5350f),
            ring = ripple(t, 750f) + ripple(t, 1550f) + ripple(t, 2250f) + ripple(t, 4250f) + ripple(t, 5350f),
        )
    }
}

@Composable
private fun DemoField(label: String, value: String, cursor: Boolean, focused: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .height(52.dp)
            .border(if (focused) 2.dp else 1.dp, if (focused) scheme.primary else scheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Как в приложении: подпись и число — по центру поля
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (focused) scheme.primary else scheme.onSurfaceVariant, maxLines = 1)
            Text(value + if (cursor) "|" else "", style = MaterialTheme.typography.titleMedium, maxLines = 1)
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
                        .clip(RoundedCornerShape(24.dp))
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

/**
 * «Поделиться»: нажатие в шапке → из кнопки вылетает лист A4 и «печатается» строка за строкой
 * (итоги считаются на глазах) → лист уменьшается в окно «Поделиться» → отправка с искрами.
 */
@Composable
private fun SharePaperDemo(active: Boolean) {
    val t = loopMs(9800, active)
    val tg = rememberTargets()
    val scheme = MaterialTheme.colorScheme

    val tap = 900f
    val fly = easeOut(seg(t, 1000f, 1650f))
    val shrink = ease(seg(t, 4300f, 4950f))
    val paperAlpha = seg(t, 1000f, 1150f) * (1f - seg(t, 4880f, 4960f))
    val sheet = easeOut(seg(t, 4300f, 4850f)) * (1f - ease(seg(t, 5950f, 6350f)))
    val thumb = seg(t, 4880f, 4960f)
    val sent = back(seg(t, 6250f, 6750f)) * (1f - seg(t, 9200f, 9650f))
    val burst = seg(t, 6350f, 7400f)
    val dim = maxOf(fly * (1f - shrink), sheet).coerceIn(0f, 1f)
    // Пульсирующее кольцо вокруг кнопки до нажатия
    val pulse = if (t < tap) ((t % 900f) / 900f) else 0f

    BoxWithConstraints(Modifier.fillMaxSize().demoRoot(tg)) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }
        val hPx = with(LocalDensity.current) { maxHeight.toPx() }
        val paperW = minOf(maxWidth * 0.8f, maxHeight * 0.86f / 1.414f)
        val u = paperW / 300f // «единица» листа

        // Экран списка
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Бурт", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
                Box(contentAlignment = Alignment.Center) {
                    if (pulse > 0f) Box(
                        Modifier.size(40.dp).graphicsLayer { val sc = 1f + pulse * 0.7f; scaleX = sc; scaleY = sc; alpha = (1f - pulse) * 0.8f }
                            .border(2.dp, scheme.primary, CircleShape)
                    )
                    Box(
                        Modifier.target(tg, "share").size(40.dp).clip(CircleShape)
                            .background(if (t in tap..4300f) scheme.primary else scheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Share, null, tint = if (t in tap..4300f) scheme.onPrimary else scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(40.dp).clip(CircleShape).background(scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(28.dp), color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onTertiaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text("Всего в 3 буртах", style = MaterialTheme.typography.bodyMedium)
                    Text("569 т", fontSize = 36.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
                }
            }
            DemoCard("Бурт №1", "22 × 7 · 280 конт. · 1 т", "280 т", "1", 0)
            DemoCard("Бурт №2", "14 × 6 · 149 конт. · 1 т", "149 т", "2", 1)
            DemoCard("Северный", "22 × 7 · 280 конт. · 0,5 т", "140 т", "С", 2)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = dim * 0.45f }.background(Color.Black))

        // Окно «Поделиться»
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().offset { IntOffset(0, ((1f - sheet) * hPx).roundToInt()) },
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 32.dp, height = 4.dp).clip(CircleShape).background(scheme.outline))
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(44.dp).target(tg, "thumb").graphicsLayer { alpha = thumb }) {
                        MiniShareImage(Modifier.fillMaxWidth().border(1.dp, scheme.outlineVariant, RoundedCornerShape(4.dp)))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Бурты.png", style = MaterialTheme.typography.titleSmall)
                        Text("Лист A4 · PNG", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ShareApp(Icons.AutoMirrored.Filled.Send, "Мессенджер", scheme.primary, scheme.onPrimary, Modifier.target(tg, "app"), pressed = press(t, 5750f))
                    ShareApp(Icons.Filled.Email, "Почта", scheme.tertiary, scheme.onTertiary)
                    ShareApp(Icons.Filled.Edit, "Заметки", scheme.secondary, scheme.onSecondary)
                    ShareApp(Icons.Filled.Person, "Контакт", scheme.error, scheme.onError)
                }
            }
        }

        // Лист A4: вылетает из кнопки, «печатается», затем уменьшается в окно «Поделиться»
        if (paperAlpha > 0.01f) {
            val center = Offset(wPx / 2f, hPx / 2f)
            val from = tg["share"] - center
            val to = tg["thumb"] - center
            val shrinkScale = with(LocalDensity.current) { 44.dp.toPx() } / with(LocalDensity.current) { paperW.toPx() }
            PrintedPaper(
                t = t,
                u = u,
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(paperW)
                    .graphicsLayer {
                        val sFly = 0.08f + 0.92f * fly
                        val sc = sFly * (1f - shrink) + shrinkScale * shrink
                        scaleX = sc; scaleY = sc
                        translationX = from.x * (1f - fly) + to.x * shrink
                        translationY = from.y * (1f - fly) + to.y * shrink
                        rotationX = (1f - fly) * 40f
                        rotationZ = (1f - fly) * -12f + shrink * 0f
                        cameraDistance = 14f * density
                        alpha = paperAlpha
                    },
            )
        }

        // Отправлено: пузырь сообщения с миниатюрой листа и искры
        if (sent > 0.01f) {
            Box(Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(260.dp)) {
                    if (burst in 0.001f..0.999f) {
                        val colors = listOf(scheme.primary, scheme.tertiary, scheme.secondary, scheme.error)
                        repeat(18) { i ->
                            val ang = i / 18f * 2f * Math.PI.toFloat() + 0.3f
                            val dist = size.minDimension * (0.18f + 0.32f * easeOut(burst))
                            val c = Offset(size.width / 2 + kotlin.math.cos(ang) * dist, size.height / 2 + kotlin.math.sin(ang) * dist)
                            drawCircle(colors[i % colors.size].copy(alpha = 1f - burst), (if (i % 2 == 0) 5f else 3.5f) * density * (1f - burst * 0.5f), c)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 6.dp),
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    shadowElevation = 8.dp,
                    modifier = Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0.9f, 1f)
                        val sc = 0.5f + 0.5f * sent
                        scaleX = sc; scaleY = sc
                        alpha = sent.coerceIn(0f, 1f)
                    },
                ) {
                    Column(Modifier.padding(8.dp)) {
                        MiniShareImage(Modifier.width(96.dp))
                        Row(Modifier.align(Alignment.End).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Отправлено", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.Done, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Подпись этапа
        val stage = when {
            t < 1000f -> "Нажмите «Поделиться»"
            t < 4300f -> "Лист A4 с таблицей буртов"
            t < 6250f -> "Выберите, куда отправить"
            else -> "Готово!"
        }
        AnimatedContent(
            stage,
            transitionSpec = { (fadeIn(tween(300)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(200)) },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
            label = "stage",
        ) { label ->
            Surface(shape = CircleShape, color = scheme.inverseSurface, contentColor = scheme.inverseOnSurface, shadowElevation = 4.dp) {
                Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }

        val pos = when {
            t < 1000f -> tg["share"]
            t < 5000f -> lerp(tg["share"], tg["app"], ease(seg(t, 4950f, 5450f)))
            else -> lerp(tg["share"], tg["app"], ease(seg(t, 4950f, 5450f)))
        }
        val alpha = seg(t, 200f, 450f) * (1f - seg(t, 1100f, 1300f)) + seg(t, 4950f, 5200f) * (1f - seg(t, 6000f, 6250f))
        Finger(pos, alpha, pressed = press(t, tap) + press(t, 5750f), ring = ripple(t, tap) + ripple(t, 5750f))
    }
}

/** Лист A4 крупно: строки «печатаются» по очереди, итоги считаются на глазах. */
@Composable
private fun PrintedPaper(t: Float, u: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val dens = LocalDensity.current
    fun fs(v: Float) = with(dens) { (u * v).toSp() }
    val ink = Color(0xFF1A1A1A)
    val grey = Color(0xFF6B6B6B)
    val rule = Color(0xFFD0D0D0)
    fun reveal(i: Int) = ease(seg(t, 1550f + i * 170f, 1550f + i * 170f + 380f))
    fun Modifier.line(i: Int) = graphicsLayer {
        val r = reveal(i)
        alpha = r
        translationY = (1f - r) * 10f * dens.density
    }
    val count = ease(seg(t, 2100f, 3100f))
    val sweep = seg(t, 3500f, 4100f)
    val rows = listOf(
        listOf("1", "Бурт №1", "22 × 7", "280", "1 т", "280"),
        listOf("2", "Бурт №2", "14 × 6", "149", "1 т", "149"),
        listOf("3", "Северный", "22 × 7", "280", "0,5 т", "140"),
    )
    Surface(
        color = Color.White,
        contentColor = ink,
        shape = RoundedCornerShape(u * 4f),
        shadowElevation = 16.dp,
        modifier = modifier.aspectRatio(1f / 1.414f),
    ) {
        Column(Modifier.padding(horizontal = u * 20f, vertical = u * 18f)) {
            Row(Modifier.line(0)) {
                Text("БУРТ ${by.kucha.app.BuildConfig.VERSION_NAME}", fontSize = fs(6.5f), color = grey, letterSpacing = fs(0.9f), modifier = Modifier.weight(1f))
                Text("12.12.2026 21:30", fontSize = fs(6.5f), color = grey)
            }
            Box(Modifier.padding(vertical = u * 5f).fillMaxWidth().height(u * 0.6f).background(rule).line(0))
            Text("Расчёт массы буртов", fontSize = fs(16f), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = u * 6f).line(1))
            Text("Бурт в 2 яруса · верхний ряд = (Д − 1) × (Ш − 1)", fontSize = fs(6.5f), color = grey, modifier = Modifier.line(2))
            Spacer(Modifier.height(u * 10f))
            Row(Modifier.line(3), horizontalArrangement = Arrangement.spacedBy(u * 6f)) {
                listOf("Буртов" to "${(3 * count).roundToInt()}", "Контейнеров" to "${(709 * count).roundToInt()}", "Общая масса" to "${(569 * count).roundToInt()} т").forEach { (k, v) ->
                    Column(
                        Modifier.weight(1f).border(u * 0.6f, rule, RoundedCornerShape(u * 4f)).padding(horizontal = u * 6f, vertical = u * 5f)
                    ) {
                        Text(k, fontSize = fs(5.5f), color = grey, maxLines = 1)
                        Text(v, fontSize = fs(12f), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(u * 12f))
            val weights = listOf(0.07f, 0.33f, 0.17f, 0.17f, 0.13f, 0.13f)
            @Composable
            fun cells(values: List<String>, color: Color, size: Float, boldLast: Boolean, modifier: Modifier) {
                Row(modifier.fillMaxWidth().padding(vertical = u * 3.2f)) {
                    values.forEachIndexed { i, v ->
                        Text(
                            v, fontSize = fs(size), color = if (i == 0) grey else color, maxLines = 1,
                            fontWeight = if (boldLast && i == values.lastIndex) FontWeight.Bold else FontWeight.Normal,
                            textAlign = if (i >= 2) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.weight(weights[i]),
                        )
                    }
                }
            }
            cells(listOf("№", "Название", "Ряд", "Конт.", "Масса", "Итого"), grey, 5.5f, false, Modifier.line(4))
            Box(Modifier.fillMaxWidth().height(u * 0.9f).background(ink).line(4))
            rows.forEachIndexed { i, r ->
                Box(Modifier.line(5 + i).background(if (i % 2 == 1) Color(0xFFF4F4F4) else Color.Transparent)) {
                    cells(r, ink, 6.5f, true, Modifier)
                }
                Box(Modifier.fillMaxWidth().height(u * 0.5f).background(rule).line(5 + i))
            }
            Box(Modifier.fillMaxWidth().height(u * 0.9f).background(ink).line(8))
            // Итоговая строка с «бегущей» подсветкой
            Box(Modifier.line(8)) {
                Box(
                    Modifier.matchParentSize().graphicsLayer { alpha = if (sweep in 0.001f..0.999f) 1f else 0f }
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                0f to Color.Transparent,
                                (sweep - 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                                sweep.coerceIn(0f, 1f) to Color(0xFFFFE9A8),
                                (sweep + 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                                1f to Color.Transparent,
                            )
                        )
                )
                cells(listOf("", "Итого", "", "709", "", "569"), ink, 7.5f, true, Modifier)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(u * 0.6f).background(rule).line(9))
            Text("Рассчитано в приложении «Бурт»", fontSize = fs(5.5f), color = grey, modifier = Modifier.padding(top = u * 4f).line(9))
        }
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
// Плавающая панель «Очистить» / «Новый бурт»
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
            ) { Icon(painterResource(R.drawable.ic_burt_monochrome), null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(64.dp)) }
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
                    shape = RoundedCornerShape(28.dp), color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, scheme.onTertiaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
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

/** Версии для демонстрации обновления: установленная (текущая) → следующая. */
private val demoVersions: Pair<String, String> by lazy {
    val cur = by.kucha.app.BuildConfig.VERSION_NAME
    val parts = cur.split('.')
    val next = if (parts.size >= 2 && parts.last().toIntOrNull() != null)
        (parts.dropLast(1) + (parts.last().toInt() + 1).toString()).joinToString(".") else cur
    cur to next
}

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
                            Icon(painterResource(R.drawable.ic_burt_monochrome), null, tint = scheme.onSurface, modifier = Modifier.size(44.dp))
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
                                    Text(demoVersions.first, style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("НОВОЕ", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                                    Text(demoVersions.second, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        Text("ИЗМЕНЕНИЯ В НОВОЙ ВЕРСИИ:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Text("- устранение ошибок приложения\n- обновление интерфейса", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                        Surface(
                            shape = CircleShape, color = scheme.primary, contentColor = scheme.onPrimary,
                            modifier = Modifier.fillMaxWidth().height(48.dp).target(tg, "update"),
                        ) { Box(contentAlignment = Alignment.Center) { Text("Обновить", style = MaterialTheme.typography.titleSmall) } }
                    }
                    1 -> {
                        Text("ЗАГРУЗКА ОБНОВЛЕНИЯ…", style = MaterialTheme.typography.titleLarge)
                        Text("Бурт ${demoVersions.second}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(22.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text("${"%.1f".format(2.9f * progress)} МБ из 2,9 МБ", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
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
                        Text("Бурт ${demoVersions.second}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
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


/** Миниатюра картинки «Поделиться»: белый лист A4 — заголовок, три рамки итогов, таблица буртов. */
@Composable
private fun MiniShareImage(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.aspectRatio(1654f / 2339f).clip(RoundedCornerShape(4.dp))) {
        val u = size.width / 1654f
        val ink = Color(0xFF1A1A1A)
        val grey = Color(0xFF9A9A9A)
        val rule = Color(0xFFD0D0D0)
        fun bar(color: Color, x: Float, y: Float, w: Float, h: Float) = drawRoundRect(
            color, Offset(x * u, y * u), androidx.compose.ui.geometry.Size(w * u, h * u), androidx.compose.ui.geometry.CornerRadius(h * u / 2),
        )
        fun hline(y: Float, color: Color = rule, w: Float = 3f) = drawLine(color, Offset(120 * u, y * u), Offset(1534 * u, y * u), strokeWidth = w * u)
        drawRect(Color.White)
        bar(grey, 120f, 125f, 180f, 28f)
        hline(190f)
        bar(ink, 120f, 250f, 820f, 76f)
        bar(grey, 120f, 360f, 1100f, 30f)
        repeat(3) { i ->
            val x = 120f + i * 481f
            drawRoundRect(rule, Offset(x * u, 450 * u), androidx.compose.ui.geometry.Size(451 * u, 190 * u), androidx.compose.ui.geometry.CornerRadius(20 * u), style = androidx.compose.ui.graphics.drawscope.Stroke(3 * u))
            bar(ink, x + 36f, 550f, 200f, 56f)
        }
        hline(756f, ink, 4f)
        repeat(6) { i ->
            val y = 756f + i * 76f
            if (i % 2 == 1) drawRect(Color(0xFFF3F3F3), Offset(120 * u, y * u), androidx.compose.ui.geometry.Size(1414 * u, 76 * u))
            bar(ink.copy(alpha = 0.7f), 210f, y + 26f, 300f, 24f)
            bar(ink.copy(alpha = 0.7f), 840f, y + 26f, 120f, 24f)
            bar(ink, 1414f, y + 26f, 120f, 24f)
            hline(y + 76f)
        }
        hline(756f + 6 * 76f, ink, 4f)
        bar(ink, 210f, 1260f, 200f, 34f)
        bar(ink, 1374f, 1260f, 160f, 34f)
        hline(2189f)
        bar(grey, 120f, 2220f, 700f, 26f)
    }
}
