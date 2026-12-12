package com.thebugbusters.noriweatherapp.ai

import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import com.thebugbusters.noriweatherapp.domain.rules.RAIN_LIKELY_PROBABILITY
import com.thebugbusters.noriweatherapp.domain.rules.UnitConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.text.Normalizer
import kotlin.math.roundToInt

/**
 * Assistente offline, baseado em regras. Responde quando não há chave do Gemini e é o
 * fallback quando o Gemini falha (sem internet, cota esgotada, resposta bloqueada).
 *
 * Reconhece o assunto da pergunta por palavras-chave (em português, inglês e espanhol) e
 * responde com os números da previsão, no idioma e na unidade de temperatura do app.
 * As respostas são conteúdo do assistente, como as do Gemini, por isso ficam aqui
 * ([RulePhrases]) e não no `strings.xml`.
 */
class RuleBasedAssistant : AiAssistant {

    override suspend fun dailyTips(ctx: WeatherContext, prefs: AiPreferences): Result<DailyTips> {
        val reply = Reply(ctx, prefs)
        return Result.success(
            DailyTips(
                summary = reply.phrases.tipsSummary(ctx.cityName, reply.temp(ctx.temperatureC), reply.condition, reply.temp(ctx.maxC), reply.temp(ctx.minC)),
                tips = listOf(reply.clothing(), reply.umbrella(), reply.sun()),
                source = TipSource.RULES,
            ),
        )
    }

    override fun chat(
        history: List<ChatMessage>,
        ctx: WeatherContext,
        prefs: AiPreferences,
    ): Flow<ChatChunk> {
        val question = history.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty().normalized()
        val reply = Reply(ctx, prefs)
        val text = when {
            question.hasAny(UmbrellaWords) -> reply.umbrella()
            question.hasAny(ClothingWords) -> reply.clothing()
            question.hasAny(ActivityWords) -> reply.activity()
            question.hasAny(SunWords) -> reply.sun()
            question.hasAny(LaundryWords) -> reply.laundry()
            question.hasAny(WindWords) -> reply.phrases.wind(ctx.windKmh, ctx.cityName)
            else -> reply.summary()
        }
        return flowOf(ChatChunk(text, isFinal = true))
    }

    /** Monta as respostas de uma pergunta com a previsão, o idioma e a unidade escolhidos. */
    private class Reply(private val ctx: WeatherContext, prefs: AiPreferences) {
        val phrases: RulePhrases = RulePhrases.of(prefs.language)
        private val unit = prefs.unit
        val condition: String = phrases.condition(ctx.condition)

        /** Temperatura do contexto (Celsius) na unidade do app, com o símbolo de grau. */
        fun temp(celsius: Int): String = when (unit) {
            TemperatureUnit.CELSIUS -> "$celsius°"
            TemperatureUnit.FAHRENHEIT -> "${UnitConverter.celsiusToFahrenheit(celsius.toDouble()).roundToInt()}°F"
        }

        fun summary(): String = phrases.summary(
            city = ctx.cityName,
            temperature = temp(ctx.temperatureC),
            feelsLike = temp(ctx.feelsLikeC),
            condition = condition,
            max = temp(ctx.maxC),
            min = temp(ctx.minC),
        ) + " " + umbrella()

        fun umbrella(): String {
            val rain = ctx.firstRain()
            return when {
                rain == null -> phrases.noRain()
                rain == ctx.rainChanceByHour.entries.first() -> phrases.rainNow(rain.value)
                else -> phrases.rainAt(rain.key, rain.value)
            }
        }

        fun clothing(): String = when {
            ctx.feelsLikeC < COLD_BELOW -> phrases.clothingCold(temp(ctx.feelsLikeC))
            ctx.feelsLikeC >= HOT_FROM -> phrases.clothingHot(temp(ctx.feelsLikeC))
            ctx.maxC - ctx.minC >= BIG_RANGE -> phrases.clothingLayers(temp(ctx.minC), temp(ctx.maxC))
            else -> phrases.clothingMild(temp(ctx.feelsLikeC))
        }

