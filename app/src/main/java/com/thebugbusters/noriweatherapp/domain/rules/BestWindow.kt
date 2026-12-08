package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.HourlyForecast
import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.feature.home.DryWindow
import com.thebugbusters.noriweatherapp.feature.home.TimelineMarker
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegment
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegmentKind
import java.time.LocalDateTime

object BestWindow {
    private const val WINDOW_HOURS = 12

    fun calculate(weather: Weather, now: LocalDateTime = weather.localNow()): DryWindow {
        val hours = weather.upcomingHours(now).take(WINDOW_HOURS)
        if (hours.isEmpty()) {
            return defaultDryWindow()
        }

        val lastLabel = "${hours.last().time.hour}h"
        val rainIndex = hours.indexOfFirst { it.isRainLikely() }
        return when {
            rainIndex < 0 -> noRain(lastLabel)
            rainIndex == 0 -> rainingNow(hours, lastLabel)
            else -> dryUntilRain(hours, rainIndex, lastLabel)
        }
    }

    private fun noRain(lastLabel: String) = DryWindow(
        badge = "Sem chuva prevista",
        segments = listOf(TimelineSegment(TimelineSegmentKind.DRY, 1.0f)),
        markers = listOf(
            TimelineMarker(0.0f, "Agora"),
            TimelineMarker(0.5f, "Tempo seco"),
            TimelineMarker(1.0f, lastLabel),
        ),
        bestUntilFraction = 0.5f,
    )

    /** Chuva já na hora atual: mostra quando o tempo seca, se secar dentro da janela. */
    private fun rainingNow(hours: List<HourlyForecast>, lastLabel: String): DryWindow {
        val rainProb = hours.first().rainProbability
        val dryIndex = hours.indexOfFirst { !it.isRainLikely() }
        if (dryIndex < 0) {
            return DryWindow(
                badge = "Chuva nas próximas horas",
                segments = listOf(TimelineSegment(TimelineSegmentKind.RAIN, 1.0f)),
                markers = listOf(
                    TimelineMarker(0.0f, "Agora Chuva $rainProb%", highlighted = true),
                    TimelineMarker(1.0f, lastLabel),
                ),
                bestUntilFraction = 0.0f,
            )
        }

        val dryStartHour = hours[dryIndex].time.hour
        val rainFraction = (dryIndex / hours.size.toFloat()).coerceIn(0.1f, 0.9f)
        return DryWindow(
            badge = "Seco a partir das ${dryStartHour}h",
            segments = listOf(
                TimelineSegment(TimelineSegmentKind.RAIN, rainFraction),
                TimelineSegment(TimelineSegmentKind.DRY, 1.0f - rainFraction),
            ),
            markers = listOf(
                TimelineMarker(0.0f, "Agora Chuva $rainProb%"),
                TimelineMarker(rainFraction, "${dryStartHour}h Seco", highlighted = true),
                TimelineMarker(1.0f, lastLabel),
            ),
            bestUntilFraction = rainFraction,
        )
    }

    private fun dryUntilRain(hours: List<HourlyForecast>, rainIndex: Int, lastLabel: String): DryWindow {
        val rainStartItem = hours[rainIndex]
        val totalItems = hours.size.toFloat()
        val dryFraction = (rainIndex / totalItems).coerceIn(0.1f, 0.9f)
        val rainFraction = ((totalItems - rainIndex) / (totalItems * 2)).coerceIn(0.1f, 0.4f)
        val laterFraction = (1.0f - dryFraction - rainFraction).coerceAtLeast(0.0f)

        val rainStartHour = rainStartItem.time.hour
        val rainProb = rainStartItem.rainProbability

        return DryWindow(
            badge = "Melhor até ${rainStartHour}h",
            segments = listOfNotNull(
                TimelineSegment(TimelineSegmentKind.DRY, dryFraction),
                TimelineSegment(TimelineSegmentKind.RAIN, rainFraction),
                if (laterFraction > 0.05f) TimelineSegment(TimelineSegmentKind.LATER, laterFraction) else null,
            ),
            markers = listOf(
                TimelineMarker(0.0f, "Agora"),
                TimelineMarker(dryFraction, "${rainStartHour}h Chuva $rainProb%", highlighted = true),
                TimelineMarker(1.0f, lastLabel),
            ),
            bestUntilFraction = (dryFraction / 2f).coerceIn(0.1f, 0.8f),
        )
    }

    private fun defaultDryWindow(): DryWindow = DryWindow(
        badge = "Sem dados",
        segments = listOf(TimelineSegment(TimelineSegmentKind.DRY, 1.0f)),
        markers = listOf(TimelineMarker(0.0f, "Agora"), TimelineMarker(1.0f, "24h")),
        bestUntilFraction = 0.5f,
    )
}
