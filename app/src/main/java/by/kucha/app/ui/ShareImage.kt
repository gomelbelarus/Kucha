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
import by.kucha.app.data.correctionLabel
import by.kucha.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * «Поделиться» картинкой: все бурты на листе A4 в оформлении «Журнала» — цветные шапки разделов,
 * карточки буртов, подвал с QR-кодом на страницу приложения. Открывает системное окно «Поделиться».
 */
suspend fun shareAllPilesImage(context: Context, piles: List<Pile>, scheme: ColorScheme) =
    shareRenderedImage(context) { renderAllPilesImage(piles, scheme) }

/** «Поделиться» буртами сыпучего продукта — такой же лист A4. */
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


// =================================================================================================
// Лист A4 в стиле «Журнала»
// =================================================================================================

private const val PAGE_W = 1240f          // логическая ширина листа (A4 при 150 dpi)
private const val PAGE_MIN_H = 1754f      // A4; при большом списке лист вытягивается
private const val MX = 68f                // поля слева и справа
private const val HEADER_TOP = 64f
private const val FOOTER_H = 156f
private const val QR_SIZE = 112f
private const val APP_URL = "https://github.com/gomelbelarus/Kucha"

private val ACCENT = 0xFF1B4F8A.toInt()
private val INK = 0xFF141920.toInt()
private val MUTED = 0xFF546070.toInt()
private val CARD_BG = 0xFFF7F9FC.toInt()
private val BORDER = 0xFFD5DCE4.toInt()
private val RULE = 0xFFC5CFD9.toInt()
private val GREEN = 0xFF2E7D32.toInt()
private val BLUE = 0xFF1565C0.toInt()
private val RUST = 0xFFA9502F.toInt()
private val GRAY_BG = 0xFFE3E7EC.toInt()
private val GRAY_FG = 0xFF1F2937.toInt()
private val WHITE = 0xFFFFFFFF.toInt()

/** Цвета номеров буртов — по кругу. */
private val ROW_COLORS = intArrayOf(
    0xFF1565C0.toInt(), 0xFF2E7D32.toInt(), 0xFFA9502F.toInt(),
    0xFF6A1B9A.toInt(), 0xFF00838F.toInt(), 0xFFB26A00.toInt(),
)

private enum class SectionIcon { SUM, CUBES, PILE, INFO }

private class SheetRow(
    val title: String,
    val note: String,
    val value: String,
    val correction: String?,
)

private class SheetSpec(
    val subtitle: String,
    val listTitle: String,
    val listColor: Int,
    val listIcon: SectionIcon,
    val stats: List<Pair<String, String>>,
    val rows: List<SheetRow>,
    val method: String,
)

fun renderAllPilesImage(piles: List<Pile>, @Suppress("UNUSED_PARAMETER") scheme: ColorScheme): Bitmap {
    val totalTons = piles.sumOf { it.totalTons }
    val rows = piles.map { p ->
        val note = if (p.lengthValue <= 0 || p.widthValue <= 0) "размеры не указаны · масса контейнера ${fmt(p.mass)} т"
        else "нижний ряд ${fmt(p.lengthValue)} × ${fmt(p.widthValue)} · верхний ${fmt(p.topLength)} × ${fmt(p.topWidth)} · " +
            "${fmt(p.totalContainers)} конт. × ${fmt(p.mass)} т"
        SheetRow(
            title = p.name,
            note = note,
            value = "${fmt(p.totalTons)} т",
            correction = if (p.corrected) "скорректировано: ${correctionLabel(p.correction)} · по расчёту ${fmt(p.calcTons)} т" else null,
        )
    }
    return renderSheet(
        SheetSpec(
            subtitle = "расчёт массы буртов из контейнеров",
            listTitle = "БУРТЫ ИЗ КОНТЕЙНЕРОВ",
            listColor = BLUE,
            listIcon = SectionIcon.CUBES,
            stats = listOf(
                "БУРТОВ" to fmt(piles.size.toLong()),
                "КОНТЕЙНЕРОВ" to fmt(piles.sumOf { it.totalContainers }),
                "ОБЩАЯ МАССА" to "${fmt(totalTons)} т",
            ),
            rows = rows,
            method = "Бурт в 2 яруса: нижний ряд — длина × ширина, верхний — (длина − 1) × (ширина − 1). " +
                "Масса = количество контейнеров × масса контейнера (0,5 или 1 т)." +
                if (piles.any { it.corrected }) " Масса скорректированных буртов указана с учётом корректировки." else "",
        )
    )
}

