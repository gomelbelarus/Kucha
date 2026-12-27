package by.kucha.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.data.AppModeStore
import by.kucha.app.data.BulkPile
import by.kucha.app.data.REPOSE_DEG
import by.kucha.app.data.BulkProduct
import by.kucha.app.data.BulkStore
import by.kucha.app.data.filterDecimal
import by.kucha.app.data.fmtDec
import by.kucha.app.data.fmtTons
import by.kucha.app.ui.theme.Kc
import kotlinx.coroutines.launch
import kotlin.math.abs

// =================================================================================================
// Список буртов сыпучего продукта
// =================================================================================================

/**
 * Режим «Сыпучий продукт»: шапка с насыпающимся песком, итог в тоннах сыпучего продукта,
 * карточки буртов и та же стеклянная панель «Очистить» / «Новый бурт».
 * Системное «назад» закрывает режим и возвращает к буртам из контейнеров.
 */
@Composable
fun BulkListPane(
    store: BulkStore,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val piles = store.piles
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var renameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    BackHandler { haptics.tap(); AppModeStore.get(context).setBulk(false) }

    fun deleteWithUndo(pile: BulkPile) {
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
    val bar: @Composable (Modifier) -> Unit = { m ->
        GlassPillBar(
            actions = listOf(
                GlassAction(Icons.Filled.Delete, "Очистить", enabled = piles.isNotEmpty()) { haptics.tap(); confirmClear = true },
                GlassAction(Icons.Filled.Add, "Новый бурт") {
                    haptics.confirm(); addPulse++
                    onSelect(store.createPile().id)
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
    val total = piles.sumOf { it.tons }

    Scaffold(
        modifier = modifier,
        containerColor = Kc.listBackground,
        snackbarHost = { UndoSnackbarHost(snackbar, Modifier.padding(bottom = barSpace - 8.dp)) },
    ) { padding ->
        val pileItems: LazyListScope.() -> Unit = {
            if (piles.isEmpty()) item(key = "empty") { EmptyList(Modifier.animateItem()) }
            itemsIndexed(piles, key = { _, p -> p.id }) { _, pile ->
                SwipeablePileCard(
                    name = pile.name,
                    subtitle = bulkCardSubtitle(pile),
                    trailing = "${fmtTons(pile.tons)} т",
                    shapeIndex = Math.floorMod(pile.id, pileShapes.size.toLong()).toInt(),
                    selected = pile.id == selectedId,
                    shape = RoundedCornerShape(24.dp),
                    onClick = { onSelect(pile.id) },
                    onRename = { renameId = pile.id },
                    onDelete = { deleteWithUndo(pile) },
                    modifier = Modifier.animateItem(),
                    note = if (pile.corrected) "скорректировано" else null,
                )
            }
        }

        Box(Modifier.fillMaxSize()) {
            if (compactHeight) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .glassBackdropSource(glass)
                        .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                ) {
                    UpdateHeader(title = "Бурт", bulk = piles, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp))
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.Top) {
                        SummaryCardContent(
                            count = piles.size, total = total, caption = BULK_CAPTION,
                            modifier = Modifier.weight(1f),
                            compact = true, format = { fmtTons(it) },
                        )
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
            } else {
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
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)) {
                            UpdateHeader(bulk = piles)
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth()) {
                                SandPyramidHeader(Modifier.align(Alignment.TopCenter))
                                // Переключатель режима — прямо под кнопкой настроек
                                ModeToggleButton(Modifier.align(Alignment.TopEnd))
                            }
                        }
                    }
                    item(key = "summary") {
                        SummaryCardContent(
                            count = piles.size, total = total, caption = BULK_CAPTION,
                            modifier = Modifier.animateItem().padding(bottom = 12.dp),
                            format = { fmtTons(it) },
                        )
                    }
                    pileItems()
                }
            }
            bar(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }

    renameId?.let { id ->
        val pile = store.get(id)
        if (pile == null) renameId = null
        else RenameDialog(
            initial = pile.name,
            onDismiss = { renameId = null },
            onConfirm = { haptics.confirm(); store.rename(id, it); renameId = null },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Очистить всё?") },
            text = { Text("Будут удалены все бурты сыпучего продукта (${piles.size}). Сразу после очистки можно нажать «Отменить».") },
            confirmButton = {
                TextButton(onClick = {
                    haptics.confirm()
                    confirmClear = false
                    val old = store.clearAll()
                    scope.launch {
                        val res = snackbar.showUndo("Все бурты удалены")
                        if (res == SnackbarResult.ActionPerformed) { haptics.confirm(); store.restoreAll(old) }
                    }
                }) { Text("Очистить") }
            },
            dismissButton = { TextButton(onClick = { haptics.tap(); confirmClear = false }) { Text("Отмена") } },
        )
    }
}

