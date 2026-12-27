package by.kucha.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.data.correctionLabel
import by.kucha.app.data.filterDecimal
import by.kucha.app.data.parseDecimal

/**
 * Кнопка «Корректировка» в карточке «Всего в бурте» — справа от заголовка.
 * Контурная «таблетка» в цвет карточки, чтобы не спорить с крупной цифрой.
 */
@Composable
internal fun CorrectionButton(contentColor: Color, compact: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Surface(
        onClick = { haptics.tap(); onClick() },
        modifier = modifier.heightIn(min = if (compact) 32.dp else 36.dp),
        shape = CircleShape,
        color = contentColor.copy(alpha = 0.12f),
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.5f)),
    ) {
        Row(
            Modifier.padding(horizontal = if (compact) 12.dp else 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("±", fontSize = if (compact) 16.sp else 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Text(
                "Корректировка",
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

/** Мелкая отметка «скорректировано» под итогом карточки. */
@Composable
internal fun CorrectedMark(text: String, compact: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        modifier = modifier.padding(top = 2.dp),
        maxLines = 1,
    )
}

/**
 * Окно корректировки: сначала выбор «Прибавление» или «Вычитание», затем ввод значения в тоннах.
 * [calc] — масса по расчёту, [correction] — текущая корректировка; итог не уходит ниже нуля.
 */
@Composable
internal fun CorrectionDialog(
    calc: Double,
    correction: Double,
    format: (Double) -> String,
    onApply: (Double) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    // 0 — выбор действия, +1 — прибавление, −1 — вычитание
    var sign by rememberSaveable { mutableStateOf(0) }
    var value by rememberSaveable { mutableStateOf("") }
    val amount = parseDecimal(value)
    val current = (calc + correction).coerceAtLeast(0.0)
    val result = (current + sign * amount).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = { Text("±", fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
        title = {
            AnimatedContent(sign, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }, label = "corrTitle") {
                Text(
                    when (it) { 1 -> "Прибавление"; -1 -> "Вычитание"; else -> "Корректировка" },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        },
        text = {
            AnimatedContent(
                sign,
                transitionSpec = {
                    val dir = if (targetState != 0) 1 else -1
                    (slideInHorizontally(tween(280)) { w -> dir * w / 4 } + fadeIn(tween(280))) togetherWith
                        (slideOutHorizontally(tween(200)) { w -> -dir * w / 4 } + fadeOut(tween(160)))
                },
                label = "corrBody",
            ) { s ->
                if (s == 0) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (correction != 0.0) "По расчёту ${format(calc)} т · корректировка ${correctionLabel(correction, format)}"
                            else "Скорректируйте общее количество: прибавьте или вычтите массу",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { haptics.tap(); sign = 1 },
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                contentPadding = ButtonDefaults.ContentPadding,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("Прибавление", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                            FilledTonalButton(
                                onClick = { haptics.tap(); sign = -1 },
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                contentPadding = ButtonDefaults.ContentPadding,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("\u2212", fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("Вычитание", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                    }
                } else {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = filterDecimal(it, intDigits = 6, fracDigits = 3) },
                            label = { androidx.compose.material3.Text(if (s > 0) "Сколько прибавить, т" else "Сколько вычесть, т", maxLines = 1) },
                            prefix = { androidx.compose.material3.Text(if (s > 0) "+ " else "\u2212 ", fontWeight = FontWeight.Bold) },
                            suffix = { androidx.compose.material3.Text(" т") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (amount > 0) { haptics.confirm(); onApply(s * amount) }
                            }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Итог: ${format(current)} т → ${format(result)} т",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                sign != 0 -> TextButton(
                    enabled = amount > 0,
                    onClick = { haptics.confirm(); onApply(sign * amount) },
                ) { Text(if (sign > 0) "Прибавить" else "Вычесть", maxLines = 1) }
                correction != 0.0 -> TextButton(onClick = { haptics.confirm(); onReset() }) { Text("Сбросить", maxLines = 1) }
            }
        },
        dismissButton = {
            if (sign != 0) TextButton(onClick = { haptics.tap(); sign = 0; value = "" }) { Text("Назад", maxLines = 1) }
            else TextButton(onClick = { haptics.tap(); onDismiss() }) { Text("Отмена", maxLines = 1) }
        },
    )
}