fun renderBulkImage(piles: List<BulkPile>): Bitmap {
    val totalTons = piles.sumOf { it.tons }
    val rows = piles.map { p ->
        val size = if (p.lengthValue <= 0 && p.widthValue <= 0 && p.heightValue <= 0) "размеры не указаны"
        else "${fmtDec(p.lengthValue)} × ${fmtDec(p.widthValue)} × ${fmtDec(p.heightValue)} м"
        val product = if (p.product == by.kucha.app.data.BulkProduct.CUSTOM) "своя плотность" else p.product.title
        SheetRow(
            title = p.name,
            note = "$size · $product · ρ ${fmtDec(p.rho)} т/м³ · ${fmtDec(p.volume)} м³",
            value = "${fmtTons(p.tons)} т",
            correction = if (p.corrected) "скорректировано: ${correctionLabel(p.correction) { fmtTons(it) }} · по расчёту ${fmtTons(p.calcTons)} т" else null,
        )
    }
    return renderSheet(
        SheetSpec(
            subtitle = "расчёт массы сыпучего продукта",
            listTitle = "БУРТЫ СЫПУЧЕГО ПРОДУКТА",
            listColor = RUST,
            listIcon = SectionIcon.PILE,
            stats = listOf(
                "БУРТОВ" to fmt(piles.size.toLong()),
                "ОБЪЁМ" to "${fmtDec(piles.sumOf { it.volume })} м³",
                "ОБЩАЯ МАССА" to "${fmtTons(totalTons)} т",
            ),
            rows = rows,
            method = "Усечённая пирамида, откосы KCl ≈ 30° со всех сторон: r = H / tg 30°, l = L − 2r, b = B − 2r; " +
                "V = H/6 · (L·B + l·b + (L + l)(B + b)), m = V × ρ. ρ и угол откоса — средние значения ОАО «Беларуськалий»." +
                if (piles.any { it.corrected }) " Масса скорректированных буртов указана с учётом корректировки." else "",
        )
    )
}

