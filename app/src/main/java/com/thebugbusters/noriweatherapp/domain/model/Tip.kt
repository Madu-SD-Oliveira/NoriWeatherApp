package com.thebugbusters.noriweatherapp.domain.model

import androidx.annotation.StringRes

enum class TipCategory { CLOTHING, OUTING, WIND_UV }

/** Dica gerada pelas regras (domain/rules) a partir da previsão. Maior [priority] aparece primeiro. */
data class Tip(
    val id: String,
    val category: TipCategory,
    @param:StringRes val textRes: Int,
    val priority: Int,
)
