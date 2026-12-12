package by.kucha.app.ui

import android.animation.ValueAnimator
import android.text.format.Formatter
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.R
import by.kucha.app.update.UpdateController
import by.kucha.app.update.UpdateState
import kotlinx.coroutines.launch

/** Подключает нижнюю шторку обновления к общему состоянию [UpdateController]. */
@Composable
fun UpdateSheetHost() {
    val state by UpdateController.state.collectAsState()
    val context = LocalContext.current
    val haptics = rememberHaptics()
    UpdateSheet(
        state = state,
        installedVersion = UpdateController.installedVersion,
        onDismiss = { UpdateController.dismiss() },
        onDownload = { haptics.confirm(); UpdateController.startDownload(context) },
        onIgnore = { haptics.tap(); UpdateController.ignore(context) },
        onCancel = { haptics.reject(); UpdateController.cancelDownload() },
        onInstall = { haptics.confirm(); UpdateController.install(context) },
    )
}

/**
 * Окно обновления — модальная нижняя шторка, как в GomelBus:
 *  - «ДОСТУПНО ОБНОВЛЕНИЕ»: иконка, заголовок проявляется по буквам, УСТАНОВЛЕНО → НОВОЕ, размер,
 *    «ИЗМЕНЕНИЯ В НОВОЙ ВЕРСИИ:», кнопки «Обновить», «Игнорировать», «Позже»;
 *  - «ЗАГРУЗКА ОБНОВЛЕНИЯ…»: объём, проценты, волнистый индикатор, скорость и оставшееся время, «Отмена»;
 *  - «ОБНОВЛЕНИЕ ЗАГРУЖЕНО»: «Установить» / «Позже»;
 *  - ошибка загрузки: «Повторить» / «Позже».
 * Во время загрузки шторку нельзя смахнуть или закрыть «назад» — только «Отмена».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateSheet(
    state: UpdateState,
    installedVersion: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onIgnore: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
) {
    val visible = state is UpdateState.Available || state is UpdateState.Downloading ||
        state is UpdateState.Ready || state is UpdateState.DownloadError
    if (!visible) return
    val downloading = state is UpdateState.Downloading
    val latestDownloading by rememberUpdatedState(downloading)
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !latestDownloading },
    )
    val scope = rememberCoroutineScope()
    val close: (() -> Unit) -> Unit = { action -> scope.launch { sheet.hide(); action() } }
    val context = LocalContext.current
    val config = LocalConfiguration.current

    ModalBottomSheet(
        onDismissRequest = { if (!downloading) onDismiss() },
        sheetState = sheet,
        sheetGesturesEnabled = !downloading,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !downloading, shouldDismissOnClickOutside = !downloading),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetMaxWidth = 640.dp,
        dragHandle = { if (!downloading) BottomSheetDefaults.DragHandle() else Spacer(Modifier.height(28.dp)) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = (config.screenHeightDp * 0.86f).dp)
                .animateContentSize(tween(420))
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (val s = state) {
                is UpdateState.Available -> {
                    // Информационная часть прокручивается на маленьких экранах, кнопки всегда видны
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                                Icon(
                                    painterResource(R.drawable.ic_launcher_monochrome),
                                    contentDescription = "Значок приложения «Бурт»",
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            UpdateHeading("ДОСТУПНО ОБНОВЛЕНИЕ", start = sheet.currentValue == SheetValue.Expanded, modifier = Modifier.fillMaxWidth())
                        }
                        UpdateCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp), spacing = 8.dp) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VersionColumn("УСТАНОВЛЕНО", installedVersion, accent = false, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                VersionColumn("НОВОЕ", s.info.version, accent = true, modifier = Modifier.weight(1f))
                            }
                            if (s.info.sizeBytes > 0) {
                                HorizontalDivider()
                                SecondaryText(
                                    "РАЗМЕР ОБНОВЛЕНИЯ: ${Formatter.formatShortFileSize(context, s.info.sizeBytes)}",
                                    Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                                )
                            }
                        }
                        if (s.info.notes.isNotEmpty()) {
                            Text(
                                "ИЗМЕНЕНИЯ В НОВОЙ ВЕРСИИ:",
                                Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            ReleaseNotes(s.info.notes)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onDownload, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("Обновить", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { close(onIgnore) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Игнорировать")
                            }
                            OutlinedButton(onClick = { close(onDismiss) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Позже")
                            }
                        }
                    }
                }

                is UpdateState.Downloading -> {
                    SheetTitle("ЗАГРУЗКА ОБНОВЛЕНИЯ…", "Бурт ${s.info.version}")
                    UpdateCard {
                        val fraction = if (s.total > 0) (s.read.toFloat() / s.total).coerceIn(0f, 1f) else null
                        val animated by animateFloatAsState(fraction ?: 0f, tween(250), label = "downloadProgress")
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                when {
                                    s.read == 0L -> "Подключение…"
                                    s.total > 0 -> "${bytes(s.read)} из ${bytes(s.total)}"
                                    else -> bytes(s.read)
                                },
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (fraction != null && s.read > 0) Text(
                                "${(fraction * 100).toInt()} %",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (s.read == 0L || fraction == null) LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        else LinearWavyProgressIndicator(progress = { animated }, modifier = Modifier.fillMaxWidth())
                        if (s.speedBps > 0) SecondaryText(
                            if (s.etaSec >= 0) "${bytes(s.speedBps)}/с · Осталось ${remaining(s.etaSec)}"
                            else "${bytes(s.speedBps)}/с"
                        )
                    }
                    OutlinedButton(onClick = onCancel, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Отмена", style = MaterialTheme.typography.titleMedium)
                    }
                }

                is UpdateState.Ready -> {
                    SheetTitle("ОБНОВЛЕНИЕ ЗАГРУЖЕНО", "Бурт ${s.info.version}")
                    Button(onClick = onInstall, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Установить", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = { close(onDismiss) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Позже")
                    }
                }

                is UpdateState.DownloadError -> {
                    SheetTitle("НЕ УДАЛОСЬ СКАЧАТЬ ОБНОВЛЕНИЕ", null)
                    SecondaryText(
                        "Проверьте подключение и повторите загрузку. Если файл повреждён или не соответствует приложению, установка не предлагается.",
                        Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    )
                    Button(onClick = onDownload, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Повторить", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = { close(onDismiss) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Позже")
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String?) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (subtitle != null) SecondaryText(subtitle, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun VersionColumn(label: String, version: String, accent: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label, Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            version, Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleLarge,
            color = if (accent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UpdateCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    spacing: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

@Composable
private fun SecondaryText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = textAlign)
}

private const val NOTES_LINES = 6
private val NOTES_LINE_HEIGHT = 20.sp

/**
 * Список изменений: высота ровно на шесть строк (с учётом системного размера шрифта),
 * короткий список — по центру, длинный прокручивается. Перед каждым пунктом — видимый дефис.
 */