private fun renderSheet(spec: SheetSpec): Bitmap {
    val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    val regular = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    fun paint(size: Float, color: Int, face: Typeface = regular, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = align }

    val contentW = PAGE_W - MX * 2
    val padX = 24f
    val padY = 18f
    val methodPaint = paint(18f, INK)
    val method = android.text.StaticLayout.Builder
        .obtain(spec.method, 0, spec.method.length, methodPaint, (contentW - padX * 2).toInt())
        .setLineSpacing(5f, 1f)
        .build()

    fun rowH(r: SheetRow) = padY * 2 + 30f + 6f + 24f + if (r.correction != null) 6f + 22f else 0f

    // Высота листа — заранее, чтобы ни одна карточка не обрезалась
    var need = HEADER_TOP + 108f + 34f
    need += 56f + 104f + 12f + 22f
    need += 56f + (if (spec.rows.isEmpty()) 64f else spec.rows.sumOf { (rowH(it) + 12f).toDouble() }.toFloat()) + 22f
    need += 56f + method.height + padY * 2 + 12f + 22f
    need += FOOTER_H + 24f
    val pageH = maxOf(PAGE_MIN_H, need)

    // Чёткость 1,5× (≈225 dpi); очень длинный лист — помельче, чтобы хватило памяти
    val scale = if (pageH * 1.5f <= 12000f) 1.5f else maxOf(0.75f, 12000f / pageH)
    val bw = (PAGE_W * scale).toInt()
    val bh = (pageH * scale).toInt()
    val cfg = if (bw.toLong() * bh > 1860L * 9000L) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    val bmp = Bitmap.createBitmap(bw, bh, cfg)
    val c = Canvas(bmp)
    c.drawColor(WHITE)
    c.scale(scale, scale)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    fun ellip(s: String, p: TextPaint, w: Float) = TextUtils.ellipsize(s, p, w, TextUtils.TruncateAt.END).toString()
    val left = MX
    val right = PAGE_W - MX

    // Верхняя цветная полоса
    fill.color = ACCENT
    c.drawRect(0f, 0f, PAGE_W, 14f, fill)

    // Шапка: название, подзаголовок, справа — дата в контурной рамке
    var y = HEADER_TOP
    val titleP = paint(54f, INK, bold)
    c.drawText("БУРТ", left, y + 48f, titleP)
    c.drawText(spec.subtitle, left, y + 82f, paint(23f, MUTED))
    val now = Date()
    val ru = Locale.forLanguageTag("ru")
    val badge = SimpleDateFormat("dd.MM.yyyy · HH:mm", ru).format(now)
    val badgeP = paint(24f, ACCENT, bold)
    val badgeW = badgeP.measureText(badge) + 40f
    val badgeRect = RectF(right - badgeW, y + 10f, right, y + 66f)
    stroke.color = ACCENT; stroke.strokeWidth = 1.6f
    c.drawRoundRect(badgeRect, 14f, 14f, stroke)
    c.drawText(badge, badgeRect.left + 20f, badgeRect.centerY() + 8f, badgeP)
    y += 108f
    stroke.strokeWidth = 3f
    c.drawLine(left, y, right, y, stroke)
    y += 34f

    fun sectionHeader(title: String, bg: Int, fg: Int, icon: SectionIcon) {
        val r = RectF(left, y, right, y + 44f)
        fill.color = bg
        c.drawRoundRect(r, 10f, 10f, fill)
        drawSectionIcon(c, icon, left + 16f, y + 9f, 26f, fg)
        c.drawText(title, left + 16f + 26f + 12f, y + 30f, paint(24f, fg, bold))
        y += 56f
    }
    fun card(h: Float) {
        val r = RectF(left, y, right, y + h)
        fill.color = CARD_BG
        c.drawRoundRect(r, 12f, 12f, fill)
        stroke.color = BORDER; stroke.strokeWidth = 1.5f
        c.drawRoundRect(r, 12f, 12f, stroke)
    }

    // 1. Итого
    sectionHeader("ИТОГО", GREEN, WHITE, SectionIcon.SUM)
    card(104f)
    val colW = contentW / spec.stats.size
    spec.stats.forEachIndexed { i, (label, value) ->
        val x = left + padX + i * colW
        if (i > 0) {
            stroke.color = BORDER; stroke.strokeWidth = 1.5f
            c.drawLine(left + i * colW, y + 18f, left + i * colW, y + 86f, stroke)
        }
        c.drawText(label, x, y + 36f, paint(18f, MUTED, bold).apply { letterSpacing = 0.06f })
        val vp = paint(40f, if (i == spec.stats.lastIndex) ACCENT else INK, bold)
        while (vp.measureText(value) > colW - padX * 2 && vp.textSize > 22f) vp.textSize -= 2f
        c.drawText(value, x, y + 84f, vp)
    }
    y += 104f + 12f + 22f

    // 2. Бурты — по карточке на каждый, все до одного
    sectionHeader(spec.listTitle, spec.listColor, WHITE, spec.listIcon)
    if (spec.rows.isEmpty()) {
        c.drawText("— буртов нет —", left + 18f, y + 36f, paint(20f, 0xFF8A95A5.toInt(), Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)))
        y += 64f
    }
    val titleRowP = paint(23f, INK, bold)
    val noteP = paint(19f, 0xFF2B3440.toInt())
    val corrP = paint(17f, RUST, bold)
    spec.rows.forEachIndexed { i, r ->
        val h = rowH(r)
        card(h)
        val color = ROW_COLORS[i % ROW_COLORS.size]
        // Номер в цветном круге
        val cx = left + padX + 24f
        val cy = y + h / 2f
        fill.color = color
        c.drawCircle(cx, cy, 24f, fill)
        val noP = paint(if (i + 1 >= 100) 17f else 21f, WHITE, bold, Paint.Align.CENTER)
        c.drawText("${i + 1}", cx, cy + noP.textSize * 0.36f, noP)
        // Масса справа
        val valueP = paint(30f, color, bold, Paint.Align.RIGHT)
        val valueW = valueP.measureText(r.value)
        c.drawText(r.value, right - padX, cy + 11f, valueP)
        // Название, строка расчёта и отметка корректировки
        val tx = cx + 24f + 18f
        val tw = right - padX - valueW - 24f - tx
        var ty = y + padY + 24f
        c.drawText(ellip(r.title, titleRowP, tw), tx, ty, titleRowP)
        ty += 6f + 24f
        c.drawText(ellip(r.note, noteP, tw), tx, ty, noteP)
        if (r.correction != null) {
            ty += 6f + 22f
            c.drawText(ellip(r.correction, corrP, tw), tx, ty, corrP)
        }
        y += h + 12f
    }
    y += 22f

    // 3. Методика
    sectionHeader("МЕТОДИКА РАСЧЁТА", GRAY_BG, GRAY_FG, SectionIcon.INFO)
    card(method.height + padY * 2)
    c.save()
    c.translate(left + padX, y + padY)
    method.draw(c)
    c.restore()

    // Подвал: подпись, ссылка и QR-код на страницу приложения
    val footerY = pageH - FOOTER_H
    stroke.color = RULE; stroke.strokeWidth = 1.5f
    c.drawLine(left, footerY, right, footerY, stroke)
    val stamp = SimpleDateFormat("dd.MM.yyyy HH:mm", ru).format(now)
    c.drawText("Сформировано в приложении «Бурт» ${BuildConfig.VERSION_NAME} · $stamp", left, footerY + 38f, paint(18f, 0xFF758294.toInt()))
    c.drawText("Скачать приложение: github.com/gomelbelarus/Kucha", left, footerY + 66f, paint(18f, 0xFF758294.toInt()))
    drawQr(c, APP_URL, right - QR_SIZE, footerY + 14f, QR_SIZE)
    return bmp
}

