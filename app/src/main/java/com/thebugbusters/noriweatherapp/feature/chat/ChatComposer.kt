package com.thebugbusters.noriweatherapp.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

private val QuickPrompts = listOf(
    R.string.chat_prompt_clothing to R.string.chat_question_clothing,
    R.string.chat_prompt_skincare to R.string.chat_question_skincare,
    R.string.chat_prompt_bike to R.string.chat_question_bike,
)

@Composable
internal fun ChatComposer(isResponding: Boolean, onSendMessage: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val spacing = NoriTheme.spacing
    val colors = MaterialTheme.colorScheme
    val canSend = input.isNotBlank() && !isResponding

    fun sendDraft() {
        if (!canSend) return
        onSendMessage(input)
        input = ""
    }

    Column(modifier = Modifier.padding(bottom = spacing.gutterSm)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.pageMargin),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        ) {
            items(QuickPrompts, key = { it.first }) { (label, prompt) ->
                val question = stringResource(prompt)
                SuggestionChip(
                    onClick = { onSendMessage(question) },
                    label = { Text(stringResource(label)) },
                    enabled = !isResponding,
                    shape = CircleShape,
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = colors.surfaceContainerLow),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.pageMargin),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(stringResource(R.string.chat_input_hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NoriTheme.colors.cardContainer,
                    unfocusedContainerColor = NoriTheme.colors.cardContainer,
                    unfocusedBorderColor = colors.outlineVariant,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendDraft() }),
            )
            FilledIconButton(onClick = ::sendDraft, enabled = canSend) {
                Icon(painterResource(R.drawable.ic_send), stringResource(R.string.chat_send))
            }
        }
    }
}
