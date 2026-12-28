package com.dhikr.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.ui.theme.Amiri
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val WarmCream = Color(0xFFFFF7E3)
private val DeepGold = Color(0xFFD8B36A)
private val BrightGold = Color(0xFFF0D394)

internal fun countColorFor(theme: TasbeehTheme, isDark: Boolean): Color = when (theme) {
    TasbeehTheme.CLASSIC -> WarmCream
    TasbeehTheme.MINIMAL -> if (isDark) Color(0xFFECF4EF) else Color(0xFF173D31)
    TasbeehTheme.GEOMETRIC -> WarmCream
    TasbeehTheme.GLASS -> if (isDark) Color(0xFFFFFFFF) else Color(0xFF11352B)
    TasbeehTheme.LUXE -> if (isDark) Color(0xFFF7DDA3) else Color(0xFFF2D28F)
    TasbeehTheme.BEADS -> if (isDark) Color(0xFFF4EFE3) else Color(0xFF1B3A2F)
    TasbeehTheme.NIGHT -> Color(0xFFF7F1E3)
    TasbeehTheme.ROSE -> if (isDark) Color(0xFFFFE6EC) else Color(0xFF5A2433)
    TasbeehTheme.SEA -> if (isDark) Color(0xFFE8F8FB) else Color(0xFF0F3B47)
    TasbeehTheme.SAND -> if (isDark) Color(0xFFF7E9D2) else Color(0xFF4A3420)
}

internal fun ornamentColorFor(theme: TasbeehTheme, isDark: Boolean): Color = when (theme) {
    TasbeehTheme.CLASSIC -> BrightGold
    TasbeehTheme.MINIMAL -> if (isDark) Color(0xFF8ED4B8) else Color(0xFF1F5C4A)
    TasbeehTheme.GEOMETRIC -> BrightGold
    TasbeehTheme.GLASS -> countColorFor(theme, isDark).copy(alpha = 0.65f)
    TasbeehTheme.LUXE -> if (isDark) Color(0xFFF2D28F) else Color(0xFFF0CF8C)
    TasbeehTheme.BEADS -> if (isDark) Color(0xFFF3C983) else Color(0xFFB5803E)
    TasbeehTheme.NIGHT -> Color(0xFFE9CF96)
    TasbeehTheme.ROSE -> if (isDark) Color(0xFFF3B7C4) else Color(0xFFB9657C)
    TasbeehTheme.SEA -> if (isDark) Color(0xFF86D8E6) else Color(0xFF2A8FA3)
    TasbeehTheme.SAND -> if (isDark) Color(0xFFDFAE6B) else Color(0xFFA9743A)
}

/**
 * How large the count number is relative to the medallion diameter: fewer digits read bigger, and
 * every theme has its own optical correction. Shared with the share-card renderer so the card's
 * medallion looks exactly like the one on the home screen.
 */
internal fun countSizeFactor(theme: TasbeehTheme, digits: Int): Float {
    val baseFactor = when {
        digits <= 3 -> 0.30f
        digits == 4 -> 0.25f
        digits == 5 -> 0.21f
        digits == 6 -> 0.18f
        digits == 7 -> 0.16f
        else -> 0.14f
    }
    val themeFactor = when (theme) {
        TasbeehTheme.CLASSIC -> 1.0f
        TasbeehTheme.MINIMAL -> 1.04f
        TasbeehTheme.GEOMETRIC -> 0.82f
        TasbeehTheme.GLASS -> 0.92f
        TasbeehTheme.LUXE -> 0.88f
        TasbeehTheme.BEADS -> 0.93f
        TasbeehTheme.NIGHT -> 0.96f
        TasbeehTheme.ROSE -> 0.98f
        TasbeehTheme.SEA -> 0.94f
        TasbeehTheme.SAND -> 0.97f
    }
    return baseFactor * themeFactor
}

/** Static, non-interactive tasbeeh drawing used by the home tap area, theme cards and previews. */
@Composable
fun TasbeehVisual(
    theme: TasbeehTheme,
    count: Int,
    target: Int?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val countText = ArabicText.formatNumber(count)
    val countColor = countColorFor(theme, isDark)
    val ornamentColor = ornamentColorFor(theme, isDark)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val diameter: Dp = minOf(maxWidth, maxHeight)
        val digits = countText.length
        val fontSize = (diameter.value * countSizeFactor(theme, digits) / fontScale).sp
        val ornamentWidth = (diameter.value * 0.20f).dp
        val ornamentHeight = (diameter.value * 0.045f).dp

        Canvas(Modifier.fillMaxSize()) {
            drawTasbeeh(theme, isDark, count, target)
        }

        // Tajawal draws the Arabic-Indic zero as a diamond (in the style of geometric sans fonts),
        // which reads like an ornament at display size. For zero only, Amiri's classic dot is used
        // so the starting state is unmistakably "٠".
        val isZero = count == 0
        val countFontFamily = if (isZero) Amiri else Tajawal
        val countFontSize = if (isZero) fontSize * 1.08f else fontSize

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = countText,
                color = countColor,
                fontSize = countFontSize,
                lineHeight = countFontSize * 1.05f,
                fontWeight = FontWeight.Bold,
                fontFamily = countFontFamily,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height((diameter.value * 0.018f).dp))
            OrnamentRule(
                color = ornamentColor,
                modifier = Modifier.size(width = ornamentWidth, height = ornamentHeight)
            )
        }
    }
}

