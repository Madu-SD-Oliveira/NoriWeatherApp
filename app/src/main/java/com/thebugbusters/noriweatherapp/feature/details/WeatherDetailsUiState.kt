package com.thebugbusters.noriweatherapp.feature.details

import com.thebugbusters.noriweatherapp.core.common.TemperatureArg
import androidx.compose.runtime.Immutable
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiText
import com.thebugbusters.noriweatherapp.core.common.uiText

@Immutable
data class DetailMetric(
    val label: UiText,
    val value: UiText,
    val supporting: List<UiText> = emptyList(),
)

@Immutable
data class AirQualityDetails(
    val label: UiText,
    val advice: UiText,
    val fraction: Float,
)

@Immutable
data class SunTimes(
    val sunrise: String,
    val sunset: String,
)

@Immutable
data class WeatherDetailsUiState(
    val city: String,
    val localTime: String,
    val temperature: Int,
    val metrics: List<DetailMetric>,
    val airQuality: AirQualityDetails?,
    val sunTimes: SunTimes?,
)

object WeatherDetailsSampleData {
    val state = WeatherDetailsUiState(
        city = "São Paulo",
        localTime = "14:20",
        temperature = 18,
        metrics = listOf(
            DetailMetric(
                label = uiText(R.string.details_humidity),
                value = uiText(R.string.details_percent, 78),
                supporting = listOf(uiText(R.string.details_dew_point, TemperatureArg(14))),
            ),
            DetailMetric(
                label = uiText(R.string.details_wind),
                value = uiText(R.string.details_speed_kmh, 20),
                supporting = listOf(uiText(R.string.direction_southeast), uiText(R.string.details_gusts, 32)),
            ),
            DetailMetric(
                label = uiText(R.string.details_pressure),
                value = uiText(R.string.details_pressure_hpa, 1014),
                supporting = listOf(uiText(R.string.pressure_falling_slightly)),
            ),
            DetailMetric(
                label = uiText(R.string.details_visibility),
                value = uiText(R.string.details_distance_km_decimal, 8.5),
                supporting = listOf(uiText(R.string.visibility_good)),
            ),
        ),
        airQuality = AirQualityDetails(
            label = uiText(R.string.details_aqi_value, uiText(R.string.aqi_good), 34),
            advice = uiText(R.string.aqi_good_advice),
            fraction = 34 / 300f,
        ),
        sunTimes = SunTimes(sunrise = "06:14", sunset = "18:42"),
    )
}
