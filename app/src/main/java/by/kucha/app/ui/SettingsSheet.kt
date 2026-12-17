package by.kucha.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import by.kucha.app.ui.theme.AppThemeMode
import by.kucha.app.data.AppModeStore
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import androidx.compose.material3.toShape
import by.kucha.app.ui.theme.AppearanceStore
import by.kucha.app.update.UpdateController
import by.kucha.app.update.UpdateState
import by.kucha.app.weather.WeatherRepository
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Кнопка «Настройки» (Material 3 Expressive, тональная, с морфингом формы при нажатии).
 * Шестерёнка делает пол-оборота с пружиной, затем снизу выезжает шторка настроек.
 */
@Composable
fun SettingsButton(modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    var open by rememberSaveable { mutableStateOf(false) }
    val spin = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    FilledTonalIconButton(
        onClick = {
            haptics.tap()
            open = true
            scope.launch { spin.animateTo(spin.value + 180f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
        },
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(40.dp),
    ) {
        Icon(
            Icons.Filled.Settings,
            contentDescription = "Настройки",
            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = spin.value },
        )
    }
    if (open) SettingsSheet(onDismiss = { open = false })
}

/**
 * «Поделиться» (слева от настроек): картинка PNG 1080 × 2340 со всеми буртами — название,
 * размеры и количество; вверху слева мелко — название и версия приложения.
 * Пока буртов нет, кнопка неактивна.
 */
@Composable
fun ShareAllButton(piles: List<by.kucha.app.data.Pile>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    var busy by remember { mutableStateOf(false) }
    FilledTonalIconButton(
        onClick = {
            haptics.tap()
            busy = true
            scope.launch {
                try { shareAllPilesImage(context, piles, scheme) } finally { busy = false }
            }
        },
        enabled = piles.isNotEmpty() && !busy,
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(40.dp),
    ) {
        Icon(androidx.compose.material.icons.Icons.Filled.Share, contentDescription = "Поделиться всеми буртами", modifier = Modifier.size(20.dp))
    }
}

/** «Поделиться» в режиме «Сыпучий продукт»: лист A4 со всеми буртами сыпучего продукта. */
@Composable
fun ShareBulkButton(piles: List<by.kucha.app.data.BulkPile>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    FilledTonalIconButton(
        onClick = {
            haptics.tap()
            busy = true
            scope.launch {
                try { shareBulkImage(context, piles) } finally { busy = false }
            }
        },
        enabled = piles.isNotEmpty() && !busy,
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(40.dp),
    ) {
        Icon(Icons.Filled.Share, contentDescription = "Поделиться буртами сыпучего продукта", modifier = Modifier.size(20.dp))
    }
}

private enum class SettingsPage { MAIN, THEME, WEATHER }

/**
 * Нижняя шторка настроек в стиле GomelBus:
 *  - «НАСТРОЙКИ»: тема приложения, погодные эффекты, проверка обновлений;
 *  - «ТЕМА ПРИЛОЖЕНИЯ»: карточки «Системная / Светлая / Тёмная / AMOLED» с образцами «Aa»;
 *  - «ПОГОДНЫЕ ЭФФЕКТЫ»: «Включены / Выключены» (по умолчанию включены).
 * Страницы сменяются внутри шторки со сдвигом; «назад» возвращает на главную страницу.
 */
@Composable
fun SettingsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val appearance = remember(context) { AppearanceStore.get(context) }
    val mode by appearance.mode.collectAsState()
    val weatherRepo = remember(context) { WeatherRepository.get(context) }
    val weather by weatherRepo.state.collectAsState()
    val update by UpdateController.state.collectAsState()
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    var manualCheck by remember { mutableStateOf(false) }
    val modeStore = remember(context) { AppModeStore.get(context) }
    val bulk by modeStore.bulk.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Найдено обновление по ручной проверке — закрываем настройки, откроется окно обновления
    LaunchedEffect(update) {
        if (manualCheck && update is UpdateState.Available) onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        BackHandler(enabled = page != SettingsPage.MAIN) { page = SettingsPage.MAIN }
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != SettingsPage.MAIN
                (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 420f)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(220)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(160)))
                    .using(SizeTransform(clip = false))
            },
            label = "settingsPage",
        ) { p ->
            SheetPage(
                title = when (p) {
                    SettingsPage.MAIN -> "Настройки"
                    SettingsPage.THEME -> "Тема приложения"
                    SettingsPage.WEATHER -> "Погодные эффекты"
                },
                onBack = if (p == SettingsPage.MAIN) null else ({ haptics.tap(); page = SettingsPage.MAIN }),
            ) {
                when (p) {
                    SettingsPage.MAIN -> {
                        // Самый верхний пункт: «СЫПУЧИЙ ПРОДУКТ» (в этом режиме — возврат к контейнерам).
                        // Шторка уезжает вниз, затем окно приложения плавно гаснет и проявляется новое.
                        ModeCard(bulk) {
                            haptics.confirm()
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onDismiss()
                                modeStore.setBulk(!bulk)
                            }
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                SettingsRow("Тема приложения", mode.title) { haptics.tap(); page = SettingsPage.THEME }
                                RowDivider()
                                SettingsRow("Погодные эффекты", weather.subtitle) { haptics.tap(); page = SettingsPage.WEATHER }
                                RowDivider()
                                UpdateRow(update) {
                                    haptics.tap()
                                    manualCheck = true
                                    UpdateController.check(context, manual = true)
                                }
                            }
                        }
                    }
                    SettingsPage.THEME -> ThemeChoices(mode) { haptics.confirm(); appearance.select(it) }
                    SettingsPage.WEATHER -> WeatherChoices(weather.enabled) {
                        haptics.confirm()
                        weatherRepo.setEnabled(it)
                    }
                }
            }
        }
    }
}

