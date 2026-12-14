package com.thebugbusters.noriweatherapp.feature.home

import com.thebugbusters.noriweatherapp.core.common.TemperatureArg
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.AiAdvice
import com.thebugbusters.noriweatherapp.core.common.uiText
import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.TipCategory
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.domain.rules.BestWindow
import com.thebugbusters.noriweatherapp.domain.rules.ClothingTip
import com.thebugbusters.noriweatherapp.domain.rules.DailyTips
import com.thebugbusters.noriweatherapp.domain.rules.DryWindowForecast
import com.thebugbusters.noriweatherapp.domain.rules.OutingTip
import com.thebugbusters.noriweatherapp.domain.rules.RAIN_ALERT_HOURS
import com.thebugbusters.noriweatherapp.domain.rules.TipRules
import com.thebugbusters.noriweatherapp.domain.rules.WindUvTip
import com.thebugbusters.noriweatherapp.domain.rules.isRainLikely
import com.thebugbusters.noriweatherapp.domain.rules.localNow
import com.thebugbusters.noriweatherapp.domain.rules.upcomingHours
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Quantidade de horas exibidas na Home (24h com a rolagem horizontal). */
private const val HOURS_ON_HOME = 24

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
        isNight = !current.isDay,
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
        adviceByCategory = TipRules.calculate(this, now).toAdvice(),
        dryWindow = BestWindow.calculate(this, now).toDryWindow(),
        hourly = upcoming.take(HOURS_ON_HOME).mapIndexed { index, hour ->
            val day = daily.firstOrNull { it.date == hour.time.toLocalDate() }
            HourlyItem(
                time = hour.time,
                isNow = index == 0,
                temperature = hour.temperature.roundToInt(),
                condition = hour.condition.toSkyCondition(),
                isNight = if (index == 0) !current.isDay else isNight(hour.time, day?.sunrise, day?.sunset),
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
        isNight = isNight(hour.time, day?.sunrise, day?.sunset),
    )
}

/** Sem nascer e pôr do sol na previsão, considera dia das 6h às 17h59. */
private val DAYLIGHT_HOURS = 6..17

private fun isNight(time: LocalDateTime, sunrise: LocalDateTime?, sunset: LocalDateTime?): Boolean =
    if (sunrise == null || sunset == null) {
        time.hour !in DAYLIGHT_HOURS
    } else {
        time.isBefore(sunrise) || !time.isBefore(sunset)
    }

/**
 * Troca as dicas das regras pelas do Gemini nas abas que a IA respondeu. Uma aba sem
 * resposta da IA continua com a dica das regras; o ícone de cada aba é sempre o das regras.
 */
fun HomeUiState.withAiAdvice(advice: Map<TipCategory, AiAdvice>): HomeUiState {
    val merged = adviceByCategory.mapValues { (category, rules) ->
        advice[category.toTipCategory()]?.let { ai ->
            rules.copy(
                title = uiText(R.string.text_raw, ai.title),
                description = uiText(R.string.text_raw, ai.description),
            )
        } ?: rules
    }
    return copy(adviceByCategory = merged, isAiAdvice = merged != adviceByCategory)
}

private fun AdviceCategory.toTipCategory(): TipCategory = when (this) {
    AdviceCategory.CLOTHING -> TipCategory.CLOTHING
    AdviceCategory.OUTING -> TipCategory.OUTING
    AdviceCategory.WIND_UV -> TipCategory.WIND_UV
}

fun DailyTips.toAdvice(): Map<AdviceCategory, Advice> = mapOf(
    AdviceCategory.CLOTHING to clothing.toAdvice(),
    AdviceCategory.OUTING to outing.toAdvice(),
    AdviceCategory.WIND_UV to windUv.toAdvice(),
)

private fun ClothingTip.toAdvice(): Advice = when (this) {
    is ClothingTip.RainExpected -> Advice(
        title = uiText(R.string.advice_clothing_rain_title),
        description = if (startHour == null) {
            uiText(R.string.advice_clothing_rain_now_description, probability)
        } else {
            uiText(R.string.advice_clothing_rain_at_description, probability, startHour)
        },
        icon = AdviceIcon.UMBRELLA,
    )
    ClothingTip.RainingNow -> Advice(
        title = uiText(R.string.advice_clothing_raining_title),
        description = uiText(R.string.advice_clothing_raining_description),
        icon = AdviceIcon.UMBRELLA,
    )
    is ClothingTip.Cold -> Advice(
        title = uiText(R.string.advice_clothing_cold_title),
        description = uiText(R.string.advice_clothing_cold_description, TemperatureArg(temperature)),
        icon = AdviceIcon.WALK,
    )
    is ClothingTip.Hot -> Advice(
        title = uiText(R.string.advice_clothing_hot_title),
        description = uiText(R.string.advice_clothing_hot_description, TemperatureArg(temperature)),
        icon = AdviceIcon.SUN,
    )
    is ClothingTip.Mild -> Advice(
        title = uiText(R.string.advice_clothing_mild_title),
        description = uiText(R.string.advice_clothing_mild_description, TemperatureArg(temperature)),
        icon = AdviceIcon.WALK,
    )
}

private fun OutingTip.toAdvice(): Advice = when (this) {
    is OutingTip.WaitForRainToStop -> Advice(
        title = uiText(R.string.advice_outing_wait_title),
        description = if (dryFromHour != null) {
            uiText(R.string.advice_outing_wait_dry_at_description, dryFromHour)
        } else {
            uiText(R.string.advice_outing_wait_no_dry_description)
        },
        icon = AdviceIcon.UMBRELLA,
    )
    is OutingTip.LeaveBefore -> Advice(
        title = uiText(R.string.advice_outing_leave_before_title, rainHour),
        description = uiText(R.string.advice_outing_leave_before_description, rainHour),
        icon = AdviceIcon.WALK,
    )
    OutingTip.NoRain -> Advice(
        title = uiText(R.string.advice_outing_no_rain_title),
        description = uiText(R.string.advice_outing_no_rain_description),
        icon = AdviceIcon.WALK,
    )
}

