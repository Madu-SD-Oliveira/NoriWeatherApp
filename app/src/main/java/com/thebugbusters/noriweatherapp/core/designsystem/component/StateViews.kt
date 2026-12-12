package com.thebugbusters.noriweatherapp.core.designsystem.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

@StringRes
fun ErrorType.messageRes(): Int = when (this) {
    ErrorType.NoInternet -> R.string.error_no_internet
    ErrorType.Timeout -> R.string.error_timeout
    ErrorType.NotFound -> R.string.error_not_found
    ErrorType.Server -> R.string.error_server
    ErrorType.Unknown -> R.string.error_unknown
}

/** Erro com mensagem amigável e «Tentar de novo» (seção 10.4). */
@Composable
fun ErrorState(
    type: ErrorType,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MessageState(
        message = stringResource(type.messageRes()),
        modifier = modifier,
    ) {
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

/** Estado vazio com uma ação opcional (ex.: «Buscar cidade»). */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    MessageState(message = message, modifier = modifier) {
        if (actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun MessageState(
    message: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(NoriTheme.spacing.pageMargin),
        verticalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterLg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "ErrorState — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "ErrorState — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ErrorStatePreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        ErrorState(type = ErrorType.NoInternet, onRetry = {})
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "EmptyState — Claro", showBackground = true)
@Composable
private fun EmptyStatePreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        EmptyState(message = "Nenhum resultado encontrado.", actionLabel = "Buscar")
    }
}
