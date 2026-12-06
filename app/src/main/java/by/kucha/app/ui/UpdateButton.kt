package by.kucha.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import by.kucha.app.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private sealed interface Bubble {
    data class Toast(val text: String, val ok: Boolean) : Bubble
    data class Update(val info: Updater.CheckResult.Available) : Bubble
    data class Progress(val info: Updater.CheckResult.Available, val progress: Float, val text: String) : Bubble
}

/** Проверяем при запуске один раз за жизнь процесса (не при каждом повороте экрана). */
private var autoChecked = false

/** Та же «пружинистая» анимация появления всплывашки, что и в версии 1.2. */
private fun bubbleEnter(origin: TransformOrigin) =
    scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f), initialScale = 0.6f, transformOrigin = origin) + fadeIn()

private fun bubbleExit(origin: TransformOrigin) =
    scaleOut(targetScale = 0.8f, transformOrigin = origin) + fadeOut()

/**
 * Строка с кнопкой «Проверить обновления» (анимации как в 1.2), но всплывашки
 * встроены в разметку, а не висят поверх экрана — поэтому ничего не перекрывают:
 *  - короткое сообщение («Вы используете актуальную версию») появляется слева от кнопки, в её строке;
 *  - карточка «Установить обновление?» и прогресс загрузки появляются под кнопкой
 *    и плавно раздвигают содержимое ниже.
 *  - при запуске приложение само проверяет обновления (в кнопке крутится индикатор).
 *
 * @param title необязательный заголовок слева (в ландшафте — название приложения).
 */