@Composable
private fun OrnamentRule(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawOrnamentRule(color) }
}

/**
 * The small line-diamond-line ornament that sits under the count. Defaults to the current drawing
 * size; the share-card renderer passes an explicit centre and size so it can place it inside the
 * card's medallion.
 */
internal fun DrawScope.drawOrnamentRule(
    color: Color,
    center: Offset = Offset(size.width / 2f, size.height / 2f),
    width: Float = size.width,
    height: Float = size.height
) {
    val cy = center.y
    val cx = center.x
    val halfDiamond = height * 0.36f
    val lineEnd = cx - halfDiamond * 1.9f
    val lineStart = cx + halfDiamond * 1.9f
    val stroke = height * 0.11f
    val left = cx - width / 2f
    val right = cx + width / 2f
    drawLine(color.copy(alpha = 0.8f), Offset(left, cy), Offset(lineEnd, cy), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = 0.8f), Offset(lineStart, cy), Offset(right, cy), strokeWidth = stroke, cap = StrokeCap.Round)
    drawDiamond(Offset(cx, cy), halfDiamond, color)
    drawCircle(color.copy(alpha = 0.65f), radius = height * 0.12f, center = Offset(left, cy))
    drawCircle(color.copy(alpha = 0.65f), radius = height * 0.12f, center = Offset(right, cy))
}

/**
 * Full remaining-area tap surface. A single gesture detector covers the whole area (not just the
 * circle) and fires exactly once per tap. Pressing triggers a light bounce of the visual.
 */
