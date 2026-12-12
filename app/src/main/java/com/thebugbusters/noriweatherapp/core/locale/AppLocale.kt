package com.thebugbusters.noriweatherapp.core.locale

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import java.util.Locale

/**
 * Idioma do app, independente do idioma do aparelho. A Activity aplica o idioma salvo em
 * `attachBaseContext` e se recria quando ele muda nas Configurações; os textos vêm de
 * `res/values` (português), `res/values-en` e `res/values-es`.
 */
object AppLocale {

    fun wrap(base: Context, language: AppLanguage): Context {
        val locale = Locale.forLanguageTag(language.tag)
        // Datas e números formatados pelo Java seguem o mesmo idioma dos textos.
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration).apply {
            setLocales(LocaleList(locale))
        }
        return base.createConfigurationContext(configuration)
    }
}