/** QR-код модулями (векторно) — чёткий при любом масштабе листа. */
private fun drawQr(c: Canvas, content: String, x: Float, y: Float, size: Float) {
    val matrix = runCatching {
        com.google.zxing.qrcode.QRCodeWriter().encode(
            content, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0,
            mapOf(com.google.zxing.EncodeHintType.MARGIN to 0, com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"),
        )
    }.getOrNull() ?: return
    val n = matrix.width
    val m = size / n
    val p = Paint().apply { color = android.graphics.Color.BLACK; style = Paint.Style.FILL; isAntiAlias = false }
    for (yy in 0 until n) for (xx in 0 until n) {
        if (matrix.get(xx, yy)) c.drawRect(x + xx * m, y + yy * m, x + (xx + 1) * m + 0.3f, y + (yy + 1) * m + 0.3f, p)
    }
}

/** Значки шапок разделов: Σ, бурт из контейнеров (2 яруса), бурт сыпучего продукта, «i». */
private fun drawSectionIcon(c: Canvas, icon: SectionIcon, x: Float, y: Float, s: Float, color: Int) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    when (icon) {
        SectionIcon.SUM -> {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; textSize = s * 1.05f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
            }
            c.drawText("Σ", x + s / 2f, y + s * 0.86f, tp)
        }
        SectionIcon.CUBES -> {
            val cube = s / 3.4f
            val gap = (s - cube * 3) / 2f
            val rr = cube * 0.22f
            for (i in 0 until 3) {
                val cx = x + i * (cube + gap)
                c.drawRoundRect(RectF(cx, y + s - cube - 1f, cx + cube, y + s - 1f), rr, rr, p)
            }
            for (i in 0 until 2) {
                val cx = x + (cube + gap) / 2f + i * (cube + gap)
                c.drawRoundRect(RectF(cx, y + s - cube * 2 - gap - 1f, cx + cube, y + s - cube - gap - 1f), rr, rr, p)
            }
        }
        SectionIcon.PILE -> {
            val path = android.graphics.Path().apply {
                moveTo(x, y + s * 0.86f)
                lineTo(x + s * 0.32f, y + s * 0.3f)
                lineTo(x + s * 0.68f, y + s * 0.3f)
                lineTo(x + s, y + s * 0.86f)
                close()
            }
            c.drawPath(path, p)
        }
        SectionIcon.INFO -> {
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = s * 0.1f }
            c.drawCircle(x + s / 2f, y + s / 2f, s * 0.44f, st)
            c.drawCircle(x + s / 2f, y + s * 0.3f, s * 0.07f, p)
            c.drawRoundRect(RectF(x + s * 0.44f, y + s * 0.42f, x + s * 0.56f, y + s * 0.76f), s * 0.05f, s * 0.05f, p)
        }
    }
}
