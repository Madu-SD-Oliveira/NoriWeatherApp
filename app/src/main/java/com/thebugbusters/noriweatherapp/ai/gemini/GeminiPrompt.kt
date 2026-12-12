package com.thebugbusters.noriweatherapp.ai.gemini

import com.thebugbusters.noriweatherapp.ai.AiPreferences
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.ai.WeatherContext
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import kotlinx.serialization.json.Json

/**
 * Monta os prompts enviados ao Gemini. O modelo recebe só o [WeatherContext]
 * (sem coordenadas) e os interesses da pessoa, nunca dados pessoais.
 */
internal class GeminiPrompt(private val json: Json) {

    fun chatSystemInstruction(ctx: WeatherContext, prefs: AiPreferences): GeminiContent =
        system(
            """
            Você é o Nori, assistente do app de clima Nori Weather.
            ${languageLine(prefs)} Use tom simpático e direto, com no máximo 4 frases curtas.
            ${unitLine(prefs)}
            Use SOMENTE os dados de previsão abaixo; se a pergunta pedir algo que eles não cobrem
            (outra cidade, outro dia além de hoje, notícias), diga que não tem esse dado.
            Transforme números em decisões: o que vestir, se leva guarda-chuva, a melhor hora para sair.
            Se o assunto não for clima ou o dia a dia ligado ao clima, recuse com gentileza e volte ao clima.
            Não use markdown, listas nem emojis em excesso.
            ${interestsLine(prefs)}

            Previsão atual (JSON): ${json.encodeToString(WeatherContext.serializer(), ctx)}
            """.trimIndent(),
        )

    fun tipsSystemInstruction(ctx: WeatherContext, prefs: AiPreferences): GeminiContent =
        system(
            """
            Você é o Nori, assistente do app de clima Nori Weather.
            Com base SOMENTE na previsão abaixo, escreva os textos. ${languageLine(prefs)}
            ${unitLine(prefs)}
            - "summary": uma frase curta resumindo o dia;
            - "tips": de 2 a 4 dicas práticas e curtas (roupa, guarda-chuva, melhor hora para sair, UV);
            - "clothing": o que vestir hoje;
            - "outing": a melhor hora para sair e se leva guarda-chuva;
            - "windUv": vento e radiação UV, com o cuidado necessário.
            Em "clothing", "outing" e "windUv", "title" tem no máximo 6 palavras e "description" no
            máximo 20 palavras, sem emojis.
            Responda apenas com JSON no formato
            {"summary": "...", "tips": ["...", "..."],
             "clothing": {"title": "...", "description": "..."},
             "outing": {"title": "...", "description": "..."},
             "windUv": {"title": "...", "description": "..."}}.
            ${interestsLine(prefs)}

            Previsão atual (JSON): ${json.encodeToString(WeatherContext.serializer(), ctx)}
            """.trimIndent(),
        )

    /** Mensagem do usuário que pede as dicas, no idioma do app. */
    fun tipsRequest(prefs: AiPreferences): String = when (prefs.language) {
        AppLanguage.PORTUGUESE -> "Dicas de hoje"
        AppLanguage.ENGLISH -> "Today's tips"
        AppLanguage.SPANISH -> "Consejos de hoy"
    }

    /**
     * Histórico no formato do Gemini: só as últimas [MAX_HISTORY] mensagens, começando
     * por uma do usuário (o Gemini espera a conversa alternando a partir do usuário).
     */
    fun chatContents(history: List<ChatMessage>): List<GeminiContent> =
        history
            .filter { it.text.isNotBlank() }
            .takeLast(MAX_HISTORY)
            .dropWhile { it.role != ChatRole.USER }
            .map { message ->
                GeminiContent(
                    role = if (message.role == ChatRole.USER) "user" else "model",
                    parts = listOf(GeminiPart(text = message.text)),
                )
            }

    private fun system(text: String) = GeminiContent(parts = listOf(GeminiPart(text = text)))

    private fun languageLine(prefs: AiPreferences): String = when (prefs.language) {
        AppLanguage.PORTUGUESE -> "Escreva em português do Brasil."
        AppLanguage.ENGLISH -> "Escreva em inglês (English)."
        AppLanguage.SPANISH -> "Escreva em espanhol (español)."
    }

    /** A previsão vai em Celsius; em Fahrenheit, o modelo converte antes de responder. */
    private fun unitLine(prefs: AiPreferences): String = when (prefs.unit) {
        TemperatureUnit.CELSIUS -> "As temperaturas estão em graus Celsius; responda em °C."
        TemperatureUnit.FAHRENHEIT ->
            "As temperaturas abaixo estão em graus Celsius, mas a pessoa usa Fahrenheit: " +
                "converta (°F = °C × 9/5 + 32) e responda sempre em °F."
    }

    private fun interestsLine(prefs: AiPreferences): String =
        if (prefs.interests.isEmpty()) {
            ""
        } else {
            "A pessoa se interessa por: ${prefs.interests.joinToString { it.label() }}. " +
                "Quando fizer sentido, personalize as respostas para esses interesses."
        }

    private fun AiInterest.label(): String = when (this) {
        AiInterest.WALKING -> "caminhada"
        AiInterest.SKINCARE -> "cuidados com a pele"
        AiInterest.CLOTHING -> "o que vestir"
        AiInterest.BIKE -> "andar de bicicleta"
        AiInterest.RUNNING -> "corrida"
        AiInterest.LAUNDRY -> "lavar e secar roupa"
    }

    companion object {
        /** Limite de mensagens enviadas por pergunta: segura o consumo da cota gratuita. */
        const val MAX_HISTORY = 10
    }
}
