package com.thebugbusters.noriweatherapp.feature.home

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek

enum class DayPeriod { MORNING, AFTERNOON, NIGHT }

enum class SkyCondition { SUNNY, PARTLY_CLOUDY, CLOUDY, RAIN, STORM }

enum class AdviceCategory { CLOTHING, OUTING, WIND_UV }

enum class AdviceIcon { UMBRELLA, WALK, SUN }

enum class TimelineSegmentKind { DRY, RAIN, LATER }

/**
 * O que o destaque da Home mostra para um período do seletor.
 * Com [forecastHour] `null`, são as condições de agora; senão, a previsão daquela hora.
 */
@Immutable
data class CurrentConditions(
    val temperature: Int,
    /** `null` quando a API não informa a sensação térmica. */
    val feelsLike: Int?,
    val max: Int,
    val min: Int,
    val condition: SkyCondition,
    /** Hora (0–23) em que a chuva começa nas próximas horas; `null` se não houver chuva prevista. */
    val rainStartHour: Int?,
    /** Hora (0–23) da previsão mostrada; `null` quando são as condições de agora. */
    val forecastHour: Int? = null,
)

@Immutable
data class Advice(
    val title: String,
    val description: String,
    val icon: AdviceIcon,
)

@Immutable
data class TimelineSegment(
    val kind: TimelineSegmentKind,
    val weight: Float,
)

@Immutable
data class TimelineMarker(
    val fraction: Float,
    val label: String,
    val highlighted: Boolean = false,
)

@Immutable
data class DryWindow(
    val badge: String,
    val segments: List<TimelineSegment>,
    val markers: List<TimelineMarker>,
    /** Posição (0–1) do indicador "melhor até". */
    val bestUntilFraction: Float,
)

@Immutable
data class HourlyItem(
    /** Hora local (0–23). */
    val hour: Int,
    /** Primeiro item: exibido como «Agora». */
    val isNow: Boolean,
    val temperature: Int,
    val condition: SkyCondition,
)

@Immutable
data class DailyItem(
    /** 0 = hoje, 1 = amanhã… Define o rótulo exibido. */
    val dayOffset: Int,
    val dayOfWeek: DayOfWeek,
    val condition: SkyCondition,
    val rainChance: Int,
    val min: Int,
    val max: Int,
    /** Temperatura atual, só para o dia de hoje. */
    val current: Int? = null,
)

@Immutable
data class HomeUiState(
    val city: String,
    val localTime: String,
    val conditionsByPeriod: Map<DayPeriod, CurrentConditions>,
    /** Período em que a cidade está agora; é o selecionado até o usuário escolher outro. */
    val currentPeriod: DayPeriod,
    val adviceByCategory: Map<AdviceCategory, Advice>,
    val dryWindow: DryWindow,
    val hourly: List<HourlyItem>,
    val daily: List<DailyItem>,
    val isStale: Boolean = false,
    /** A atualização pela rede falhou e a tela mostra o cache. */
    val refreshFailed: Boolean = false,
    val minutesSinceUpdate: Int? = null,
)

/**
 * Dados fixos para previews.
 */
object HomeSampleData {
    val state = HomeUiState(
        city = "São Paulo",
        localTime = "14:20",
        currentPeriod = DayPeriod.AFTERNOON,
        conditionsByPeriod = mapOf(
            DayPeriod.MORNING to CurrentConditions(
                temperature = 15,
                feelsLike = 14,
                max = 22,
                min = 16,
                condition = SkyCondition.SUNNY,
                rainStartHour = null,
                forecastHour = 9,
            ),
            DayPeriod.AFTERNOON to CurrentConditions(
                temperature = 18,
                feelsLike = 17,
                max = 22,
                min = 16,
                condition = SkyCondition.CLOUDY,
                rainStartHour = 17,
            ),
            DayPeriod.NIGHT to CurrentConditions(
                temperature = 16,
                feelsLike = 15,
                max = 22,
                min = 16,
                condition = SkyCondition.RAIN,
                rainStartHour = null,
                forecastHour = 21,
            ),
        ),
        adviceByCategory = mapOf(
            AdviceCategory.CLOTHING to Advice(
                title = "Leve guarda-chuva e jaqueta leve",
                description = "Chuva de 80% começa às 17h. Até lá, tempo seco.",
                icon = AdviceIcon.UMBRELLA,
            ),
            AdviceCategory.OUTING to Advice(
                title = "Saia antes das 15h",
                description = "Melhor janela para resolver compromissos a pé: agora até 15h.",
                icon = AdviceIcon.WALK,
            ),
            AdviceCategory.WIND_UV to Advice(
                title = "UV moderado, vento fraco",
                description = "Índice UV 5 até 15h. Vento de 12 km/h, sem rajadas.",
                icon = AdviceIcon.SUN,
            ),
        ),
        dryWindow = DryWindow(
            badge = "Melhor até 15h",
            segments = listOf(
                TimelineSegment(TimelineSegmentKind.DRY, 0.42f),
                TimelineSegment(TimelineSegmentKind.RAIN, 0.33f),
                TimelineSegment(TimelineSegmentKind.LATER, 0.25f),
            ),
            markers = listOf(
                TimelineMarker(0f, "Agora"),
                TimelineMarker(0.42f, "17h Chuva 80%", highlighted = true),
                TimelineMarker(0.75f, "21h"),
                TimelineMarker(1f, "00h"),
            ),
            bestUntilFraction = 0.22f,
        ),
        hourly = listOf(
            HourlyItem(14, isNow = true, 18, SkyCondition.CLOUDY),
            HourlyItem(15, isNow = false, 19, SkyCondition.CLOUDY),
            HourlyItem(16, isNow = false, 18, SkyCondition.CLOUDY),
            HourlyItem(17, isNow = false, 17, SkyCondition.RAIN),
            HourlyItem(18, isNow = false, 16, SkyCondition.RAIN),
            HourlyItem(19, isNow = false, 16, SkyCondition.RAIN),
        ),
        daily = listOf(
            DailyItem(0, DayOfWeek.TUESDAY, SkyCondition.RAIN, 80, 16, 22, current = 18),
            DailyItem(1, DayOfWeek.WEDNESDAY, SkyCondition.PARTLY_CLOUDY, 15, 15, 25),
            DailyItem(2, DayOfWeek.THURSDAY, SkyCondition.SUNNY, 0, 17, 28),
            DailyItem(3, DayOfWeek.FRIDAY, SkyCondition.SUNNY, 0, 18, 29),
            DailyItem(4, DayOfWeek.SATURDAY, SkyCondition.RAIN, 70, 17, 23),
            DailyItem(5, DayOfWeek.SUNDAY, SkyCondition.CLOUDY, 25, 15, 22),
        ),
    )
}
