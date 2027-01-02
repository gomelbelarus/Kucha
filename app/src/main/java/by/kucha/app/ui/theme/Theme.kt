package by.kucha.app.ui.theme

import android.app.UiModeManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.lerp
import by.kucha.app.weather.WeatherKind
import by.kucha.app.weather.WeatherRepository
import by.kucha.app.weather.weatherTint
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** Уровень контраста системы: стандартный, средний, высокий. */
enum class ContrastLevel { Standard, Medium, High }

val LocalContrastLevel = staticCompositionLocalOf { ContrastLevel.Standard }

/**
 * Системная настройка контраста (Android 14+: «Цвет и контраст»), с живым обновлением.
 * На Android 12–13 такой настройки нет — всегда стандартный.
 */
@Composable
private fun rememberSystemContrast(): Float =
    if (Build.VERSION.SDK_INT >= 34) rememberSystemContrast34() else 0f

@RequiresApi(34)
@Composable
private fun rememberSystemContrast34(): Float {
    val context = LocalContext.current
    val ui = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(ui) { mutableFloatStateOf(ui?.contrast ?: 0f) }
    DisposableEffect(ui) {
        val listener = UiModeManager.ContrastChangeListener { contrast = it }
        ui?.addContrastChangeListener(context.mainExecutor, listener)
        onDispose { ui?.removeContrastChangeListener(listener) }
    }
    return contrast
}

/** Выбранная в настройках тема уже применена: true — тёмная. Нужна, например, для цвета строки состояния. */
val LocalAppDark = staticCompositionLocalOf { false }

/**
 * Material 3 Expressive + динамические цвета (Material You).
 *  - Схема строится системой из обоев / выбранной темы телефона (Android 12+).
 *  - На Android 14+ системная палитра уже учитывает уровень контраста (стандартный, средний,
 *    высокий) — мы пересобираем схему при его изменении, а дополнительно усиливаем рамки
 *    и разделение карточек (см. [Kc]).
 *  - Тема — из настроек: системная, светлая, тёмная или AMOLED.
 *  - Погодные эффекты слегка подкрашивают фон в тон погоде (кроме AMOLED).
 */
@Composable
fun KuchaTheme(
    colorScheme: ColorScheme? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val mode by AppearanceStore.get(context).mode.collectAsState()
    val dark = mode.isDark(isSystemInDarkTheme())
    val contrast = rememberSystemContrast()
    val level = when {
        contrast >= 0.75f -> ContrastLevel.High
        contrast >= 0.25f -> ContrastLevel.Medium
        else -> ContrastLevel.Standard
    }
    // Ключи: тема, контраст и конфигурация (смена обоев/палитры приходит как изменение конфигурации)
    val config = LocalConfiguration.current
    val base = colorScheme ?: remember(dark, mode, contrast, config) {
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (mode == AppThemeMode.AMOLED) amoledColors(dynamic) else dynamic
    }

    // Лёгкий оттенок погоды на фоне
    val weather by WeatherRepository.get(context).state.collectAsState()
    val kind = weather.effectiveKind
    val tintAmount = if (kind == WeatherKind.UNKNOWN || mode == AppThemeMode.AMOLED || colorScheme != null) 0f else 0.045f
    val tone by animateColorAsState(weatherTint(kind, weather.daylight, dark), tween(1800), label = "weatherTone")
    val amount by animateFloatAsState(tintAmount, tween(1800), label = "weatherAmount")
    val scheme = if (amount <= 0.0005f) base else base.copy(
        background = lerp(base.background, tone, amount),
        surface = lerp(base.surface, tone, amount),
        surfaceContainerLow = lerp(base.surfaceContainerLow, tone, amount),
        surfaceContainer = lerp(base.surfaceContainer, tone, amount),
        surfaceContainerHigh = lerp(base.surfaceContainerHigh, tone, amount),
    )

    CompositionLocalProvider(LocalContrastLevel provides level, LocalAppDark provides dark) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            typography = KuchaTypography,
            content = content,
        )
    }
}
