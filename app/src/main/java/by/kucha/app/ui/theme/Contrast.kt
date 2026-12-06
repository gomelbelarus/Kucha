package by.kucha.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Цвета поверхностей с усиленным контрастом для светлой темы.
 * В тёмной теме всё остаётся как было, в светлой — серый фон, белые карточки с тонкой
 * рамкой и насыщенные «главные» карточки и кнопки.
 */
object Kc {
    val light: Boolean
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface.luminance() > 0.5f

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

    /** Тонкая рамка карточки — только в светлой теме. */
    val cardBorder: BorderStroke?
        @Composable @ReadOnlyComposable get() =
            if (light) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
}
