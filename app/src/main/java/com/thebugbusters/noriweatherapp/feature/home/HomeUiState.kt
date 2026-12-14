package com.thebugbusters.noriweatherapp.feature.home

import androidx.compose.runtime.Immutable
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiText
import com.thebugbusters.noriweatherapp.core.common.uiText
import java.time.DayOfWeek
import java.time.LocalDateTime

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
    /** Antes do nascer ou depois do pôr do sol: usa o ícone e o rótulo noturnos. */
    val isNight: Boolean = false,
)

@Immutable
data class Advice(
    val title: UiText,
    val description: UiText,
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
    val label: UiText,
    val highlighted: Boolean = false,
)

@Immutable
data class DryWindow(
    val badge: UiText,
    val segments: List<TimelineSegment>,
    val markers: List<TimelineMarker>,
    /** Posição (0–1) do indicador "melhor até". */
    val bestUntilFraction: Float,
)

@Immutable
data class HourlyItem(
    /** Data e hora local da previsão: identifica a hora selecionada entre atualizações. */
    val time: LocalDateTime,
    /** Primeiro item: exibido como «Agora». */
    val isNow: Boolean,
    val temperature: Int,
    val condition: SkyCondition,
    val isNight: Boolean = false,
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
    /** As dicas vieram do Gemini; com `false`, são as das regras (offline ou sem chave). */
    val isAiAdvice: Boolean = false,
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
                isNight = true,
            ),
        ),
        adviceByCategory = mapOf(
            AdviceCategory.CLOTHING to Advice(
                title = uiText(R.string.advice_clothing_rain_title),
                description = uiText(R.string.advice_clothing_rain_at_description, 80, 17),
                icon = AdviceIcon.UMBRELLA,
            ),
            AdviceCategory.OUTING to Advice(
                title = uiText(R.string.advice_outing_leave_before_title, 17),
                description = uiText(R.string.advice_outing_leave_before_description, 17),
                icon = AdviceIcon.WALK,
            ),
            AdviceCategory.WIND_UV to Advice(
                title = uiText(R.string.advice_wind_uv_title, 5, 12),
                description = uiText(R.string.advice_wind_uv_ok_description),
                icon = AdviceIcon.SUN,
            ),
        ),
        dryWindow = DryWindow(
            badge = uiText(R.string.dry_window_best_until, 17),
            segments = listOf(
                TimelineSegment(TimelineSegmentKind.DRY, 0.42f),
                TimelineSegment(TimelineSegmentKind.RAIN, 0.33f),
                TimelineSegment(TimelineSegmentKind.LATER, 0.25f),
            ),
            markers = listOf(
                TimelineMarker(0f, uiText(R.string.hourly_now)),
                TimelineMarker(0.42f, uiText(R.string.dry_window_marker_rain_at, 17, 80), highlighted = true),
                TimelineMarker(1f, uiText(R.string.hour_short, 1)),
            ),
            bestUntilFraction = 0.22f,
        ),
        hourly = listOf(
            HourlyItem(SampleNow.withHour(14), isNow = true, 18, SkyCondition.CLOUDY),
            HourlyItem(SampleNow.withHour(15), isNow = false, 19, SkyCondition.CLOUDY),
            HourlyItem(SampleNow.withHour(16), isNow = false, 18, SkyCondition.CLOUDY),
            HourlyItem(SampleNow.withHour(17), isNow = false, 17, SkyCondition.RAIN),
            HourlyItem(SampleNow.withHour(18), isNow = false, 16, SkyCondition.RAIN),
            HourlyItem(SampleNow.withHour(19), isNow = false, 16, SkyCondition.RAIN),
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

private val SampleNow: LocalDateTime = LocalDateTime.of(2026, 12, 8, 0, 0)
