package com.thebugbusters.noriweatherapp.feature.chat

import androidx.annotation.StringRes
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.domain.model.AiInterest

@StringRes
internal fun AiInterest.labelRes(): Int = when (this) {
    AiInterest.WALKING -> R.string.chat_interest_walking
    AiInterest.SKINCARE -> R.string.chat_interest_skincare
    AiInterest.CLOTHING -> R.string.chat_interest_clothing
    AiInterest.BIKE -> R.string.chat_interest_bike
    AiInterest.RUNNING -> R.string.chat_interest_running
    AiInterest.LAUNDRY -> R.string.chat_interest_laundry
}