@Composable
private fun ReleaseNotes(notes: List<String>) {
    val height = with(LocalDensity.current) { (NOTES_LINE_HEIGHT * NOTES_LINES).toDp() } + 32.dp
    Surface(
        Modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), contentAlignment = Alignment.CenterStart) {
            Column(Modifier.fillMaxWidth().heightIn(min = height - 32.dp), verticalArrangement = Arrangement.Center) {
                notes.forEach { item ->
                    Text(
                        "- $item",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = NOTES_LINE_HEIGHT),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Время проявления заголовка целиком; буквы проявляются слева направо, текст не «прыгает». */
private const val HEADING_DURATION_MS = 4000
private const val GLYPH_FADE_MS = 420

private fun glyphAlpha(index: Int, count: Int, elapsedMs: Float): Float {
    if (count <= 1) return 1f
    val start = index.toFloat() / (count - 1) * (HEADING_DURATION_MS - GLYPH_FADE_MS)
    return FastOutSlowInEasing.transform(((elapsedMs - start) / GLYPH_FADE_MS).coerceIn(0f, 1f))
}

@Composable
private fun UpdateHeading(text: String, start: Boolean, modifier: Modifier = Modifier) {
    val animations = remember { ValueAnimator.areAnimatorsEnabled() }
    val elapsed = remember(text) { Animatable(if (animations) 0f else HEADING_DURATION_MS.toFloat()) }
    LaunchedEffect(text, start, animations) {
        when {
            !animations -> elapsed.snapTo(HEADING_DURATION_MS.toFloat())
            start -> elapsed.animateTo(HEADING_DURATION_MS.toFloat(), tween(HEADING_DURATION_MS, easing = LinearEasing))
            else -> elapsed.snapTo(0f)
        }
    }
    val color = MaterialTheme.colorScheme.onSurface
    val painted = buildAnnotatedString {
        text.forEachIndexed { i, ch ->
            withStyle(SpanStyle(color = color.copy(alpha = color.alpha * glyphAlpha(i, text.length, elapsed.value)))) { append(ch) }
        }
    }
    Text(painted, modifier, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Normal, textAlign = TextAlign.Center)
}

@Composable
private fun bytes(value: Long): String = Formatter.formatShortFileSize(LocalContext.current, value)

private fun remaining(seconds: Long): String = when {
    seconds >= 3600 -> "${(seconds + 3599) / 3600} ч"
    seconds >= 60 -> "${(seconds + 59) / 60} мин"
    else -> "$seconds с"
}
