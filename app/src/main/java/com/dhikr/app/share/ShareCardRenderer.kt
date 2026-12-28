package com.dhikr.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.dhikr.app.R
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.ui.components.countColorFor
import com.dhikr.app.ui.components.countSizeFactor
import com.dhikr.app.ui.components.drawOrnamentRule
import com.dhikr.app.ui.components.drawTasbeeh
import com.dhikr.app.ui.components.ornamentColorFor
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
    val timestamp: Long,
    /** The tasbeeh the user is using at home; the card draws the very same medallion. */
    val theme: TasbeehTheme = TasbeehTheme.CLASSIC,
    val isDark: Boolean = false
)

/**
 * Draws a 1080x1350 (4:5) achievement card that mirrors the home screen: the app's own background
 * gradient with the user's current tasbeeh medallion (same theme, count, progress ring and count
 * number as [com.dhikr.app.ui.components.TasbeehVisual]) as the centrepiece, framed by the wordmark,
 * the session title, the goal badge and the Gregorian/Hijri dates.
 *
 * The medallion is drawn with the exact same Compose draw code as the live counter, then the text
 * is added on top with plain Canvas paints and RTL [StaticLayout]s so Arabic shaping and
 * Arabic-Indic digits stay correct at any count.
 */
object ShareCardRenderer {

    const val WIDTH = 1080
    const val HEIGHT = 1350

    // Vertical layout of the card (px).
    private const val WORDMARK_TOP = 54f
    private const val TITLE_TOP = 204f
    private const val MEDALLION_CY = 762f
    private const val MEDALLION_R = 274f
    private const val GOAL_CENTER_Y = 1094f
    private const val DATE_TOP = 1152f
    private const val FOOTER_TOP = 1274f

    private const val COUNT_LAYOUT_WIDTH = 800

    /** Mirrors `LightColors` / `DarkColors` in ui/theme/Color.kt for the home-screen backdrop. */
    private data class Palette(
        val backgroundTop: Int,
        val backgroundBottom: Int,
        val ink: Int,
        val muted: Int,
        val primary: Int,
        val gold: Int,
        val chipContainer: Int,
        val chipContent: Int
    )

    private val LightPalette = Palette(
        backgroundTop = 0xFFF6F3EA.toInt(),   // background (Ivory)
        backgroundBottom = 0xFFFCF9F2.toInt(), // surfaceContainerLow
        ink = 0xFF1B2923.toInt(),              // onBackground (Ink)
        muted = 0xFF55645C.toInt(),            // onSurfaceVariant
        primary = 0xFF1F5C4A.toInt(),          // primary (Emerald)
        gold = 0xFF8A6A32.toInt(),             // secondary (Gold)
        chipContainer = 0xFFF3E4C3.toInt(),    // secondaryContainer (GoldPale)
        chipContent = 0xFF3B2B0C.toInt()       // onSecondaryContainer
    )

    private val DarkPalette = Palette(
        backgroundTop = 0xFF0D1512.toInt(),    // background
        backgroundBottom = 0xFF111C18.toInt(), // surfaceContainerLow
        ink = 0xFFE6EDE8.toInt(),              // onBackground
        muted = 0xFFB5C2BA.toInt(),            // onSurfaceVariant
        primary = 0xFF7FC8AC.toInt(),          // primary
        gold = 0xFFD8B36A.toInt(),             // secondary
        chipContainer = 0xFF4E3D1C.toInt(),    // secondaryContainer
        chipContent = 0xFFF5DEB0.toInt()       // onSecondaryContainer
    )

    fun render(context: Context, data: ShareCardData): Bitmap {
        val palette = if (data.isDark) DarkPalette else LightPalette
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val cx = w / 2f

        val amiriBold = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalBold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalMedium = ResourcesCompat.getFont(context, R.font.tajawal_medium) ?: Typeface.DEFAULT
        val tajawalRegular = ResourcesCompat.getFont(context, R.font.tajawal_regular) ?: Typeface.DEFAULT

        val countText = ArabicText.formatNumber(data.count)
        val diameter = MEDALLION_R * 2f
        // Same rules as TasbeehVisual: zero uses Amiri's dot (Tajawal draws it as a diamond) and is
        // scaled up slightly to match the visual weight of the other digits.
        val isZero = data.count == 0
        val countFontPx = diameter * countSizeFactor(data.theme, countText.length)
        val countSize = if (isZero) countFontPx * 1.08f else countFontPx
        val countPaint = textPaint(
            typeface = if (isZero) amiriBold else tajawalBold,
            size = countSize,
            color = countColorFor(data.theme, data.isDark).toArgb()
        )
        val countLayout = rtlLayout(countText, countPaint, COUNT_LAYOUT_WIDTH, maxLines = 1)

        // The count + ornament are centred together inside the medallion, exactly like the home one.
        val ornamentWidth = diameter * 0.20f
        val ornamentHeight = diameter * 0.045f
        val ornamentGap = diameter * 0.018f
        val blockHeight = countLayout.height + ornamentGap + ornamentHeight
        val blockTop = MEDALLION_CY - blockHeight / 2f
        val ornamentCenter = Offset(cx, blockTop + countLayout.height + ornamentGap + ornamentHeight / 2f)

        // Shapes first: background gradient + the live tasbeeh medallion + its ornament.
        val image = ImageBitmap(WIDTH, HEIGHT, ImageBitmapConfig.Argb8888)
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Rtl,
            canvas = ComposeCanvas(image),
            size = Size(w, h)
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(palette.backgroundTop),
                        androidx.compose.ui.graphics.Color(palette.backgroundBottom)
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            drawTasbeeh(
                theme = data.theme,
                isDark = data.isDark,
                count = data.count,
                target = data.target,
                center = Offset(cx, MEDALLION_CY),
                radius = MEDALLION_R
            )
            drawOrnamentRule(
                color = ornamentColorFor(data.theme, data.isDark),
                center = ornamentCenter,
                width = ornamentWidth,
                height = ornamentHeight
            )
        }

