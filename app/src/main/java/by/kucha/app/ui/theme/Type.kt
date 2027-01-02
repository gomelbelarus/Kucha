package by.kucha.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import by.kucha.app.R
import kotlin.math.exp

/**
 * Шрифт интерфейса — Inter (SIL Open Font License 1.1, см. licenses/Inter-OFL.txt).
 * Один вариативный файл (ось wght 100–900) — все начертания от Thin до Black без синтетики.
 * Файл урезан до латиницы, кириллицы, греческих букв и нужных знаков (№, ³, ×, −, ≈, стрелки).
 */
@OptIn(ExperimentalTextApi::class)
val Inter: FontFamily = FontFamily(
    listOf(100, 200, 300, 400, 500, 600, 700, 800, 900).map { w ->
        Font(
            R.font.inter,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w)),
        )
    }
)

/**
 * Межбуквенный интервал по размеру, как у San Francisco и в рекомендациях Inter
 * («dynamic metrics»): мелкий текст чуть свободнее, крупный — плотнее.
 */
private fun TextStyle.inter(): TextStyle {
    val size = fontSize
    val tracking = if (size.isSpecified) (-0.0223 + 0.185 * exp(-0.1745 * size.value)).toFloat() else 0f
    return copy(fontFamily = Inter, letterSpacing = tracking.em)
}

/** Стандартная шкала Material 3 с шрифтом Inter. */
val KuchaTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.inter(),
        displayMedium = t.displayMedium.inter(),
        displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(),
        headlineMedium = t.headlineMedium.inter(),
        headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(),
        titleMedium = t.titleMedium.inter(),
        titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(),
        bodyMedium = t.bodyMedium.inter(),
        bodySmall = t.bodySmall.inter(),
        labelLarge = t.labelLarge.inter(),
        labelMedium = t.labelMedium.inter(),
        labelSmall = t.labelSmall.inter(),
    )
}
