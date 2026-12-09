package com.thebugbusters.noriweatherapp.domain.rules

import com.thebugbusters.noriweatherapp.domain.model.WeatherCondition

/**
 * Condição do tempo a partir do boletim METAR: o tempo presente ([weather], ex.: "+TSRA HZ")
 * e a cobertura de nuvens ([cover], ex.: "BKN").
 *
 * Fenômenos "nas vizinhanças" (`VC…`) e "recentes" (`RE…`) não contam: não estão acontecendo
 * na estação. Bruma, névoa seca e fumaça (BR, HZ, FU) não mudam a condição; vale a nuvem.
 * Devolve `null` quando o boletim não diz o bastante, e aí fica a condição do modelo.
 */
fun metarCondition(weather: String?, cover: String?): WeatherCondition? {
    val phenomena = weather.orEmpty()
        .split(' ')
        .map { it.trimStart('+', '-') }
        .filter { it.isNotEmpty() && !it.startsWith("VC") && !it.startsWith("RE") }

    fun has(code: String) = phenomena.any { code in it }

    return when {
        has("TS") -> WeatherCondition.THUNDERSTORM
        has("SN") || has("SG") || has("PL") -> WeatherCondition.SNOW
        has("RA") || has("SH") || has("UP") || has("GR") || has("GS") -> WeatherCondition.RAIN
        has("DZ") -> WeatherCondition.DRIZZLE
        has("FG") -> WeatherCondition.FOG
        else -> when (cover?.uppercase()) {
            "CLR", "SKC", "CAVOK", "NSC", "NCD" -> WeatherCondition.CLEAR
            // Mesmo critério dos códigos WMO 1 e 2 (poucas a algumas nuvens).
            "FEW", "SCT" -> WeatherCondition.PARTLY_CLOUDY
            "BKN", "OVC" -> WeatherCondition.CLOUDY
            "OVX" -> WeatherCondition.FOG
            else -> null
        }
    }
}
