package com.thebugbusters.noriweatherapp.domain.model

enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

/** Tamanho do texto do chat. [scale] multiplica o tamanho da fonte do tema. */
enum class TextSize(val scale: Float) {
    SMALL(0.85f),
    MEDIUM(1.0f),
    LARGE(1.2f),
}

enum class AppTheme { SYSTEM, LIGHT, DARK }

/** Idiomas com tradução completa em `res/values*`. [tag] é a tag BCP 47 salva no DataStore. */
enum class AppLanguage(val tag: String) {
    PORTUGUESE("pt-BR"),
    ENGLISH("en"),
    SPANISH("es"),
    ;

    companion object {
        /** Tag desconhecida (ou de outra versão) volta ao português. */
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
                ?: entries.firstOrNull { tag?.substringBefore('-').equals(it.tag.substringBefore('-'), ignoreCase = true) }
                ?: PORTUGUESE
    }
}

/** Interesses que o assistente usa para personalizar dicas (tela de Configurações). */
enum class AiInterest { WALKING, SKINCARE, CLOTHING, BIKE, RUNNING, LAUNDRY }

data class UserPreferences(
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val textSize: TextSize = TextSize.MEDIUM,
    val languageTag: String = DEFAULT_LANGUAGE_TAG,
    /** Cidade escolhida na Busca ou nas Favoritas; `null` segue a localização do aparelho. */
    val selectedCity: City? = null,
    val aiInterests: Set<AiInterest> = emptySet(),
    val theme: AppTheme = AppTheme.SYSTEM,
    /** Chips de perguntas rápidas acima do campo do chat. */
    val showQuickPrompts: Boolean = true,
) {
    val language: AppLanguage get() = AppLanguage.fromTag(languageTag)

    companion object {
        const val DEFAULT_LANGUAGE_TAG = "pt-BR"
    }
}
