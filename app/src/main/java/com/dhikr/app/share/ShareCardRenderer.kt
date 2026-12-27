package com.dhikr.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.dhikr.app.R
import com.dhikr.app.util.ArabicText
import com.dhikr.app.util.HijriDate
import java.time.Instant
import java.time.ZoneId

/** Everything shown on the shareable session card. */
data class ShareCardData(
    val title: String,
    val description: String,
    val count: Int,
    val target: Int?,
    val timestamp: Long
)

/**
 * Draws a 1080x1350 (4:5) branded card summarizing a dhikr session: title, count, goal progress,
 * date and Hijri date. Rendering with a plain Canvas keeps the output deterministic and crisp on
 * every device, and does not depend on screen size or the visible UI.
 *
 * All text goes through an RTL [StaticLayout] so Arabic words, Arabic-Indic digits and any Latin
 * text inside a title are shaped and ordered correctly.
 */
object ShareCardRenderer {

    const val WIDTH = 1080
    const val HEIGHT = 1350

    private const val GOLD = 0xFFE9C77E.toInt()
    private const val GOLD_SOFT = 0xFFD8B36A.toInt()
    private const val GOLD_LIGHT = 0xFFF3DDA8.toInt()
    private const val CREAM = 0xFFF7F2E5.toInt()
    private const val MUTED = 0xFFB7CCC2.toInt()
    private const val TEXT_SOFT = 0xFFD6E3DB.toInt()

    fun render(context: Context, data: ShareCardData): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val cx = w / 2f

