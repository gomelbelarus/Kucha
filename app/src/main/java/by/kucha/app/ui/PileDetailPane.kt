package by.kucha.app.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import by.kucha.app.ui.theme.ContrastLevel
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.data.KuchaStore
import by.kucha.app.data.MASS_OPTIONS
import by.kucha.app.data.Pile
import by.kucha.app.data.containersLabel
import by.kucha.app.data.fmt
import by.kucha.app.ui.theme.Kc
import kotlin.math.abs

@Composable
fun PileDetailPane(
    store: KuchaStore,
    pileId: Long,
    showBack: Boolean,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    compactHeight: Boolean = false,
) {
    val pile = store.get(pileId) ?: return
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scrollBehavior = if (compactHeight) TopAppBarDefaults.pinnedScrollBehavior()
    else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showCorrection by rememberSaveable { mutableStateOf(false) }
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    // Пока открыта клавиатура, показываем только итог и «Нижний ряд»:
    // второстепенные блоки не выглядывают из-под клавиатуры
    val imeVisible = imeBottom > 0.dp

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Kc.detailBackground,
        topBar = {
            val nav: @Composable () -> Unit = {
                if (showBack) {
                    IconButton(onClick = { haptics.tap(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            }
            val actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                IconButton(onClick = { haptics.tap(); showRename = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Переименовать")
                }
                IconButton(onClick = { haptics.tap(); showDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Удалить бурт")
                }
            }
            if (compactHeight) {
                // Ландшафт: узкая шапка в одну строку, чтобы оставить место под расчёт
                TopAppBar(
                    title = {
                        Column {
                            Text(pile.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Бурт в 2 яруса", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    },
                    navigationIcon = nav,
                    actions = actions,
                    expandedHeight = 56.dp,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Kc.detailBackground),
                )
            } else {
                MediumFlexibleTopAppBar(
                    title = { Text(pile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    subtitle = { Text("Бурт в 2 яруса", maxLines = 1) },
                    navigationIcon = nav,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Kc.detailBackground),
                )
            }
        },
    ) { padding ->
        if (compactHeight) {
            // Ландшафт телефона: две колонки, чтобы всё помещалось по высоте без прокрутки.
            // Слева — итог и масса, справа — ввод нижнего ряда и верхний ряд.
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp, end = 16.dp,
                        top = padding.calculateTopPadding() + 4.dp,
                        bottom = maxOf(padding.calculateBottomPadding(), imeBottom) + 16.dp,
                    ),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TotalCard(pile, compact = true, onCorrect = { showCorrection = true })
                        AnimatedVisibility(!imeVisible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            MassCard(pile, compact = true) { store.setMass(pile.id, it) }
                        }
                    }
                    Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BottomRowCard(pile, store, compact = true)
                        AnimatedVisibility(!imeVisible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            TopRowCard(pile)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 340.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = maxOf(padding.calculateBottomPadding(), imeBottom) + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hero", span = { GridItemSpan(maxLineSpan) }) { TotalCard(pile, onCorrect = { showCorrection = true }) }
                item(key = "bottom") { BottomRowCard(pile, store) }
                if (!imeVisible) {
                    item(key = "top") { TopRowCard(pile, Modifier.animateItem()) }
                    item(key = "mass") { MassCard(pile, Modifier.animateItem()) { store.setMass(pile.id, it) } }
                }
            }
        }
    }

    if (showRename) {
        RenameDialog(
            initial = pile.name,
            onDismiss = { showRename = false },
            onConfirm = {
                haptics.confirm()
                store.rename(pile.id, it)
                showRename = false
            },
        )
    }
    if (showCorrection) {
        CorrectionDialog(
            calc = pile.calcTons,
            correction = pile.correction,
            format = { fmt(it) },
            onApply = { store.addCorrection(pile.id, it); showCorrection = false },
            onReset = { store.resetCorrection(pile.id); showCorrection = false },
            onDismiss = { showCorrection = false },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Удалить «${pile.name}»?") },
            text = { Text("Бурт будет удалён без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    haptics.confirm()
                    showDelete = false
                    store.deletePile(pile.id)
                    onDeleted()
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { haptics.tap(); showDelete = false }) { Text("Отмена") } },
        )
    }
}

/** Большая карточка «Всего в бурте». */
@Composable
private fun TotalCard(pile: Pile, modifier: Modifier = Modifier, compact: Boolean = false, onCorrect: () -> Unit = {}) {
    val total = pile.totalTons
    val motion = MaterialTheme.motionScheme
    val animated by animateFloatAsState(total.toFloat(), motion.slowEffectsSpec(), label = "total")
    val spin by animateFloatAsState(
        targetValue = ((total * 7) % 360).toFloat() + (pile.mass * 90).toFloat(),
        animationSpec = motion.slowSpatialSpec(),
        label = "spin",
    )
    val shown = if (abs(animated - total) < 0.001) fmt(total) else fmt(Math.round(animated).toLong())

    // В светлой теме — насыщенная карточка основного цвета
    val heroFg = if (Kc.light) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = modifier.fillMaxWidth(),
        // Прямоугольник со скруглёнными углами и контурной обводкой
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (Kc.light) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            contentColor = heroFg,
        ),
        border = BorderStroke(1.5.dp, heroFg.copy(alpha = if (Kc.light) 0.55f else 0.45f)),
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Кнопка «Корректировка» рядом с заголовком, если карточка достаточно широкая
            val inline = maxWidth >= 320.dp
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = if (compact) 40.dp else 48.dp, y = if (compact) (-30).dp else (-36).dp)
                    .size(if (compact) 140.dp else 200.dp)
                    .graphicsLayer { rotationZ = spin }
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(if (Kc.light) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            )
            Column(
                Modifier.padding(horizontal = if (compact) 20.dp else 24.dp, vertical = if (compact) 16.dp else 24.dp)
            ) {
                // Заголовок и справа — кнопка «Корректировка»
                if (inline) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Всего в бурте",
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    CorrectionButton(heroFg, compact, onCorrect)
                } else Text(
                    "Всего в бурте",
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        shown,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (compact) 44.sp else 64.sp,
                            lineHeight = if (compact) 50.sp else 72.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "т",
                        style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = if (compact) 6.dp else 10.dp),
                    )
                }
                Spacer(Modifier.height(if (compact) 0.dp else 4.dp))
                Text(
                    containersLabel(pile.totalContainers),
                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                AnimatedVisibility(pile.corrected, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    CorrectedMark("скорректировано · ${by.kucha.app.data.correctionLabel(pile.correction)}", compact)
                }
                // Узкая карточка (ландшафт, маленький экран) — кнопка под итогом, чтобы заголовок не ужимался
                if (!inline) CorrectionButton(heroFg, compact, onCorrect, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
internal fun SectionCard(modifier: Modifier = Modifier, emphasized: Boolean = false, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val light = Kc.light
    Card(
        modifier = modifier.fillMaxWidth(),
        // Прямоугольник со скруглёнными углами, как карточки списка
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Kc.card),
        // Контур всегда; главный блок ввода — рамкой цвета темы
        border = when {
            emphasized && (light || Kc.contrast != ContrastLevel.Standard) -> BorderStroke(1.5.dp, scheme.primary)
            emphasized -> BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.6f))
            Kc.contrast == ContrastLevel.High -> BorderStroke(1.5.dp, scheme.outline)
            light -> BorderStroke(1.dp, scheme.outline.copy(alpha = 0.45f))
            else -> BorderStroke(1.dp, scheme.outlineVariant)
        },
    ) { content() }
}

@Composable
private fun RowHeader(title: String, subtitle: String, tons: Double, badge: String) =
    RowHeader(title, subtitle, "${fmt(tons)} т", badge)

@Composable
internal fun RowHeader(title: String, subtitle: String, trailing: String, badge: String) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(36.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(scheme.secondaryContainer))
            Text(badge, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = scheme.onSecondaryContainer, maxLines = 1)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(trailing, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.primary, maxLines = 1)
    }
}

