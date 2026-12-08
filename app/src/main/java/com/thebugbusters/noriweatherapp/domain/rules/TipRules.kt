package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.Weather
import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition
import com.thebugbusters.noriweatherapp.feature.home.Advice
import com.thebugbusters.noriweatherapp.feature.home.AdviceCategory
import com.thebugbusters.noriweatherapp.feature.home.AdviceIcon
import kotlin.math.roundToInt

object TipRules {

    fun calculateAdvice(weather: Weather): Map<AdviceCategory, Advice> {
        val currentTemp = weather.current.temperature.roundToInt()
        val rainItem = weather.hourly.take(12).firstOrNull { it.rainProbability >= 50 }
        val maxUv = weather.hourly.take(12).maxOfOrNull { it.uvIndex } ?: 0.0
        val windSpeed = weather.current.windSpeed.roundToInt()

        val clothingAdvice = when {
            rainItem != null -> Advice(
                title = "Leve guarda-chuva e capa leve",
                description = "Chuva de ${rainItem.rainProbability}% prevista a partir das ${rainItem.time.hour}h.",
                icon = AdviceIcon.UMBRELLA,
            )
            weather.current.condition == WeatherCondition.RAIN || weather.current.condition == WeatherCondition.THUNDERSTORM -> Advice(
                title = "Leve guarda-chuva e agasalho",
                description = "Está chovendo no momento. Mantenha-se protegido.",
                icon = AdviceIcon.UMBRELLA,
            )
            currentTemp < 16 -> Advice(
                title = "Use agasalho reforçado",
                description = "Temperatura de ${currentTemp}°C pede roupas quentes para o dia.",
                icon = AdviceIcon.WALK,
            )
            currentTemp >= 26 -> Advice(
                title = "Roupas leves e protetor solar",
                description = "Dia quente de ${currentTemp}°C. Prefira tecidos leves e hidrate-se.",
                icon = AdviceIcon.SUN,
            )
            else -> Advice(
                title = "Roupas confortáveis",
                description = "Temperatura agradável de ${currentTemp}°C. Bom para um passeio.",
                icon = AdviceIcon.WALK,
            )
        }

        val outingAdvice = when {
            rainItem != null -> Advice(
                title = "Saia antes das ${rainItem.time.hour}h",
                description = "Aproveite a janela de tempo seco até ${rainItem.time.hour}h.",
                icon = AdviceIcon.WALK,
            )
            else -> Advice(
                title = "Excelente dia para atividades ao ar livre",
                description = "Sem previsão de chuva para as próximas horas.",
                icon = AdviceIcon.WALK,
            )
        }

        val windUvAdvice = Advice(
            title = "Índice UV ${maxUv.roundToInt()}, vento de ${windSpeed} km/h",
            description = if (maxUv >= 6) {
                "UV elevado! Use protetor solar e óculos escuros nas horas de pico."
            } else {
                "Vento e radiação UV em níveis confortáveis para atividades externas."
            },
            icon = AdviceIcon.SUN,
        )

        return mapOf(
            AdviceCategory.CLOTHING to clothingAdvice,
            AdviceCategory.OUTING to outingAdvice,
            AdviceCategory.WIND_UV to windUvAdvice,
        )
    }
}
