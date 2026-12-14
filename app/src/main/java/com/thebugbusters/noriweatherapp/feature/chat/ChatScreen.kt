package com.thebugbusters.noriweatherapp.feature.chat

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.AnimatedUiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.ErrorState
import com.thebugbusters.noriweatherapp.core.designsystem.component.messageRes
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyApricot
import com.thebugbusters.noriweatherapp.core.designsystem.theme.SkyPeriwinkle
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.feature.chat.components.ChatComposer
import com.thebugbusters.noriweatherapp.feature.chat.components.ChatHeader
import com.thebugbusters.noriweatherapp.feature.chat.components.ChatMessageBubble
import com.thebugbusters.noriweatherapp.feature.chat.components.ChatSummaryCard
import org.koin.compose.viewmodel.koinViewModel

/**
 * Raiz da tela de chat com IA. Coleta o estado do [ChatViewModel] e abre o [AiSettingsDialog]
 * quando o usuário toca no botão de configurações do cabeçalho.
 */
@Composable
fun ChatScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isResponding by viewModel.isResponding.collectAsStateWithLifecycle()
    val lastError by viewModel.lastError.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showPreferences by rememberSaveable { mutableStateOf(false) }

    ChatContent(
        uiState = uiState,
        onRetryHistory = viewModel::retryHistory,
        overview = overview,
        interests = settings?.interests,
        showQuickPrompts = settings?.showQuickPrompts ?: true,
        textScale = (settings?.textSize ?: TextSize.MEDIUM).scale,
        isResponding = isResponding,
        lastError = lastError,
        onOpenPreferences = { showPreferences = true },
        onSendMessage = viewModel::send,
        contentPadding = contentPadding,
        modifier = modifier,
    )

    val current = settings
    if (showPreferences && current != null) {
        val apiKey by viewModel.apiKey.collectAsStateWithLifecycle()
        val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
        fun close() {
            viewModel.resetApiKeyStatus()
            showPreferences = false
        }
        AiSettingsDialog(
            settings = current,
            savedApiKey = apiKey,
            apiKeyStatus = apiKeyStatus,
            hasHistory = uiState is UiState.Success,
            onDismiss = ::close,
            onSave = { newSettings, key ->
                viewModel.updateSettings(newSettings)
                key?.let(viewModel::saveApiKey)
                close()
            },
            onTestApiKey = viewModel::testApiKey,
            onDeleteApiKey = viewModel::deleteApiKey,
            onApiKeyEdited = viewModel::resetApiKeyStatus,
            onClearHistory = {
                viewModel.clearHistory()
                close()
            },
        )
    }
}

/** Conteúdo sem estado: cabeçalho, resumo, conversa, aviso de erro e composer. */
@Composable
private fun ChatContent(
    uiState: UiState<List<ChatMessage>>,
    onRetryHistory: () -> Unit,
    overview: ChatOverview?,
    interests: Set<AiInterest>?,
    showQuickPrompts: Boolean,
    textScale: Float,
    isResponding: Boolean,
    lastError: ErrorType?,
    onOpenPreferences: () -> Unit,
    onSendMessage: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val density = LocalDensity.current
    // Tamanho da letra do chat: multiplica a escala de fonte do aparelho (acessibilidade continua valendo).
    val chatDensity = remember(density, textScale) { Density(density.density, density.fontScale * textScale) }

    val preferencesText = interests?.let { active ->
        if (active.isEmpty()) {
            stringResource(R.string.chat_no_preferences)
        } else {
            val labels = AiInterest.entries.filter { it in active }.map { stringResource(it.labelRes()) }
            stringResource(R.string.chat_active_preferences, labels.joinToString(", "))
        }
    }
    val subtitle = listOfNotNull(overview?.city ?: overview?.location, preferencesText)
        .joinToString(" • ")
        .ifBlank { null }
    val chip = overview?.let { data ->
        listOfNotNull(data.temperature, data.period?.let { stringResource(it.labelRes()) })
            .joinToString(" · ")
            .ifBlank { null }
    }
    val highlight = overview?.rainHour?.let { stringResource(R.string.chat_highlight_rain, it) }
    val summaryTitle = stringResource(
        if (overview?.summary != null) R.string.chat_summary_title else R.string.chat_welcome_title,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding),
    ) {
        ChatAtmosphere(topInset = contentPadding.calculateTopPadding())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .imePadding(),
        ) {
            ChatHeader(
                subtitle = subtitle,
                chip = chip,
                onOpenPreferences = onOpenPreferences,
            )
            CompositionLocalProvider(LocalDensity provides chatDensity) {
                AnimatedUiState(uiState, modifier = Modifier.weight(1f)) { state ->
                    when (state) {
                        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        is UiState.Error -> ErrorState(type = state.type, onRetry = onRetryHistory)
                        UiState.Empty, is UiState.Success -> {
                            val messages = (state as? UiState.Success)?.data.orEmpty()
                            val listState = rememberLazyListState()
                            val showSummary = overview?.summary != null || state is UiState.Success
                            val lastMessage = messages.lastOrNull()
                            // Rola até o fim sem animar cada trecho da resposta em streaming.
                            LaunchedEffect(lastMessage?.id, lastMessage?.text?.length, isResponding) {
                                if (lastMessage != null) {
                                    listState.scrollToItem(messages.size + if (isResponding) 1 else 0)
                                }
                            }
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                            ) {
                                if (showSummary) {
                                    item(key = "summary") {
                                        ChatSummaryCard(summaryTitle, highlight, overview?.summary)
                                    }
                                }
                                if (state == UiState.Empty) {
                                    item(key = "empty") {
                                        EmptyState(message = stringResource(R.string.chat_empty), icon = R.drawable.ic_forum)
                                    }
                                }
                                items(messages, key = { it.id }) { message ->
                                    // A resposta troca de ID ao ser salva: evita animar a mesma bolha duas vezes.
                                    val bubbleModifier = if (message.role == ChatRole.USER) {
                                        Modifier.animateItem(fadeInSpec = tween(220), placementSpec = null, fadeOutSpec = null)
                                    } else {
                                        Modifier
                                    }
                                    ChatMessageBubble(message, modifier = bubbleModifier)
                                }
                                if (isResponding) {
                                    item(key = "responding") { ChatStatus(stringResource(R.string.chat_responding)) }
                                }
                            }
                        }
                    }
                }
            }
            AnimatedContent(
                targetState = lastError,
                transitionSpec = {
                    (fadeIn(tween(220)) togetherWith fadeOut(tween(220))).using(
                        SizeTransform { _, _ -> tween(220) },
                    )
                },
                label = "Chat error banner",
            ) { error ->
                if (error != null) {
                    ChatErrorBanner(
                        text = stringResource(error.messageRes()),
                        modifier = Modifier.padding(horizontal = spacing.pageMargin),
                    )
                }
            }
            ChatComposer(
                isResponding = isResponding,
                showQuickPrompts = showQuickPrompts,
                onSendMessage = onSendMessage,
                enabled = uiState == UiState.Empty || uiState is UiState.Success,
                modifier = Modifier.padding(top = spacing.gutterXs),
            )
        }
    }
}

