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
import kotlin.math.roundToInt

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
 * Draws the achievement card shared after reaching a goal or from a saved session.
 *
 * The card is [WIDTH] px wide and exactly as tall as its content needs ([heightFor]), so it never
 * carries large empty areas: the header (the «ذِكْر» wordmark once, the session title and the
 * description when the user wrote them), the user's own tasbeeh medallion (same theme, count,
 * progress ring and count number as the home screen), the goal status (a «تم بلوغ الهدف» pill or
 * plain progress), the day's Gregorian + Hijri dates (no clock time) and a small footer with
 * «للتحميل من GitHub» and the direct download link at the very bottom.
 *
 * Spacing follows one scale: tight inside a group (title↔description, date↔Hijri, label↔link) and
 * roomier between groups (header, medallion, status, dates, footer), and the whole stack is
 * centred on the card's vertical axis.
 *
 * The medallion is drawn with the exact same Compose draw code as the live counter, then the text
 * is added on top with plain Canvas paints and RTL [StaticLayout]s so Arabic shaping and
 * Arabic-Indic digits stay correct at any count.
 */
object ShareCardRenderer {

    const val WIDTH = 1080

    /** Direct APK link; the footer prints it without the scheme in small type. */
    const val DOWNLOAD_URL = "https://github.com/Mahmoudamier/dhikr/releases/latest/download/Dhikr-release.apk"
    private const val DOWNLOAD_LINK_TEXT = "github.com/Mahmoudamier/dhikr/releases/latest/download/Dhikr-release.apk"
    private const val DOWNLOAD_LABEL = "للتحميل من GitHub"

    private const val WORDMARK_TEXT = "ذِكْر"
    private const val GOAL_REACHED_TEXT = "تم بلوغ الهدف"

    // Type scale (px at 1080 wide).
    private const val WORDMARK_SIZE = 76f
    private const val TITLE_SIZE = 60f
    private const val DESCRIPTION_SIZE = 32f
    private const val STATUS_SIZE = 35f
    private const val DATE_SIZE = 34f
    private const val HIJRI_SIZE = 32f
    private const val FOOTER_SIZE = 25f
    private const val FOOTER_LINK_MIN_SIZE = 18f

    // Spacing scale (px). Tight pairs sit close together, sections breathe a little more.
    private const val TOP = 46f
    private const val BOTTOM = 46f
    private const val HEADER_ORNAMENT_HALF = 100f
    private const val GAP_ORNAMENT_TO_TITLE = 14f
    private const val GAP_TITLE_TO_DESCRIPTION = 8f
    private const val GAP_HEADER_TO_MEDALLION = 30f
    private const val GAP_MEDALLION_TO_STATUS = 34f
    private const val GAP_STATUS_TO_DATES = 20f
    private const val GAP_MEDALLION_TO_DATES = 38f
    private const val HIJRI_GAP = 2f
    private const val GAP_DATES_TO_FOOTER = 36f
    private const val FOOTER_ORNAMENT_HALF = 86f
    private const val FOOTER_ORNAMENT_ABOVE = 10f
    private const val GAP_FOOTER_ORNAMENT_TO_LABEL = 20f
    private const val GAP_FOOTER_LABEL_TO_LINK = 6f
    private const val PILL_HEIGHT = 68f

    // Medallion.
    private const val MEDALLION_R = 250f

    /** The progress ring, beads and marker stay inside this fraction of the drawing radius. */
    private const val MEDALLION_VISUAL = 0.94f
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

    /** Every text block of a card, measured once and reused for the height and the drawing. */
    private class CardText(
        val wordmark: StaticLayout,
        val title: StaticLayout?,
        val description: StaticLayout?,
        val pill: StaticLayout?,
        val progress: StaticLayout?,
        val date: StaticLayout,
        val hijri: StaticLayout?,
        val footerLabel: StaticLayout,
        val footerLink: StaticLayout
    ) {
        val statusLayout: StaticLayout? get() = pill ?: progress
        val statusHeight: Float
            get() = when {
                pill != null -> PILL_HEIGHT
                progress != null -> progress.height.toFloat()
                else -> 0f
            }
        val datesHeight: Float
            get() = date.height.toFloat() + (hijri?.let { HIJRI_GAP + it.height.toFloat() } ?: 0f)
    }

