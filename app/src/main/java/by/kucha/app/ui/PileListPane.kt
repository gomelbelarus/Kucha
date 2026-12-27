package by.kucha.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import by.kucha.app.data.KuchaStore
import by.kucha.app.data.Pile
import by.kucha.app.data.containersLabel
import by.kucha.app.data.fmt
import by.kucha.app.data.plural
import by.kucha.app.ui.theme.ContrastLevel
import by.kucha.app.ui.theme.Kc
import kotlinx.coroutines.launch

internal val pileShapes = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Sunny,
    MaterialShapes.Pentagon,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Flower,
    MaterialShapes.Gem,
    MaterialShapes.SoftBurst,
)

@Composable
fun PileListPane(
    store: KuchaStore,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
) {
    val listState = rememberLazyListState()
    val piles = store.piles
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var renameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    fun deleteWithUndo(pile: Pile) {
        val removed = store.deletePile(pile.id) ?: return
        scope.launch {
            val res = snackbar.showUndo("«${pile.name}» удалён")
            if (res == SnackbarResult.ActionPerformed) {
                haptics.confirm()
                store.restorePile(removed.first, removed.second)
            }
        }
    }

    val glass = rememberGlassBackdropState()
    var addPulse by remember { mutableIntStateOf(0) }
    // Плавающая панель-пилюля: подсветка стоит на «Новый бурт» и перетекает на «Очистить»,
    // пока открыт вопрос об очистке
    val bar: @Composable (Modifier) -> Unit = { m ->
        GlassPillBar(
            actions = listOf(
                GlassAction(Icons.Filled.Delete, "Очистить", enabled = piles.isNotEmpty()) { haptics.tap(); confirmClear = true },
                GlassAction(Icons.Filled.Add, "Новый бурт") {
                    haptics.confirm(); addPulse++
                    onSelect(store.createPile().id)
                    // Новый бурт — в конце списка: плавно докручиваем к нему
                    scope.launch {
                        kotlinx.coroutines.delay(60)
                        val last = listState.layoutInfo.totalItemsCount - 1
                        if (last > 0) listState.animateScrollToItem(last)
                    }
                },
            ),
            selected = if (confirmClear) 0 else 1,
            backdrop = glass,
            pulseKey = addPulse,
            modifier = m,
        )
    }
    val barSpace = 64.dp + 12.dp + 12.dp

    Scaffold(
        modifier = modifier,
        containerColor = Kc.listBackground,
        // Уведомление с отменой — над плавающей панелью
        snackbarHost = { UndoSnackbarHost(snackbar, Modifier.padding(bottom = barSpace - 8.dp)) },
    ) { padding ->
        // Карточки буртов — общий кусок для портрета и ландшафта
        val pileItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
            if (piles.isEmpty()) {
                item(key = "empty") { EmptyList(Modifier.animateItem()) }
            }
            itemsIndexed(piles, key = { _, p -> p.id }) { index, pile ->
                // Прямоугольник со скруглёнными углами и контуром — в общем стиле с итогом
                val shape = RoundedCornerShape(24.dp)
                SwipeablePileCard(
                    name = pile.name,
                    subtitle = "${fmt(pile.lengthValue)} × ${fmt(pile.widthValue)} · ${fmt(pile.totalContainers)} конт. · ${fmt(pile.mass)} т",
                    trailing = "${fmt(pile.totalTons)} т",
                    shapeIndex = Math.floorMod(pile.id, pileShapes.size.toLong()).toInt(),
                    selected = pile.id == selectedId,
                    shape = shape,
                    onClick = { onSelect(pile.id) },
                    onRename = { renameId = pile.id },
                    onDelete = { deleteWithUndo(pile) },
                    modifier = Modifier.animateItem(),
                    note = if (pile.corrected) "скорректировано" else null,
                )
            }
        }

        if (compactHeight) {
            // Ландшафт: шапка и итог закреплены (не уезжают под строку состояния),
            // прокручивается только список буртов между ними и нижней панелью кнопок
            Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .glassBackdropSource(glass)
                    .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
            ) {
                UpdateHeader(title = "Бурт", piles = piles, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp))
                // Переключатель режима — под кнопкой настроек, справа от итога
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.Top) {
                    SummaryCard(piles, Modifier.weight(1f), compact = true)
                    Spacer(Modifier.width(8.dp))
                    ModeToggleButton()
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = barSpace),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = pileItems,
                )
            }
            bar(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
            }
        } else {
            Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().glassBackdropSource(glass),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + barSpace + 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "header") {
                    // Кнопка обновлений в своей строке: подсказки встроены в разметку
                    // и не перекрывают пирамиду
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 20.dp)) {
                        UpdateHeader(piles = piles)
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth()) {
                            PyramidHeader(Modifier.align(Alignment.TopCenter))
                            // Переключатель режима — прямо под кнопкой настроек
                            ModeToggleButton(Modifier.align(Alignment.TopEnd))
                        }
                    }
                }
                item(key = "summary") {
                    SummaryCard(piles, Modifier.animateItem().padding(bottom = 12.dp))
                }
                pileItems()
            }
            bar(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
            }
        }
    }

    renameId?.let { id ->
        val pile = store.get(id)
        if (pile == null) renameId = null
        else RenameDialog(
            initial = pile.name,
            onDismiss = { renameId = null },
            onConfirm = {
                haptics.confirm()
                store.rename(id, it)
                renameId = null
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Очистить всё?") },
            text = { Text("Будут удалены все бурты (${piles.size}). Сразу после очистки можно нажать «Отменить».") },
            confirmButton = {
                TextButton(onClick = {
                    haptics.confirm()
                    confirmClear = false
                    val old = store.clearAll()
                    scope.launch {
                        val res = snackbar.showUndo("Все бурты удалены")
                        if (res == SnackbarResult.ActionPerformed) {
                            haptics.confirm()
                            store.restoreAll(old)
                        }
                    }
                }) { Text("Очистить") }
            },
            dismissButton = { TextButton(onClick = { haptics.tap(); confirmClear = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun SummaryCard(piles: List<Pile>, modifier: Modifier = Modifier, compact: Boolean = false) {
    SummaryCardContent(
        count = piles.size,
        total = piles.sumOf { it.totalTons },
        caption = containersLabel(piles.sumOf { it.totalContainers }),
        modifier = modifier,
        compact = compact,
    )
}

/** Карточка итога «Всего в N буртах»: масса крупно и подпись под ней. */
@Composable
internal fun SummaryCardContent(
    count: Int,
    total: Double,
    caption: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    format: (Double) -> String = { fmt(it) },
) {
    val animated by animateFloatAsState(total.toFloat(), MaterialTheme.motionScheme.slowEffectsSpec(), label = "sum")
    val shown = if (kotlin.math.abs(animated - total) < 0.001) format(total) else fmt(Math.round(animated).toLong())
    val title = when (count) {
        0 -> "Всего"
        else -> "Всего в $count ${plural(count.toLong(), "бурте", "буртах", "буртах")}"
    }
    // В светлой теме — насыщенная «таблетка» для контраста
    val container = if (Kc.light) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (Kc.light) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onTertiaryContainer
    // Прямоугольник со скруглёнными углами и контурной обводкой
    val pill = RoundedCornerShape(28.dp)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = pill,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        border = BorderStroke(1.5.dp, content.copy(alpha = if (Kc.light) 0.55f else 0.45f)),
    ) {
        if (compact) {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(caption, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                Spacer(Modifier.width(12.dp))
                Text("$shown т", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        } else {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text("$shown т", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(caption, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun SwipeablePileCard(
    name: String,
    subtitle: String,
    trailing: String,
    shapeIndex: Int,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val haptics = rememberHaptics()
    val state = rememberSwipeToDismissBoxState()

    // Вибро-«щелчок» в момент, когда свайп перешёл порог удаления
    LaunchedEffect(state.targetValue) {
        if (state.targetValue != SwipeToDismissBoxValue.Settled) haptics.threshold()
    }

    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        onDismiss = {
            haptics.confirm()
            onDelete()
        },
        backgroundContent = {
            val armed = state.targetValue != SwipeToDismissBoxValue.Settled
            val bg by animateColorAsState(
                if (armed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                label = "bg",
            )
            val iconScale by animateFloatAsState(
                if (armed) 1.25f else 0.9f,
                MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "iconScale",
            )
            Box(
                Modifier.fillMaxSize().clip(shape).background(bg).padding(horizontal = 24.dp),
                contentAlignment = if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Удалить",
                    tint = if (armed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                )
            }
        },
    ) {
        PileCard(name, subtitle, trailing, shapeIndex, selected, shape, onClick, onRename, onDelete, note)
    }
}

@Composable
private fun PileCard(
    name: String,
    subtitle: String,
    trailing: String,
    shapeIndex: Int,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    note: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val dark = scheme.surface.luminance() < 0.5f
    var menu by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (selected) 45f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "rot",
    )
    // Карточка слегка «вдавливается», пока открыто контекстное меню
    val press by animateFloatAsState(
        if (menu) 0.96f else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = press; scaleY = press }
                .clip(shape)
                .combinedClickable(
                    onClick = { haptics.tap(); onClick() },
                    onLongClick = { haptics.longPress(); menu = true },
                    onLongClickLabel = "Переименовать",
                ),
            shape = shape,
            // Контур всегда: у выбранной — акцентный, у остальных — спокойный
            border = when {
                selected && Kc.contrast == ContrastLevel.High -> BorderStroke(2.dp, scheme.primary)
                selected -> BorderStroke(1.5.dp, scheme.primary)
                Kc.contrast == ContrastLevel.High -> BorderStroke(1.5.dp, scheme.outline)
                dark -> BorderStroke(1.dp, scheme.outlineVariant)
                else -> BorderStroke(1.dp, scheme.outline.copy(alpha = 0.45f))
            },
            colors = CardDefaults.cardColors(
                containerColor = when {
                    selected -> scheme.secondaryContainer
                    dark -> scheme.surfaceContainerHigh
                    else -> scheme.surfaceContainerLowest
                },
                contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
            ),
        ) {
            Row(
                Modifier.padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .graphicsLayer { rotationZ = rotation }
                            .clip(pileShapes[shapeIndex].toShape())
                            .background(if (selected) scheme.primary else scheme.primaryContainer)
                    )
                    Text(
                        badgeText(name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) scheme.onPrimary else scheme.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) Color.Unspecified else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                // Масса и под ней мелко — «скорректировано», если массу корректировали
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        trailing,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.Unspecified else scheme.primary,
                        maxLines = 1,
                    )
                    if (note != null) {
                        Text(
                            note,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.Unspecified else scheme.tertiary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            offset = DpOffset(72.dp, (-8).dp),
            shape = MaterialTheme.shapes.large,
        ) {
            // Анимация пункта: «выпрыгивает» с пружинкой, иконка карандаша покачивается
            val appear = remember { Animatable(0f) }
            LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 320f)) }
            DropdownMenuItem(
                text = { Text("Переименовать?", fontWeight = FontWeight.Medium, maxLines = 1) },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = (1f - appear.value) * -40f },
                    )
                },
                onClick = { haptics.tap(); menu = false; onRename() },
                modifier = Modifier.graphicsLayer {
                    val s = 0.7f + 0.3f * appear.value
                    scaleX = s; scaleY = s
                    alpha = appear.value.coerceIn(0f, 1f)
                },
            )
            DropdownMenuItem(
                text = { Text("Удалить", maxLines = 1) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = { haptics.confirm(); menu = false; onDelete() },
                modifier = Modifier.graphicsLayer { alpha = appear.value.coerceIn(0f, 1f) },
            )
        }
    }
}

private fun badgeText(name: String): String {
    val digits = name.filter { it.isDigit() }
    return if (name.startsWith("Бурт") && digits.isNotEmpty()) digits.take(3)
    else name.trim().take(1).uppercase().ifEmpty { "•" }
}

@Composable
fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
        title = { Text("Название бурта") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.text.length <= 24) text = it },
                singleLine = true,
                placeholder = { Text("Например: Ангар 2") },
                supportingText = { Text("${text.text.length} / 24") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConfirm(text.text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.text) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
internal fun EmptyList(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Как в GomelBus: заголовок заглавными, подсказка — строчными
        Text("БУРТОВ ПОКА НЕТ", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Text(
            "нажмите «новый бурт», чтобы начать расчёт",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