        val amiriBold = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalBold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalMedium = ResourcesCompat.getFont(context, R.font.tajawal_medium) ?: Typeface.DEFAULT
        val tajawalRegular = ResourcesCompat.getFont(context, R.font.tajawal_regular) ?: Typeface.DEFAULT

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Deep emerald backdrop with a soft golden glow behind the counter.
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF0B2A21.toInt(), 0xFF155043.toInt(), 0xFF081C17.toInt()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(
            cx, 700f, 560f,
            intArrayOf(0x3DE9C77E, 0x14E9C77E, 0x00E9C77E),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Faint eight-point star + ring watermark behind the count.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb(24, 233, 199, 126)
        canvas.drawCircle(cx, 700f, 330f, paint)
        val starRect = RectF(cx - 268f, 700f - 268f, cx + 268f, 700f + 268f)
        canvas.drawRect(starRect, paint)
        canvas.save()
        canvas.rotate(45f, cx, 700f)
        canvas.drawRect(starRect, paint)
        canvas.restore()

        // Double gold frame.
        paint.color = Color.argb(112, 216, 179, 106)
        paint.strokeWidth = 3f
        canvas.drawRoundRect(RectF(34f, 34f, w - 34f, h - 34f), 54f, 54f, paint)
        paint.color = Color.argb(42, 216, 179, 106)
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(RectF(52f, 52f, w - 52f, h - 52f), 40f, 40f, paint)
        paint.style = Paint.Style.FILL

        // Wordmark + ornament.
        val wordmark = textPaint(amiriBold, 92f, GOLD)
        val wordmarkBottom = drawRtl(canvas, "ذِكْر", cx, 92f, wordmark, 600, maxLines = 1)
        drawOrnament(canvas, cx, wordmarkBottom - 18f, 150f, GOLD_SOFT)

        // Session title (up to two lines).
        val title = data.title.trim().ifBlank { "ذكر" }
        val titlePaint = textPaint(amiriBold, 60f, CREAM)
        val titleBottom = drawRtl(canvas, title, cx, 268f, titlePaint, 840, maxLines = 2) + 2f

        // Optional description (up to two lines).
        val description = data.description.trim()
        if (description.isNotEmpty()) {
            val descPaint = textPaint(tajawalMedium, 33f, MUTED)
            drawRtl(canvas, description, cx, titleBottom, descPaint, 820, maxLines = 2)
        }

        // Count + "مرة": number on the right, the word to its left, exactly like the app.
        val countText = ArabicText.formatNumber(data.count)
        val numberSize = when {
            countText.length <= 3 -> 230f
            countText.length == 4 -> 196f
            countText.length == 5 -> 168f
            countText.length == 6 -> 142f
            else -> 120f
        }
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tajawalMedium
            textSize = 46f
            color = MUTED
            textAlign = Paint.Align.LEFT
        }
        val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tajawalBold
            textSize = numberSize
            color = GOLD_LIGHT
            textAlign = Paint.Align.LEFT
        }
        val word = "مرة"
        val numWidth = numberPaint.measureText(countText)
        val wordWidth = wordPaint.measureText(word)
        val gap = 22f
        val left = cx - (wordWidth + gap + numWidth) / 2f
        val numberBaseline = 800f
        canvas.drawText(word, left, numberBaseline - 20f, wordPaint)
        canvas.drawText(countText, left + wordWidth + gap, numberBaseline, numberPaint)

        // Goal progress + completion badge.
        val target = data.target?.takeIf { it > 0 }
        if (target != null) {
            val fraction = (data.count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            val completed = data.count >= target

            val progressPaint = textPaint(tajawalMedium, 42f, 0xFFC9DAD1.toInt())
            drawRtl(canvas, "من ${ArabicText.formatNumber(target)}", cx, 836f, progressPaint, 600, maxLines = 1)

            val barWidth = 620f
            val barHeight = 16f
            val barLeft = cx - barWidth / 2f
            val barTop = 900f
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(46, 255, 255, 255)
            canvas.drawRoundRect(
                RectF(barLeft, barTop, barLeft + barWidth, barTop + barHeight),
                barHeight / 2f, barHeight / 2f, paint
            )
            if (fraction > 0f) {
                paint.color = GOLD
                // Fills from the right, matching the app's RTL progress bars.
                canvas.drawRoundRect(
                    RectF(barLeft + barWidth * (1f - fraction), barTop, barLeft + barWidth, barTop + barHeight),
                    barHeight / 2f, barHeight / 2f, paint
                )
            }
            if (completed) {
                val badgeWidth = 372f
                val badgeHeight = 66f
                val badge = RectF(cx - badgeWidth / 2f, 942f, cx + badgeWidth / 2f, 942f + badgeHeight)
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(38, 233, 199, 126)
                canvas.drawRoundRect(badge, badgeHeight / 2f, badgeHeight / 2f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = Color.argb(165, 233, 199, 126)
                canvas.drawRoundRect(badge, badgeHeight / 2f, badgeHeight / 2f, paint)
                paint.style = Paint.Style.FILL
                val badgePaint = textPaint(tajawalBold, 34f, GOLD_LIGHT)
                drawRtl(canvas, "تم بلوغ الهدف", cx, badge.top + 12f, badgePaint, badgeWidth.toInt() - 20, maxLines = 1)
            }
        }

        // Divider.
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(72, 216, 179, 106)
        canvas.drawRect(cx - 190f, 1066f, cx + 190f, 1069f, paint)

        // Gregorian + Hijri dates of the session.
        val datePaint = textPaint(tajawalMedium, 33f, TEXT_SOFT)
        val dateBottom = drawRtl(
            canvas, ArabicText.formatDateTime(data.timestamp), cx, 1094f, datePaint, 900, maxLines = 1
        )
        val hijri = runCatching {
            val date = Instant.ofEpochMilli(data.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            HijriDate.format(HijriDate.fromLocalDate(date))
        }.getOrNull()
        if (hijri != null) {
            val hijriPaint = textPaint(tajawalMedium, 31f, GOLD)
            drawRtl(canvas, hijri, cx, dateBottom + 2f, hijriPaint, 900, maxLines = 1)
        }

        // Footer.
        val footerPaint = textPaint(tajawalRegular, 28f, Color.argb(178, 214, 227, 219))
        drawRtl(canvas, "ذِكْر • مسبحة إلكترونية", cx, 1236f, footerPaint, 700, maxLines = 1)

        return bitmap
    }

    private fun textPaint(typeface: Typeface, size: Float, color: Int): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
            textAlign = Paint.Align.LEFT
        }

    /**
     * Draws [text] as an RTL paragraph centred on [centerX], starting at [topY].
     * Returns the y coordinate right below the last line.
     */
    private fun drawRtl(
        canvas: Canvas,
        text: String,
        centerX: Float,
        topY: Float,
        paint: TextPaint,
        maxWidth: Int,
        maxLines: Int
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(centerX - maxWidth / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
        return topY + layout.height
    }

    private fun drawOrnament(canvas: Canvas, cx: Float, cy: Float, half: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 3f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val diamond = 9f
        canvas.drawLine(cx - half, cy, cx - diamond * 2f, cy, paint)
        canvas.drawLine(cx + diamond * 2f, cy, cx + half, cy, paint)
        val path = Path().apply {
            moveTo(cx, cy - diamond)
            lineTo(cx + diamond, cy)
            lineTo(cx, cy + diamond)
            lineTo(cx - diamond, cy)
            close()
        }
        paint.style = Paint.Style.FILL
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.STROKE
        canvas.drawCircle(cx - half, cy, 4f, paint)
        canvas.drawCircle(cx + half, cy, 4f, paint)
    }
}
