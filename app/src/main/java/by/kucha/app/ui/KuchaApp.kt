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

/**
 * Корневой экран.
 *  - Узкий экран (телефон, внешний экран Fold): список → детали с анимацией и жестом «назад».
 *  - Широкий экран (развёрнутый Fold, планшет): две панели. На ширине до 1000dp делим экран
 *    пополам, чтобы граница панелей совпадала с шарниром складного телефона.
 */
@Composable
fun KuchaApp(store: KuchaStore, initialSelectedId: Long? = null) {
    var selectedId by rememberSaveable { mutableStateOf(initialSelectedId) }
    // Если бурт удалили — сбрасываем выбор
    if (selectedId != null && store.get(selectedId) == null) selectedId = null

    val motion = MaterialTheme.motionScheme
    Surface(color = Kc.listBackground) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            // Телефон в ландшафте: высоты мало — компактная раскладка без перекрытий
            val compactHeight = maxHeight < 480.dp
            if (wide) {
                LaunchedEffect(Unit) {
                    if (selectedId == null) selectedId = store.piles.firstOrNull()?.id
                }
                val listWidth = when {
                    compactHeight -> (maxWidth * 0.42f).coerceIn(300.dp, 400.dp)
                    maxWidth < 1000.dp -> maxWidth / 2
                    else -> 420.dp
                }
                val listPane: @Composable () -> Unit = {
                    PileListPane(
                        store = store,
                        selectedId = selectedId,
                        onSelect = { selectedId = it },
                        compactHeight = compactHeight,
                        modifier = Modifier.width(listWidth).fillMaxHeight(),
                    )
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
                            val pile = store.get(id)
                            if (pile == null) EmptyDetail(listOnRight)
                            else PileDetailPane(
                                store = store,
                                pileId = pile.id,
                                showBack = false,
                                compactHeight = compactHeight,
                                onBack = {},
                                onDeleted = { selectedId = null },
                            )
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
                    val pile = store.get(id)
                    if (pile == null) {
                        PileListPane(
                            store = store,
                            selectedId = null,
                            onSelect = { selectedId = it },
                            compactHeight = compactHeight,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        PileDetailPane(
                            store = store,
                            pileId = pile.id,
                            showBack = true,
                            compactHeight = compactHeight,
                            onBack = { selectedId = null },
                            onDeleted = { selectedId = null },
                        )
                    }
                }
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