@Composable
private fun BottomRowCard(pile: Pile, store: KuchaStore, compact: Boolean = false) {
    val focusManager = LocalFocusManager.current
    SectionCard(emphasized = true) {
        Column(Modifier.padding(horizontal = if (compact) 16.dp else 20.dp, vertical = if (compact) 16.dp else 20.dp)) {
            RowHeader(
                title = "Нижний ряд",
                subtitle = "${fmt(pile.lengthValue)} × ${fmt(pile.widthValue)} = ${fmt(pile.bottomCount)} конт.",
                tons = pile.bottomTons,
                badge = "1",
            )
            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)) {
                NumField(
                    value = pile.length,
                    label = "Длина, шт",
                    onValueChange = { store.setLength(pile.id, it) },
                    imeAction = ImeAction.Next,
                    onIme = { focusManager.moveFocus(FocusDirection.Next) },
                    modifier = Modifier.weight(1f),
                )
                NumField(
                    value = pile.width,
                    label = "Ширина, шт",
                    onValueChange = { store.setWidth(pile.id, it) },
                    imeAction = ImeAction.Done,
                    onIme = { focusManager.clearFocus() },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Компактный второстепенный блок: верхний ряд считается сам, акцент — на нижнем ряду. */
@Composable
private fun TopRowCard(pile: Pile, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val light = Kc.light
    val dim = scheme.onSurfaceVariant.copy(alpha = if (light) 0.8f else 0.62f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (light) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        border = BorderStroke(1.dp, if (light) scheme.outline.copy(alpha = 0.35f) else scheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(scheme.surfaceContainerHighest))
                Text("2", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Верхний ряд", style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                Text(
                    "${fmt(pile.topLength)} × ${fmt(pile.topWidth)} = ${fmt(pile.topCount)} конт. · авто",
                    style = MaterialTheme.typography.bodySmall,
                    color = dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "${fmt(pile.topTons)} т",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MassCard(pile: Pile, modifier: Modifier = Modifier, compact: Boolean = false, onSelect: (Double) -> Unit) {
    val haptics = rememberHaptics()
    SectionCard(modifier) {
        Column(
            Modifier.padding(horizontal = if (compact) 16.dp else 20.dp, vertical = if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "Масса контейнера",
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
            )
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            // Expressive «соединённая» группа переключателей
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                MASS_OPTIONS.forEachIndexed { i, option ->
                    val checked = pile.mass == option
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            if (!checked) {
                                haptics.toggle(true)
                                onSelect(option)
                            }
                        },
                        colors = if (Kc.light) ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        ) else ToggleButtonDefaults.toggleButtonColors(),
                        shapes = if (i == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        modifier = Modifier.weight(1f).height(if (compact) 48.dp else 56.dp),
                    ) {
                        AnimatedVisibility(checked, enter = expandHorizontally(), exit = shrinkHorizontally()) {
                            Row {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                        Text("${fmt(option)} т", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NumField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    onIme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(4)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onIme() }),
        modifier = modifier,
    )
}
