package com.thebugbusters.noriweatherapp.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppRoundedSm = RoundedCornerShape(4.dp)
val AppRoundedDefault = RoundedCornerShape(6.dp)
val AppRoundedMd = RoundedCornerShape(8.dp)
val AppRoundedLg = RoundedCornerShape(10.dp)
val AppRoundedXl = RoundedCornerShape(12.dp)

val WeatherShapes = Shapes(
    extraSmall = AppRoundedSm,
    small = AppRoundedDefault,
    medium = AppRoundedMd,
    large = AppRoundedLg,
    extraLarge = AppRoundedXl,
)
