package by.kucha.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import by.kucha.app.data.KuchaStore
import by.kucha.app.ui.theme.Kc
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import by.kucha.app.data.AppModeStore
import by.kucha.app.data.BulkStore

/**
 * Корневой экран: два режима — бурты из контейнеров и «Сыпучий продукт» (включается в настройках).
 * Режимы сменяются плавным затуханием и проявлением.
 */
@Composable
fun KuchaApp(store: KuchaStore, initialSelectedId: Long? = null) {
    val context = LocalContext.current
    val modeStore = remember(context) { AppModeStore.get(context) }
    val bulkStore = remember(context) { BulkStore.get(context) }
    val bulk by modeStore.bulk.collectAsState()
    Surface(color = Kc.listBackground) {
        AnimatedContent(
            targetState = bulk,
            // Старое окно гаснет, новое проявляется следом (fade through)
            transitionSpec = { fadeIn(tween(420, delayMillis = 140)) togetherWith fadeOut(tween(220)) },
            label = "mode",
        ) { isBulk ->
            if (isBulk) {
                AdaptivePanes(
                    initialSelectedId = null,
                    exists = { bulkStore.get(it) != null },
                    firstId = { bulkStore.piles.firstOrNull()?.id },
                    list = { selected, onSelect, compact, m ->
                        BulkListPane(bulkStore, selected, onSelect, modifier = m, compactHeight = compact)
                    },
                    detail = { id, showBack, compact, onBack, onDeleted ->
                        BulkDetailPane(bulkStore, id, showBack = showBack, onBack = onBack, onDeleted = onDeleted, compactHeight = compact)
                    },
                )
            } else {
                AdaptivePanes(
                    initialSelectedId = initialSelectedId,
                    exists = { store.get(it) != null },
                    firstId = { store.piles.firstOrNull()?.id },
                    list = { selected, onSelect, compact, m ->
                        PileListPane(store = store, selectedId = selected, onSelect = onSelect, compactHeight = compact, modifier = m)
                    },
                    detail = { id, showBack, compact, onBack, onDeleted ->
                        PileDetailPane(store = store, pileId = id, showBack = showBack, compactHeight = compact, onBack = onBack, onDeleted = onDeleted)
                    },
                )
            }
        }
    }
}

/**
 * Раскладка «список — бурт».
 *  - Узкий экран (телефон, внешний экран Fold): список → детали с анимацией и жестом «назад».
 *  - Широкий экран (развёрнутый Fold, планшет): две панели. На ширине до 1000dp делим экран
 *    пополам, чтобы граница панелей совпадала с шарниром складного телефона.
 */
@Composable
private fun AdaptivePanes(
    initialSelectedId: Long?,
    exists: (Long) -> Boolean,
    firstId: () -> Long?,
    list: @Composable (selectedId: Long?, onSelect: (Long) -> Unit, compactHeight: Boolean, modifier: Modifier) -> Unit,
    detail: @Composable (id: Long, showBack: Boolean, compactHeight: Boolean, onBack: () -> Unit, onDeleted: () -> Unit) -> Unit,
) {
    var selectedId by rememberSaveable { mutableStateOf(initialSelectedId) }
    // Если бурт удалили — сбрасываем выбор
    if (selectedId != null && !exists(selectedId!!)) selectedId = null

    val motion = MaterialTheme.motionScheme
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        // Телефон в ландшафте: высоты мало — компактная раскладка без перекрытий
        val compactHeight = maxHeight < 480.dp
        if (wide) {
            LaunchedEffect(Unit) {
                if (selectedId == null) selectedId = firstId()
            }
            val listWidth = when {
                compactHeight -> (maxWidth * 0.42f).coerceIn(300.dp, 400.dp)
                maxWidth < 1000.dp -> maxWidth / 2
                else -> 420.dp
            }
            val listPane: @Composable () -> Unit = {
                list(selectedId, { selectedId = it }, compactHeight, Modifier.width(listWidth).fillMaxHeight())
            }
            // Телефон в ландшафте: список, «Очистить» и «Новый бурт» — справа, под большой палец,
            // бурт — слева. На развёрнутом Fold порядок обычный: список слева.
            val listOnRight = compactHeight
            Row(Modifier.fillMaxSize()) {
                if (!listOnRight) listPane()
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(
                            start = if (listOnRight) 8.dp else 0.dp,
                            end = if (listOnRight) 0.dp else 8.dp,
                            top = 8.dp,
                            bottom = 8.dp,
                        )
                        .clip(MaterialTheme.shapes.extraLarge)
                ) {
                    AnimatedContent(
                        targetState = selectedId,
                        transitionSpec = {
                            (fadeIn(motion.defaultEffectsSpec()) togetherWith
                                fadeOut(motion.fastEffectsSpec()))
                        },
                        label = "detail",
                    ) { id ->
                        if (id == null || !exists(id)) EmptyDetail(listOnRight)
                        else detail(id, false, compactHeight, {}, { selectedId = null })
                    }
                }
                if (listOnRight) listPane()
            }
        } else {
            BackHandler(enabled = selectedId != null) { selectedId = null }
            AnimatedContent(
                targetState = selectedId,
                transitionSpec = {
                    val forward = targetState != null
                    val spatial = motion.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                    if (forward) {
                        (slideInHorizontally(spatial) { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally(spatial) { -it / 6 } + fadeOut())
                    } else {
                        (slideInHorizontally(spatial) { -it / 6 } + fadeIn()) togetherWith
                            (slideOutHorizontally(spatial) { it / 3 } + fadeOut())
                    }
                },
                label = "nav",
            ) { id ->
                if (id == null || !exists(id)) list(null, { selectedId = it }, compactHeight, Modifier.fillMaxSize())
                else detail(id, true, compactHeight, { selectedId = null }, { selectedId = null })
            }
        }
    }
}

@Composable
private fun EmptyDetail(listOnRight: Boolean = false) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Kc.detailBackground),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier
                    .size(140.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                if (listOnRight) "Выберите бурт справа\nили создайте новый" else "Выберите бурт слева\nили создайте новый",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
