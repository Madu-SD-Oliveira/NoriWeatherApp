package com.thebugbusters.noriweatherapp.feature.chat

/** Período do dia usado no chip do cabeçalho (ex.: 18°C · Tarde). */
enum class DayPeriod {
    MORNING,
    AFTERNOON,
    NIGHT,
    ;

    companion object {
        fun fromHour(hour: Int): DayPeriod = when (hour) {
            in 5..11 -> MORNING
            in 12..17 -> AFTERNOON
            else -> NIGHT
        }
    }
}

/**
 * Resumo mostrado no topo do chat.
 *
 * [location] e [summary] já existiam; os demais campos são opcionais para não quebrar quem
 * constrói o objeto.
 *
 * @param city Nome da cidade, sem temperatura (subtítulo do cabeçalho).
 * @param temperature Temperatura já formatada na unidade do usuário (ex.: 18°C).
 * @param period Período do dia na cidade.
 * @param rainHour Primeira faixa com chuva provável (ex.: 17h), se houver.
 */
data class ChatOverview(
    val location: String,
    val summary: String?,
    val city: String? = null,
    val temperature: String? = null,
    val period: DayPeriod? = null,
    val rainHour: String? = null,
)