@Composable
fun UpdateHeader(modifier: Modifier = Modifier, title: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val preview = LocalInspectionMode.current
    val rotation = remember { Animatable(0f) }
    var checking by remember { mutableStateOf(false) }
    var justChecked by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf<Bubble?>(null) }

    // Видимость отдельно для сообщения и для карточки — у каждой своя анимация
    val toastVisible = remember { MutableTransitionState(false) }
    val cardVisible = remember { MutableTransitionState(false) }
    var shownToast by remember { mutableStateOf<Bubble.Toast?>(null) }
    var shownCard by remember { mutableStateOf<Bubble?>(null) }

    LaunchedEffect(bubble) {
        when (val b = bubble) {
            is Bubble.Toast -> { shownToast = b; toastVisible.targetState = true; cardVisible.targetState = false }
            is Bubble.Update, is Bubble.Progress -> { shownCard = b; cardVisible.targetState = true; toastVisible.targetState = false }
            null -> { toastVisible.targetState = false; cardVisible.targetState = false }
        }
        if (bubble is Bubble.Toast) {
            delay(2600)
            bubble = null
        }
    }
    // Пока идёт проверка, стрелка крутится непрерывно, затем мягко «доезжает» до целого оборота
    LaunchedEffect(checking) {
        if (checking) {
            while (true) {
                rotation.animateTo(rotation.value + 360f, tween(900, easing = LinearEasing))
            }
        } else {
            val target = kotlin.math.ceil(rotation.value / 360f) * 360f
            rotation.animateTo(target, spring(dampingRatio = 0.5f, stiffness = 180f))
        }
    }
    LaunchedEffect(justChecked) {
        if (justChecked) { delay(1500); justChecked = false }
    }

    // Проверка при запуске
    LaunchedEffect(Unit) {
        if (autoChecked || preview) return@LaunchedEffect
        autoChecked = true
        delay(700)
        checking = true
        val started = System.currentTimeMillis()
        val r = Updater.check()
        val elapsed = System.currentTimeMillis() - started
        if (elapsed < 1200) delay(1200 - elapsed)
        checking = false
        when (r) {
            is Updater.CheckResult.Available -> if (bubble == null) { haptics.confirm(); bubble = Bubble.Update(r) }
            Updater.CheckResult.UpToDate -> justChecked = true // короткая галочка в кнопке, без текста
            else -> Unit // без сети при старте молчим
        }
    }

    fun check() {
        if (checking || bubble is Bubble.Progress) return
        haptics.tap()
        checking = true
        scope.launch {
            val started = System.currentTimeMillis()
            val r = Updater.check()
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 1100) delay(1100 - elapsed) // чтобы «червяк» успел пробежать
            checking = false
            bubble = when (r) {
                Updater.CheckResult.UpToDate -> { haptics.confirm(); Bubble.Toast("Вы используете актуальную версию", true) }
                Updater.CheckResult.NotConfigured -> { haptics.tick(); Bubble.Toast("Источник обновлений не указан", false) }
                is Updater.CheckResult.Error -> { haptics.reject(); Bubble.Toast(r.message, false) }
                is Updater.CheckResult.Available -> { haptics.confirm(); Bubble.Update(r) }
            }
        }
    }

    fun install(info: Updater.CheckResult.Available) {
        haptics.confirm()
        if (!Updater.canInstall(context)) {
            Updater.openInstallPermissionSettings(context)
            bubble = Bubble.Toast("Разрешите установку и нажмите ещё раз", false)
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

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Заголовок и сообщение делят место слева от кнопки; сообщение может лечь поверх заголовка
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                // «Червяк» — волнистая бегущая линия, пока идёт проверка обновлений.
                // Живёт в строке кнопки, поэтому ничего не сдвигает и не перекрывает.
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
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = toastVisible,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enter = bubbleEnter(TransformOrigin(1f, 0.5f)),
                    exit = bubbleExit(TransformOrigin(1f, 0.5f)),
                ) {
                    shownToast?.let { ToastBubble(it, onClick = { haptics.tap(); bubble = null }) }
                }
            }

            // «Добавить плитку в шторку» (Android 13+, пока плитка не добавлена)
            AddTileButton()

            FilledTonalIconButton(
                onClick = {
                    when (val b = bubble) {
                        is Bubble.Update -> install(b.info)
                        else -> check()
                    }
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(40.dp),
            ) {
                AnimatedContent(
                    targetState = if (justChecked && !checking) 2 else 0,
                    transitionSpec = { (scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "updIcon",
                ) { st ->
                    when (st) {
                        2 -> Icon(Icons.Filled.Check, contentDescription = "Актуальная версия", modifier = Modifier.size(20.dp))
                        else -> Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Проверить обновления",
                            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation.value },
                        )
                    }
                }
            }
        }

        // Карточка обновления — под кнопкой, раздвигает содержимое, а не закрывает его
        AnimatedVisibility(
            visibleState = cardVisible,
            enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 400f), expandFrom = Alignment.Top) +
                bubbleEnter(TransformOrigin(1f, 0f)),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + bubbleExit(TransformOrigin(1f, 0f)),
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.TopEnd) {
                when (val b = shownCard) {
                    is Bubble.Update -> UpdateBubble(
                        info = b.info,
                        onInstall = { install(b.info) },
                        onClose = { haptics.tap(); bubble = null },
                    )
                    is Bubble.Progress -> ProgressBubble(b)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun ToastBubble(b: Bubble.Toast, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(end = 8.dp).widthIn(max = 300.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (b.ok) Icons.Filled.CheckCircle else Icons.Filled.Info,
                contentDescription = null,
                tint = if (b.ok) MaterialTheme.colorScheme.inversePrimary else MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(b.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        shadowElevation = 4.dp,
        modifier = Modifier.widthIn(max = 340.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f, fill = false)) {
                    Text("Установить обновление?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Версия ${info.version}${sizeMb(info.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Закрыть") }
            }
            if (info.changes.isNotEmpty()) {
                // Журнал изменений (из CHANGELOG.md → описание релиза)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(end = 8.dp, top = 2.dp, bottom = 6.dp).fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Что нового", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        info.changes.forEach { item ->
                            Row {
                                Text("•", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(item, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onInstall, shapes = ButtonDefaults.shapes()) {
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
        shadowElevation = 4.dp,
        modifier = Modifier.width(260.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Версия ${b.info.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LinearWavyProgressIndicator(progress = { b.progress })
            Text(b.text, style = MaterialTheme.typography.bodySmall)
        }
    }
}
