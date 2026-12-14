package com.thebugbusters.noriweatherapp.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

@Composable
fun <T> AnimatedUiState(
    state: UiState<T>,
    modifier: Modifier = Modifier,
    content: @Composable (UiState<T>) -> Unit,
) {
    AnimatedContent(
        targetState = state,
        modifier = modifier,
        // Atualizações dentro de Success (temperatura, streaming etc.) não trocam a tela.
        contentKey = { it::class },
        transitionSpec = { (fadeIn(tween(250)) togetherWith fadeOut(tween(250))).using(null) },
        label = "UiState",
    ) { visibleState ->
        Box(
            Modifier.fillMaxSize().semantics {
                if (visibleState::class != state::class) hideFromAccessibility()
            },
        ) {
            content(visibleState)
        }
    }
}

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
        title = stringResource(R.string.error_load_title),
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
    @DrawableRes icon: Int? = null,
) {
    MessageState(message = message, modifier = modifier, icon = icon) {
        if (actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun MessageState(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    @DrawableRes icon: Int? = null,
    action: @Composable () -> Unit,
) {
    val spacing = NoriTheme.spacing
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Dentro de uma lista, o próprio contêiner pai cuida da rolagem.
        val viewport = if (constraints.hasBoundedHeight) {
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
        } else {
            Modifier
        }
        Column(
            modifier = Modifier.fillMaxWidth().then(viewport).padding(spacing.pageMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            icon?.let {
                Icon(
                    painter = painterResource(it),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            title?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            action()
        }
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