@Composable
fun TasbeehTapArea(
    theme: TasbeehTheme,
    count: Int,
    target: Int?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    showHint: Boolean = false,
    onTap: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val bounce = remember { Animatable(1f) }
    var previousCount by remember { mutableIntStateOf(count) }

    LaunchedEffect(count) {
        if (count > previousCount) {
            bounce.snapTo(0.962f)
            bounce.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 850f))
        } else {
            bounce.snapTo(1f)
        }
        previousCount = count
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbeeh_tap_area")
            .semantics {
                role = Role.Button
                contentDescription = "مساحة الذكر، العدد الحالي ${ArabicText.formatNumber(count)}"
                onClick(label = "زيادة العداد") {
                    currentOnTap()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { currentOnTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        // The hint sits under the medallion with a generous, fixed gap. Both live in one centred
        // column, so the medallion and the hint always share the same vertical axis and can never
        // overlap, whatever the screen height or font scale.
        val hintBlock = if (showHint) HINT_GAP + HINT_HEIGHT else 0.dp
        val diameter = minOf(maxWidth, (maxHeight - hintBlock).coerceAtLeast(120.dp))
            .coerceAtMost(340.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TasbeehVisual(
                theme = theme,
                count = count,
                target = target,
                isDark = isDark,
                modifier = Modifier
                    .size(diameter)
                    .testTag("tasbeeh_visual")
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                    }
            )
            if (showHint) {
                Spacer(Modifier.height(HINT_GAP))
                Text(
                    text = "اضغط في أي مكان للعدّ",
                    modifier = Modifier
                        .heightIn(min = HINT_HEIGHT)
                        .testTag("tasbeeh_hint"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

private val HINT_GAP = 42.dp
private val HINT_HEIGHT = 24.dp

/**
 * Draws the medallion of [theme] with progress ring and beads. Defaults to filling the current
 * drawing size; the share-card renderer passes its own [center] and [radius] to draw the exact same
 * artwork at the card's scale.
 */
internal fun DrawScope.drawTasbeeh(
    theme: TasbeehTheme,
    isDark: Boolean,
    count: Int,
    target: Int?,
    center: Offset = Offset(size.width / 2f, size.height / 2f),
    radius: Float = min(size.width, size.height) / 2f
) {
    val c = center
    val r = radius
    val hasTarget = target != null && target > 0
    val progress = if (hasTarget) (count.toFloat() / target!!.toFloat()).coerceIn(0f, 1f) else 0f
    val goalReached = hasTarget && progress >= 1f

    when (theme) {
        TasbeehTheme.CLASSIC -> drawClassic(c, r, progress, hasTarget, isDark)
        TasbeehTheme.MINIMAL -> drawMinimal(c, r, progress, hasTarget, goalReached, isDark)
        TasbeehTheme.GEOMETRIC -> drawGeometric(c, r, progress, hasTarget, isDark)
        TasbeehTheme.GLASS -> drawGlass(c, r, progress, hasTarget, isDark)
        TasbeehTheme.LUXE -> drawLuxe(c, r, progress, hasTarget, goalReached, isDark)
        TasbeehTheme.BEADS -> drawBeads(c, r, progress, hasTarget, count, isDark)
        TasbeehTheme.NIGHT -> drawNight(c, r, progress, hasTarget, isDark)
        TasbeehTheme.ROSE -> drawRose(c, r, progress, hasTarget, goalReached, isDark)
        TasbeehTheme.SEA -> drawSea(c, r, progress, hasTarget, goalReached, isDark)
        TasbeehTheme.SAND -> drawSand(c, r, progress, hasTarget, goalReached, isDark)
    }
}

private fun DrawScope.drawClassic(c: Offset, r: Float, progress: Float, hasTarget: Boolean, isDark: Boolean) {
    val gold = DeepGold
    val goldBright = BrightGold
    val deep = if (isDark) Color(0xFF081C16) else Color(0xFF143F32)
    val mid = if (isDark) Color(0xFF194636) else Color(0xFF2C7660)

    // Soft halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(gold.copy(alpha = 0.17f), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )

    // Main medallion
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(mid, deep),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.30f),
            radius = r * 1.25f
        ),
        radius = r * 0.80f,
        center = c
    )
    drawCircle(Color.White.copy(alpha = 0.05f), radius = r * 0.735f, center = c, style = Stroke(r * 0.006f))
    drawCircle(Color.White.copy(alpha = 0.04f), radius = r * 0.655f, center = c, style = Stroke(r * 0.004f))

    // Gold rim with tiny beads
    drawCircle(gold.copy(alpha = 0.92f), radius = r * 0.80f, center = c, style = Stroke(r * 0.014f))
    val tickCount = 48
    for (i in 0 until tickCount) {
        val angle = Math.toRadians(i * 360.0 / tickCount)
        val pos = Offset(c.x + (cos(angle) * r * 0.80f).toFloat(), c.y + (sin(angle) * r * 0.80f).toFloat())
        drawCircle(goldBright.copy(alpha = 0.75f), radius = r * 0.0075f, center = pos)
    }

    // Progress ring
    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.034f,
        progress = progress,
        track = gold.copy(alpha = 0.20f),
        fill = goldBright,
        hasTarget = hasTarget
    )

    // Top marker
    drawDiamond(Offset(c.x, c.y - r * 0.905f), r * 0.040f, goldBright)
    drawDiamond(Offset(c.x, c.y - r * 0.905f), r * 0.018f, deep.copy(alpha = 0.55f))
}

private fun DrawScope.drawMinimal(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    goalReached: Boolean,
    isDark: Boolean
) {
    val primary = if (isDark) Color(0xFF8ED4B8) else Color(0xFF1F5C4A)
    val ink = if (isDark) Color(0xFFEAF2ED) else Color(0xFF173A2F)
    val gold = if (isDark) DeepGold else Color(0xFFB58A45)

    drawCircle(
        color = ink.copy(alpha = if (isDark) 0.10f else 0.06f),
        radius = r * 0.86f,
        center = c
    )
    drawCircle(
        color = ink.copy(alpha = 0.22f),
        radius = r * 0.89f,
        center = c,
        style = Stroke(r * 0.008f)
    )
    drawRingProgress(
        center = c,
        radius = r * 0.89f,
        stroke = r * 0.022f,
        progress = progress,
        track = ink.copy(alpha = 0.14f),
        fill = if (goalReached) gold else primary,
        hasTarget = hasTarget
    )

    drawCircle(
        color = if (goalReached) gold else primary,
        radius = r * 0.032f,
        center = Offset(c.x, c.y - r * 0.89f)
    )
    drawCircle(
        color = ink.copy(alpha = 0.30f),
        radius = r * 0.017f,
        center = Offset(c.x, c.y + r * 0.89f)
    )
}

private fun DrawScope.drawGeometric(c: Offset, r: Float, progress: Float, hasTarget: Boolean, isDark: Boolean) {
    val gold = if (isDark) DeepGold else Color(0xFFB58A45)
    val goldBright = if (isDark) BrightGold else Color(0xFFD4AC63)
    val deep = if (isDark) Color(0xFF0C231C) else Color(0xFF154535)
    val mid = if (isDark) Color(0xFF1F5645) else Color(0xFF2F7963)

    // Outer dotted circle
    val dots = 72
    for (i in 0 until dots) {
        val angle = Math.toRadians(i * 360.0 / dots)
        val pos = Offset(c.x + (cos(angle) * r * 0.985f).toFloat(), c.y + (sin(angle) * r * 0.985f).toFloat())
        drawCircle(gold.copy(alpha = 0.35f), radius = r * 0.006f, center = pos)
    }

    // Progress ring
    drawRingProgress(
        center = c,
        radius = r * 0.95f,
        stroke = r * 0.024f,
        progress = progress,
        track = gold.copy(alpha = 0.18f),
        fill = goldBright,
        hasTarget = hasTarget
    )

    val outer = r * 0.885f
    val half = outer / sqrt(2f)
    val fillBrush = Brush.linearGradient(
        colors = listOf(mid, deep),
        start = Offset(c.x - outer, c.y - outer),
        end = Offset(c.x + outer, c.y + outer)
    )

    val square1 = Path().apply {
        moveTo(c.x - half, c.y - half)
        lineTo(c.x + half, c.y - half)
        lineTo(c.x + half, c.y + half)
        lineTo(c.x - half, c.y + half)
        close()
    }
    val diamond = Path().apply {
        moveTo(c.x, c.y - outer)
        lineTo(c.x + outer, c.y)
        lineTo(c.x, c.y + outer)
        lineTo(c.x - outer, c.y)
        close()
    }

    drawPath(square1, fillBrush)
    drawPath(diamond, fillBrush)
    drawPath(square1, gold.copy(alpha = 0.88f), style = Stroke(r * 0.015f, join = StrokeJoin.Round))
    drawPath(diamond, gold.copy(alpha = 0.88f), style = Stroke(r * 0.015f, join = StrokeJoin.Round))

    // Second, finer star outline inside
    val inner = r * 0.69f
    val innerHalf = inner / sqrt(2f)
    val innerSquare = Path().apply {
        moveTo(c.x - innerHalf, c.y - innerHalf)
        lineTo(c.x + innerHalf, c.y - innerHalf)
        lineTo(c.x + innerHalf, c.y + innerHalf)
        lineTo(c.x - innerHalf, c.y + innerHalf)
        close()
    }
    val innerDiamond = Path().apply {
        moveTo(c.x, c.y - inner)
        lineTo(c.x + inner, c.y)
        lineTo(c.x, c.y + inner)
        lineTo(c.x - inner, c.y)
        close()
    }
    drawPath(innerSquare, gold.copy(alpha = 0.38f), style = Stroke(r * 0.009f))
    drawPath(innerDiamond, gold.copy(alpha = 0.38f), style = Stroke(r * 0.009f))

    // Subtle rays linking the star to the center medallion
    for (i in 0 until 8) {
        val angle = Math.toRadians(-90.0 + i * 45.0)
        val from = Offset(c.x + (cos(angle) * r * 0.58f).toFloat(), c.y + (sin(angle) * r * 0.58f).toFloat())
        val to = Offset(c.x + (cos(angle) * r * 0.80f).toFloat(), c.y + (sin(angle) * r * 0.80f).toFloat())
        drawLine(gold.copy(alpha = 0.22f), from, to, strokeWidth = r * 0.008f)
    }

    // Eight star tips
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val pos = Offset(c.x + (cos(angle) * outer).toFloat(), c.y + (sin(angle) * outer).toFloat())
        drawCircle(goldBright, radius = r * 0.020f, center = pos)
    }

    // Center medallion
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(mid, deep),
            center = Offset(c.x - r * 0.15f, c.y - r * 0.20f),
            radius = r * 0.72f
        ),
        radius = r * 0.58f,
        center = c
    )
    drawCircle(gold.copy(alpha = 0.95f), radius = r * 0.58f, center = c, style = Stroke(r * 0.016f))
    drawCircle(gold.copy(alpha = 0.35f), radius = r * 0.52f, center = c, style = Stroke(r * 0.007f))
}

