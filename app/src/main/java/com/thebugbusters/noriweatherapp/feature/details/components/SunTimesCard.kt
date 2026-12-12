package com.thebugbusters.noriweatherapp.feature.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.feature.details.SunTimes

@Composable
fun SunTimesCard(
    sunTimes: SunTimes,
    modifier: Modifier = Modifier,
) {
    NoriCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .padding(NoriTheme.spacing.gutterLg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SunTime(
                label = stringResource(R.string.details_sunrise),
                time = sunTimes.sunrise,
                alignment = Alignment.Start,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(NoriTheme.colors.accentContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_wb_twilight),
                    contentDescription = null,
                    tint = NoriTheme.colors.onAccentContainer,
                )
            }
            SunTime(
                label = stringResource(R.string.details_sunset),
                time = sunTimes.sunset,
                alignment = Alignment.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SunTime(
    label: String,
    time: String,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = time,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "SunTimesCard — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "SunTimesCard — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SunTimesCardPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        SunTimesCard(
            sunTimes = com.thebugbusters.noriweatherapp.feature.details.WeatherDetailsSampleData.state.sunTimes!!,
        )
    }
}
