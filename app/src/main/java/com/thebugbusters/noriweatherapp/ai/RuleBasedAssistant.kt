package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.rules.RAIN_LIKELY_PROBABILITY
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.text.Normalizer

/**
 * Assistente offline, baseado em regras. Responde quando não há chave do Gemini e é o
 * fallback quando o Gemini falha (sem internet, cota esgotada, resposta bloqueada).
 *
 * Reconhece o assunto da pergunta por palavras-chave e responde com os números da previsão.
 * As respostas são conteúdo do assistente, como as do Gemini, por isso ficam aqui e não no
 * `strings.xml`.
 */
class RuleBasedAssistant : AiAssistant {

    override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> =
        Result.success(
            DailyTips(
                summary = "${ctx.cityName}: ${ctx.temperatureC}°, ${ctx.condition}. " +
                    "Máxima de ${ctx.maxC}° e mínima de ${ctx.minC}°.",
                tips = listOf(clothing(ctx), umbrella(ctx), sun(ctx)),
                source = TipSource.RULES,
            ),
        )

    override fun chat(
        history: List<ChatMessage>,
        ctx: WeatherContext,
        prefs: AiPreferences,
    ): Flow<ChatChunk> {
        val question = history.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty().normalized()
        val reply = when {
            question.hasAny("chuva", "chove", "guarda", "molh", "sombrinha") -> umbrella(ctx)
            question.hasAny("vest", "roupa", "casaco", "frio", "calor", "blusa") -> clothing(ctx)
            question.hasAny("correr", "corrida", "bike", "bicicleta", "pedal", "caminh", "sair", "melhor hora", "horario") ->
                activity(ctx)
            question.hasAny("protetor", "sol", "uv", "pele") -> sun(ctx)
            question.hasAny("lavar", "secar", "varal") -> laundry(ctx)
            question.hasAny("vento", "ventando") -> "Vento de ${ctx.windKmh} km/h em ${ctx.cityName} agora."
            else -> summary(ctx)
        }
        return flowOf(ChatChunk(reply, isFinal = true))
    }

    private fun summary(ctx: WeatherContext) =
        "Agora em ${ctx.cityName}: ${ctx.temperatureC}° (sensação de ${ctx.feelsLikeC}°), ${ctx.condition}. " +
            "Hoje a máxima é ${ctx.maxC}° e a mínima ${ctx.minC}°. ${umbrella(ctx)}"

    private fun umbrella(ctx: WeatherContext): String {
        val rain = ctx.firstRain()
        return when {
            rain == null -> "Sem chuva prevista nas próximas horas: pode deixar o guarda-chuva em casa."
            rain == ctx.rainChanceByHour.entries.first() ->
                "Está com cara de chuva agora (${rain.value}%). Leve guarda-chuva."
            else -> "Chuva provável a partir das ${rain.key} (${rain.value}%). Leve guarda-chuva."
        }
    }

    private fun clothing(ctx: WeatherContext): String = when {
        ctx.feelsLikeC < COLD_BELOW -> "Sensação de ${ctx.feelsLikeC}°: vá de casaco."
        ctx.feelsLikeC >= HOT_FROM -> "Sensação de ${ctx.feelsLikeC}°: roupa leve e água por perto."
        ctx.maxC - ctx.minC >= BIG_RANGE ->
            "Entre ${ctx.minC}° e ${ctx.maxC}° hoje: vá em camadas e leve uma blusa."
        else -> "Sensação de ${ctx.feelsLikeC}°: roupa leve resolve, com uma blusa fina para a noite."
    }

    private fun activity(ctx: WeatherContext): String {
        val rain = ctx.firstRain()
        val dryHours = ctx.rainChanceByHour.entries.takeWhile { it.value < RAIN_LIKELY_PROBABILITY }
        return when {
            rain == null -> "Tempo firme nas próximas horas. ${uvAdvice(ctx)}"
            dryHours.isEmpty() -> "Agora está chuvoso. Se puder, espere a chuva passar para sair."
            else -> "Dá para sair até umas ${rain.key}, quando a chuva deve chegar (${rain.value}%)."
        }
    }

    private fun sun(ctx: WeatherContext): String = uvAdvice(ctx)

    private fun uvAdvice(ctx: WeatherContext): String = when {
        ctx.uvIndex >= HIGH_UV -> "UV chega a ${ctx.uvIndex}: use protetor solar e evite o sol do meio-dia."
        ctx.uvIndex >= MODERATE_UV -> "UV moderado (${ctx.uvIndex}): protetor solar é uma boa ideia."
        else -> "UV baixo (${ctx.uvIndex}) nas próximas horas."
    }

    private fun laundry(ctx: WeatherContext): String = when {
        ctx.firstRain() != null -> "Chuva à vista: melhor secar a roupa dentro de casa hoje."
        ctx.windKmh >= BREEZY -> "Sem chuva e com vento: ótimo dia para estender a roupa."
        else -> "Sem chuva nas próximas horas: dá para lavar e estender a roupa."
    }

    private fun WeatherContext.firstRain() =
        rainChanceByHour.entries.firstOrNull { it.value >= RAIN_LIKELY_PROBABILITY }

    private fun String.normalized(): String =
        Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Diacritics, "")

    private fun String.hasAny(vararg words: String) = words.any { it in this }

    private companion object {
        const val COLD_BELOW = 16
        const val HOT_FROM = 26
        const val BIG_RANGE = 8
        const val HIGH_UV = 6
        const val MODERATE_UV = 3
        const val BREEZY = 15
        val Diacritics = Regex("\\p{Mn}+")
    }
}