private fun DrawScope.drawGlass(c: Offset, r: Float, progress: Float, hasTarget: Boolean, isDark: Boolean) {
    val d = r * 2f
    val baseTop = if (isDark) Color(0xFF0D1E1A) else Color(0xFFDDEDE5)
    val baseBottom = if (isDark) Color(0xFF211B2C) else Color(0xFFF8ECDA)

    // Soft coloured backdrop, clipped to a circle
    val clipCircle = Path().apply {
        addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r))
    }
    clipPath(clipCircle) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(baseTop, baseBottom),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            ),
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(d, d)
        )

        val blob1Center = Offset(c.x - r * 0.45f, c.y - r * 0.35f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF3FA58A).copy(alpha = if (isDark) 0.80f else 0.62f), Color.Transparent),
                center = blob1Center,
                radius = r * 0.95f
            ),
            radius = r * 0.95f,
            center = blob1Center
        )

        val blob2Center = Offset(c.x + r * 0.48f, c.y + r * 0.38f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0B466).copy(alpha = if (isDark) 0.58f else 0.62f), Color.Transparent),
                center = blob2Center,
                radius = r * 0.90f
            ),
            radius = r * 0.90f,
            center = blob2Center
        )

        val blob3Center = Offset(c.x + r * 0.38f, c.y - r * 0.55f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF7FA6E8).copy(alpha = if (isDark) 0.38f else 0.45f), Color.Transparent),
                center = blob3Center,
                radius = r * 0.80f
            ),
            radius = r * 0.80f,
            center = blob3Center
        )
    }

    // Frosted glass disc
    val glassColors = if (isDark) {
        listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.045f))
    } else {
        listOf(Color.White.copy(alpha = 0.64f), Color.White.copy(alpha = 0.26f))
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = glassColors,
            start = Offset(c.x - r * 0.6f, c.y - r * 0.7f),
            end = Offset(c.x + r * 0.6f, c.y + r * 0.7f)
        ),
        radius = r * 0.80f,
        center = c
    )

    // Luminous glass rim
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.10f),
                (if (isDark) Color(0xFFE4C07F) else Color.White).copy(alpha = 0.60f)
            ),
            start = Offset(c.x - r * 0.6f, c.y - r * 0.6f),
            end = Offset(c.x + r * 0.6f, c.y + r * 0.6f)
        ),
        radius = r * 0.80f,
        center = c,
        style = Stroke(r * 0.016f)
    )

    // Specular highlight
    drawArc(
        color = Color.White.copy(alpha = if (isDark) 0.48f else 0.78f),
        startAngle = 205f,
        sweepAngle = 62f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.735f, c.y - r * 0.735f),
        size = Size(r * 1.47f, r * 1.47f),
        style = Stroke(r * 0.018f, cap = StrokeCap.Round)
    )
    drawCircle(Color.White.copy(alpha = 0.10f), radius = r * 0.66f, center = c, style = Stroke(r * 0.006f))

    // Progress ring
    drawRingProgress(
        center = c,
        radius = r * 0.90f,
        stroke = r * 0.028f,
        progress = progress,
        track = Color.White.copy(alpha = if (isDark) 0.22f else 0.50f),
        fill = if (isDark) Color(0xFFF2D18E) else Color(0xFF1F5C4A),
        hasTarget = hasTarget
    )

    // Tiny glints
    drawCircle(Color.White.copy(alpha = 0.60f), radius = r * 0.018f, center = Offset(c.x - r * 0.70f, c.y + r * 0.52f))
    drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.012f, center = Offset(c.x + r * 0.76f, c.y - r * 0.46f))
}

