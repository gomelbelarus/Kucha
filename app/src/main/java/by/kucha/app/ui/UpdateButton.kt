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
 * Строка с кнопкой «Проверить обновления».
 *  - пока идёт проверка — бежит волнистый «червяк», стрелка крутится;
 *  - результат ручной проверки — короткая надпись «ЭТА ВЕРСИЯ АКТУАЛЬНА» / «НЕВОЗМОЖНО ПРОВЕРИТЬ»
 *    (плавно появляется и исчезает, как в GomelBus);
 *  - доступное обновление открывает нижнюю шторку [UpdateSheetHost].
 *
 * @param title необязательный заголовок слева (в ландшафте — название приложения).
 */
@Composable
fun UpdateHeader(modifier: Modifier = Modifier, title: String? = null) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val preview = LocalInspectionMode.current
    val state by UpdateController.state.collectAsState()
    val checking = state is UpdateState.Checking
    val rotation = remember { Animatable(0f) }
    var justChecked by remember { mutableStateOf(false) }

    // Проверка при запуске (один раз за процесс)
    LaunchedEffect(Unit) { if (!preview) UpdateController.autoCheck(context) }

    // Пока идёт проверка, стрелка крутится непрерывно, затем мягко «доезжает» до целого оборота
    LaunchedEffect(checking) {
        if (checking) {
            while (true) rotation.animateTo(rotation.value + 360f, tween(900, easing = LinearEasing))
        } else {
            val target = kotlin.math.ceil(rotation.value / 360f) * 360f
            rotation.animateTo(target, spring(dampingRatio = 0.5f, stiffness = 180f))
        }
    }
    // Отклик на результат
    LaunchedEffect(state) {
        when (state) {
            UpdateState.UpToDate -> { haptics.confirm(); justChecked = true; delay(2600); UpdateController.clearNotice() }
            UpdateState.CheckError -> { haptics.reject(); delay(2600); UpdateController.clearNotice() }
            is UpdateState.Available -> haptics.confirm()
            else -> Unit
        }
    }
    LaunchedEffect(justChecked) { if (justChecked) { delay(1500); justChecked = false } }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                // «Червяк» — волнистая бегущая линия, пока идёт проверка обновлений
                androidx.compose.animation.AnimatedVisibility(
                    visible = checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (title != null) 96.dp else 8.dp, end = 14.dp),
                    enter = expandHorizontally(spring(dampingRatio = 0.8f, stiffness = 300f), expandFrom = Alignment.End) + fadeIn(),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
                ) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    )
                }
                if (title != null) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                UpdateCheckNotice(state, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp))
            }

            // «Добавить плитку в шторку» (Android 13+, пока плитка не добавлена)
            AddTileButton()

            FilledTonalIconButton(
                onClick = {
                    haptics.tap()
                    UpdateController.check(context, manual = true)
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(40.dp),
            ) {
                AnimatedContent(
                    targetState = justChecked && !checking,
                    transitionSpec = { (scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "updIcon",
                ) { ok ->
                    if (ok) Icon(Icons.Filled.Check, contentDescription = "Актуальная версия", modifier = Modifier.size(20.dp))
                    else Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Проверить обновления",
                        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation.value },
                    )
                }
            }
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