/** Карточка переключения режима: «СЫПУЧИЙ ПРОДУКТ» ⇄ «КОНТЕЙНЕРЫ». */
@Composable
private fun ModeCard(bulk: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val container = if (light) scheme.primary else scheme.primaryContainer
    val content = if (light) scheme.onPrimary else scheme.onPrimaryContainer
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = content,
        border = BorderStroke(1.5.dp, content.copy(alpha = if (light) 0.55f else 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape())
                        .background(content.copy(alpha = 0.16f))
                )
                if (bulk) CubesGlyph(content, Modifier.size(26.dp)) else SandGlyph(content, Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (bulk) "КОНТЕЙНЕРЫ" else "СЫПУЧИЙ ПРОДУКТ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    if (bulk) "вернуться к расчёту бурта из контейнеров" else "масса бурта по длине, ширине, высоте и плотности",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content.copy(alpha = 0.8f),
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    }
}

/** Значок контейнеров: пирамида из кубиков в 2 яруса (как на иконке). */
@Composable
private fun CubesGlyph(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val c = size.width / 3.4f
        val gap = c * 0.2f
        val r = androidx.compose.ui.geometry.CornerRadius(c * 0.22f)
        val bottomY = size.height - c
        for (i in 0 until 3) {
            drawRoundRect(color, androidx.compose.ui.geometry.Offset(i * (c + gap), bottomY), androidx.compose.ui.geometry.Size(c, c), r)
        }
        for (i in 0 until 2) {
            drawRoundRect(color, androidx.compose.ui.geometry.Offset(i * (c + gap) + (c + gap) / 2, bottomY - c - gap), androidx.compose.ui.geometry.Size(c, c), r)
        }
    }
}

@Composable
private fun SheetPage(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    val maxH = LocalConfiguration.current.screenHeightDp.dp * 0.85f
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = maxH)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            if (onBack != null) {
                IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                title.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = if (onBack == null) 16.dp else 0.dp),
            )
        }
        content()
    }
}

@Composable
private fun RowDivider() =
    HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun SettingsRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip16()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun Modifier.clip16() = this.clip(RoundedCornerShape(16.dp))

