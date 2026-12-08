package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.annotation.RawRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriMotion
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition

/**
 * Animação Lottie da condição, de dia ou de noite. Arquivos do Meteocons, de Bas Milius
 * (MIT, licença em `assets/licenses/meteocons.txt`).
 */
@RawRes
fun SkyCondition.animationRes(isNight: Boolean): Int = when (this) {
    SkyCondition.SUNNY -> if (isNight) R.raw.meteocons_clear_night else R.raw.meteocons_clear_day
    SkyCondition.PARTLY_CLOUDY ->
        if (isNight) R.raw.meteocons_partly_cloudy_night else R.raw.meteocons_partly_cloudy_day
    SkyCondition.CLOUDY -> R.raw.meteocons_cloudy
    SkyCondition.RAIN -> if (isNight) R.raw.meteocons_overcast_night_rain else R.raw.meteocons_overcast_day_rain
    SkyCondition.STORM ->
        if (isNight) R.raw.meteocons_thunderstorms_night_rain else R.raw.meteocons_thunderstorms_day_rain
}

/**
 * Ícone de clima animado em loop. Decorativo: não entra na árvore de acessibilidade.
 * Com as animações do sistema desligadas, o Lottie mostra o quadro final, parado.
 */
@Composable
fun AnimatedWeatherIcon(
    condition: SkyCondition,
    isNight: Boolean,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = condition.animationRes(isNight),
        animationSpec = tween(NoriMotion.SURFACE_ENTER_MILLIS, easing = NoriMotion.EaseOut),
        modifier = modifier,
        label = "weatherIcon",
    ) { res ->
        val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(res))
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = LottieConstants.IterateForever,
        )
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(name = "AnimatedWeatherIcon — Light", showBackground = true)
@Preview(
    name = "AnimatedWeatherIcon — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun AnimatedWeatherIconPreview() {
    NoriWeatherAppTheme {
        Row {
            SkyCondition.entries.forEach {
                AnimatedWeatherIcon(it, isNight = false, modifier = Modifier.size(64.dp))
            }
        }
    }
}