        fun activity(): String {
            val rain = ctx.firstRain()
            val dryHours = ctx.rainChanceByHour.entries.takeWhile { it.value < RAIN_LIKELY_PROBABILITY }
            return when {
                rain == null -> phrases.activityDry() + " " + sun()
                dryHours.isEmpty() -> phrases.activityRainingNow()
                else -> phrases.activityUntil(rain.key, rain.value)
            }
        }

        fun sun(): String = when {
            ctx.uvIndex >= HIGH_UV -> phrases.uvHigh(ctx.uvIndex)
            ctx.uvIndex >= MODERATE_UV -> phrases.uvModerate(ctx.uvIndex)
            else -> phrases.uvLow(ctx.uvIndex)
        }

        fun laundry(): String = when {
            ctx.firstRain() != null -> phrases.laundryRain()
            ctx.windKmh >= BREEZY -> phrases.laundryWindy()
            else -> phrases.laundryDry()
        }
    }

    private companion object {
        const val COLD_BELOW = 16
        const val HOT_FROM = 26
        const val BIG_RANGE = 8
        const val HIGH_UV = 6
        const val MODERATE_UV = 3
        const val BREEZY = 15
        val Diacritics = Regex("\\p{Mn}+")

        // Palavras-chave sem acento, em português, inglês e espanhol.
        val UmbrellaWords = listOf(
            "chuva", "chove", "guarda", "molh", "sombrinha",
            "rain", "umbrella", "wet", "lluvia", "llueve", "paraguas", "llover",
        )
        val ClothingWords = listOf(
            "vest", "roupa", "casaco", "frio", "calor", "blusa",
            "wear", "clothes", "jacket", "coat", "cold", "hot",
            "ropa", "chaqueta", "abrigo", "ponerme",
        )
        val ActivityWords = listOf(
            "correr", "corrida", "bike", "bicicleta", "pedal", "caminh", "sair", "melhor hora", "horario",
            "run", "cycl", "walk", "go out", "best time",
            "caminar", "salir", "mejor hora", "andar en bici",
        )
        val SunWords = listOf("protetor", "sol", "uv", "pele", "sunscreen", "sun", "skin", "protector", "piel")
        val LaundryWords = listOf("lavar", "secar", "varal", "laundry", "dry clothes", "tender", "colada")
        val WindWords = listOf("vento", "ventando", "wind", "viento")

        fun String.normalized(): String =
            Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Diacritics, "")

        fun String.hasAny(words: List<String>) = words.any { it in this }

        fun WeatherContext.firstRain() =
            rainChanceByHour.entries.firstOrNull { it.value >= RAIN_LIKELY_PROBABILITY }
    }
}

/** Frases do [RuleBasedAssistant] em cada idioma do app. Temperaturas já chegam formatadas. */
internal interface RulePhrases {
    fun condition(promptLabel: String): String
    fun tipsSummary(city: String, temperature: String, condition: String, max: String, min: String): String
    fun summary(city: String, temperature: String, feelsLike: String, condition: String, max: String, min: String): String
    fun noRain(): String
    fun rainNow(probability: Int): String
    fun rainAt(hour: String, probability: Int): String
    fun clothingCold(feelsLike: String): String
    fun clothingHot(feelsLike: String): String
    fun clothingLayers(min: String, max: String): String
    fun clothingMild(feelsLike: String): String
    fun activityDry(): String
    fun activityRainingNow(): String
    fun activityUntil(hour: String, probability: Int): String
    fun uvHigh(uv: Int): String
    fun uvModerate(uv: Int): String
    fun uvLow(uv: Int): String
    fun laundryRain(): String
    fun laundryWindy(): String
    fun laundryDry(): String
    fun wind(kmh: Int, city: String): String

    companion object {
        fun of(language: AppLanguage): RulePhrases = when (language) {
            AppLanguage.PORTUGUESE -> PortuguesePhrases
            AppLanguage.ENGLISH -> EnglishPhrases
            AppLanguage.SPANISH -> SpanishPhrases
        }
    }
}