    /** Exact pixel height of the card for [data]; the card is only as tall as its content. */
    fun heightFor(context: Context, data: ShareCardData): Int {
        val text = buildText(context, data, LightPalette)
        return totalHeight(text).roundToInt()
    }

    fun render(context: Context, data: ShareCardData): Bitmap {
        val palette = if (data.isDark) DarkPalette else LightPalette
        val text = buildText(context, data, palette)
        val height = totalHeight(text).roundToInt()
        val w = WIDTH.toFloat()
        val h = height.toFloat()
        val cx = w / 2f

        // ── Header: wordmark + ornament, then the optional title and description. ─────────────

        val wordmarkTop = TOP
        val headerOrnamentCy = wordmarkTop + text.wordmark.height - 14f
        val ornamentBottom = headerOrnamentCy + 22f

        val titleTop = if (text.title != null) ornamentBottom + GAP_ORNAMENT_TO_TITLE else null
        val titleBottom = titleTop?.let { it + text.title!!.height.toFloat() }
        val descriptionTop = text.description?.let {
            if (titleBottom != null) titleBottom + GAP_TITLE_TO_DESCRIPTION else ornamentBottom + GAP_ORNAMENT_TO_TITLE
        }
        val headerBottom = when {
            descriptionTop != null -> descriptionTop + text.description!!.height.toFloat()
            titleBottom != null -> titleBottom
            else -> ornamentBottom
        }

        // ── Middle: medallion, then the goal status and the day's dates. ──────────────────────

        val radius = MEDALLION_R
        val medallionTop = headerBottom + GAP_HEADER_TO_MEDALLION
        val medallionCy = medallionTop + radius * MEDALLION_VISUAL
        val medallionBottom = medallionTop + 2f * radius * MEDALLION_VISUAL
        val statusTop = medallionBottom + GAP_MEDALLION_TO_STATUS
        val datesTop = if (text.statusLayout != null) {
            statusTop + text.statusHeight + GAP_STATUS_TO_DATES
        } else {
            medallionBottom + GAP_MEDALLION_TO_DATES
        }
        val datesBottom = datesTop + text.datesHeight

        // ── Footer: ornament, «للتحميل من GitHub» and the download link, at the very bottom. ──

        val footerOrnamentCy = datesBottom + GAP_DATES_TO_FOOTER + FOOTER_ORNAMENT_ABOVE
        val footerLabelTop = footerOrnamentCy + GAP_FOOTER_ORNAMENT_TO_LABEL
        val footerLinkTop = footerLabelTop + text.footerLabel.height + GAP_FOOTER_LABEL_TO_LINK

        // ── Count inside the medallion (same rules as TasbeehVisual). ─────────────────────────

        val amiriBold = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalBold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val countText = ArabicText.formatNumber(data.count)
        val diameter = radius * 2f
        // Zero uses Amiri's dot (Tajawal draws it as a diamond) and is scaled up slightly to match
        // the visual weight of the other digits.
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
        val countBlockHeight = countLayout.height + ornamentGap + ornamentHeight
        val countBlockTop = medallionCy - countBlockHeight / 2f
        val innerOrnamentCenter = Offset(cx, countBlockTop + countLayout.height + ornamentGap + ornamentHeight / 2f)

        // ── Shapes first: background gradient + the live tasbeeh medallion + its ornament. ────

        val image = ImageBitmap(WIDTH, height, ImageBitmapConfig.Argb8888)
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
                center = Offset(cx, medallionCy),
                radius = radius
            )
            drawOrnamentRule(
                color = ornamentColorFor(data.theme, data.isDark),
                center = innerOrnamentCenter,
                width = ornamentWidth,
                height = ornamentHeight
            )
        }

        // ── Text on top with plain Canvas paints. ─────────────────────────────────────────────

        val bitmap = image.asAndroidBitmap()
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Count number inside the medallion.
        drawCentered(canvas, countLayout, cx, countBlockTop)

        // Wordmark once + gold ornament.
        drawCentered(canvas, text.wordmark, cx, wordmarkTop)
        drawOrnament(canvas, cx, headerOrnamentCy, HEADER_ORNAMENT_HALF, palette.gold)

        // Session title and optional description (only when the user wrote them).
        text.title?.let { drawCentered(canvas, it, cx, titleTop!!) }
        text.description?.let { drawCentered(canvas, it, cx, descriptionTop!!) }

        // Goal status under the medallion: a completion pill, or plain progress when not reached.
        text.pill?.let { drawPill(canvas, it, cx, statusTop + PILL_HEIGHT / 2f, paint, palette.chipContainer) }
        text.progress?.let { drawCentered(canvas, it, cx, statusTop) }

        // Day: Gregorian date and its Hijri counterpart, no clock time.
        val dateBottom = drawCentered(canvas, text.date, cx, datesTop)
        text.hijri?.let { drawCentered(canvas, it, cx, dateBottom + HIJRI_GAP) }

        // Small download footer: ornament, label and the GitHub link.
        drawOrnament(canvas, cx, footerOrnamentCy, FOOTER_ORNAMENT_HALF, withAlpha(palette.gold, 0.6f), diamond = 5.5f, stroke = 2.2f)
        drawCentered(canvas, text.footerLabel, cx, footerLabelTop)
        drawCentered(canvas, text.footerLink, cx, footerLinkTop)

        return bitmap
    }

    /** Builds and measures every text block of [data] with the card's real typefaces. */
    private fun buildText(context: Context, data: ShareCardData, palette: Palette): CardText {
        val amiriBold = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalBold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val tajawalMedium = ResourcesCompat.getFont(context, R.font.tajawal_medium) ?: Typeface.DEFAULT

        val title = data.title.trim()
        val description = data.description.trim()
        val target = data.target?.takeIf { it > 0 }
        val goalReached = target != null && data.count >= target

        val wordmark = rtlLayout(WORDMARK_TEXT, textPaint(amiriBold, WORDMARK_SIZE, palette.primary), 800, maxLines = 1)
        val titleLayout = title.takeIf { it.isNotEmpty() }?.let {
            rtlLayout(it, textPaint(amiriBold, TITLE_SIZE, palette.ink), 900, maxLines = 2)
        }
        val descriptionLayout = description.takeIf { it.isNotEmpty() }?.let {
            rtlLayout(it, textPaint(tajawalMedium, DESCRIPTION_SIZE, palette.muted), 840, maxLines = 2)
        }

        val pillLayout = if (goalReached) {
            rtlLayout(GOAL_REACHED_TEXT, textPaint(tajawalBold, STATUS_SIZE, palette.chipContent), 600, maxLines = 1)
        } else null
        val progressLayout = if (target != null && !goalReached) {
            rtlLayout(
                ArabicText.formatProgress(minOf(data.count, target), target),
                textPaint(tajawalMedium, STATUS_SIZE, palette.muted),
                600,
                maxLines = 1
            )
        } else null

        // The card shows the day only (no clock): the Gregorian date and its Hijri counterpart.
        val dateLayout = rtlLayout(
            ArabicText.formatDate(data.timestamp),
            textPaint(tajawalMedium, DATE_SIZE, palette.muted),
            940,
            maxLines = 1
        )
        val hijriLayout = runCatching {
            val date = Instant.ofEpochMilli(data.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            rtlLayout(
                HijriDate.format(HijriDate.fromLocalDate(date)),
                textPaint(tajawalMedium, HIJRI_SIZE, palette.gold),
                940,
                maxLines = 1
            )
        }.getOrNull()

        val footerLabel = rtlLayout(
            DOWNLOAD_LABEL,
            textPaint(tajawalMedium, FOOTER_SIZE, withAlpha(palette.muted, 0.86f)),
            800,
            maxLines = 1
        )
        val footerLinkPaint = textPaint(tajawalMedium, FOOTER_SIZE, palette.primary).also {
            fitToWidth(it, DOWNLOAD_LINK_TEXT, 960f, FOOTER_LINK_MIN_SIZE)
        }
        val footerLink = ltrLayout(DOWNLOAD_LINK_TEXT, footerLinkPaint, 980)

        return CardText(
            wordmark = wordmark,
            title = titleLayout,
            description = descriptionLayout,
            pill = pillLayout,
            progress = progressLayout,
            date = dateLayout,
            hijri = hijriLayout,
            footerLabel = footerLabel,
            footerLink = footerLink
        )
    }

    /** Total card height: the sum of every block and gap, top to bottom. */
    private fun totalHeight(text: CardText): Float {
        var header = text.wordmark.height + 8f // ornament sits 8px below the wordmark layout
        if (text.title != null) header += GAP_ORNAMENT_TO_TITLE + text.title.height
        if (text.description != null) {
            header += (if (text.title != null) GAP_TITLE_TO_DESCRIPTION else GAP_ORNAMENT_TO_TITLE) + text.description.height
        }
        var middle = 2f * MEDALLION_R * MEDALLION_VISUAL
        if (text.statusLayout != null) middle += GAP_MEDALLION_TO_STATUS + text.statusHeight
        middle += (if (text.statusLayout != null) GAP_STATUS_TO_DATES else GAP_MEDALLION_TO_DATES) + text.datesHeight
        val footer = FOOTER_ORNAMENT_ABOVE + GAP_FOOTER_ORNAMENT_TO_LABEL +
            text.footerLabel.height + GAP_FOOTER_LABEL_TO_LINK + text.footerLink.height
        return TOP + header + GAP_HEADER_TO_MEDALLION + middle + GAP_DATES_TO_FOOTER + footer + BOTTOM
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

    /** Left-to-right single line, used for the Latin download link so it never gets reordered. */
    private fun ltrLayout(text: String, paint: TextPaint, maxWidth: Int): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.LTR)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setMaxLines(1)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    /** Draws [layout] centred on [centerX] starting at [topY]; returns the y below the last line. */
    private fun drawCentered(canvas: Canvas, layout: StaticLayout, centerX: Float, topY: Float): Float {
        canvas.save()
        canvas.translate(centerX - layout.width / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
        return topY + layout.height
    }

    /** Shrinks [paint]'s text size until [text] fits in [maxWidth], never below [minSize]. */
    private fun fitToWidth(paint: TextPaint, text: String, maxWidth: Float, minSize: Float) {
        while (paint.textSize > minSize && paint.measureText(text) > maxWidth) {
            paint.textSize -= 0.5f
        }
    }

    /** Rounded pill with centred text, e.g. the "تم بلوغ الهدف" badge. */
    private fun drawPill(
        canvas: Canvas,
        layout: StaticLayout,
        cx: Float,
        centerY: Float,
        paint: Paint,
        containerColor: Int
    ) {
        val pillWidth = maxOf(layout.getLineWidth(0) + 104f, 320f)
        val rect = RectF(cx - pillWidth / 2f, centerY - PILL_HEIGHT / 2f, cx + pillWidth / 2f, centerY + PILL_HEIGHT / 2f)
        paint.style = Paint.Style.FILL
        paint.color = containerColor
        canvas.drawRoundRect(rect, PILL_HEIGHT / 2f, PILL_HEIGHT / 2f, paint)
        drawCentered(canvas, layout, cx, centerY - layout.height / 2f)
    }

    private fun drawOrnament(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        half: Float,
        color: Int,
        diamond: Float = 9f,
        stroke: Float = 3f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = stroke
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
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
        val dot = diamond * 0.44f
        canvas.drawCircle(cx - half, cy, dot, paint)
        canvas.drawCircle(cx + half, cy, dot, paint)
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((255f * alpha).toInt().coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
