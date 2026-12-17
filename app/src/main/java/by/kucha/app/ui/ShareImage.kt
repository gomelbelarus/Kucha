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
import by.kucha.app.data.BulkPile
import by.kucha.app.data.fmtDec
import by.kucha.app.data.fmtTons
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
 * «Поделиться» картинкой: рисует все бурты (название и количество) на белом листе A4
 * (PNG 1654 × 2339, 200 dpi) и открывает системное окно «Поделиться».
 */
suspend fun shareAllPilesImage(context: Context, piles: List<Pile>, scheme: ColorScheme) =
    shareRenderedImage(context) { renderAllPilesImage(piles, scheme) }

/** «Поделиться» буртами сыпучего продукта — такой же белый лист A4. */
suspend fun shareBulkImage(context: Context, piles: List<BulkPile>) =
    shareRenderedImage(context) { renderBulkImage(piles) }

private suspend fun shareRenderedImage(context: Context, render: () -> Bitmap) {
    val file = runCatching {
        withContext(Dispatchers.Default) {
            val bitmap = render()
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

/** Лист A4 при 200 dpi: 1654 × 2339 px. */
private const val A4_W = 1654
private const val A4_H = 2339

/**
 * Картинка со всеми буртами в виде листа бумаги A4: белый фон, чёрный текст, таблица.
 * Вверху слева мелко — название и версия приложения. Если буртов много, строки таблицы
 * ужимаются; не поместившиеся сводятся в строку «… и ещё N».
 */
fun renderAllPilesImage(piles: List<Pile>, @Suppress("UNUSED_PARAMETER") scheme: ColorScheme): Bitmap {
    val bmp = Bitmap.createBitmap(A4_W, A4_H, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(android.graphics.Color.WHITE)

    val ink = 0xFF1A1A1A.toInt()
    val grey = 0xFF6B6B6B.toInt()
    val rule = 0xFFD0D0D0.toInt()
    val zebra = 0xFFF6F6F6.toInt()

    val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val bold = Typeface.create(Typeface.DEFAULT, 700, false)

    fun paint(size: Float, color: Int = ink, face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = align }
    fun line(y: Float, color: Int = rule, width: Float = 2f, x0: Float = 120f, x1: Float = A4_W - 120f) =
        c.drawLine(x0, y, x1, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = width })
    fun text(s: String, x: Float, y: Float, p: TextPaint, maxWidth: Float = A4_W - 240f) =
        c.drawText(TextUtils.ellipsize(s, p, maxWidth, TextUtils.TruncateAt.END).toString(), x, y, p)

    val left = 120f
    val right = A4_W - 120f
    val now = Date()
    val ru = Locale.forLanguageTag("ru")

    // Колонтитул: слева мелко — название и версия приложения, справа — дата
    text("БУРТ ${BuildConfig.VERSION_NAME}", left, 150f, paint(30f, grey, medium).apply { letterSpacing = 0.14f })
    c.drawText(SimpleDateFormat("dd.MM.yyyy HH:mm", ru).format(now), right, 150f, paint(30f, grey, regular, Paint.Align.RIGHT))
    line(190f)

    // Заголовок
    text("Расчёт массы буртов", left, 320f, paint(76f, ink, bold))
    text("Бурт в 2 яруса: нижний ряд — длина × ширина, верхний — (длина − 1) × (ширина − 1)", left, 386f, paint(32f, grey))

    // Итоги — три рамки
    val totalTons = piles.sumOf { it.totalTons }
    val totalContainers = piles.sumOf { it.totalContainers }
    val boxes = listOf(
        "Буртов" to fmt(piles.size.toLong()),
        "Контейнеров" to fmt(totalContainers),
        "Общая масса" to "${fmt(totalTons)} т",
    )
    val boxGap = 30f
    val boxW = (right - left - boxGap * 2) / 3f
    val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f; color = rule }
    boxes.forEachIndexed { i, (label, value) ->
        val x = left + i * (boxW + boxGap)
        val r = RectF(x, 450f, x + boxW, 640f)
        c.drawRoundRect(r, 20f, 20f, frame)
        text(label, x + 36f, 518f, paint(30f, grey, medium), boxW - 72f)
        val vp = shrinkToFit(value, paint(64f, ink, bold), boxW - 72f)
        c.drawText(value, x + 36f, 600f, vp)
    }

    // Таблица
    val colNo = left
    val colName = left + 90f
    val colSizeR = 960f      // правый край «Размер»
    val colCountR = 1180f    // правый край «Контейнеров»
    val colMassR = 1360f     // правый край «Масса конт.»
    val colTonsR = right     // правый край «Итого»
    val headY = 730f
    val hp = paint(28f, grey, medium)
    val hpr = paint(28f, grey, medium, Paint.Align.RIGHT)
    c.drawText("№", colNo, headY, hp)
    c.drawText("Название", colName, headY, hp)
    c.drawText("Нижний ряд", colSizeR, headY, hpr)
    c.drawText("Контейнеров", colCountR, headY, hpr)
    c.drawText("Масса конт.", colMassR, headY, hpr)
    c.drawText("Итого, т", colTonsR, headY, hpr)
    line(756f, ink, 3f)

    val rowsTop = 756f
    val rowsBottom = 2060f
    val avail = rowsBottom - rowsTop
    val rowH = if (piles.isEmpty()) 72f else (avail / piles.size).coerceIn(44f, 76f)
    val fitCount = (avail / rowH).toInt()
    val overflow = piles.size > fitCount
    val shown = if (overflow) piles.take((fitCount - 1).coerceAtLeast(0)) else piles
    val ts = 16f + rowH * 0.19f
    val zebraPaint = Paint().apply { color = zebra }

    var y = rowsTop
    fun row(no: String, name: String, size: String, count: String, mass: String, tons: String, index: Int, face: Typeface = regular) {
        if (index % 2 == 1) c.drawRect(left, y, right, y + rowH, zebraPaint)
        val base = y + rowH / 2f + ts * 0.36f
        c.drawText(no, colNo + 6f, base, paint(ts, grey, face))
        text(name, colName, base, paint(ts, ink, face), colSizeR - 200f - colName)
        c.drawText(size, colSizeR, base, paint(ts, ink, face, Paint.Align.RIGHT))
        c.drawText(count, colCountR, base, paint(ts, ink, face, Paint.Align.RIGHT))
        c.drawText(mass, colMassR, base, paint(ts, ink, face, Paint.Align.RIGHT))
        c.drawText(tons, colTonsR, base, paint(ts, ink, bold, Paint.Align.RIGHT))
        y += rowH
        line(y)
    }
    shown.forEachIndexed { i, p ->
        row("${i + 1}", p.name, "${fmt(p.lengthValue)} × ${fmt(p.widthValue)}", fmt(p.totalContainers), "${fmt(p.mass)} т", fmt(p.totalTons), i)
    }
    if (overflow) {
        val rest = piles.drop(shown.size)
        row("…", "и ещё ${rest.size} ${plural(rest.size.toLong(), "бурт", "бурта", "буртов")}", "", fmt(rest.sumOf { it.totalContainers }), "", fmt(rest.sumOf { it.totalTons }), shown.size)
    }

    // Итоговая строка
    line(y, ink, 3f)
    val totalBase = y + 64f
    c.drawText("Итого", colName, totalBase, paint(34f, ink, bold))
    c.drawText(fmt(totalContainers), colCountR, totalBase, paint(34f, ink, bold, Paint.Align.RIGHT))
    c.drawText(fmt(totalTons), colTonsR, totalBase, paint(34f, ink, bold, Paint.Align.RIGHT))

    // Нижний колонтитул
    line(A4_H - 150f)
    text("Рассчитано в приложении «Бурт» · ${SimpleDateFormat("d MMMM yyyy, HH:mm", ru).format(now)}", left, A4_H - 100f, paint(28f, grey))
    c.drawText("лист 1", right, A4_H - 100f, paint(28f, grey, regular, Paint.Align.RIGHT))
    return bmp
}

private fun shrinkToFit(text: String, p: TextPaint, maxWidth: Float): TextPaint {
    while (p.measureText(text) > maxWidth && p.textSize > 60f) p.textSize -= 6f
    return p
}

/**
 * Лист A4 с буртами сыпучего продукта: размеры L × B × H, продукт и ρ, объём и масса.
 * Оформление — как у листа буртов из контейнеров.
 */
fun renderBulkImage(piles: List<BulkPile>): Bitmap {
    val bmp = Bitmap.createBitmap(A4_W, A4_H, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(android.graphics.Color.WHITE)

    val ink = 0xFF1A1A1A.toInt()
    val grey = 0xFF6B6B6B.toInt()
    val rule = 0xFFD0D0D0.toInt()
    val zebra = 0xFFF6F6F6.toInt()
    val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val bold = Typeface.create(Typeface.DEFAULT, 700, false)

    fun paint(size: Float, color: Int = ink, face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = align }
    fun line(y: Float, color: Int = rule, width: Float = 2f, x0: Float = 120f, x1: Float = A4_W - 120f) =
        c.drawLine(x0, y, x1, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = width })
    fun text(s: String, x: Float, y: Float, p: TextPaint, maxWidth: Float = A4_W - 240f) =
        c.drawText(TextUtils.ellipsize(s, p, maxWidth, TextUtils.TruncateAt.END).toString(), x, y, p)

    val left = 120f
    val right = A4_W - 120f
    val now = Date()
    val ru = Locale.forLanguageTag("ru")

    text("БУРТ ${BuildConfig.VERSION_NAME}", left, 150f, paint(30f, grey, medium).apply { letterSpacing = 0.14f })
    c.drawText(SimpleDateFormat("dd.MM.yyyy HH:mm", ru).format(now), right, 150f, paint(30f, grey, regular, Paint.Align.RIGHT))
    line(190f)

    text("Расчёт массы сыпучего продукта", left, 320f, paint(76f, ink, bold))
    text("Бурт с площадкой сверху, откосы 30°: V = H/6 · (L·B + l·b + (L + l)(B + b)), масса = V × ρ", left, 386f, paint(32f, grey))

    val totalTons = piles.sumOf { it.tons }
    val totalVolume = piles.sumOf { it.volume }
    val boxes = listOf(
        "Буртов" to fmt(piles.size.toLong()),
        "Объём, м³" to fmtDec(totalVolume),
        "Общая масса" to "${fmtTons(totalTons)} т",
    )
    val boxGap = 30f
    val boxW = (right - left - boxGap * 2) / 3f
    val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f; color = rule }
    boxes.forEachIndexed { i, (label, value) ->
        val x = left + i * (boxW + boxGap)
        val r = RectF(x, 450f, x + boxW, 640f)
        c.drawRoundRect(r, 20f, 20f, frame)
        text(label, x + 36f, 518f, paint(30f, grey, medium), boxW - 72f)
        val vp = shrinkToFit(value, paint(64f, ink, bold), boxW - 72f)
        c.drawText(value, x + 36f, 600f, vp)
    }

    // Таблица: № · Название / продукт · L × B × H · ρ · Объём · Итого
    val colNo = left
    val colName = left + 90f
    val colSizeR = 1000f
    val colRhoR = 1140f
    val colVolR = 1330f
    val colTonsR = right
    val headY = 730f
    val hp = paint(28f, grey, medium)
    val hpr = paint(28f, grey, medium, Paint.Align.RIGHT)
    c.drawText("№", colNo, headY, hp)
    c.drawText("Название · продукт", colName, headY, hp)
    c.drawText("L × B × H, м", colSizeR, headY, hpr)
    c.drawText("ρ, т/м³", colRhoR, headY, hpr)
    c.drawText("Объём, м³", colVolR, headY, hpr)
    c.drawText("Итого, т", colTonsR, headY, hpr)
    line(756f, ink, 3f)

    val rowsTop = 756f
    val rowsBottom = 2060f
    val avail = rowsBottom - rowsTop
    val rowH = if (piles.isEmpty()) 84f else (avail / piles.size).coerceIn(60f, 96f)
    val fitCount = (avail / rowH).toInt()
    val overflow = piles.size > fitCount
    val shown = if (overflow) piles.take((fitCount - 1).coerceAtLeast(0)) else piles
    val ts = 14f + rowH * 0.17f
    val zebraPaint = Paint().apply { color = zebra }

    var y = rowsTop
    shown.forEachIndexed { i, p ->
        if (i % 2 == 1) c.drawRect(left, y, right, y + rowH, zebraPaint)
        val base = y + rowH / 2f + ts * 0.36f
        val nameBase = y + rowH * 0.45f
        val subBase = y + rowH * 0.45f + ts * 0.95f
        c.drawText("${i + 1}", colNo + 6f, base, paint(ts, grey))
        text(p.name, colName, nameBase, paint(ts, ink), colSizeR - 330f - colName)
        text(p.productLabel, colName, subBase, paint(ts * 0.78f, grey), colSizeR - 330f - colName)
        c.drawText("${fmtDec(p.lengthValue)} × ${fmtDec(p.widthValue)} × ${fmtDec(p.heightValue)}", colSizeR, base, paint(ts, ink, regular, Paint.Align.RIGHT))
        c.drawText(fmtDec(p.rho), colRhoR, base, paint(ts, ink, regular, Paint.Align.RIGHT))
        c.drawText(fmtDec(p.volume), colVolR, base, paint(ts, ink, regular, Paint.Align.RIGHT))
        c.drawText(fmtTons(p.tons), colTonsR, base, paint(ts, ink, bold, Paint.Align.RIGHT))
        y += rowH
        line(y)
    }
    if (overflow) {
        val rest = piles.drop(shown.size)
        val base = y + rowH / 2f + ts * 0.36f
        c.drawText("…", colNo + 6f, base, paint(ts, grey))
        text("и ещё ${rest.size} ${plural(rest.size.toLong(), "бурт", "бурта", "буртов")}", colName, base, paint(ts, ink), colSizeR - 330f - colName)
        c.drawText(fmtDec(rest.sumOf { it.volume }), colVolR, base, paint(ts, ink, regular, Paint.Align.RIGHT))
        c.drawText(fmtTons(rest.sumOf { it.tons }), colTonsR, base, paint(ts, ink, bold, Paint.Align.RIGHT))
        y += rowH
        line(y)
    }

    line(y, ink, 3f)
    val totalBase = y + 64f
    c.drawText("Итого", colName, totalBase, paint(34f, ink, bold))
    c.drawText(fmtDec(totalVolume), colVolR, totalBase, paint(34f, ink, bold, Paint.Align.RIGHT))
    c.drawText(fmtTons(totalTons), colTonsR, totalBase, paint(34f, ink, bold, Paint.Align.RIGHT))

    line(A4_H - 150f)
    text("Рассчитано в приложении «Бурт» · ${SimpleDateFormat("d MMMM yyyy, HH:mm", ru).format(now)}", left, A4_H - 100f, paint(28f, grey))
    c.drawText("лист 1", right, A4_H - 100f, paint(28f, grey, regular, Paint.Align.RIGHT))
    return bmp
}
