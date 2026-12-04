package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Chance de chuva a partir da qual a Home avisa «Chuva às Xh». */
private const val RAIN_ALERT_THRESHOLD = 50

/** Quantidade de horas exibidas na Home. Passa a 24 com a rolagem horizontal (fase 2). */
private const val HOURS_ON_HOME = 6

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Converte o modelo de domínio no estado da Home. Puro Kotlin, testável sem Android. */
fun Weather.toHomeUiState(now: LocalDateTime = LocalDateTime.now()): HomeUiState {
    val today = daily.firstOrNull()
    val conditions = CurrentConditions(
        temperature = current.temperature.roundToInt(),
        feelsLike = current.feelsLike.roundToInt(),
        max = (today?.tempMax ?: current.temperature).roundToInt(),
        min = (today?.tempMin ?: current.temperature).roundToInt(),
        condition = current.condition.toSkyCondition(),
        rainStartHour = hourly.firstOrNull { it.rainProbability >= RAIN_ALERT_THRESHOLD }?.time?.hour,
    )
    return HomeUiState(
        city = city.name,
        localTime = now.format(TimeFormatter),
        // TODO(fase 2): dados próprios de cada período; hoje o seletor só troca a tonalidade.
        conditionsByPeriod = DayPeriod.entries.associateWith { conditions },
        // TODO(fase 2): substituir por TipRules / AiAssistant.
        adviceByCategory = HomeSampleData.state.adviceByCategory,
        // TODO(fase 2): substituir por BestWindow.
        dryWindow = HomeSampleData.state.dryWindow,
        hourly = hourly.take(HOURS_ON_HOME).mapIndexed { index, hour ->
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