/** A condição chega no [WeatherContext] como rótulo em português (é dado do prompt). */
private val ConditionLabels = mapOf(
    "céu limpo" to Triple("céu limpo", "clear sky", "cielo despejado"),
    "parcialmente nublado" to Triple("parcialmente nublado", "partly cloudy", "parcialmente nublado"),
    "nublado" to Triple("nublado", "cloudy", "nublado"),
    "neblina" to Triple("neblina", "fog", "niebla"),
    "garoa" to Triple("garoa", "drizzle", "llovizna"),
    "chuva" to Triple("chuva", "rain", "lluvia"),
    "tempestade" to Triple("tempestade", "thunderstorm", "tormenta"),
    "neve" to Triple("neve", "snow", "nieve"),
)

private object PortuguesePhrases : RulePhrases {
    override fun condition(promptLabel: String) = ConditionLabels[promptLabel]?.first ?: promptLabel
    override fun tipsSummary(city: String, temperature: String, condition: String, max: String, min: String) =
        "$city: $temperature, $condition. Máxima de $max e mínima de $min."
    override fun summary(city: String, temperature: String, feelsLike: String, condition: String, max: String, min: String) =
        "Agora em $city: $temperature (sensação de $feelsLike), $condition. Hoje a máxima é $max e a mínima $min."
    override fun noRain() = "Sem chuva prevista nas próximas horas: pode deixar o guarda-chuva em casa."
    override fun rainNow(probability: Int) = "Está com cara de chuva agora ($probability%). Leve guarda-chuva."
    override fun rainAt(hour: String, probability: Int) =
        "Chuva provável a partir das $hour ($probability%). Leve guarda-chuva."
    override fun clothingCold(feelsLike: String) = "Sensação de $feelsLike: vá de casaco."
    override fun clothingHot(feelsLike: String) = "Sensação de $feelsLike: roupa leve e água por perto."
    override fun clothingLayers(min: String, max: String) = "Entre $min e $max hoje: vá em camadas e leve uma blusa."
    override fun clothingMild(feelsLike: String) =
        "Sensação de $feelsLike: roupa leve resolve, com uma blusa fina para a noite."
    override fun activityDry() = "Tempo firme nas próximas horas."
    override fun activityRainingNow() = "Agora está chuvoso. Se puder, espere a chuva passar para sair."
    override fun activityUntil(hour: String, probability: Int) =
        "Dá para sair até umas $hour, quando a chuva deve chegar ($probability%)."
    override fun uvHigh(uv: Int) = "UV chega a $uv: use protetor solar e evite o sol do meio-dia."
    override fun uvModerate(uv: Int) = "UV moderado ($uv): protetor solar é uma boa ideia."
    override fun uvLow(uv: Int) = "UV baixo ($uv) nas próximas horas."
    override fun laundryRain() = "Chuva à vista: melhor secar a roupa dentro de casa hoje."
    override fun laundryWindy() = "Sem chuva e com vento: ótimo dia para estender a roupa."
    override fun laundryDry() = "Sem chuva nas próximas horas: dá para lavar e estender a roupa."
    override fun wind(kmh: Int, city: String) = "Vento de $kmh km/h em $city agora."
}

