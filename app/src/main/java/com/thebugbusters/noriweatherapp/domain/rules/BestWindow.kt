package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.feature.home.DryWindow
import com.thebugbusters.noriweatherapp.feature.home.TimelineMarker
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegment
import com.thebugbusters.noriweatherapp.feature.home.TimelineSegmentKind

object BestWindow {
    private const val RAIN_THRESHOLD_PROBABILITY = 40

    fun calculate(weather: Weather): DryWindow {
        val hourly = weather.hourly.take(12)
        if (hourly.isEmpty()) {
            return defaultDryWindow()
        }

        val rainStartItem = hourly.firstOrNull { it.rainProbability >= RAIN_THRESHOLD_PROBABILITY }
        if (rainStartItem == null) {
            return DryWindow(
                badge = "Sem chuva prevista",
                segments = listOf(TimelineSegment(TimelineSegmentKind.DRY, 1.0f)),
                markers = listOf(
                    TimelineMarker(0.0f, "Agora"),
                    TimelineMarker(0.5f, "Tempo seco"),
                    TimelineMarker(1.0f, "${hourly.last().time.hour}h"),
                ),
                bestUntilFraction = 0.5f,
            )
        }

        val rainIndex = hourly.indexOf(rainStartItem).coerceAtLeast(0)
        val totalItems = hourly.size.toFloat()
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
                TimelineMarker(1.0f, "${hourly.last().time.hour}h"),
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
