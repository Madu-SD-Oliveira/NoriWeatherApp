package com.thebugbusters.noriweatherapp.feature.chat.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

/** Chip de pergunta rápida: o rótulo curto aparece, a pergunta completa é enviada. */
private enum class QuickPrompt(@StringRes val label: Int, @StringRes val question: Int) {
    CLOTHING(R.string.chat_prompt_clothing, R.string.chat_question_clothing),
    UMBRELLA(R.string.chat_prompt_umbrella, R.string.chat_question_umbrella),
    WALKING(R.string.chat_prompt_walking, R.string.chat_question_walking),
    RUNNING(R.string.chat_prompt_running, R.string.chat_question_running),
    BIKE(R.string.chat_prompt_bike, R.string.chat_question_bike),
    SKINCARE(R.string.chat_prompt_skincare, R.string.chat_question_skincare),
    LAUNDRY(R.string.chat_prompt_laundry, R.string.chat_question_laundry),
}

/**
 * Chips de pergunta rápida (em uma [Row] com rolagem horizontal, escondidos pelas
 * configurações do chat) + campo de mensagem em formato de pílula + botão de enviar.
 */
@Composable
internal fun ChatComposer(
    isResponding: Boolean,
    showQuickPrompts: Boolean,
    onSendMessage: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val colors = NoriTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    val canSend = enabled && text.isNotBlank() && !isResponding

    fun submit() {
        if (canSend) {
            onSendMessage(text.trim())
            text = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(visible = showQuickPrompts) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickPrompt.entries.forEach { prompt ->
                    val question = stringResource(prompt.question)
                    Surface(
                        onClick = { onSendMessage(question) },
                        enabled = enabled && !isResponding,
                        shape = CircleShape,
                        color = colors.cardContainer,
                        border = BorderStroke(1.dp, colors.cardBorder),
                    ) {
                        Text(
                            text = stringResource(prompt.label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageMargin),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = colors.cardContainer,
                border = BorderStroke(1.dp, colors.cardBorder),
                shadowElevation = 1.dp,
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            if (text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.chat_input_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        },
                    )
                }
            }

            Surface(
                onClick = ::submit,
                enabled = canSend,
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (canSend) 1f else 0.4f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_send),
                        contentDescription = stringResource(R.string.chat_send),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
