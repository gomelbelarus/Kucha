package by.kucha.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Цвета поверхностей с учётом темы и уровня контраста.
 *  - Светлая тема: серый фон, белые карточки с тонкой рамкой, насыщенные «главные» карточки.
 *  - Средний контраст: рамки появляются и в тёмной теме.
 *  - Высокий контраст: рамки толще и темнее (outline вместо outlineVariant).
 */
object Kc {
    val light: Boolean
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface.luminance() > 0.5f

    val contrast: ContrastLevel
        @Composable @ReadOnlyComposable get() = LocalContrastLevel.current

    /** Фон экрана со списком (и всего окна). */
    val listBackground: Color
        @Composable @ReadOnlyComposable get() =
            if (light) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer

    /** Фон панели бурта. */
    val detailBackground: Color
        @Composable @ReadOnlyComposable get() =
            if (light) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface

    /** Обычная карточка. */
    val card: Color
        @Composable @ReadOnlyComposable get() =
            if (light) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHigh

    /** Рамка карточки: в светлой теме всегда, в тёмной — при повышенном контрасте. */
    val cardBorder: BorderStroke?
        @Composable @ReadOnlyComposable get() = when (contrast) {
            ContrastLevel.High -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            ContrastLevel.Medium -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ContrastLevel.Standard -> if (light) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
        }
}
