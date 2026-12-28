package com.dhikr.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Brand icons that Material does not provide.
 *
 * [Tasbeeh] is a ring of nine prayer beads around a small plus, echoing the app logo: the beads
 * say «مسبحة» and the plus says «عدّ». It labels the home tab and the «العودة إلى المسبحة» actions
 * instead of generic glyphs (the kitchen-counter icon that used to stand for the tasbeeh).
 */
object AppIcons {

    val Tasbeeh: ImageVector by lazy {
        val beads = 9
        val ringRadius = 7.35f
        val beadRadius = 2.15f
        val builder = ImageVector.Builder(
            name = "Tasbeeh",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        builder.path(fill = SolidColor(Color.Black)) {
            repeat(beads) { index ->
                val angle = Math.toRadians(-90.0 + index * 360.0 / beads)
                val cx = 12f + (ringRadius * cos(angle)).toFloat()
                val cy = 12f + (ringRadius * sin(angle)).toFloat()
                moveTo(cx - beadRadius, cy)
                arcToRelative(
                    beadRadius, beadRadius, 0f,
                    isMoreThanHalf = true, isPositiveArc = true,
                    dx1 = beadRadius * 2f, dy1 = 0f
                )
                arcToRelative(
                    beadRadius, beadRadius, 0f,
                    isMoreThanHalf = true, isPositiveArc = true,
                    dx1 = -beadRadius * 2f, dy1 = 0f
                )
                close()
            }
        }
        // The "count" half of the brand mark: a small rounded plus in the middle of the ring.
        builder.path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 9.65f)
            lineTo(12f, 14.35f)
            moveTo(9.65f, 12f)
            lineTo(14.35f, 12f)
        }
        builder.build()
    }
}
