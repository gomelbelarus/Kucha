package by.kucha.app.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.random.Random

/**
 * Бурт в 2 яруса.
 *  - Нижний ряд вводится вручную: длина × ширина (шт).
 *  - Верхний ряд считается автоматически: (длина − 1) × (ширина − 1).
 *  - Масса = (нижний + верхний) × масса контейнера (0,5 или 1 т).
 * Пример из Excel: 15×10 + 14×9 = 276 конт. × 0,5 т = 138 т.
 */
data class Pile(
    val id: Long = Random.nextLong(),
    val name: String,
    val length: String = "",
    val width: String = "",
    val mass: Double = 1.0, // по умолчанию 1 т
    /** Корректировка общей массы, т: «+» — прибавлено, «−» — вычтено. 0 — без корректировки. */
    val correction: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val lengthValue: Long get() = length.toLongOrNull() ?: 0
    val widthValue: Long get() = width.toLongOrNull() ?: 0

    val topLength: Long get() = (lengthValue - 1).coerceAtLeast(0)
    val topWidth: Long get() = (widthValue - 1).coerceAtLeast(0)

    val bottomCount: Long get() = lengthValue * widthValue
    val topCount: Long get() = topLength * topWidth
    val totalContainers: Long get() = bottomCount + topCount

    val bottomTons: Double get() = bottomCount * mass
    val topTons: Double get() = topCount * mass
    /** Масса по расчёту (без корректировки), т. */
    val calcTons: Double get() = totalContainers * mass
    val corrected: Boolean get() = correction != 0.0
    /** Итоговая масса с учётом корректировки, т (не меньше нуля). */
    val totalTons: Double get() = (calcTons + correction).coerceAtLeast(0.0)
}

/** Подпись корректировки со знаком: «+2 т», «−1,5 т». */
fun correctionLabel(value: Double, format: (Double) -> String = { fmt(it) }): String =
    (if (value >= 0) "+" else "\u2212") + format(kotlin.math.abs(value)) + " т"

/** Округление корректировки до тысячных — чтобы не копились «хвосты» double. */
fun roundCorrection(v: Double): Double = Math.round(v * 1000.0) / 1000.0


val MASS_OPTIONS = listOf(0.5, 1.0)

private val ruSymbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU")).apply {
    groupingSeparator = '\u202F'
}

fun fmt(value: Double): String = DecimalFormat("#,##0.###", ruSymbols).format(value)
fun fmt(value: Long): String = DecimalFormat("#,##0", ruSymbols).format(value)

fun plural(n: Long, one: String, few: String, many: String): String {
    val n10 = n % 10
    val n100 = n % 100
    return when {
        n10 == 1L && n100 != 11L -> one
        n10 in 2..4 && n100 !in 12..14 -> few
        else -> many
    }
}

fun containersLabel(count: Long): String =
    "${fmt(count)} ${plural(count, "контейнер", "контейнера", "контейнеров")}"

fun Pile.shareText(): String = buildString {
    appendLine(name)
    appendLine("Нижний ряд: ${fmt(lengthValue)} × ${fmt(widthValue)} = ${fmt(bottomCount)} конт.")
    appendLine("Верхний ряд: ${fmt(topLength)} × ${fmt(topWidth)} = ${fmt(topCount)} конт.")
    appendLine("Масса контейнера: ${fmt(mass)} т")
    if (corrected) appendLine("Корректировка: ${correctionLabel(correction)}")
    append("Всего: ${fmt(totalContainers)} конт. = ${fmt(totalTons)} т")
}
