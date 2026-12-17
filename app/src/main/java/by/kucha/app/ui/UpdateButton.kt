package by.kucha.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.update.UpdateController
import by.kucha.app.update.UpdateState
import kotlinx.coroutines.delay

/**
 * Строка заголовка: время суток и погода слева, «червяк» проверки обновлений, кнопки «Добавить плитку» и «Настройки».
 *  - пока идёт проверка — бежит волнистый «червяк»;
 *  - результат ручной проверки — короткая надпись «ЭТА ВЕРСИЯ АКТУАЛЬНА» / «НЕВОЗМОЖНО ПРОВЕРИТЬ»
 *    (плавно появляется и исчезает, как в GomelBus);
 *  - доступное обновление открывает нижнюю шторку [UpdateSheetHost].
 *
 * @param title необязательный заголовок слева (в ландшафте — название приложения).
 * @param bulk бурты сыпучего продукта — тогда «Поделиться» рисует их лист.
 */
@Composable
fun UpdateHeader(
    modifier: Modifier = Modifier,
    title: String? = null,
    piles: List<by.kucha.app.data.Pile> = emptyList(),
    bulk: List<by.kucha.app.data.BulkPile>? = null,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val preview = LocalInspectionMode.current
    val state by UpdateController.state.collectAsState()
    val checking = state is UpdateState.Checking

    // Отклик на результат
    LaunchedEffect(state) {
        when (state) {
            UpdateState.UpToDate -> { haptics.confirm(); delay(2600); UpdateController.clearNotice() }
            UpdateState.CheckError -> { haptics.reject(); delay(2600); UpdateController.clearNotice() }
            is UpdateState.Available -> haptics.confirm()
            else -> Unit
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = 8.dp, end = 12.dp),
                )
            }
            // Время суток, температура и осадки — слева
            if (!preview) DayWeather(Modifier.padding(start = if (title != null) 0.dp else 8.dp))

            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                // «Червяк» — волнистая бегущая линия, пока идёт проверка обновлений
                androidx.compose.animation.AnimatedVisibility(
                    visible = checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp),
                    enter = expandHorizontally(spring(dampingRatio = 0.8f, stiffness = 300f), expandFrom = Alignment.End) + fadeIn(),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
                ) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    )
                }
                UpdateCheckNotice(state, Modifier.align(Alignment.CenterEnd).padding(start = 8.dp, end = 12.dp))
            }

            // «Добавить плитку в шторку» (Android 13+, пока плитка не добавлена)
            AddTileButton()

            // «Поделиться» — картинка PNG со всеми буртами (слева от настроек)
            // В режиме «Сыпучий продукт» — лист с буртами сыпучего продукта
            if (bulk != null) ShareBulkButton(bulk, Modifier.padding(end = 8.dp))
            else ShareAllButton(piles, Modifier.padding(end = 8.dp))

            // Настройки: тема, погодные эффекты, проверка обновлений
            SettingsButton()
        }
    }
}

/** Короткая надпись о результате ручной проверки: без фона, плавно появляется (600 мс) и гаснет (800 мс). */
@Composable
private fun UpdateCheckNotice(state: UpdateState, modifier: Modifier = Modifier) {
    val message = when (state) {
        UpdateState.UpToDate -> "ЭТА ВЕРСИЯ АКТУАЛЬНА"
        UpdateState.CheckError -> "НЕВОЗМОЖНО ПРОВЕРИТЬ"
        else -> null
    }
    var last by remember { mutableStateOf(message) }
    SideEffect { if (message != null) last = message }
    androidx.compose.animation.AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn(tween(600, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(800, easing = FastOutSlowInEasing)),
    ) {
        Text(
            message ?: last.orEmpty(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.4.sp),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}
