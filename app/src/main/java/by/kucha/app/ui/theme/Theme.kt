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
import androidx.compose.runtime.Composable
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

/**
 * Material 3 Expressive + динамические цвета (Material You).
 *  - Схема строится системой из обоев / выбранной темы телефона (Android 12+).
 *  - На Android 14+ системная палитра уже учитывает уровень контраста (стандартный, средний,
 *    высокий) — мы пересобираем схему при его изменении, а дополнительно усиливаем рамки
 *    и разделение карточек (см. [Kc]).
 *  - Светлая/тёмная тема переключается автоматически вслед за системой.
 */
@Composable
fun KuchaTheme(
    colorScheme: ColorScheme? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val contrast = rememberSystemContrast()
    val level = when {
        contrast >= 0.75f -> ContrastLevel.High
        contrast >= 0.25f -> ContrastLevel.Medium
        else -> ContrastLevel.Standard
    }
    // Ключи: тема, контраст и конфигурация (смена обоев/палитры приходит как изменение конфигурации)
    val config = LocalConfiguration.current
    val scheme = colorScheme ?: remember(dark, contrast, config) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    CompositionLocalProvider(LocalContrastLevel provides level) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
