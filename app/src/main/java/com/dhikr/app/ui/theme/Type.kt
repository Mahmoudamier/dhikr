package com.dhikr.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dhikr.app.R

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    spacing: Double = 0.0
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = spacing.sp
)

val DhikrTypography = Typography(
    displayLarge = style(Tajawal, FontWeight.Bold, 64, 72),
    displayMedium = style(Tajawal, FontWeight.Bold, 50, 58),
    displaySmall = style(Tajawal, FontWeight.Bold, 38, 46),
    headlineLarge = style(Amiri, FontWeight.Bold, 34, 44),
    headlineMedium = style(Amiri, FontWeight.Bold, 29, 38),
    headlineSmall = style(Amiri, FontWeight.Bold, 25, 34),
    titleLarge = style(Tajawal, FontWeight.Bold, 22, 31),
    titleMedium = style(Tajawal, FontWeight.Bold, 17, 27),
    titleSmall = style(Tajawal, FontWeight.Medium, 15, 24),
    bodyLarge = style(Tajawal, FontWeight.Normal, 17, 29),
    bodyMedium = style(Tajawal, FontWeight.Normal, 15, 25),
    bodySmall = style(Tajawal, FontWeight.Normal, 13, 22),
    labelLarge = style(Tajawal, FontWeight.Bold, 15, 23),
    labelMedium = style(Tajawal, FontWeight.Medium, 13, 20),
    labelSmall = style(Tajawal, FontWeight.Medium, 11, 17)
)