private fun DrawScope.drawLuxe(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    goalReached: Boolean,
    isDark: Boolean
) {
    val gold = if (isDark) Color(0xFFC9A45C) else Color(0xFFA77B35)
    val goldBright = if (isDark) Color(0xFFF6DDA4) else Color(0xFFC79A4E)

    // Halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(goldBright.copy(alpha = if (isDark) 0.18f else 0.22f), Color.Transparent),
            center = c,
            radius = r * 0.985f
        ),
        radius = r * 0.985f,
        center = c
    )

    // Outer pearl or onyx disc
    val outerBrush = if (isDark) {
        Brush.radialGradient(
            colors = listOf(Color(0xFF24221D), Color(0xFF070707)),
            center = c,
            radius = r * 0.95f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEF), Color(0xFFE9D9B9)),
            center = Offset(c.x - r * 0.20f, c.y - r * 0.20f),
            radius = r * 1.15f
        )
    }
    drawCircle(brush = outerBrush, radius = r * 0.94f, center = c)
    drawCircle(gold.copy(alpha = 0.88f), radius = r * 0.94f, center = c, style = Stroke(r * 0.012f))

    // Progress ring
    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.026f,
        progress = progress,
        track = gold.copy(alpha = 0.20f),
        fill = if (goalReached) Color(0xFFFFF0C9) else goldBright,
        hasTarget = hasTarget
    )

    // Twelve diamond studs
    for (i in 0 until 12) {
        val angle = Math.toRadians(-90.0 + i * 30.0)
        val pos = Offset(c.x + (cos(angle) * r * 0.848f).toFloat(), c.y + (sin(angle) * r * 0.848f).toFloat())
        drawDiamond(pos, r * 0.022f, if (i % 3 == 0) goldBright else gold.copy(alpha = 0.65f))
    }

    // Black onyx medallion with fine gold rings
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF22241F), Color(0xFF050505)),
            center = Offset(c.x - r * 0.20f, c.y - r * 0.25f),
            radius = r * 0.95f
        ),
        radius = r * 0.79f,
        center = c
    )
    drawCircle(goldBright.copy(alpha = 0.92f), radius = r * 0.79f, center = c, style = Stroke(r * 0.015f))
    drawCircle(gold.copy(alpha = 0.38f), radius = r * 0.745f, center = c, style = Stroke(r * 0.006f))
    drawCircle(gold.copy(alpha = 0.22f), radius = r * 0.705f, center = c, style = Stroke(r * 0.004f))
}