@StringRes
private fun DayPeriod.labelRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.chat_period_morning
    DayPeriod.AFTERNOON -> R.string.chat_period_afternoon
    DayPeriod.NIGHT -> R.string.chat_period_night
}

@Composable
private fun ChatAtmosphere(topInset: Dp) {
    val strength = if (NoriTheme.colors.isDark) 0.4f else 1f
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(topInset + 280.dp),
    ) {
        val top = topInset.toPx()
        fun glow(color: Color, alpha: Float, x: Float, y: Float, radius: Float) = drawRect(
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha * strength), Color.Transparent),
                center = Offset(x.dp.toPx(), top + y.dp.toPx()),
                radius = radius.dp.toPx(),
            ),
        )
        glow(SkyApricot, alpha = 0.34f, x = 210f, y = 20f, radius = 210f)
        glow(SkyApricot, alpha = 0.22f, x = 0f, y = 130f, radius = 130f)
        glow(SkyPeriwinkle, alpha = 0.38f, x = 95f, y = 0f, radius = 150f)
    }
}

/** Status discreto (digitando) com região ativa para leitores de tela. */
@Composable
private fun ChatStatus(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(vertical = NoriTheme.spacing.gutterXs)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Aviso de erro em cartão, acima do composer. */
@Composable
private fun ChatErrorBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Preview(name = "Chat Clima IA — claro", showBackground = true, widthDp = 409, heightDp = 820)
@Preview(
    name = "Chat Clima IA — escuro",
    showBackground = true,
    widthDp = 409,
    heightDp = 820,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChatContentPreview() {
    NoriWeatherAppTheme {
        ChatContent(
            onRetryHistory = {},
            uiState = UiState.Success(
                listOf(
                    ChatMessage(1L, ChatRole.USER, "Posso fazer caminhada hoje às 16h30?", 0L),
                    ChatMessage(
                        2L,
                        ChatRole.ASSISTANT,
                        "Melhor antecipar para antes das 15h30. A probabilidade de chuva sobe para 80% às 17h, com vento de 20 km/h.",
                        0L,
                    ),
                ),
            ),
            overview = ChatOverview(
                location = "São Paulo, 18°C",
                summary = "Manhã fresca e tarde com 80% de chance de chuva às 17h. Ideal caminhar antes das 15h e levar jaqueta impermeável.",
                city = "São Paulo",
                temperature = "18°C",
                period = DayPeriod.AFTERNOON,
                rainHour = "17h",
            ),
            interests = setOf(AiInterest.WALKING, AiInterest.SKINCARE, AiInterest.CLOTHING),
            showQuickPrompts = true,
            textScale = TextSize.MEDIUM.scale,
            isResponding = false,
            lastError = null,
            onOpenPreferences = {},
            onSendMessage = {},
            contentPadding = PaddingValues(),
        )
    }
}