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
import by.kucha.app.data.plural
import by.kucha.app.BuildConfig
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
 * «Поделиться» картинкой: рисует все бурты (название и количество) в PNG 1080 × 2340
 * в цветах текущей темы (Material You) и открывает системное окно «Поделиться».
 */
suspend fun shareAllPilesImage(context: Context, piles: List<Pile>, scheme: ColorScheme) {
    val file = runCatching {
        withContext(Dispatchers.Default) {
            val bitmap = renderAllPilesImage(piles, scheme)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            // Старые картинки больше не нужны
            dir.listFiles()?.forEach { it.delete() }
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.ROOT).format(Date())
            val out = File(dir, "Бурты_$stamp.png")
            withContext(Dispatchers.IO) { out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            bitmap.recycle()
            out
        }
    }.getOrElse {
        Toast.makeText(context, "Не удалось подготовить картинку", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val title = "Бурты"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, title)
        clipData = ClipData.newRawUri(title, uri) // превью картинки в окне «Поделиться»
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}

/**
 * Картинка со всеми буртами. Пилюли с контуром — как в приложении.
 * Если буртов много, строки ужимаются; не поместившиеся сводятся в строку «и ещё N».
 */
fun renderAllPilesImage(piles: List<Pile>, scheme: ColorScheme): Bitmap {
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
    val heroBg = (if (dark) scheme.tertiaryContainer else scheme.tertiary).toArgb()
    val heroFg = if (dark) scheme.onTertiaryContainer else scheme.onTertiary
    val badgeBg = scheme.primaryContainer.toArgb()
    val badgeFg = scheme.onPrimaryContainer.toArgb()

    // Фон и мягкое пятно цвета темы
    c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, H.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
    })
    c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.RadialGradient(
            W * 0.85f, 260f, 700f,
            scheme.primary.copy(alpha = 0.16f).toArgb(), android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
    })

    val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val bold = Typeface.create(Typeface.DEFAULT, 700, false)
    val black = Typeface.create(Typeface.DEFAULT, 900, false)

    fun paint(size: Float, color: Int, face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = align }

    fun text(s: String, x: Float, y: Float, p: TextPaint, maxWidth: Float = W - 2 * 80f) {
        c.drawText(TextUtils.ellipsize(s, p, maxWidth, TextUtils.TruncateAt.END).toString(), x, y, p)
    }

    val m = 72f

    // Слева вверху маленькими буквами — название и версия приложения
    text("БУРТ ${BuildConfig.VERSION_NAME}", m, 130f, paint(32f, dim, medium).apply { letterSpacing = 0.14f })
    text("Бурты", m, 260f, paint(96f, onSurface, bold))
    val date = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("ru")).format(Date())
    text("Расчёт массы · $date", m, 332f, paint(40f, dim))

    // Пилюля «Всего»
    val totalTons = piles.sumOf { it.totalTons }
    val totalContainers = piles.sumOf { it.totalContainers }
    val hero = RectF(m - 12f, 400f, W - m + 12f, 800f)
    val hr = hero.height() / 2f
    c.drawRoundRect(hero, hr, hr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = heroBg })
    c.drawRoundRect(hero, hr, hr, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = heroFg.copy(alpha = 0.45f).toArgb()
    })
    val hx = hero.left + 140f
    val heroTitle = if (piles.isEmpty()) "Всего" else "Всего в ${piles.size} ${plural(piles.size.toLong(), "бурте", "буртах", "буртах")}"
    text(heroTitle, hx, 530f, paint(46f, heroFg.toArgb(), medium), hero.width() - 280f)
    val value = fmt(totalTons)
    val valuePaint = shrinkToFit(value, paint(170f, heroFg.toArgb(), black), hero.width() - 280f - 110f)
    c.drawText(value, hx, 690f, valuePaint)
    c.drawText(" т", hx + valuePaint.measureText(value), 690f, paint(72f, heroFg.toArgb(), bold))
    text(containersLabel(totalContainers), hx, 752f, paint(42f, heroFg.copy(alpha = 0.85f).toArgb()), hero.width() - 280f)

    // Строки-пилюли со всеми буртами
    val listTop = 860f
    val listBottom = 2120f
    val avail = listBottom - listTop
    val baseRow = 200f
    val baseGap = 36f
    val minScale = 0.45f
    val scale = if (piles.isEmpty()) 1f else (avail / (piles.size * (baseRow + baseGap) - baseGap)).coerceIn(minScale, 1f)
    val rowH = baseRow * scale
    val gap = baseGap * scale
    val fitCount = ((avail + gap) / (rowH + gap)).toInt()
    val overflow = piles.size > fitCount
    val shown = if (overflow) piles.take((fitCount - 1).coerceAtLeast(0)) else piles

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = card }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = outline }
    val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg }
    var top = listTop
    fun row(badgeText: String?, title: String, sub: String, valueText: String) {
        val rect = RectF(m - 12f, top, W - m + 12f, top + rowH)
        c.drawRoundRect(rect, rowH / 2f, rowH / 2f, fill)
        c.drawRoundRect(rect, rowH / 2f, rowH / 2f, stroke)
        val cy = rect.centerY()
        val br = 52f * scale
        val cx = rect.left + rowH / 2f + 10f * scale
        var textX = rect.left + 70f * scale
        if (badgeText != null) {
            c.drawCircle(cx, cy, br, badge)
            c.drawText(badgeText, cx, cy + 18f * scale, paint(46f * scale, badgeFg, bold, Paint.Align.CENTER))
            textX = cx + br + 44f * scale
        }
        val vp = paint(64f * scale, primary, bold, Paint.Align.RIGHT)
        val right = rect.right - 50f - 40f * scale
        val maxText = right - vp.measureText(valueText) - 30f - textX
        if (scale >= 0.62f) {
            text(title, textX, cy - 8f * scale, paint(48f * scale, onSurface, medium), maxText)
            text(sub, textX, cy + 50f * scale, paint(38f * scale, dim), maxText)
        } else {
            // Тесно — одна строка: название · размеры
            text("$title  ·  $sub", textX, cy + 22f * scale, paint(48f * scale * 1.35f, onSurface, medium), maxText)
        }
        c.drawText(valueText, right, cy + 22f * scale, vp)
        top += rowH + gap
    }
    if (piles.isEmpty()) {
        text("БУРТОВ ПОКА НЕТ", W / 2f, listTop + 160f, paint(52f, onSurface, medium, Paint.Align.CENTER))
    }
    shown.forEachIndexed { i, p ->
        row(
            badgeText = "${i + 1}",
            title = p.name,
            sub = "${fmt(p.lengthValue)} × ${fmt(p.widthValue)} · ${fmt(p.totalContainers)} конт. · ${fmt(p.mass)} т",
            valueText = "${fmt(p.totalTons)} т",
        )
    }
    if (overflow) {
        val rest = piles.drop(shown.size)
        val n = rest.size.toLong()
        row(null, "И ещё ${rest.size} ${plural(n, "бурт", "бурта", "буртов")}", containersLabel(rest.sumOf { it.totalContainers }), "${fmt(rest.sumOf { it.totalTons })} т")
    }

    // Подвал
    val footer = RectF(W / 2f - 330f, 2170f, W / 2f + 330f, 2270f)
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