private fun WindUvTip.toAdvice(): Advice = Advice(
    title = uiText(R.string.advice_wind_uv_title, maxUvIndex, windKmh),
    description = if (isUvHigh) {
        uiText(R.string.advice_wind_uv_high_description)
    } else {
        uiText(R.string.advice_wind_uv_ok_description)
    },
    icon = AdviceIcon.SUN,
)

/** Converte a janela seca do domínio no desenho do cartão: faixas, rótulos e indicador. */
fun DryWindowForecast.toDryWindow(): DryWindow = when (this) {
    DryWindowForecast.NoData -> DryWindow(
        badge = uiText(R.string.dry_window_no_data),
        segments = listOf(TimelineSegment(TimelineSegmentKind.DRY, 1.0f)),
        markers = listOf(
            TimelineMarker(0.0f, uiText(R.string.hourly_now)),
            TimelineMarker(1.0f, uiText(R.string.hour_short, 24)),
        ),
        bestUntilFraction = 0.5f,
    )
    is DryWindowForecast.NoRain -> DryWindow(
        badge = uiText(R.string.dry_window_no_rain),
        segments = listOf(TimelineSegment(TimelineSegmentKind.DRY, 1.0f)),
        markers = listOf(
            TimelineMarker(0.0f, uiText(R.string.hourly_now)),
            TimelineMarker(0.5f, uiText(R.string.dry_window_marker_dry)),
            TimelineMarker(1.0f, uiText(R.string.hour_short, lastHour)),
        ),
        bestUntilFraction = 0.5f,
    )
    is DryWindowForecast.RainingNow -> if (dryFromIndex == null || dryFromHour == null) {
        DryWindow(
            badge = uiText(R.string.dry_window_rain_all),
            segments = listOf(TimelineSegment(TimelineSegmentKind.RAIN, 1.0f)),
            markers = listOf(
                TimelineMarker(0.0f, uiText(R.string.dry_window_marker_now_rain, probability), highlighted = true),
                TimelineMarker(1.0f, uiText(R.string.hour_short, lastHour)),
            ),
            bestUntilFraction = 0.0f,
        )
    } else {
        val rainFraction = (dryFromIndex / windowHours.toFloat()).coerceIn(0.1f, 0.9f)
        DryWindow(
            badge = uiText(R.string.dry_window_dry_from, dryFromHour),
            segments = listOf(
                TimelineSegment(TimelineSegmentKind.RAIN, rainFraction),
                TimelineSegment(TimelineSegmentKind.DRY, 1.0f - rainFraction),
            ),
            markers = listOf(
                TimelineMarker(0.0f, uiText(R.string.dry_window_marker_now_rain, probability)),
                TimelineMarker(rainFraction, uiText(R.string.dry_window_marker_dry_at, dryFromHour), highlighted = true),
                TimelineMarker(1.0f, uiText(R.string.hour_short, lastHour)),
            ),
            bestUntilFraction = rainFraction,
        )
    }
    is DryWindowForecast.DryUntilRain -> {
        val total = windowHours.toFloat()
        val dryFraction = (rainIndex / total).coerceIn(0.1f, 0.9f)
        val rainFraction = ((total - rainIndex) / (total * 2)).coerceIn(0.1f, 0.4f)
        val laterFraction = (1.0f - dryFraction - rainFraction).coerceAtLeast(0.0f)
        DryWindow(
            badge = uiText(R.string.dry_window_best_until, rainHour),
            segments = listOfNotNull(
                TimelineSegment(TimelineSegmentKind.DRY, dryFraction),
                TimelineSegment(TimelineSegmentKind.RAIN, rainFraction),
                if (laterFraction > 0.05f) TimelineSegment(TimelineSegmentKind.LATER, laterFraction) else null,
            ),
            markers = listOf(
                TimelineMarker(0.0f, uiText(R.string.hourly_now)),
                TimelineMarker(dryFraction, uiText(R.string.dry_window_marker_rain_at, rainHour, probability), highlighted = true),
                TimelineMarker(1.0f, uiText(R.string.hour_short, lastHour)),
            ),
            bestUntilFraction = (dryFraction / 2f).coerceIn(0.1f, 0.8f),
        )
    }
}

fun WeatherCondition.toSkyCondition(): SkyCondition = when (this) {
    WeatherCondition.CLEAR -> SkyCondition.SUNNY
    WeatherCondition.PARTLY_CLOUDY -> SkyCondition.PARTLY_CLOUDY
    WeatherCondition.CLOUDY, WeatherCondition.FOG, WeatherCondition.SNOW -> SkyCondition.CLOUDY
    WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> SkyCondition.RAIN
    WeatherCondition.THUNDERSTORM -> SkyCondition.STORM
}

/**
 * Posição da hora escolhida ([selected], em ISO) na lista; «Agora» (0) se não houver
 * escolha ou se a hora já saiu da lista.
 */
fun List<HourlyItem>.indexOfHour(selected: String?): Int =
    if (selected == null) 0 else indexOfFirst { it.time.toString() == selected }.coerceAtLeast(0)

/** Período inicial do seletor, pela hora atual. */
fun dayPeriodForHour(hour: Int): DayPeriod = when (hour) {
    in 5..11 -> DayPeriod.MORNING
    in 12..17 -> DayPeriod.AFTERNOON
    else -> DayPeriod.NIGHT
}
