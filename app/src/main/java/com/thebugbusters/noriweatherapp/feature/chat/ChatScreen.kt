package com.thebugbusters.noriweatherapp.feature.chat

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.messageRes
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import org.koin.compose.viewmodel.koinViewModel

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
    val interests by viewModel.interests.collectAsStateWithLifecycle()
    var showPreferences by rememberSaveable { mutableStateOf(false) }

    ChatContent(
        messages = (uiState as? UiState.Success)?.data.orEmpty(),
        overview = overview,
        interests = interests,
        isResponding = isResponding,
        lastError = lastError,
        onOpenPreferences = { showPreferences = true },
        onSendMessage = viewModel::send,
        contentPadding = contentPadding,
        modifier = modifier,
    )

    if (showPreferences) {
        interests?.let { active ->
            ChatPreferencesDialog(
                interests = active,
                onDismiss = { showPreferences = false },
                onSave = {
                    viewModel.updateInterests(it)
                    showPreferences = false
                },
            )
        }
    }
}

@Composable
private fun ChatContent(
    messages: List<ChatMessage>,
    overview: ChatOverview?,
    interests: Set<AiInterest>?,
    isResponding: Boolean,
    lastError: ErrorType?,
    onOpenPreferences: () -> Unit,
    onSendMessage: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val listState = rememberLazyListState()

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.size)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    ) {
        ChatHeader(overview?.location, interests, onOpenPreferences)
        HorizontalDivider()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = spacing.pageMargin, vertical = spacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            item(key = "summary") { ChatSummaryCard(overview?.summary) }
            items(messages, key = { it.id }) { message -> ChatMessageBubble(message) }
            if (isResponding) {
                item(key = "responding") { ChatStatus(stringResource(R.string.chat_responding)) }
            }
        }
        HorizontalDivider()
        if (lastError != null) {
            ChatStatus(
                text = stringResource(lastError.messageRes()),
                isError = true,
                modifier = Modifier.padding(horizontal = spacing.pageMargin),
            )
        }
        ChatComposer(isResponding = isResponding, onSendMessage = onSendMessage)
    }
}

@Composable
private fun ChatStatus(text: String, modifier: Modifier = Modifier, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(vertical = NoriTheme.spacing.gutterXs)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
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
            messages = listOf(
                ChatMessage(1L, ChatRole.USER, "Posso fazer caminhada hoje às 16h30?", 0L),
                ChatMessage(2L, ChatRole.ASSISTANT, "Melhor antecipar para antes das 15h30. A probabilidade de chuva sobe para 80% às 17h, com vento de 20 km/h.", 0L),
            ),
            overview = ChatOverview(
                location = "São Paulo, 18°C",
                summary = "Manhã fresca e 80% de chance de chuva às 17h. Prefira caminhar antes das 15h e leve uma jaqueta impermeável.",
            ),
            interests = setOf(AiInterest.WALKING, AiInterest.SKINCARE, AiInterest.CLOTHING),
            isResponding = false,
            lastError = null,
            onOpenPreferences = {},
            onSendMessage = {},
            contentPadding = PaddingValues(),
        )
    }
}
