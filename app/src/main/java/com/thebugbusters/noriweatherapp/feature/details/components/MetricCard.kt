package com.thebugbusters.noriweatherapp.feature.details.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.text.asString
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular
import com.thebugbusters.noriweatherapp.feature.details.DetailMetric

private const val SUPPORTING_SEPARATOR = " • "

@Composable
fun MetricCard(
    metric: DetailMetric,
    modifier: Modifier = Modifier,
) {
    NoriCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .padding(NoriTheme.spacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterXs),
        ) {
            Text(
                text = metric.label.asString().uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = metric.value.asString(),
                style = MaterialTheme.typography.headlineSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (metric.supporting.isNotEmpty()) {
                Text(
                    text = metric.supporting.map { it.asString() }.joinToString(SUPPORTING_SEPARATOR),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "MetricCard — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "MetricCard — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricCardPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        MetricCard(
            metric = com.thebugbusters.noriweatherapp.feature.details.WeatherDetailsSampleData.state.metrics.first(),
        )
    }
}
