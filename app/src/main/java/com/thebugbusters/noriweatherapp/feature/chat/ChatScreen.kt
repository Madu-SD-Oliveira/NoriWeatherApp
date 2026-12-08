package com.thebugbusters.noriweatherapp.feature.chat

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.common.ErrorType
import com.thebugbusters.noriweatherapp.core.common.UiState
import com.thebugbusters.noriweatherapp.core.designsystem.component.EmptyState
import com.thebugbusters.noriweatherapp.core.designsystem.component.messageRes
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import org.koin.compose.viewmodel.koinViewModel

/** Chat Clima IA (esqueleto funcional da fase 1; visual e chips na fase 5). */
@Composable
fun ChatScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isResponding by viewModel.isResponding.collectAsStateWithLifecycle()
    val lastError by viewModel.lastError.collectAsStateWithLifecycle()

    ChatContent(
        uiState = uiState,
        isResponding = isResponding,
        lastError = lastError,
        onSendMessage = viewModel::send,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun ChatContent(
    uiState: UiState<List<ChatMessage>>,
    isResponding: Boolean,
    lastError: ErrorType?,
    onSendMessage: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val spacing = NoriTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            // Desconta o espaço da barra inferior: com o teclado aberto só a altura dele conta.
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (val state = uiState) {
                is UiState.Success -> LazyColumn(
                    contentPadding = PaddingValues(spacing.pageMargin),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                ) {
                    items(state.data, key = { it.id }) { message -> MessageBubble(message) }
                }
                else -> EmptyState(message = stringResource(R.string.chat_empty))
            }
        }
        lastError?.let { error ->
            Text(
                text = stringResource(error.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = spacing.pageMargin),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                modifier = Modifier.weight(1f),
                maxLines = 4,
            )
            IconButton(
                onClick = {
                    onSendMessage(input)
                    input = ""
                },
                enabled = input.isNotBlank() && !isResponding,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_send),
                    contentDescription = stringResource(R.string.chat_send),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    val colors = NoriTheme.colors
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isUser) colors.onAccentContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    color = if (isUser) colors.accentContainer else colors.cardContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Preview(name = "ChatScreen — Light", showBackground = true)
@Preview(
    name = "ChatScreen — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun ChatContentPreview() {
    NoriWeatherAppTheme {
        ChatContent(
            uiState = UiState.Success(
                listOf(
                    ChatMessage(
                        id = 1L,
                        role = ChatRole.USER,
                        text = "Preciso levar guarda-chuva hoje?",
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                    ChatMessage(
                        id = 2L,
                        role = ChatRole.ASSISTANT,
                        text = "Sim! A previsão indica chuva a partir das 17h em São Paulo. Recomendo levar um guarda-chuva e casaco leve.",
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                ),
            ),
            isResponding = false,
            lastError = null,
            onSendMessage = {},
            contentPadding = PaddingValues(0.dp),
        )
    }
}

