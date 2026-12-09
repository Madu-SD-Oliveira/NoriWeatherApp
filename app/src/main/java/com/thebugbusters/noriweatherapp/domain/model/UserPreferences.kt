package com.thebugbusters.noriweatherapp.domain.model

enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

enum class TextSize { SMALL, DEFAULT, LARGE }

enum class AppTheme { SYSTEM, LIGHT, DARK }

/** Interesses que o assistente usa para personalizar dicas (tela de Configurações). */
enum class AiInterest { WALKING, SKINCARE, CLOTHING, BIKE, RUNNING, LAUNDRY }

data class UserPreferences(
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val textSize: TextSize = TextSize.DEFAULT,
    val languageTag: String = DEFAULT_LANGUAGE_TAG,
    /** Cidade escolhida na Busca ou nas Favoritas; `null` segue a localização do aparelho. */
    val selectedCity: City? = null,
    val aiInterests: Set<AiInterest> = emptySet(),
    val theme: AppTheme = AppTheme.SYSTEM,
) {
    companion object {
        const val DEFAULT_LANGUAGE_TAG = "pt-BR"
    }
}
