package by.kucha.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import by.kucha.app.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Состояние «пилюли» обновлений. */
private sealed interface Pill {
    data object Idle : Pill
    data object Checking : Pill
    data object CheckedOk : Pill                                   // тихая проверка при запуске: просто ✓
    data class Message(val text: String, val ok: Boolean) : Pill
    data class Available(val info: Updater.CheckResult.Available) : Pill
    data class Downloading(val info: Updater.CheckResult.Available, val progress: Float) : Pill
    data object Installing : Pill
}

/** Проверяем при запуске один раз за жизнь процесса (не при каждом повороте экрана). */
private var startupChecked = false

/**
 * Кнопка обновлений, которая «вырастает» в пилюлю влево, в своей строке над пирамидой —
 * поэтому сообщения никогда не перекрывают изображение.
 *
 *  - при запуске приложение само проверяет обновления (кнопка крутится);
 *  - есть обновление → пилюля «Установить обновление X?», тап — скачивание и установка;
 *  - ручная проверка без обновлений → «Вы используете актуальную версию».
 */
@Composable
fun UpdateButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val preview = LocalInspectionMode.current
    val rotation = remember { Animatable(0f) }
    var state by remember { mutableStateOf<Pill>(Pill.Idle) }

    // Автоматически сворачиваем короткие сообщения
    LaunchedEffect(state) {
        when (state) {
            is Pill.Message -> { delay(2800); state = Pill.Idle }
            Pill.CheckedOk -> { delay(1600); state = Pill.Idle }
            else -> Unit
        }
    }

    // Проверка при запуске
    LaunchedEffect(Unit) {
        if (startupChecked || preview) return@LaunchedEffect
        startupChecked = true
        delay(600)
        state = Pill.Checking
        val r = Updater.check()
        if (state != Pill.Checking) return@LaunchedEffect
        state = when (r) {
            is Updater.CheckResult.Available -> { haptics.confirm(); Pill.Available(r) }
            Updater.CheckResult.UpToDate -> Pill.CheckedOk
            else -> Pill.Idle // без сети / не настроено — при старте молчим
        }
    }

    fun check() {
        if (state == Pill.Checking || state is Pill.Downloading || state == Pill.Installing) return
        haptics.tap()
        scope.launch { rotation.animateTo(rotation.value + 360f, spring(dampingRatio = 0.5f, stiffness = 180f)) }
        state = Pill.Checking
        scope.launch {
            val started = System.currentTimeMillis()
            val r = Updater.check()
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 700) delay(700 - elapsed)
            state = when (r) {
                Updater.CheckResult.UpToDate -> { haptics.confirm(); Pill.Message("Вы используете актуальную версию", true) }
                Updater.CheckResult.NotConfigured -> { haptics.tick(); Pill.Message("Источник обновлений не указан", false) }
                is Updater.CheckResult.Error -> { haptics.reject(); Pill.Message(r.message, false) }
                is Updater.CheckResult.Available -> { haptics.confirm(); Pill.Available(r) }
            }
        }
    }

    fun install(info: Updater.CheckResult.Available) {
        haptics.confirm()
        if (!Updater.canInstall(context)) {
            Updater.openInstallPermissionSettings(context)
            state = Pill.Message("Разрешите установку и нажмите ещё раз", false)
            scope.launch { delay(3000); if (state is Pill.Message || state == Pill.Idle) state = Pill.Available(info) }
            return
        }
        scope.launch {
            runCatching {
                state = Pill.Downloading(info, 0f)
                val apk = Updater.download(context, info.apkUrl) { p -> state = Pill.Downloading(info, p) }
                state = Pill.Installing
                Updater.install(context, apk)
                delay(5000)
                if (state == Pill.Installing) state = Pill.Idle
            }.onFailure {
                haptics.reject()
                state = Pill.Message("Не удалось скачать обновление", false)
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val s = state
    val container by animateColorAsState(
        when (s) {
            is Pill.Available, is Pill.Downloading, Pill.Installing -> scheme.primaryContainer
            is Pill.Message -> if (s.ok) scheme.tertiaryContainer else scheme.surfaceContainerHighest
            Pill.CheckedOk -> scheme.tertiaryContainer
            else -> scheme.secondaryContainer
        },
        label = "pillColor",
    )
    val content = when (s) {
        is Pill.Available, is Pill.Downloading, Pill.Installing -> scheme.onPrimaryContainer
        is Pill.Message, Pill.CheckedOk -> if (s is Pill.Message && !s.ok) scheme.onSurface else scheme.onTertiaryContainer
        else -> scheme.onSecondaryContainer
    }

    val label: String? = when (s) {
        is Pill.Message -> s.text
        is Pill.Available -> "Установить обновление ${s.info.version}?"
        is Pill.Downloading -> "Загрузка ${(s.progress * 100).toInt()}%"
        Pill.Installing -> "Установка…"
        else -> null
    }
    var lastLabel by remember { mutableStateOf("") }
    if (label != null) lastLabel = label

    val pillClick: (() -> Unit)? = when (s) {
        is Pill.Available -> ({ install(s.info) })
        is Pill.Message -> ({ haptics.tap(); state = Pill.Idle })
        else -> null
    }

    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier.height(44.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Крестик «не сейчас» для предложения обновиться
            AnimatedVisibility(
                visible = s is Pill.Available,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable { haptics.tap(); state = Pill.Idle },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Close, contentDescription = "Не сейчас", modifier = Modifier.size(18.dp)) }
            }

            // Текст «вырастает» из кнопки влево
            AnimatedVisibility(
                visible = label != null,
                modifier = Modifier.weight(1f, fill = false),
                enter = expandHorizontally(spring(dampingRatio = 0.75f, stiffness = 380f), expandFrom = Alignment.End) + fadeIn(),
                exit = shrinkHorizontally(spring(dampingRatio = 1f, stiffness = 500f), shrinkTowards = Alignment.End) + fadeOut(),
            ) {
                PillText(lastLabel, pillClick, startPadding = if (s is Pill.Available) 0.dp else 18.dp)
            }

            // Круглая кнопка справа — всегда на месте
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        when (s) {
                            is Pill.Available -> install(s.info)
                            else -> check()
                        }
                    }
                    .semantics { contentDescription = "Проверить обновления" },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = s.iconKey(),
                    transitionSpec = { (scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "pillIcon",
                ) { key ->
                    when (key) {
                        "checking", "installing" -> LoadingIndicator(Modifier.size(30.dp), color = content)
                        "downloading" -> CircularWavyProgressIndicator(
                            progress = { (state as? Pill.Downloading)?.progress ?: 1f },
                            modifier = Modifier.size(26.dp),
                            color = content,
                        )
                        "ok" -> Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        "info" -> Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                        "available" -> Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(24.dp))
                        else -> Icon(
                            Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation.value },
                        )
                    }
                }
            }
        }
    }
}

private fun Pill.iconKey(): String = when (this) {
    Pill.Checking -> "checking"
    Pill.Installing -> "installing"
    is Pill.Downloading -> "downloading"
    Pill.CheckedOk -> "ok"
    is Pill.Message -> if (ok) "ok" else "info"
    is Pill.Available -> "available"
    Pill.Idle -> "idle"
}

@Composable
private fun PillText(text: String, onClick: (() -> Unit)?, startPadding: androidx.compose.ui.unit.Dp) {
    val base = Modifier.height(44.dp)
    Box(
        (if (onClick != null) base.clip(CircleShape).clickable(onClick = onClick) else base)
            .padding(start = startPadding, end = 2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pillText",
        ) { t ->
            Text(
                t,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