private fun DrawScope.drawBeads(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    count: Int,
    isDark: Boolean
) {
    val gold = if (isDark) Color(0xFFD9A45B) else Color(0xFFB5803E)
    val goldBright = if (isDark) Color(0xFFF3C983) else Color(0xFFD9A45B)
    val plateTop = if (isDark) Color(0xFF172A23) else Color(0xFFFCF9F1)
    val plateBottom = if (isDark) Color(0xFF0E1B17) else Color(0xFFEDE4D0)
    val plateStroke = if (isDark) Color(0xFF344C41) else Color(0xFFDDD1B8)

    // Subtle backdrop
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(if (isDark) Color(0xFF16261F) else Color(0xFFF1EADB), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )

    // Inner plate
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(plateTop, plateBottom),
            center = Offset(c.x - r * 0.15f, c.y - r * 0.20f),
            radius = r * 0.95f
        ),
        radius = r * 0.72f,
        center = c
    )
    drawCircle(plateStroke.copy(alpha = 0.90f), radius = r * 0.72f, center = c, style = Stroke(r * 0.010f))

    // Progress ring inside the plate
    drawRingProgress(
        center = c,
        radius = r * 0.652f,
        stroke = r * 0.022f,
        progress = progress,
        track = if (isDark) Color.White.copy(alpha = 0.10f) else plateStroke.copy(alpha = 0.65f),
        fill = goldBright,
        hasTarget = hasTarget
    )

    // 33 beads with a gap at the bottom for the imam bead and tassel
    val orbit = r * 0.865f
    val cycle = if (count <= 0) 0 else ((count - 1) % 33) + 1
    val gapDegrees = 34.0
    val step = (360.0 - gapDegrees) / 32.0
    val startAngle = 90.0 + gapDegrees / 2.0
    val beadRadius = r * 0.060f

    for (i in 0 until 33) {
        val angle = Math.toRadians(startAngle + i * step)
        val pos = Offset(c.x + (cos(angle) * orbit).toFloat(), c.y + (sin(angle) * orbit).toFloat())
        drawBead(pos, beadRadius, lit = i < cycle, isDark = isDark)
    }

    // Imam bead at the bottom gap
    val imam = Offset(c.x, c.y + orbit)
    drawCircle(Color.Black.copy(alpha = if (isDark) 0.40f else 0.14f), radius = r * 0.064f, center = Offset(imam.x + r * 0.006f, imam.y + r * 0.012f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(goldBright, gold, Color(0xFF7A5528)),
            center = Offset(imam.x - r * 0.020f, imam.y - r * 0.024f),
            radius = r * 0.10f
        ),
        radius = r * 0.060f,
        center = imam
    )
    drawCircle(Color(0xFF5A3D1B).copy(alpha = 0.38f), radius = r * 0.060f, center = imam, style = Stroke(r * 0.008f))
    drawCircle(Color.White.copy(alpha = 0.42f), radius = r * 0.014f, center = Offset(imam.x - r * 0.018f, imam.y - r * 0.020f))

    // Tassel
    val tasselStart = Offset(c.x, c.y + r * 0.925f)
    val tasselEndY = c.y + r * 0.992f
    drawLine(gold, tasselStart, Offset(c.x, tasselEndY), strokeWidth = r * 0.013f, cap = StrokeCap.Round)
    drawLine(
        gold.copy(alpha = 0.88f),
        Offset(c.x, c.y + r * 0.936f),
        Offset(c.x - r * 0.036f, tasselEndY - r * 0.004f),
        strokeWidth = r * 0.009f,
        cap = StrokeCap.Round
    )
    drawLine(
        gold.copy(alpha = 0.88f),
        Offset(c.x, c.y + r * 0.936f),
        Offset(c.x + r * 0.036f, tasselEndY - r * 0.004f),
        strokeWidth = r * 0.009f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBead(pos: Offset, radius: Float, lit: Boolean, isDark: Boolean) {
    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = if (isDark) 0.35f else 0.13f),
        radius = radius * 1.04f,
        center = Offset(pos.x + radius * 0.12f, pos.y + radius * 0.22f)
    )

    val top: Color
    val mid: Color
    val bottom: Color
    if (lit) {
        top = if (isDark) Color(0xFFFBE0AC) else Color(0xFFF9DDA6)
        mid = if (isDark) Color(0xFFE0AE63) else Color(0xFFC68F47)
        bottom = if (isDark) Color(0xFF8A5A25) else Color(0xFF8E6127)
    } else if (isDark) {
        top = Color(0xFF46645A)
        mid = Color(0xFF2A4037)
        bottom = Color(0xFF16261F)
    } else {
        top = Color(0xFFF7F4EB)
        mid = Color(0xFFD8D0BE)
        bottom = Color(0xFFB8AF9B)
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(top, mid, bottom),
            center = Offset(pos.x - radius * 0.35f, pos.y - radius * 0.40f),
            radius = radius * 1.75f
        ),
        radius = radius,
        center = pos
    )
    drawCircle(
        color = if (lit) Color(0xFF6E4519).copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.10f),
        radius = radius,
        center = pos,
        style = Stroke(radius * 0.10f)
    )
    drawCircle(
        color = Color.White.copy(alpha = if (lit) 0.42f else 0.32f),
        radius = radius * 0.22f,
        center = Offset(pos.x - radius * 0.34f, pos.y - radius * 0.36f)
    )
}

// ── 1.3.0 themes: ليلي، ورد، بحري، رملي ─────────────────────────────────────────────────────────

/** Deep night-sky disc with a crescent and a few gold stars; reads the same in light and dark. */
private fun DrawScope.drawNight(c: Offset, r: Float, progress: Float, hasTarget: Boolean, isDark: Boolean) {
    val skyTop = if (isDark) Color(0xFF2C3C70) else Color(0xFF3F5288)
    val skyBottom = if (isDark) Color(0xFF0A112E) else Color(0xFF141F47)
    val silver = Color(0xFFBFD3F2)
    val moon = if (isDark) Color(0xFFF6DDA4) else Color(0xFFF2D8A0)
    val star = Color(0xFFF3F6FF)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(silver.copy(alpha = if (isDark) 0.20f else 0.16f), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skyTop, skyBottom),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.30f),
            radius = r * 1.25f
        ),
        radius = r * 0.80f,
        center = c
    )
    // Faint glow near the bottom edge, like distant city lights on the horizon.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6E86C9).copy(alpha = 0.22f), Color.Transparent),
            center = Offset(c.x, c.y + r * 0.58f),
            radius = r * 0.55f
        ),
        radius = r * 0.55f,
        center = Offset(c.x, c.y + r * 0.58f)
    )

    // Crescent at the top of the disc with a small star beside it.
    drawCrescent(
        center = Offset(c.x, c.y - r * 0.555f),
        radius = r * 0.085f,
        color = moon,
        cutOffset = Offset(r * 0.040f, -r * 0.012f)
    )
    drawSparkle(Offset(c.x + r * 0.15f, c.y - r * 0.56f), r * 0.020f, moon.copy(alpha = 0.90f))

    // Small stars in the upper and lower arcs, kept clear of the count.
    drawSparkle(Offset(c.x - r * 0.40f, c.y - r * 0.38f), r * 0.020f, star.copy(alpha = 0.90f))
    drawSparkle(Offset(c.x + r * 0.44f, c.y - r * 0.34f), r * 0.016f, star.copy(alpha = 0.80f))
    drawSparkle(Offset(c.x - r * 0.18f, c.y - r * 0.66f), r * 0.014f, star.copy(alpha = 0.75f))
    drawSparkle(Offset(c.x + r * 0.30f, c.y + r * 0.52f), r * 0.018f, star.copy(alpha = 0.80f))
    drawSparkle(Offset(c.x - r * 0.36f, c.y + r * 0.48f), r * 0.014f, star.copy(alpha = 0.70f))

    drawCircle(silver.copy(alpha = 0.55f), radius = r * 0.80f, center = c, style = Stroke(r * 0.012f))
    drawCircle(Color.White.copy(alpha = 0.06f), radius = r * 0.735f, center = c, style = Stroke(r * 0.006f))

    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.030f,
        progress = progress,
        track = silver.copy(alpha = 0.20f),
        fill = moon,
        hasTarget = hasTarget
    )
    drawSparkle(Offset(c.x, c.y - r * 0.905f), r * 0.040f, moon)
}

