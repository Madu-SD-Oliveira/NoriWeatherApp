package com.thebugbusters.noriweatherapp.feature.details.components

import com.thebugbusters.noriweatherapp.core.designsystem.text.temperatureUnitSymbol
import com.thebugbusters.noriweatherapp.core.designsystem.text.inDisplayUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular

@Composable
fun DetailsTopBar(
    city: String,
    /** `null` enquanto não há dados: o subtítulo mostra só a cidade. */
    localTime: String?,
    /** `null` enquanto não há dados: a temperatura não aparece. */
    temperature: Int?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterMd),
    ) {
        FilledIconButton(
            onClick = onBack,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = NoriTheme.colors.cardContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.details_back),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.details_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = localTime?.let { stringResource(R.string.details_subtitle, city, it) } ?: city,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (temperature != null) {
            Text(
                text = stringResource(R.string.details_temperature, temperature.inDisplayUnit(), temperatureUnitSymbol()),
                style = MaterialTheme.typography.titleLarge.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "DetailsTopBar — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "DetailsTopBar — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetailsTopBarPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        DetailsTopBar(
            city = "São Paulo",
            localTime = "14:30",
            temperature = 24,
            onBack = {},
        )
    }
}
