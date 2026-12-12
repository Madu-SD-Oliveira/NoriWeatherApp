package com.thebugbusters.noriweatherapp.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

/** Aviso de dados antigos; com [refreshFailed], diz também que a atualização falhou. */
@Composable
fun StaleDataBanner(
    minutesAgo: Int,
    modifier: Modifier = Modifier,
    refreshFailed: Boolean = false,
) {
    val colors = NoriTheme.colors
    Surface(
        color = colors.badgeContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic__schedule),
                contentDescription = null,
                tint = colors.onBadgeContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = pluralStringResource(
                    id = if (refreshFailed) {
                        R.plurals.refresh_failed_minutes_ago
                    } else {
                        R.plurals.updated_minutes_ago
                    },
                    count = minutesAgo,
                    minutesAgo,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onBadgeContainer,
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "StaleDataBanner — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "StaleDataBanner — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StaleDataBannerPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        StaleDataBanner(minutesAgo = 45, refreshFailed = false, modifier = Modifier.padding(16.dp))
    }
}