/** Soft rose medallion with petal dots and a tiny blossom; warm in light mode, velvet in dark. */
private fun DrawScope.drawRose(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    goalReached: Boolean,
    isDark: Boolean
) {
    val accent = if (isDark) Color(0xFFE8A7B6) else Color(0xFFD07C92)
    val deepAccent = if (isDark) Color(0xFFF3B7C4) else Color(0xFFB9657C)
    val gold = if (isDark) Color(0xFFF0D394) else Color(0xFFC79A4E)
    val top = if (isDark) Color(0xFF4A2637) else Color(0xFFFFF4F4)
    val bottom = if (isDark) Color(0xFF1E0E16) else Color(0xFFF2CBD3)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = if (isDark) 0.20f else 0.16f), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(top, bottom),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.30f),
            radius = r * 1.25f
        ),
        radius = r * 0.80f,
        center = c
    )
    drawCircle(
        color = Color.White.copy(alpha = if (isDark) 0.05f else 0.35f),
        radius = r * 0.70f,
        center = c,
        style = Stroke(r * 0.008f)
    )
    drawCircle(accent.copy(alpha = 0.90f), radius = r * 0.80f, center = c, style = Stroke(r * 0.014f))

    // Petal dots between the rim and the progress ring.
    val petals = 16
    for (i in 0 until petals) {
        val angle = Math.toRadians(i * 360.0 / petals)
        val pos = Offset(c.x + (cos(angle) * r * 0.862f).toFloat(), c.y + (sin(angle) * r * 0.862f).toFloat())
        val large = i % 2 == 0
        drawCircle(
            color = accent.copy(alpha = if (large) 0.80f else 0.40f),
            radius = r * (if (large) 0.010f else 0.006f),
            center = pos
        )
    }

    // Tiny five-petal blossom at the bottom of the disc.
    val blossom = Offset(c.x, c.y + r * 0.54f)
    for (i in 0 until 5) {
        val angle = Math.toRadians(-90.0 + i * 72.0)
        val petal = Offset(
            blossom.x + (cos(angle) * r * 0.045f).toFloat(),
            blossom.y + (sin(angle) * r * 0.045f).toFloat()
        )
        drawCircle(deepAccent.copy(alpha = 0.55f), radius = r * 0.034f, center = petal)
    }
    drawCircle(gold, radius = r * 0.020f, center = blossom)

    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.028f,
        progress = progress,
        track = accent.copy(alpha = 0.20f),
        fill = if (goalReached) gold else deepAccent,
        hasTarget = hasTarget
    )
    drawCircle(
        color = if (goalReached) gold else deepAccent,
        radius = r * 0.028f,
        center = Offset(c.x, c.y - r * 0.905f)
    )
}

/** Calm sea medallion: a soft aqua disc with three gentle waves and a few bubbles. */
private fun DrawScope.drawSea(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    goalReached: Boolean,
    isDark: Boolean
) {
    val accent = if (isDark) Color(0xFF6FC5D6) else Color(0xFF2A8FA3)
    val accentSoft = if (isDark) Color(0xFF86D8E6) else Color(0xFF4FA9BC)
    val gold = if (isDark) Color(0xFFF0D394) else Color(0xFFC79A4E)
    val top = if (isDark) Color(0xFF15485A) else Color(0xFFEAF8FA)
    val bottom = if (isDark) Color(0xFF061C25) else Color(0xFFA6D7E2)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = if (isDark) 0.20f else 0.14f), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(top, bottom),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.30f),
            radius = r * 1.25f
        ),
        radius = r * 0.80f,
        center = c
    )

    // Gentle waves across the lower part of the disc, clipped to the disc edge.
    val disc = Path().apply {
        addOval(Rect(c.x - r * 0.80f, c.y - r * 0.80f, c.x + r * 0.80f, c.y + r * 0.80f))
    }
    clipPath(disc) {
        for (k in 0 until 3) {
            val y = c.y + r * (0.42f + k * 0.115f)
            val amp = r * 0.042f
            val half = r * 0.25f
            val wave = Path().apply {
                moveTo(c.x - r * 0.85f, y)
                var x = c.x - r * 0.85f
                var up = true
                while (x < c.x + r * 0.85f) {
                    quadraticTo(x + half / 2f, y + if (up) -amp else amp, x + half, y)
                    x += half
                    up = !up
                }
            }
            drawPath(
                path = wave,
                color = accentSoft.copy(alpha = 0.50f - k * 0.13f),
                style = Stroke(r * 0.016f, cap = StrokeCap.Round)
            )
        }
    }

    // Bubbles near the top.
    drawCircle(
        color = accent.copy(alpha = 0.45f),
        radius = r * 0.026f,
        center = Offset(c.x + r * 0.40f, c.y - r * 0.50f),
        style = Stroke(r * 0.010f)
    )
    drawCircle(accent.copy(alpha = 0.55f), radius = r * 0.016f, center = Offset(c.x + r * 0.54f, c.y - r * 0.36f))
    drawCircle(accent.copy(alpha = 0.40f), radius = r * 0.014f, center = Offset(c.x - r * 0.46f, c.y - r * 0.44f))

    drawCircle(accent.copy(alpha = 0.85f), radius = r * 0.80f, center = c, style = Stroke(r * 0.014f))

    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.028f,
        progress = progress,
        track = accent.copy(alpha = 0.18f),
        fill = if (goalReached) gold else accent,
        hasTarget = hasTarget
    )
    // Top marker: a small bubble.
    drawCircle(
        color = if (goalReached) gold else accent,
        radius = r * 0.034f,
        center = Offset(c.x, c.y - r * 0.905f)
    )
    drawCircle(
        color = top.copy(alpha = 0.85f),
        radius = r * 0.013f,
        center = Offset(c.x - r * 0.010f, c.y - r * 0.915f)
    )
}

