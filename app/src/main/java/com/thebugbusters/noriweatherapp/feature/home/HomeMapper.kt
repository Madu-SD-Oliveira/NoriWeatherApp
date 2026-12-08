package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.rules.BestWindow
import com.thebugbusters.noriweatherapp.domain.rules.TipRules
import com.thebugbusters.noriweatherapp.domain.rules.isRainLikely
import com.thebugbusters.noriweatherapp.domain.rules.localNow
import com.thebugbusters.noriweatherapp.domain.rules.upcomingHours
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Quantidade de horas exibidas na Home (24h com a rolagem horizontal). */
private const val HOURS_ON_HOME = 24

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Converte o modelo de domínio no estado da Home. Puro Kotlin, testável sem Android.
 * [now] é a hora local da cidade: a previsão horária começa nela.
 */
fun Weather.toHomeUiState(now: LocalDateTime = localNow()): HomeUiState {
    val today = daily.firstOrNull()
    val upcoming = upcomingHours(now)
    val conditions = CurrentConditions(
        temperature = current.temperature.roundToInt(),
        feelsLike = current.feelsLike.roundToInt(),
        max = (today?.tempMax ?: current.temperature).roundToInt(),
        min = (today?.tempMin ?: current.temperature).roundToInt(),
        condition = current.condition.toSkyCondition(),
        rainStartHour = upcoming.firstOrNull { it.isRainLikely() }?.time?.hour,
    )
    return HomeUiState(
        city = city.name,
        localTime = now.format(TimeFormatter),
        conditionsByPeriod = DayPeriod.entries.associateWith { conditions },
        adviceByCategory = TipRules.calculateAdvice(this, now),
        dryWindow = BestWindow.calculate(this, now),
        hourly = upcoming.take(HOURS_ON_HOME).mapIndexed { index, hour ->
            HourlyItem(
                hour = hour.time.hour,
                isNow = index == 0,
                temperature = hour.temperature.roundToInt(),
                condition = hour.condition.toSkyCondition(),
            )
        },
        daily = daily.mapIndexed { index, day ->
            DailyItem(
                dayOffset = index,
                dayOfWeek = day.date.dayOfWeek,
                condition = day.condition.toSkyCondition(),
                rainChance = day.rainProbability,
                min = day.tempMin.roundToInt(),
                max = day.tempMax.roundToInt(),
                current = if (index == 0) current.temperature.roundToInt() else null,
            )
        },
    )
}

fun WeatherCondition.toSkyCondition(): SkyCondition = when (this) {
    WeatherCondition.CLEAR -> SkyCondition.SUNNY
    WeatherCondition.PARTLY_CLOUDY -> SkyCondition.PARTLY_CLOUDY
    WeatherCondition.CLOUDY, WeatherCondition.FOG, WeatherCondition.SNOW -> SkyCondition.CLOUDY
    WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> SkyCondition.RAIN
    WeatherCondition.THUNDERSTORM -> SkyCondition.STORM
}

/** Período inicial do seletor, pela hora atual. */
fun dayPeriodForHour(hour: Int): DayPeriod = when (hour) {
    in 5..11 -> DayPeriod.MORNING
    in 12..17 -> DayPeriod.AFTERNOON
    else -> DayPeriod.NIGHT
}
