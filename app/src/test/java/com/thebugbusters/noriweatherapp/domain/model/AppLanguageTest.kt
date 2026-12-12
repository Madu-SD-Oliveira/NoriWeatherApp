package com.thebugbusters.noriweatherapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `tags salvas voltam ao idioma certo`() {
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
    }

    @Test
    fun `variante regional usa o idioma base`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-AR"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-PT"))
    }

    @Test
    fun `tag desconhecida ou vazia volta ao portugues`() {
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("fr"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag(null))
    }
}
