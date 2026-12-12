package com.thebugbusters.noriweatherapp.feature.details

import com.thebugbusters.noriweatherapp.core.common.TemperatureArg
import androidx.annotation.StringRes
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.domain.model.CurrentWeather
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.rules.AQI_SCALE_MAX
import com.thebugbusters.noriweatherapp.domain.rules.AirQualityLevel
import com.thebugbusters.noriweatherapp.domain.rules.CompassDirection
import com.thebugbusters.noriweatherapp.domain.rules.PressureTrend
import com.thebugbusters.noriweatherapp.domain.rules.VisibilityLevel
import com.thebugbusters.noriweatherapp.domain.rules.dewPoint
import com.thebugbusters.noriweatherapp.domain.rules.localNow
import com.thebugbusters.noriweatherapp.domain.rules.pressureTrend
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private const val VISIBILITY_DECIMAL_LIMIT_KM = 10.0

private val Unavailable = uiText(R.string.details_unavailable)

fun Weather.toWeatherDetailsUiState(now: LocalDateTime = localNow()): WeatherDetailsUiState {
    val today = daily.firstOrNull { it.date == now.toLocalDate() }
    return WeatherDetailsUiState(
        city = city.name,
        localTime = now.format(TimeFormatter),
        temperature = current.temperature.roundToInt(),
        metrics = listOf(
            current.humidityMetric(),
            current.windMetric(),
            pressureMetric(pressureTrend(now)),
            current.visibilityMetric(),
        ),
        airQuality = airQuality?.let {
            val level = AirQualityLevel.fromAqi(it.usAqi)
            AirQualityDetails(
                label = uiText(R.string.details_aqi_value, uiText(level.labelRes), it.usAqi),
                advice = uiText(level.adviceRes),
                fraction = (it.usAqi.toFloat() / AQI_SCALE_MAX).coerceIn(0f, 1f),
            )
        },
        sunTimes = if (today?.sunrise != null && today.sunset != null) {
            SunTimes(today.sunrise.format(TimeFormatter), today.sunset.format(TimeFormatter))
        } else {
            null
        },
    )
}

private fun CurrentWeather.humidityMetric() = DetailMetric(
    label = uiText(R.string.details_humidity),
    value = humidity?.let { uiText(R.string.details_percent, it) } ?: Unavailable,
    supporting = listOfNotNull(
        humidity?.let { uiText(R.string.details_dew_point, TemperatureArg(dewPoint(temperature, it).roundToInt())) },
    ),
)

private fun CurrentWeather.windMetric() = DetailMetric(
    label = uiText(R.string.details_wind),
    value = uiText(R.string.details_speed_kmh, windSpeed.roundToInt()),
    supporting = listOfNotNull(
        windDirection?.let { uiText(CompassDirection.fromDegrees(it).labelRes) },
        windGusts?.let { uiText(R.string.details_gusts, it.roundToInt()) },
    ),
)

private fun Weather.pressureMetric(trend: PressureTrend?) = DetailMetric(
    label = uiText(R.string.details_pressure),
    value = current.pressure?.let { uiText(R.string.details_pressure_hpa, it.roundToInt()) } ?: Unavailable,
    supporting = listOfNotNull(trend?.let { uiText(it.labelRes) }),
)

private fun CurrentWeather.visibilityMetric(): DetailMetric {
    // Arredonda antes de comparar: 9,96 km vira 10 km, não «10,0 km».
    val km = visibility?.let { (it / 100).roundToInt() / 10.0 }
    return DetailMetric(
        label = uiText(R.string.details_visibility),
        value = when {
            km == null -> Unavailable
            km < VISIBILITY_DECIMAL_LIMIT_KM -> uiText(R.string.details_distance_km_decimal, km)
            else -> uiText(R.string.details_distance_km, km.roundToInt())
        },
        supporting = listOfNotNull(visibility?.let { uiText(VisibilityLevel.fromMeters(it).labelRes) }),
    )
}

@get:StringRes
private val CompassDirection.labelRes: Int
    get() = when (this) {
        CompassDirection.NORTH -> R.string.direction_north
        CompassDirection.NORTHEAST -> R.string.direction_northeast
        CompassDirection.EAST -> R.string.direction_east
        CompassDirection.SOUTHEAST -> R.string.direction_southeast
        CompassDirection.SOUTH -> R.string.direction_south
        CompassDirection.SOUTHWEST -> R.string.direction_southwest
        CompassDirection.WEST -> R.string.direction_west
        CompassDirection.NORTHWEST -> R.string.direction_northwest
    }

@get:StringRes
private val PressureTrend.labelRes: Int
    get() = when (this) {
        PressureTrend.RISING -> R.string.pressure_rising
        PressureTrend.RISING_SLIGHTLY -> R.string.pressure_rising_slightly
        PressureTrend.STEADY -> R.string.pressure_steady
        PressureTrend.FALLING_SLIGHTLY -> R.string.pressure_falling_slightly
        PressureTrend.FALLING -> R.string.pressure_falling
    }

@get:StringRes
private val VisibilityLevel.labelRes: Int
    get() = when (this) {
        VisibilityLevel.EXCELLENT -> R.string.visibility_excellent
        VisibilityLevel.GOOD -> R.string.visibility_good
        VisibilityLevel.LIGHT_FOG -> R.string.visibility_light_fog
        VisibilityLevel.DENSE_FOG -> R.string.visibility_dense_fog
    }

@get:StringRes
private val AirQualityLevel.labelRes: Int
    get() = when (this) {
        AirQualityLevel.GOOD -> R.string.aqi_good
        AirQualityLevel.MODERATE -> R.string.aqi_moderate
        AirQualityLevel.UNHEALTHY_FOR_SENSITIVE -> R.string.aqi_unhealthy_sensitive
        AirQualityLevel.UNHEALTHY -> R.string.aqi_unhealthy
        AirQualityLevel.VERY_UNHEALTHY -> R.string.aqi_very_unhealthy
        AirQualityLevel.HAZARDOUS -> R.string.aqi_hazardous
    }

@get:StringRes
private val AirQualityLevel.adviceRes: Int
    get() = when (this) {
        AirQualityLevel.GOOD -> R.string.aqi_good_advice
        AirQualityLevel.MODERATE -> R.string.aqi_moderate_advice
        AirQualityLevel.UNHEALTHY_FOR_SENSITIVE -> R.string.aqi_unhealthy_sensitive_advice
        AirQualityLevel.UNHEALTHY -> R.string.aqi_unhealthy_advice
        AirQualityLevel.VERY_UNHEALTHY -> R.string.aqi_very_unhealthy_advice
        AirQualityLevel.HAZARDOUS -> R.string.aqi_hazardous_advice
    }
