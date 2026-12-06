package by.kucha.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Сколько живёт уведомление с отменой. */
const val UNDO_TIMEOUT_MS = 3000

/**
 * Показать уведомление «…удалён» с кнопкой «Отменить».
 * Само исчезает через 3 секунды (таймер виден на кольце вокруг крестика).
 */
suspend fun SnackbarHostState.showUndo(message: String): SnackbarResult {
    currentSnackbarData?.dismiss()
    // Длительность считаем сами (ровно 3 с) — системная Short/Long для этого не подходит
    return showSnackbar(message, actionLabel = "Отменить", withDismissAction = true, duration = SnackbarDuration.Indefinite)
}

/** Хост с современным уведомлением вместо стандартного прямоугольного Snackbar. */
@Composable
fun UndoSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data -> UndoSnackbar(data) }
}

@Composable
private fun UndoSnackbar(data: SnackbarData) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val appear = remember(data) { Animatable(0f) }
    val countdown = remember(data) { Animatable(1f) }
    val iconSpin = remember(data) { Animatable(-90f) }

    LaunchedEffect(data) {
        haptics.tick()
        launch { appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 420f)) }
        launch { iconSpin.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 260f)) }
        countdown.animateTo(0f, tween(UNDO_TIMEOUT_MS, easing = LinearEasing))
        data.dismiss()
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.inverseSurface,
            contentColor = scheme.inverseOnSurface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    // Выезжает снизу с пружинкой и чуть «надувается»
                    val p = appear.value
                    translationY = (1f - p) * with(density) { 56.dp.toPx() }
                    val s = 0.88f + 0.12f * p
                    scaleX = s; scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                },
        ) {
            Row(
                Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Значок в expressive-форме
                Box(
                    Modifier
                        .size(40.dp)
                        .graphicsLayer { rotationZ = iconSpin.value }
                        .clip(MaterialShapes.Cookie6Sided.toShape())
                        .background(scheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = scheme.onErrorContainer,
                        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = -iconSpin.value },
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    data.visuals.message,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                data.visuals.actionLabel?.let { label ->
                    TextButton(
                        onClick = { haptics.confirm(); data.performAction() },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.inversePrimary),
                    ) { Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
                }
                // Крестик с кольцом-таймером: кольцо «тает» за 3 секунды
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { haptics.tap(); data.dismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        progress = { countdown.value },
                        modifier = Modifier.size(32.dp),
                        color = scheme.inversePrimary,
                        trackColor = scheme.inverseOnSurface.copy(alpha = 0.16f),
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
