package by.kucha.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import by.kucha.app.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private sealed interface Bubble {
    data class Toast(val text: String, val ok: Boolean) : Bubble
    data class Update(val info: Updater.CheckResult.Available) : Bubble
    data class Progress(val info: Updater.CheckResult.Available, val progress: Float, val text: String) : Bubble
}

/** Не повторяем тихую проверку при каждом пересоздании экрана. */
private var autoChecked = false

/**
 * Маленькая кнопка «Проверить обновления».
 *  - нет обновлений → всплывашка «Вы используете актуальную версию»;
 *  - есть обновление → всплывашка «Установить обновление?», затем скачивание и установка.
 */
@Composable
fun UpdateButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val rotation = remember { Animatable(0f) }
    var checking by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf<Bubble?>(null) }
    val visible = remember { MutableTransitionState(false) }
    var shown by remember { mutableStateOf<Bubble?>(null) } // держим содержимое на время анимации скрытия

    LaunchedEffect(bubble) {
        if (bubble != null) shown = bubble
        visible.targetState = bubble != null
        if (bubble is Bubble.Toast) {
            delay(2600)
            bubble = null
        }
    }

    // Тихая проверка при запуске: всплывашка появится только если есть обновление
    val preview = androidx.compose.ui.platform.LocalInspectionMode.current
    LaunchedEffect(Unit) {
        if (!autoChecked && !preview) {
            autoChecked = true
            delay(1200)
            val r = Updater.check()
            if (r is Updater.CheckResult.Available && bubble == null) {
                haptics.confirm()
                bubble = Bubble.Update(r)
            }
        }
    }

    fun check() {
        if (checking) return
        haptics.tap()
        checking = true
        scope.launch { rotation.animateTo(rotation.value + 360f, spring(dampingRatio = 0.5f, stiffness = 180f)) }
        scope.launch {
            val started = System.currentTimeMillis()
            val r = Updater.check()
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 700) delay(700 - elapsed) // чтобы анимация успела «покрутиться»
            checking = false
            bubble = when (r) {
                Updater.CheckResult.UpToDate -> { haptics.confirm(); Bubble.Toast("Вы используете актуальную версию", true) }
                Updater.CheckResult.NotConfigured -> { haptics.tick(); Bubble.Toast("Источник обновлений ещё не указан", false) }
                is Updater.CheckResult.Error -> { haptics.reject(); Bubble.Toast(r.message, false) }
                is Updater.CheckResult.Available -> { haptics.confirm(); Bubble.Update(r) }
            }
        }
    }

    fun install(info: Updater.CheckResult.Available) {
        haptics.confirm()
        if (!Updater.canInstall(context)) {
            Updater.openInstallPermissionSettings(context)
            bubble = Bubble.Toast("Разрешите установку и нажмите «Установить» ещё раз", false)
            scope.launch { delay(2700); bubble = Bubble.Update(info) }
            return
        }
        scope.launch {
            runCatching {
                bubble = Bubble.Progress(info, 0f, "Загрузка…")
                val apk = Updater.download(context, info.apkUrl) { p ->
                    bubble = Bubble.Progress(info, p, "Загрузка… ${(p * 100).toInt()}%")
                }
                bubble = Bubble.Progress(info, 1f, "Установка…")
                Updater.install(context, apk)
                delay(4000)
                bubble = null
            }.onFailure {
                haptics.reject()
                bubble = Bubble.Toast("Не удалось скачать обновление", false)
            }
        }
    }

    val buttonSize = 40.dp
    val offsetY = with(LocalDensity.current) { (buttonSize + 8.dp).roundToPx() }

    Box(modifier) {
        FilledTonalIconButton(
            onClick = { check() },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(buttonSize),
        ) {
            if (checking) {
                LoadingIndicator(Modifier.size(28.dp))
            } else {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Проверить обновления",
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation.value },
                )
            }
        }

        if (visible.currentState || visible.targetState) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, offsetY),
                properties = PopupProperties(focusable = false),
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f), initialScale = 0.6f, transformOrigin = TransformOrigin(1f, 0f)) + fadeIn(),
                    exit = scaleOut(targetScale = 0.8f, transformOrigin = TransformOrigin(1f, 0f)) + fadeOut(),
                ) {
                    when (val b = shown) {
                        is Bubble.Toast -> ToastBubble(b)
                        is Bubble.Update -> UpdateBubble(
                            info = b.info,
                            onInstall = { install(b.info) },
                            onClose = { haptics.tap(); bubble = null },
                        )
                        is Bubble.Progress -> ProgressBubble(b)
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastBubble(b: Bubble.Toast) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(end = 8.dp).widthIn(max = 280.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (b.ok) Icons.Filled.CheckCircle else Icons.Filled.Info,
                contentDescription = null,
                tint = if (b.ok) MaterialTheme.colorScheme.inversePrimary else MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(b.text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun sizeMb(bytes: Long): String =
    if (bytes <= 0) "" else " · " + String.format(Locale.forLanguageTag("ru"), "%.1f МБ", bytes / 1_048_576.0)

@Composable
private fun UpdateBubble(info: Updater.CheckResult.Available, onInstall: () -> Unit, onClose: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 8.dp,
        modifier = Modifier.padding(end = 8.dp).widthIn(max = 280.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f, fill = false)) {
                    Text("Установить обновление?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Версия ${info.version}${sizeMb(info.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Закрыть") }
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onInstall, shapes = androidx.compose.material3.ButtonDefaults.shapes()) {
                Text("Установить")
            }
        }
    }
}

@Composable
private fun ProgressBubble(b: Bubble.Progress) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 8.dp,
        modifier = Modifier.padding(end = 8.dp).width(240.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Версия ${b.info.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LinearWavyProgressIndicator(progress = { b.progress })
            Text(b.text, style = MaterialTheme.typography.bodySmall)
        }
    }
}