private const val BULK_CAPTION = "тонн сыпучего продукта"

private fun bulkCardSubtitle(p: BulkPile): String =
    if (p.lengthValue <= 0 && p.widthValue <= 0 && p.heightValue <= 0) "размеры не указаны · ${p.productLabel}"
    else "${fmtDec(p.lengthValue)} × ${fmtDec(p.widthValue)} × ${fmtDec(p.heightValue)} м · ${p.productLabel}"

// =================================================================================================
// Бурт сыпучего продукта: размеры, продукт, масса
// =================================================================================================

@Composable
fun BulkDetailPane(
    store: BulkStore,
    pileId: Long,
    showBack: Boolean,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    compactHeight: Boolean = false,
) {
    val pile = store.get(pileId) ?: return
    val haptics = rememberHaptics()
    val scrollBehavior = if (compactHeight) TopAppBarDefaults.pinnedScrollBehavior()
    else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showCorrection by rememberSaveable { mutableStateOf(false) }
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()

    // Клавиатура открыта — заголовок плавно сворачивается, чтобы карточки «Размеры» и «Продукт»
    // оставались над клавиатурой; закрыта — разворачивается обратно (если список не прокручен)
    val imeOpen = imeBottom > 0.dp
    LaunchedEffect(imeOpen) {
        if (compactHeight) return@LaunchedEffect
        val st = scrollBehavior.state
        val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        if (!imeOpen && !atTop) return@LaunchedEffect
        val target = if (imeOpen) st.heightOffsetLimit else 0f
        androidx.compose.animation.core.animate(st.heightOffset, target, animationSpec = tween(280)) { v, _ -> st.heightOffset = v }
    }
    // …и если карточка «Продукт» (с полем своего ρ) всё равно под клавиатурой — плавно подтягиваем её вверх.
    // Перезапускается на каждый шаг анимации клавиатуры, срабатывает, когда клавиатура встала на место.
    val gap = with(LocalDensity.current) { 8.dp.toPx() }
    LaunchedEffect(imeBottom, pile.product) {
        if (compactHeight || !imeOpen) return@LaunchedEffect
        kotlinx.coroutines.delay(160)
        val info = gridState.layoutInfo
        val product = info.visibleItemsInfo.firstOrNull { it.key == "product" } ?: return@LaunchedEffect
        val bottom = product.offset.y + product.size.height
        val visibleEnd = info.viewportEndOffset - info.afterContentPadding
        val delta = bottom - visibleEnd + gap
        if (delta > 0f) gridState.animateScrollBy(delta, tween(260))
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Kc.detailBackground,
        topBar = {
            val nav: @Composable () -> Unit = {
                if (showBack) IconButton(onClick = { haptics.tap(); onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
            }
            val actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                IconButton(onClick = { haptics.tap(); showRename = true }) { Icon(Icons.Filled.Edit, contentDescription = "Переименовать") }
                IconButton(onClick = { haptics.tap(); showDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить бурт") }
            }
            if (compactHeight) {
                TopAppBar(
                    title = {
                        Column {
                            Text(pile.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Сыпучий продукт", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
                    subtitle = { Text("Сыпучий продукт", maxLines = 1) },
                    navigationIcon = nav,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Kc.detailBackground),
                )
            }
        },
    ) { padding ->
        if (compactHeight) {
            // Ландшафт телефона: слева итог и продукт, справа размеры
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
                        BulkTotalCard(pile, compact = true, onCorrect = { showCorrection = true })
                        ProductCard(pile, store, compact = true)
                    }
                    Column(Modifier.weight(1.5f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DimensionsCard(pile, store, compact = true)
                        BulkFormulaNote(compact = true)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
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
                item(key = "hero", span = { GridItemSpan(maxLineSpan) }) { BulkTotalCard(pile, onCorrect = { showCorrection = true }) }
                item(key = "dims") { DimensionsCard(pile, store) }
                item(key = "product") { ProductCard(pile, store) }
                // Под карточкой продукта — как считается и откуда данные
                item(key = "formula", span = { GridItemSpan(maxLineSpan) }) { BulkFormulaNote() }
            }
        }
    }

    if (showRename) {
        RenameDialog(
            initial = pile.name,
            onDismiss = { showRename = false },
            onConfirm = { haptics.confirm(); store.rename(pile.id, it); showRename = false },
        )
    }
    if (showCorrection) {
        CorrectionDialog(
            calc = pile.calcTons,
            correction = pile.correction,
            format = { fmtTons(it) },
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

/** Большая карточка «Всего в бурте»: масса в тоннах, под ней объём и плотность. */
@Composable
private fun BulkTotalCard(pile: BulkPile, modifier: Modifier = Modifier, compact: Boolean = false, onCorrect: () -> Unit = {}) {
    val total = pile.tons
    val motion = MaterialTheme.motionScheme
    val animated by animateFloatAsState(total.toFloat(), motion.slowEffectsSpec(), label = "total")
    val spin by animateFloatAsState(((total * 3) % 360).toFloat(), motion.slowSpatialSpec(), label = "spin")
    val shown = if (abs(animated - total) < 0.05) fmtTons(total) else fmtTons(Math.round(animated * 10) / 10.0)
    val caption = when {
        pile.product == BulkProduct.CUSTOM && pile.rho <= 0 -> "укажите плотность ρ"
        !pile.complete -> "укажите размеры бурта"
        else -> "${fmtDec(pile.volume)} м³ × ${fmtDec(pile.rho)} т/м³"
    }

    val heroFg = if (Kc.light) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        modifier = modifier.fillMaxWidth(),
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
            // Декоративная «звезда» не влияет на высоту карточки: карточка ровно по тексту
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .wrapContentSize(Alignment.TopEnd, unbounded = true)
                        .offset(x = if (compact) 40.dp else 48.dp, y = if (compact) (-30).dp else (-36).dp)
                        .size(if (compact) 140.dp else 180.dp)
                        .graphicsLayer { rotationZ = spin }
                        .clip(MaterialShapes.SoftBurst.toShape())
                        .background(if (Kc.light) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                )
            }
            Column(Modifier.padding(horizontal = if (compact) 20.dp else 24.dp, vertical = if (compact) 16.dp else 18.dp)) {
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
                            fontSize = if (compact) 44.sp else 56.sp,
                            lineHeight = if (compact) 50.sp else 62.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "т",
                        style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = if (compact) 6.dp else 8.dp),
                    )
                }
                Spacer(Modifier.height(if (compact) 0.dp else 2.dp))
                AnimatedContent(caption, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "cap") {
                    Text(it, style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge, maxLines = 1)
                }
                androidx.compose.animation.AnimatedVisibility(
                    pile.corrected,
                    enter = androidx.compose.animation.expandVertically() + fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + fadeOut(),
                ) {
                    CorrectedMark("скорректировано · ${by.kucha.app.data.correctionLabel(pile.correction) { fmtTons(it) }}", compact)
                }
                // Узкая карточка (ландшафт, маленький экран) — кнопка под итогом, чтобы заголовок не ужимался
                if (!inline) CorrectionButton(heroFg, compact, onCorrect, Modifier.padding(top = 8.dp))
            }
        }
    }
}

/** Главный блок ввода: длина, ширина и высота бурта в метрах. */
@Composable
private fun DimensionsCard(pile: BulkPile, store: BulkStore, compact: Boolean = false) {
    val focusManager = LocalFocusManager.current
    val scheme = MaterialTheme.colorScheme
    val needBase = pile.lengthValue <= 0 || pile.widthValue <= 0
    val title = if (needBase) "укажите параметры бурта в метрах" else "Размеры бурта"
    val subtitle = when {
        needBase -> "длина и ширина основания, высота бурта"
        pile.heightValue <= 0 -> "укажите высоту — от основания до верха"
        else -> "${fmtDec(pile.lengthValue)} × ${fmtDec(pile.widthValue)} × ${fmtDec(pile.heightValue)} м"
    }
    SectionCard(emphasized = true) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = if (compact) 14.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(36.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(scheme.secondaryContainer))
                    SandGlyph(scheme.onSecondaryContainer, Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                // Заголовок и подпись под ним — по центру, подпись выровнена по надписи сверху
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(title, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "dimTitle") {
                        Text(it, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 1)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AnimatedVisibility(pile.volume > 0, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        "${fmtDec(pile.volume)} м³",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
                DecimalField(
                    value = pile.length, label = "длина",
                    onValueChange = { store.setLength(pile.id, it) },
                    imeAction = ImeAction.Next, onIme = { focusManager.moveFocus(FocusDirection.Next) },
                    modifier = Modifier.weight(1f), compact = compact,
                )
                DecimalField(
                    value = pile.width, label = "ширина",
                    onValueChange = { store.setWidth(pile.id, it) },
                    imeAction = ImeAction.Next, onIme = { focusManager.moveFocus(FocusDirection.Next) },
                    modifier = Modifier.weight(1f), compact = compact,
                )
                DecimalField(
                    value = pile.height, label = "высота",
                    onValueChange = { store.setHeight(pile.id, it) },
                    imeAction = ImeAction.Done, onIme = { focusManager.clearFocus() },
                    modifier = Modifier.weight(1f), compact = compact,
                )
            }
            // В ландшафте места мало — формулу показываем только в портрете
            // Площадка сверху: по углу откоса 30° считается сама
            val shape = pile.shape
            if (shape != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (shape.plateau) "площадка ≈ ${fmtDec(shape.topLength)} × ${fmtDec(shape.topWidth)} м · откосы ${REPOSE_DEG.toInt()}°"
                    else "откосы круче ${REPOSE_DEG.toInt()}° — бурт с гребнем",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/**
 * «Методика расчёта» под карточкой продукта: формулы и источник данных — компактно, чтобы окно бурта
 * помещалось на экран без прокрутки.
 * Без фона карточки — спокойный вспомогательный текст, чтобы не спорить с полями ввода.
 */
@Composable
private fun BulkFormulaNote(compact: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val dim = scheme.onSurfaceVariant.copy(alpha = if (Kc.light) 0.9f else 0.78f)
    val deg = REPOSE_DEG.toInt()
    val body = MaterialTheme.typography.bodySmall
    val mono = body.copy(fontWeight = FontWeight.Medium, color = scheme.onSurface.copy(alpha = 0.86f))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Методика расчёта", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
        Text("Усечённая пирамида, откосы KCl ≈ $deg° со всех сторон.", style = body, color = dim, maxLines = 1)
        // Формулы — по одной строке; на узком экране шрифт сам уменьшится
        Text("r = H / tg $deg° ≈ 1,73·H,   l = L − 2r,   b = B − 2r", style = mono, maxLines = 1)
        Text("V = H/6 · (L·B + l·b + (L + l)(B + b)),   m = V × ρ", style = mono, maxLines = 1)
        Text("ρ и угол откоса — средние значения ОАО «Беларуськалий»", style = body, color = dim, maxLines = 1)
    }
}

/** Нижняя карточка: кнопка с выпадающим меню продукта и, при необходимости, поле своего ρ. */
@Composable
private fun ProductCard(pile: BulkPile, store: BulkStore, compact: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableIntStateOf(0) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "arrow")
    val rhoFocus = remember { FocusRequester() }
    var focusRho by remember { mutableStateOf(false) }
    val custom = pile.product == BulkProduct.CUSTOM

    SectionCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                "Продукт",
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 10.dp))
            Box {
                val container = if (Kc.light) scheme.primaryContainer else scheme.secondaryContainer
                val content = if (Kc.light) scheme.onPrimaryContainer else scheme.onSecondaryContainer
                Surface(
                    onClick = { haptics.tap(); expanded = true },
                    shape = RoundedCornerShape(16.dp),
                    color = container,
                    contentColor = content,
                    border = BorderStroke(1.dp, if (Kc.light) scheme.primary.copy(alpha = 0.5f) else content.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (compact) 52.dp else 56.dp)
                        .onSizeChanged { anchorWidth = it.width },
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SandGlyph(content, Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (custom) "своё значение ρ" else pile.product.title,
                                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (custom && pile.rho <= 0) "введите плотность ниже" else "ρ = ${fmtDec(pile.rho)} т/м³",
                                style = MaterialTheme.typography.bodySmall,
                                color = content.copy(alpha = 0.78f),
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Выбрать продукт", modifier = Modifier.graphicsLayer { rotationZ = arrow })
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.width(with(density) { anchorWidth.toDp() }.coerceAtLeast(220.dp)),
                ) {
                    BulkProduct.entries.forEach { p ->
                        val selected = p == pile.product
                        if (p == BulkProduct.CUSTOM) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(p.title, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                                    if (p != BulkProduct.CUSTOM) {
                                        // Середина диапазона «Беларуськалия», в скобках — сам диапазон
                                        Text("ρ ${fmtDec(p.rho)} т/м³ (${p.range})", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            },
                            leadingIcon = {
                                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.primary)
                                else Spacer(Modifier.size(24.dp))
                            },
                            onClick = {
                                haptics.toggle(true)
                                expanded = false
                                store.setProduct(pile.id, p)
                                if (p == BulkProduct.CUSTOM) focusRho = true
                            },
                        )
                    }
                }
            }
            AnimatedVisibility(custom, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                DecimalField(
                    value = pile.customRho,
                    label = "плотность ρ",
                    suffix = "т/м³",
                    intDigits = 1,
                    fracDigits = 3,
                    onValueChange = { store.setCustomRho(pile.id, it) },
                    imeAction = ImeAction.Done,
                    onIme = { focusManager.clearFocus() },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(rhoFocus),
                )
            }
            LaunchedEffect(focusRho, custom) {
                if (focusRho && custom) {
                    kotlinx.coroutines.delay(250)
                    runCatching { rhoFocus.requestFocus() }
                    focusRho = false
                }
            }
        }
    }
}

/**
 * Поле ввода числа: подпись («длина», «ширина», «высота», «плотность ρ») и само число — по центру поля.
 * Подпись сначала стоит посередине пустого поля, при вводе плавно поднимается на рамку — тоже по центру.
 * Фильтр ввода (цифры и одна запятая) работает прямо в поле, поэтому быстрый ввод не теряет символы.
 */
@Composable
private fun DecimalField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    onIme: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    intDigits: Int = 3,
    fracDigits: Int = 2,
    compact: Boolean = false,
) {
    val state = androidx.compose.foundation.text.input.rememberTextFieldState(value)
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    // Значение сменилось снаружи (другой бурт, выбор продукта) — показываем его в поле.
    // Пока поле в фокусе, источник — сам ввод: иначе запоздалое «эхо» из хранилища («1,»)
    // перезаписывало уже набранный текст («1,2») и при быстром вводе терялся символ.
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) {
        if (!focused && state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    // Ввод пользователя — в хранилище
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { if (it != currentValue) currentOnChange(it) }
    }
    val filter = remember(intDigits, fracDigits) {
        InputTransformation {
            val raw = asCharSequence().toString()
            val clean = filterDecimal(raw, intDigits, fracDigits)
            if (clean != raw) { replace(0, length, clean); placeCursorAtEnd() }
        }
    }
    val centered = TextFieldLabelPosition.Attached(
        minimizedAlignment = Alignment.CenterHorizontally,
        expandedAlignment = Alignment.CenterHorizontally,
    )
    OutlinedTextField(
        state = state,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        textStyle = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
            .copy(textAlign = TextAlign.Center),
        labelPosition = centered,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) },
        suffix = if (suffix != null) ({ Text(suffix, style = MaterialTheme.typography.bodyMedium, maxLines = 1) }) else null,
        inputTransformation = filter,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        onKeyboardAction = { onIme() },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = RoundedCornerShape(16.dp),
    )
}

/** Значок сыпучего продукта: маленькая насыпь с зёрнами. */
@Composable
fun SandGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val base = h * 0.86f
        val apex = h * 0.34f
        drawPath(
            Path().apply {
                // Бурт с плоской площадкой сверху
                moveTo(w * 0.04f, base)
                lineTo(w * 0.30f, apex + h * 0.05f)
                quadraticTo(w * 0.33f, apex, w * 0.37f, apex)
                lineTo(w * 0.63f, apex)
                quadraticTo(w * 0.67f, apex, w * 0.70f, apex + h * 0.05f)
                lineTo(w * 0.96f, base)
                close()
            },
            color,
        )
        // Струйка песчинок сверху
        val r = w * 0.055f
        drawCircle(color, r, Offset(w * 0.5f, h * 0.08f))
        drawCircle(color, r, Offset(w * 0.47f, h * 0.2f))
    }
}
