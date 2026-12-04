package com.thebugbusters.noriweatherapp.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.thebugbusters.noriweatherapp.R

val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
)

/** Algarismos de largura fixa para temperaturas, horários e porcentagens. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Temperatura de destaque da Home. */
val HeroTemperatureStyle = TextStyle(
    fontFamily = PoppinsFontFamily,
    fontWeight = FontWeight.Light,
    fontSize = 96.sp,
    lineHeight = 100.sp,
    letterSpacing = (-2).sp,
    fontFeatureSettings = "tnum",
)

val HeroDegreeStyle = TextStyle(
    fontFamily = PoppinsFontFamily,
    fontWeight = FontWeight.Light,
    fontSize = 40.sp,
    lineHeight = 44.sp,
)

enum class FontSizeScale(val scaleFactor: Float, val label: String) {
    SMALL(0.85f, "Pequeno"),
    MEDIUM(1.0f, "Padrão"),
    LARGE(1.15f, "Grande"),
}

val LocalFontSizeScale = staticCompositionLocalOf { FontSizeScale.MEDIUM }

fun Typography.scale(factor: Float): Typography {
    if (factor == 1.0f) return this
    return Typography(
        displayLarge = displayLarge.copy(fontSize = displayLarge.fontSize * factor, lineHeight = displayLarge.lineHeight * factor),
        displayMedium = displayMedium.copy(fontSize = displayMedium.fontSize * factor, lineHeight = displayMedium.lineHeight * factor),
        displaySmall = displaySmall.copy(fontSize = displaySmall.fontSize * factor, lineHeight = displaySmall.lineHeight * factor),
        headlineLarge = headlineLarge.copy(fontSize = headlineLarge.fontSize * factor, lineHeight = headlineLarge.lineHeight * factor),
        headlineMedium = headlineMedium.copy(fontSize = headlineMedium.fontSize * factor, lineHeight = headlineMedium.lineHeight * factor),
        headlineSmall = headlineSmall.copy(fontSize = headlineSmall.fontSize * factor, lineHeight = headlineSmall.lineHeight * factor),
        titleLarge = titleLarge.copy(fontSize = titleLarge.fontSize * factor, lineHeight = titleLarge.lineHeight * factor),
        titleMedium = titleMedium.copy(fontSize = titleMedium.fontSize * factor, lineHeight = titleMedium.lineHeight * factor),
        titleSmall = titleSmall.copy(fontSize = titleSmall.fontSize * factor, lineHeight = titleSmall.lineHeight * factor),
        bodyLarge = bodyLarge.copy(fontSize = bodyLarge.fontSize * factor, lineHeight = bodyLarge.lineHeight * factor),
        bodyMedium = bodyMedium.copy(fontSize = bodyMedium.fontSize * factor, lineHeight = bodyMedium.lineHeight * factor),
        bodySmall = bodySmall.copy(fontSize = bodySmall.fontSize * factor, lineHeight = bodySmall.lineHeight * factor),
        labelLarge = labelLarge.copy(fontSize = labelLarge.fontSize * factor, lineHeight = labelLarge.lineHeight * factor),
        labelMedium = labelMedium.copy(fontSize = labelMedium.fontSize * factor, lineHeight = labelMedium.lineHeight * factor),
        labelSmall = labelSmall.copy(fontSize = labelSmall.fontSize * factor, lineHeight = labelSmall.lineHeight * factor),
    )
}

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 64.sp,
        lineHeight = 72.sp,
        letterSpacing = (-1.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)