        // Text on top with plain Canvas paints.
        val bitmap = image.asAndroidBitmap()
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Count number inside the medallion.
        canvas.save()
        canvas.translate(cx - COUNT_LAYOUT_WIDTH / 2f, blockTop)
        countLayout.draw(canvas)
        canvas.restore()

        // Wordmark + ornament.
        val wordmarkPaint = textPaint(amiriBold, 76f, palette.primary)
        val wordmarkBottom = drawRtl(canvas, "ذِكْر", cx, WORDMARK_TOP, wordmarkPaint, 600, maxLines = 1)
        drawOrnament(canvas, cx, wordmarkBottom - 14f, 110f, palette.gold)

        // Session title (up to two lines) and optional description.
        val title = data.title.trim().ifBlank { "ذكر" }
        val titlePaint = textPaint(amiriBold, 52f, palette.ink)
        val titleBottom = drawRtl(canvas, title, cx, TITLE_TOP, titlePaint, 880, maxLines = 2) + 4f
        val description = data.description.trim()
        if (description.isNotEmpty()) {
            val descPaint = textPaint(tajawalMedium, 29f, palette.muted)
            drawRtl(canvas, description, cx, titleBottom + 4f, descPaint, 820, maxLines = 2)
        }

        // Goal status under the medallion: a completion pill, or plain progress when not reached.
        val target = data.target?.takeIf { it > 0 }
        if (target != null) {
            if (data.count >= target) {
                drawPill(
                    canvas = canvas,
                    text = "تم بلوغ الهدف",
                    cx = cx,
                    centerY = GOAL_CENTER_Y,
                    paint = paint,
                    textPaint = textPaint(tajawalBold, 32f, palette.chipContent),
                    containerColor = palette.chipContainer
                )
            } else {
                val progressPaint = textPaint(tajawalMedium, 34f, palette.muted)
                val progress = ArabicText.formatProgress(minOf(data.count, target), target)
                drawRtl(canvas, progress, cx, GOAL_CENTER_Y - 24f, progressPaint, 600, maxLines = 1)
            }
        }

        // Gregorian + Hijri dates of the session.
        val datePaint = textPaint(tajawalMedium, 30f, palette.muted)
        val dateBottom = drawRtl(
            canvas, ArabicText.formatDateTime(data.timestamp), cx, DATE_TOP, datePaint, 900, maxLines = 1
        )
        val hijri = runCatching {
            val date = Instant.ofEpochMilli(data.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            HijriDate.format(HijriDate.fromLocalDate(date))
        }.getOrNull()
        if (hijri != null) {
            val hijriPaint = textPaint(tajawalMedium, 28f, palette.gold)
            drawRtl(canvas, hijri, cx, dateBottom + 2f, hijriPaint, 900, maxLines = 1)
        }

        // Footer.
        val footerPaint = textPaint(tajawalRegular, 26f, withAlpha(palette.muted, 0.78f))
        drawRtl(canvas, "ذِكْر • مسبحة إلكترونية", cx, FOOTER_TOP, footerPaint, 700, maxLines = 1)

        return bitmap
    }

    private fun textPaint(typeface: Typeface, size: Float, color: Int): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
            textAlign = Paint.Align.LEFT
        }

    private fun rtlLayout(text: String, paint: TextPaint, maxWidth: Int, maxLines: Int): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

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
        val layout = rtlLayout(text, paint, maxWidth, maxLines)
        canvas.save()
        canvas.translate(centerX - maxWidth / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
        return topY + layout.height
    }

    /** Rounded pill with centred text, e.g. the "تم بلوغ الهدف" badge. */
    private fun drawPill(
        canvas: Canvas,
        text: String,
        cx: Float,
        centerY: Float,
        paint: Paint,
        textPaint: TextPaint,
        containerColor: Int
    ) {
        val layout = rtlLayout(text, textPaint, COUNT_LAYOUT_WIDTH, maxLines = 1)
        val pillWidth = maxOf(layout.getLineWidth(0) + 96f, 300f)
        val pillHeight = 64f
        val rect = RectF(cx - pillWidth / 2f, centerY - pillHeight / 2f, cx + pillWidth / 2f, centerY + pillHeight / 2f)
        paint.style = Paint.Style.FILL
        paint.color = containerColor
        canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, paint)
        canvas.save()
        canvas.translate(cx - COUNT_LAYOUT_WIDTH / 2f, centerY - layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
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

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((255f * alpha).toInt().coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
