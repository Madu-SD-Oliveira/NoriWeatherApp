package com.thebugbusters.noriweatherapp.core.common

import androidx.annotation.StringRes

/**
 * Texto de tela ainda não resolvido: o id em `strings.xml` e os argumentos.
 * Permite montar o estado da tela em Kotlin puro (testável sem Android) e deixar
 * o Compose resolver o texto no idioma do aparelho com `asString()`.
 */
data class UiText(
    @StringRes val id: Int,
    val args: List<Any> = emptyList(),
)

fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText(id, args.toList())