/** «Проверить обновления»: версия, «червяк» во время проверки, результат в подписи. */
@Composable
private fun UpdateRow(state: UpdateState, onCheck: () -> Unit) {
    val checking = state is UpdateState.Checking
    val subtitle = when (state) {
        is UpdateState.Checking -> "Проверка…"
        UpdateState.UpToDate -> "Эта версия актуальна"
        UpdateState.CheckError -> "Невозможно проверить"
        is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready, is UpdateState.DownloadError -> "Доступно обновление"
        else -> "Версия ${UpdateController.installedVersion}"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip16()
            .clickable(enabled = !checking, role = Role.Button, onClick = onCheck)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Проверить обновления", style = MaterialTheme.typography.titleMedium)
        AnimatedContent(subtitle, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(300)) }, label = "updSub") {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.animation.AnimatedVisibility(checking) {
            LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Тема
// -------------------------------------------------------------------------------------------------

@Composable
private fun ThemeChoices(selected: AppThemeMode, onSelect: (AppThemeMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AppThemeMode.entries.forEach { mode ->
        val background = when (mode) {
            AppThemeMode.SYSTEM -> scheme.surfaceContainerLowest
            AppThemeMode.LIGHT -> Color.White
            AppThemeMode.DARK -> Color(0xFF1B1B1F)
            AppThemeMode.AMOLED -> Color.Black
        }
        val foreground = when (mode) {
            AppThemeMode.SYSTEM -> scheme.onSurface
            AppThemeMode.LIGHT -> Color(0xFF1B1B1F)
            else -> Color(0xFFE5E2E6)
        }
        ChoiceCard(
            title = mode.title.uppercase(Locale.getDefault()),
            description = mode.description.lowercase(Locale.getDefault()).replace("oled", "OLED"),
            selected = selected == mode,
            background = background,
            foreground = foreground,
            onClick = { onSelect(mode) },
            preview = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == AppThemeMode.SYSTEM) {
                        ThemeSample(Color.White, Color(0xFF1B1B1F), Modifier.weight(1f))
                        ThemeSample(Color(0xFF1B1B1F), Color.White, Modifier.weight(1f))
                    } else ThemeSample(background, foreground, Modifier.weight(1f))
                }
            },
        )
    }
}

@Composable
private fun ThemeSample(background: Color, foreground: Color, modifier: Modifier) {
    Box(
        modifier
            .height(68.dp)
            .background(background, RoundedCornerShape(14.dp))
            .border(1.dp, foreground.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text("Aa", color = foreground, style = MaterialTheme.typography.titleLarge)
    }
}

// -------------------------------------------------------------------------------------------------
// Погода
// -------------------------------------------------------------------------------------------------

@Composable
private fun WeatherChoices(enabled: Boolean, onSelect: (Boolean) -> Unit) {
    Text(
        "Ненавязчивые анимации и оттенки интерфейса по текущей погоде: снег, дождь, солнце и облака. " +
            "Погода обновляется автоматически; если данные устарели, эффекты приостанавливаются.",
        modifier = Modifier.padding(horizontal = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChoiceCard("Включены", "Живая атмосфера по погоде в городе.", enabled, onClick = { onSelect(true) })
    ChoiceCard("Выключены", "Спокойный интерфейс без погодных эффектов.", !enabled, onClick = { onSelect(false) })
}

// -------------------------------------------------------------------------------------------------
// Карточка выбора: толстая рамка цвета primary и галочка в круге у выбранной
// -------------------------------------------------------------------------------------------------

@Composable
private fun ChoiceCard(
    title: String,
    description: String,
    selected: Boolean,
    background: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    foreground: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    preview: (@Composable () -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(if (selected) primary else foreground.copy(alpha = 0.18f), label = "border")
    val borderWidth by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 1.dp, label = "bw")
    val dot by animateColorAsState(if (selected) primary else foreground.copy(alpha = 0.08f), label = "dot")
    Surface(
        color = background,
        contentColor = foreground,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            preview?.invoke()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Box(Modifier.size(24.dp).background(dot, CircleShape), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(
                        selected,
                        enter = androidx.compose.animation.scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
                        exit = androidx.compose.animation.scaleOut() + fadeOut(),
                    ) {
                        Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            Text(description, color = foreground.copy(alpha = 0.76f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
