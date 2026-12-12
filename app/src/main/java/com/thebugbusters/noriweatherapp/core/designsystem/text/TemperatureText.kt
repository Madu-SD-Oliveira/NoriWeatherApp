package com.thebugbusters.noriweatherapp.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.rules.UnitConverter
import kotlin.math.roundToInt

/**
 * Unidade de temperatura escolhida nas Configurações, fornecida na raiz da UI ([MainActivity]).
 * Os estados de tela guardam Celsius; a conversão acontece só na hora de exibir.
 */
val LocalTemperatureUnit = staticCompositionLocalOf { TemperatureUnit.CELSIUS }

/** Converte uma temperatura em Celsius para a unidade da tela. */
fun Int.toUnit(unit: TemperatureUnit): Int = when (unit) {
    TemperatureUnit.CELSIUS -> this
    TemperatureUnit.FAHRENHEIT -> UnitConverter.celsiusToFahrenheit(toDouble()).roundToInt()
}

/** Esta temperatura (em Celsius) na unidade escolhida pela pessoa. */
@Composable
@ReadOnlyComposable
fun Int.inDisplayUnit(): Int = toUnit(LocalTemperatureUnit.current)

/** Símbolo da unidade escolhida: `°C` ou `°F`. */
@Composable
@ReadOnlyComposable
fun temperatureUnitSymbol(): String =
    if (LocalTemperatureUnit.current == TemperatureUnit.CELSIUS) "°C" else "°F"