private object EnglishPhrases : RulePhrases {
    override fun condition(promptLabel: String) = ConditionLabels[promptLabel]?.second ?: promptLabel
    override fun tipsSummary(city: String, temperature: String, condition: String, max: String, min: String) =
        "$city: $temperature, $condition. High of $max and low of $min."
    override fun summary(city: String, temperature: String, feelsLike: String, condition: String, max: String, min: String) =
        "Right now in $city: $temperature (feels like $feelsLike), $condition. Today's high is $max and the low $min."
    override fun noRain() = "No rain expected in the next few hours: you can leave the umbrella at home."
    override fun rainNow(probability: Int) = "It looks like rain right now ($probability%). Take an umbrella."
    override fun rainAt(hour: String, probability: Int) =
        "Rain likely from ${hour.toEnglishHour()} ($probability%). Take an umbrella."
    override fun clothingCold(feelsLike: String) = "Feels like $feelsLike: wear a coat."
    override fun clothingHot(feelsLike: String) = "Feels like $feelsLike: light clothes and keep water at hand."
    override fun clothingLayers(min: String, max: String) =
        "Between $min and $max today: dress in layers and bring a sweater."
    override fun clothingMild(feelsLike: String) =
        "Feels like $feelsLike: light clothes will do, with a thin sweater for the evening."
    override fun activityDry() = "Steady weather in the next few hours."
    override fun activityRainingNow() = "It's rainy right now. If you can, wait for the rain to pass before heading out."
    override fun activityUntil(hour: String, probability: Int) =
        "You can head out until around ${hour.toEnglishHour()}, when rain should arrive ($probability%)."
    override fun uvHigh(uv: Int) = "UV reaches $uv: wear sunscreen and avoid the midday sun."
    override fun uvModerate(uv: Int) = "Moderate UV ($uv): sunscreen is a good idea."
    override fun uvLow(uv: Int) = "Low UV ($uv) in the next few hours."
    override fun laundryRain() = "Rain on the way: better dry your clothes indoors today."
    override fun laundryWindy() = "No rain and a good breeze: a great day to hang out the laundry."
    override fun laundryDry() = "No rain in the next few hours: you can wash and hang out the laundry."
    override fun wind(kmh: Int, city: String) = "Wind at $kmh km/h in $city right now."

    /** "17h" → "17:00". */
    private fun String.toEnglishHour(): String = removeSuffix("h").let { "$it:00" }
}

private object SpanishPhrases : RulePhrases {
    override fun condition(promptLabel: String) = ConditionLabels[promptLabel]?.third ?: promptLabel
    override fun tipsSummary(city: String, temperature: String, condition: String, max: String, min: String) =
        "$city: $temperature, $condition. Máxima de $max y mínima de $min."
    override fun summary(city: String, temperature: String, feelsLike: String, condition: String, max: String, min: String) =
        "Ahora en $city: $temperature (sensación de $feelsLike), $condition. Hoy la máxima es $max y la mínima $min."
    override fun noRain() = "No se espera lluvia en las próximas horas: puedes dejar el paraguas en casa."
    override fun rainNow(probability: Int) = "Parece que va a llover ahora ($probability%). Lleva paraguas."
    override fun rainAt(hour: String, probability: Int) =
        "Lluvia probable a partir de las ${hour.toSpanishHour()} ($probability%). Lleva paraguas."
    override fun clothingCold(feelsLike: String) = "Sensación de $feelsLike: ponte un abrigo."
    override fun clothingHot(feelsLike: String) = "Sensación de $feelsLike: ropa ligera y agua a mano."
    override fun clothingLayers(min: String, max: String) =
        "Entre $min y $max hoy: vístete por capas y lleva un suéter."
    override fun clothingMild(feelsLike: String) =
        "Sensación de $feelsLike: con ropa ligera basta, y un suéter fino para la noche."
    override fun activityDry() = "Tiempo estable en las próximas horas."
    override fun activityRainingNow() = "Ahora está lluvioso. Si puedes, espera a que pase la lluvia para salir."
    override fun activityUntil(hour: String, probability: Int) =
        "Puedes salir hasta las ${hour.toSpanishHour()}, cuando debería llegar la lluvia ($probability%)."
    override fun uvHigh(uv: Int) = "El UV llega a $uv: usa protector solar y evita el sol del mediodía."
    override fun uvModerate(uv: Int) = "UV moderado ($uv): el protector solar es una buena idea."
    override fun uvLow(uv: Int) = "UV bajo ($uv) en las próximas horas."
    override fun laundryRain() = "Se acerca la lluvia: mejor seca la ropa dentro de casa hoy."
    override fun laundryWindy() = "Sin lluvia y con viento: día ideal para tender la ropa."
    override fun laundryDry() = "Sin lluvia en las próximas horas: puedes lavar y tender la ropa."
    override fun wind(kmh: Int, city: String) = "Viento de $kmh km/h en $city ahora."

    /** "17h" → "17:00". */
    private fun String.toSpanishHour(): String = removeSuffix("h").let { "$it:00" }
}
