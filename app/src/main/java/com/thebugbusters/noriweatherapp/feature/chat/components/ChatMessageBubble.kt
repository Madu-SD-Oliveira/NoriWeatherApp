package com.thebugbusters.noriweatherapp.feature.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

private val BubbleRadius = 18.dp
private val BubbleTail = 4.dp

/**
 * Bolha de mensagem. Usuário: à direita, cor primária. Assistente: à esquerda, cartão claro,
 * com [footer] opcional (ex.: «Preferência ativa: Caminhada»).
 */
@Composable
internal fun ChatMessageBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    footer: String? = null,
) {
    val isUser = message.role == ChatRole.USER
    val colors = NoriTheme.colors

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = if (isUser) {
                RoundedCornerShape(BubbleRadius, BubbleRadius, BubbleTail, BubbleRadius)
            } else {
                RoundedCornerShape(BubbleRadius, BubbleRadius, BubbleRadius, BubbleTail)
            },
            color = if (isUser) MaterialTheme.colorScheme.primary else colors.cardContainer,
            contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            border = if (isUser) null else BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = if (isUser) 0.dp else 1.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(text = message.text, style = MaterialTheme.typography.bodyMedium)
                if (!isUser && footer != null) {
                    Text(
                        text = footer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}