package com.thebugbusters.noriweatherapp.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.thebugbusters.noriweatherapp.core.common.TemperatureArg
import com.thebugbusters.noriweatherapp.core.common.UiText

/**
 * Resolve o [UiText] com os recursos do idioma atual. Argumentos [UiText] são resolvidos também,
 * e [TemperatureArg] vira o número na unidade escolhida (°C ou °F).
 */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String {
    val unit = LocalTemperatureUnit.current
    val resolved = args.map { arg ->
        when (arg) {
            is UiText -> arg.asString()
            is TemperatureArg -> arg.celsius.toUnit(unit)
            else -> arg
        }
    }
    return stringResource(id, *resolved.toTypedArray())
}
