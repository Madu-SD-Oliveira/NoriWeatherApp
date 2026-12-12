package com.thebugbusters.noriweatherapp.core.common

/**
 * Temperatura em Celsius usada como argumento de [UiText]. O texto é resolvido na unidade
 * escolhida nas Configurações (°C ou °F), sem o mapper precisar conhecer a preferência.
 */
data class TemperatureArg(val celsius: Int)
