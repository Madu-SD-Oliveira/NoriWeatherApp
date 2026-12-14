package com.thebugbusters.noriweatherapp.feature.details

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.AnimatedUiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.City
import com.thebugbusters.noriweatherapp.feature.details.components.AirQualityCard
import com.thebugbusters.noriweatherapp.feature.details.components.DetailsTopBar
import com.thebugbusters.noriweatherapp.feature.details.components.MetricCard
import com.thebugbusters.noriweatherapp.feature.details.components.SunTimesCard
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val METRICS_PER_ROW = 2

@Composable
fun WeatherDetailsScreen(
    city: City,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: WeatherDetailsViewModel = koinViewModel { parametersOf(city) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val data = (uiState as? UiState.Success)?.data

    // O cabeçalho (com o voltar) fica em todos os estados; sem dados, mostra só a cidade.
    DetailsLayout(
        city = data?.city ?: city.name,
        localTime = data?.localTime,
        temperature = data?.temperature,
        onBack = onBack,
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        AnimatedUiState(uiState) { state ->
            when (state) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> ErrorState(type = state.type, onRetry = viewModel::retry)
                UiState.Empty -> EmptyState(
                    message = stringResource(R.string.weather_details_empty, city.name),
                    actionLabel = stringResource(R.string.action_refresh),
                    onAction = viewModel::retry,
                    icon = R.drawable.ic_cloud,
                )
                is UiState.Success -> DetailsBody(state.data)
            }
        }
    }
}

@Composable
fun WeatherDetailsContent(
    state: WeatherDetailsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    DetailsLayout(
        city = state.city,
        localTime = state.localTime,
        temperature = state.temperature,
        onBack = onBack,
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        DetailsBody(state)
    }
}

@Composable
private fun DetailsLayout(
    city: String,
    localTime: String?,
    temperature: Int?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    body: @Composable () -> Unit,
) {
    val spacing = NoriTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding),
    ) {
        DetailsTopBar(
            city = city,
            localTime = localTime,
            temperature = temperature,
            onBack = onBack,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        body()
    }
}

@Composable
private fun DetailsBody(state: WeatherDetailsUiState) {
    val spacing = NoriTheme.spacing
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(spacing.pageMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
    ) {
        state.metrics.chunked(METRICS_PER_ROW).forEach { row ->
            // Altura intrínseca: os cartões da mesma linha ficam com a mesma altura.
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterLg),
            ) {
                row.forEach { metric ->
                    MetricCard(
                        metric = metric,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
        state.airQuality?.let { AirQualityCard(it, Modifier.padding(top = spacing.gutterSm)) }
        state.sunTimes?.let { SunTimesCard(it, Modifier.padding(top = spacing.gutterSm)) }
    }
}

@Preview(name = "Detalhes — claro", showBackground = true, heightDp = 900)
@Preview(
    name = "Detalhes — escuro",
    showBackground = true,
    heightDp = 900,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun WeatherDetailsContentPreview() {
    NoriWeatherAppTheme {
        WeatherDetailsContent(state = WeatherDetailsSampleData.state, onBack = {})
    }
}
