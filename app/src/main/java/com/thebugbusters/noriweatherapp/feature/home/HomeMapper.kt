package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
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

/** Horas à frente em que o aviso «Chuva às Xh» procura chuva. */
private const val RAIN_ALERT_HOURS = 12

/** Hora representativa de cada período no seletor Manhã/Tarde/Noite. */
private val PeriodForecastHour = mapOf(
    DayPeriod.MORNING to 9,
    DayPeriod.AFTERNOON to 15,
    DayPeriod.NIGHT to 21,
)

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Converte o modelo de domínio no estado da Home. Puro Kotlin, testável sem Android.
 * [now] é a hora local da cidade: a previsão horária começa nela.
 */
fun Weather.toHomeUiState(now: LocalDateTime = localNow()): HomeUiState {
    val today = daily.firstOrNull { it.date == now.toLocalDate() } ?: daily.firstOrNull()
    val upcoming = upcomingHours(now)
    val nowConditions = CurrentConditions(
        temperature = current.temperature.roundToInt(),
        feelsLike = current.feelsLike.roundToInt(),
        max = (today?.tempMax ?: current.temperature).roundToInt(),
        min = (today?.tempMin ?: current.temperature).roundToInt(),
        condition = current.condition.toSkyCondition(),
        rainStartHour = upcoming.take(RAIN_ALERT_HOURS).firstOrNull { it.isRainLikely() }?.time?.hour,
    )
    val currentPeriod = dayPeriodForHour(now.hour)
    return HomeUiState(
        city = city.name,
        localTime = now.format(TimeFormatter),
        // O período atual mostra agora; os outros, a próxima ocorrência da sua hora
        // (um período que já passou hoje mostra a de amanhã).
        conditionsByPeriod = DayPeriod.entries.associateWith { period ->
            if (period == currentPeriod) {
                nowConditions
            } else {
                upcoming.firstOrNull { it.time.hour == PeriodForecastHour.getValue(period) }
                    ?.let { forecastConditions(it) }
                    ?: nowConditions
            }
        },
        currentPeriod = currentPeriod,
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

/** Previsão de uma hora no formato do destaque, com máxima e mínima do dia dela. */
private fun Weather.forecastConditions(hour: HourlyForecast): CurrentConditions {
    val day = daily.firstOrNull { it.date == hour.time.toLocalDate() }
    return CurrentConditions(
        temperature = hour.temperature.roundToInt(),
        feelsLike = hour.feelsLike?.roundToInt(),
        max = (day?.tempMax ?: hour.temperature).roundToInt(),
        min = (day?.tempMin ?: hour.temperature).roundToInt(),
        condition = hour.condition.toSkyCondition(),
        rainStartHour = null,
        forecastHour = hour.time.hour,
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
