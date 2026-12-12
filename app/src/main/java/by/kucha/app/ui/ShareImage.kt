package by.kucha.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import by.kucha.app.data.Pile
import by.kucha.app.data.containersLabel
import by.kucha.app.data.fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Размер картинки — экран телефона 1080 × 2340 (портрет). */
private const val W = 1080
private const val H = 2340

/**
 * «Поделиться» картинкой: рисует расчёт бурта в PNG 1080 × 2340 в цветах текущей темы
 * (Material You) и открывает системное окно «Поделиться».
 */
suspend fun sharePileImage(context: Context, pile: Pile, scheme: ColorScheme) {
    val file = runCatching {
        withContext(Dispatchers.Default) {
            val bitmap = renderPileImage(pile, scheme)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            // Старые картинки больше не нужны
            dir.listFiles()?.forEach { it.delete() }
            val safe = pile.name.replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_').ifBlank { "Бурт" }
            val out = File(dir, "$safe.png")
            withContext(Dispatchers.IO) { out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            bitmap.recycle()
            out
        }
    }.getOrElse {
        Toast.makeText(context, "Не удалось подготовить картинку", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, pile.name)
        clipData = ClipData.newRawUri(pile.name, uri) // превью картинки в окне «Поделиться»
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, pile.name).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}

/** Рисует картинку расчёта. Пилюли с контуром — как в приложении. */
fun renderPileImage(pile: Pile, scheme: ColorScheme): Bitmap {
    val dark = scheme.surface.luminance() < 0.5f
    val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    val bgTop = (if (dark) scheme.surfaceContainer else scheme.surfaceContainerHigh).toArgb()
    val bgBottom = (if (dark) scheme.surface else scheme.surfaceContainerLow).toArgb()
    val onSurface = scheme.onSurface.toArgb()
    val dim = scheme.onSurfaceVariant.toArgb()
    val primary = scheme.primary.toArgb()
    val card = (if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest).toArgb()
    val outline = (if (dark) scheme.outlineVariant else scheme.outline.copy(alpha = 0.45f)).toArgb()
    val heroBg = (if (dark) scheme.primaryContainer else scheme.primary).toArgb()
    val heroFg = if (dark) scheme.onPrimaryContainer else scheme.onPrimary
    val badgeBg = scheme.secondaryContainer.toArgb()
    val badgeFg = scheme.onSecondaryContainer.toArgb()

    // Фон
    val bg = Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP) }
    c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
    // Мягкое пятно цвета темы
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.RadialGradient(
            W * 0.85f, 260f, 700f,
            scheme.primary.copy(alpha = 0.16f).toArgb(), android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
    }
    c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), glow)

    val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val bold = Typeface.create(Typeface.DEFAULT, 700, false)
    val black = Typeface.create(Typeface.DEFAULT, 900, false)

    fun paint(size: Float, color: Int, face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = align }

    fun text(s: String, x: Float, y: Float, p: TextPaint, maxWidth: Float = W - 2 * 80f) {
        val fitted = TextUtils.ellipsize(s, p, maxWidth, TextUtils.TruncateAt.END).toString()
        c.drawText(fitted, x, y, p)
    }

    val m = 72f // поля

    // Шапка
    text("БУРТ · РАСЧЁТ МАССЫ", m, 190f, paint(36f, dim, medium).apply { letterSpacing = 0.12f })
    val date = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("ru")).format(Date())
    text(pile.name, m, 312f, paint(92f, onSurface, bold))
    text("Бурт в 2 яруса · $date", m, 384f, paint(40f, dim))

    // Пирамида: верхний ряд 7, нижний 8
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = onSurface }
    val r = 30f
    val step = 86f
    val baseY = 600f
    for (i in 0 until 8) c.drawCircle(W / 2f - step * 3.5f + i * step, baseY, r, dot)
    for (i in 0 until 7) c.drawCircle(W / 2f - step * 3f + i * step, baseY - step * 0.78f, r * 0.94f, dot)

    // Пилюля «Всего в бурте»
    val hero = RectF(m - 12f, 720f, W - m + 12f, 1180f)
    val heroRadius = hero.height() / 2f
    c.drawRoundRect(hero, heroRadius, heroRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = heroBg })
    c.drawRoundRect(hero, heroRadius, heroRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = heroFg.copy(alpha = 0.45f).toArgb()
    })
    val hx = hero.left + 150f
    text("Всего в бурте", hx, 860f, paint(48f, heroFg.toArgb(), medium))
    val valuePaint = paint(200f, heroFg.toArgb(), black)
    val value = fmt(pile.totalTons)
    val valueFit = shrinkToFit(value, valuePaint, hero.width() - 300f - 120f)
    c.drawText(value, hx, 1050f, valueFit)
    c.drawText(" т", hx + valueFit.measureText(value), 1050f, paint(80f, heroFg.toArgb(), bold))
    text(containersLabel(pile.totalContainers), hx, 1120f, paint(46f, heroFg.copy(alpha = 0.85f).toArgb()))

    // Пилюли строк
    data class Line(val badge: String, val title: String, val sub: String, val value: String)
    val lines = listOf(
        Line("1", "Нижний ряд", "${fmt(pile.lengthValue)} × ${fmt(pile.widthValue)} = ${fmt(pile.bottomCount)} конт.", "${fmt(pile.bottomTons)} т"),
        Line("2", "Верхний ряд", "${fmt(pile.topLength)} × ${fmt(pile.topWidth)} = ${fmt(pile.topCount)} конт.", "${fmt(pile.topTons)} т"),
        Line("т", "Масса контейнера", "${containersLabel(pile.totalContainers)} × ${fmt(pile.mass)} т", "${fmt(pile.mass)} т"),
    )
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = card }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = outline }
    val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg }
    var top = 1250f
    lines.forEach { line ->
        val rect = RectF(m - 12f, top, W - m + 12f, top + 200f)
        c.drawRoundRect(rect, 100f, 100f, fill)
        c.drawRoundRect(rect, 100f, 100f, stroke)
        val cx = rect.left + 110f
        val cy = rect.centerY()
        c.drawCircle(cx, cy, 52f, badge)
        c.drawText(line.badge, cx, cy + 18f, paint(50f, badgeFg, bold, Paint.Align.CENTER))
        val valuePaintRow = paint(64f, primary, bold, Paint.Align.RIGHT)
        val valueWidth = valuePaintRow.measureText(line.value)
        val textX = cx + 96f
        val maxText = rect.right - 90f - valueWidth - 30f - textX
        text(line.title, textX, cy - 8f, paint(48f, onSurface, medium), maxText)
        text(line.sub, textX, cy + 50f, paint(38f, dim), maxText)
        c.drawText(line.value, rect.right - 90f, cy + 22f, valuePaintRow)
        top += 236f
    }

    // Подвал
    text("Верхний ряд считается автоматически: (длина − 1) × (ширина − 1)", W / 2f, 2040f,
        paint(34f, Color(dim).copy(alpha = 0.8f).toArgb(), regular, Paint.Align.CENTER))
    val footer = RectF(W / 2f - 330f, 2140f, W / 2f + 330f, 2240f)
    c.drawRoundRect(footer, 50f, 50f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = outline
    })
    c.drawText("Рассчитано в приложении «Бурт»", W / 2f, footer.centerY() + 13f, paint(36f, dim, medium, Paint.Align.CENTER))
    return bmp
}

private fun shrinkToFit(text: String, p: TextPaint, maxWidth: Float): TextPaint {
    while (p.measureText(text) > maxWidth && p.textSize > 60f) p.textSize -= 6f
    return p
}