/** Warm sand disc with a dotted ring and four terracotta diamonds on the rim. */
private fun DrawScope.drawSand(
    c: Offset,
    r: Float,
    progress: Float,
    hasTarget: Boolean,
    goalReached: Boolean,
    isDark: Boolean
) {
    val terracotta = if (isDark) Color(0xFFC99A62) else Color(0xFFB07A45)
    val terracottaSoft = if (isDark) Color(0xFFDFAE6B) else Color(0xFFC9955C)
    val gold = if (isDark) Color(0xFFF6DDA4) else Color(0xFFD9A45B)
    val top = if (isDark) Color(0xFF34281B) else Color(0xFFFDF6E7)
    val bottom = if (isDark) Color(0xFF18110A) else Color(0xFFE7D1AB)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(terracottaSoft.copy(alpha = if (isDark) 0.18f else 0.16f), Color.Transparent),
            center = c,
            radius = r * 0.98f
        ),
        radius = r * 0.98f,
        center = c
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(top, bottom),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.30f),
            radius = r * 1.25f
        ),
        radius = r * 0.80f,
        center = c
    )
    drawCircle(terracotta.copy(alpha = 0.32f), radius = r * 0.735f, center = c, style = Stroke(r * 0.007f))

    // Dotted ring between the rim and the progress ring.
    val dots = 44
    for (i in 0 until dots) {
        val angle = Math.toRadians(i * 360.0 / dots)
        val pos = Offset(c.x + (cos(angle) * r * 0.862f).toFloat(), c.y + (sin(angle) * r * 0.862f).toFloat())
        drawCircle(terracotta.copy(alpha = 0.55f), radius = r * 0.0065f, center = pos)
    }
    drawCircle(terracotta.copy(alpha = 0.90f), radius = r * 0.80f, center = c, style = Stroke(r * 0.014f))

    // Cardinal diamonds sitting on the rim (top one doubles as the start marker).
    for (i in 0 until 4) {
        val angle = Math.toRadians(90.0 + i * 90.0)
        val pos = Offset(c.x + (cos(angle) * r * 0.80f).toFloat(), c.y + (sin(angle) * r * 0.80f).toFloat())
        drawDiamond(pos, r * 0.030f, terracottaSoft)
        drawDiamond(pos, r * 0.013f, bottom.copy(alpha = 0.65f))
    }

    drawRingProgress(
        center = c,
        radius = r * 0.905f,
        stroke = r * 0.028f,
        progress = progress,
        track = terracotta.copy(alpha = 0.18f),
        fill = if (goalReached) gold else terracotta,
        hasTarget = hasTarget
    )
}

/** A small four-point sparkle used by the night theme. */
private fun DrawScope.drawSparkle(center: Offset, size: Float, color: Color) {
    drawCircle(color, radius = size * 0.34f, center = center)
    drawLine(
        color = color,
        start = Offset(center.x - size, center.y),
        end = Offset(center.x + size, center.y),
        strokeWidth = size * 0.30f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x, center.y - size),
        end = Offset(center.x, center.y + size),
        strokeWidth = size * 0.30f,
        cap = StrokeCap.Round
    )
}

/** A true crescent: a full disc minus an offset copy of itself. */
private fun DrawScope.drawCrescent(center: Offset, radius: Float, color: Color, cutOffset: Offset) {
    val full = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    val cutCenter = Offset(center.x + cutOffset.x, center.y + cutOffset.y)
    val cutRadius = radius * 0.84f
    val cut = Path().apply {
        addOval(Rect(cutCenter.x - cutRadius, cutCenter.y - cutRadius, cutCenter.x + cutRadius, cutCenter.y + cutRadius))
    }
    val crescent = Path().apply { op(full, cut, PathOperation.Difference) }
    drawPath(crescent, color)
}

private fun DrawScope.drawRingProgress(
    center: Offset,
    radius: Float,
    stroke: Float,
    progress: Float,
    track: Color,
    fill: Color,
    hasTarget: Boolean,
    startAngle: Float = -90f
) {
    drawCircle(color = track, radius = radius, center = center, style = Stroke(stroke))
    if (hasTarget && progress > 0.001f) {
        drawArc(
            color = fill,
            startAngle = startAngle,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawDiamond(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        lineTo(center.x + size, center.y)
        lineTo(center.x, center.y + size)
        lineTo(center.x - size, center.y)
        close()
    }
    drawPath(path, color)
}
