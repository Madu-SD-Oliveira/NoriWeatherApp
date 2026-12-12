package com.thebugbusters.noriweatherapp.feature.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TextSize
import com.thebugbusters.noriweatherapp.feature.settings.nativeNameRes

/**
 * Preferências do Chat IA: foco (interesses), idioma, leitura (perguntas rápidas e tamanho da
 * letra), chave da API do Gemini e apagar a conversa.
 *
 * Interesses, idioma e leitura valem ao tocar em «Salvar preferências», junto com a chave
 * digitada (se mudou). Testar e remover a chave valem na hora. O idioma é o mesmo das
 * configurações gerais: muda o app inteiro e as respostas da IA.
 */
@Composable
internal fun AiSettingsDialog(
    settings: ChatSettings,
    savedApiKey: String?,
    apiKeyStatus: ApiKeyStatus,
    hasHistory: Boolean,
    onDismiss: () -> Unit,
    onSave: (settings: ChatSettings, apiKey: String?) -> Unit,
    onTestApiKey: (String) -> Unit,
    onDeleteApiKey: () -> Unit,
    onApiKeyEdited: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var selectedInterests by rememberSaveable { mutableStateOf(ArrayList(settings.interests)) }
    var language by rememberSaveable { mutableStateOf(settings.language) }
    var showQuickPrompts by rememberSaveable { mutableStateOf(settings.showQuickPrompts) }
    var textSize by rememberSaveable { mutableStateOf(settings.textSize) }
    // A chave salva pode chegar do Room depois de o dialog abrir.
    var apiKeyInput by rememberSaveable(savedApiKey) { mutableStateOf(savedApiKey.orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                DialogHeader(onClose = onDismiss)

                FocusSection(
                    selected = selectedInterests.toSet(),
                    onToggle = { interest ->
                        selectedInterests = ArrayList(
                            if (interest in selectedInterests) selectedInterests - interest else selectedInterests + interest,
                        )
                    },
                )

                ReadingSection(
                    language = language,
                    onLanguageChange = { language = it },
                    showQuickPrompts = showQuickPrompts,
                    onShowQuickPromptsChange = { showQuickPrompts = it },
                    textSize = textSize,
                    onTextSizeChange = { textSize = it },
                )

                ApiKeySection(
                    apiKey = apiKeyInput,
                    isSaved = !savedApiKey.isNullOrBlank() && savedApiKey == apiKeyInput.trim(),
                    status = apiKeyStatus,
                    canDelete = !savedApiKey.isNullOrBlank(),
                    onApiKeyChange = {
                        apiKeyInput = it
                        onApiKeyEdited()
                    },
                    onTest = { onTestApiKey(apiKeyInput) },
                    onDelete = {
                        apiKeyInput = ""
                        onDeleteApiKey()
                    },
                )

                Button(
                    onClick = {
                        val key = apiKeyInput.trim().takeIf { it.isNotBlank() && it != savedApiKey }
                        onSave(
                            ChatSettings(selectedInterests.toSet(), showQuickPrompts, textSize, language),
                            key,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(R.string.chat_save_preferences),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (hasHistory) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = stringResource(R.string.chat_clear_history),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogHeader(onClose: () -> Unit) {
    val colors = NoriTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onClose,
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = colors.cardContainer,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.chat_cancel),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column {
            Text(
                text = stringResource(R.string.chat_preferences),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.chat_prefs_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusSection(selected: Set<AiInterest>, onToggle: (AiInterest) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.chat_focus_title))
        Text(
            text = stringResource(R.string.chat_focus_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiInterest.entries.forEach { interest ->
                Pill(
                    label = stringResource(interest.labelRes()),
                    selected = interest in selected,
                    role = Role.Checkbox,
                    onClick = { onToggle(interest) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingSection(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    showQuickPrompts: Boolean,
    onShowQuickPromptsChange: (Boolean) -> Unit,
    textSize: TextSize,
    onTextSizeChange: (TextSize) -> Unit,
) {

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(R.string.chat_reading_title))
        SettingsCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = stringResource(R.string.chat_language_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.chat_language_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLanguage.entries.forEach { option ->
                        Pill(
                            label = stringResource(option.nativeNameRes()),
                            selected = language == option,
                            role = Role.RadioButton,
                            onClick = { onLanguageChange(option) },
                        )
                    }
                }
            }
            HorizontalDivider(color = NoriTheme.colors.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = showQuickPrompts, role = Role.Switch, onValueChange = onShowQuickPromptsChange),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.chat_preferences_quick_prompts),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = showQuickPrompts, onCheckedChange = null)
            }
            HorizontalDivider(color = NoriTheme.colors.cardBorder)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.chat_preferences_text_size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(textSize.labelRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.entries.forEach { size ->
                        Pill(
                            label = stringResource(size.labelRes()),
                            selected = textSize == size,
                            role = Role.RadioButton,
                            onClick = { onTextSizeChange(size) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeySection(
    apiKey: String,
    isSaved: Boolean,
    status: ApiKeyStatus,
    canDelete: Boolean,
    onApiKeyChange: (String) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
) {
    var showKey by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(R.string.chat_api_title))
        SettingsCard {
            Text(
                text = stringResource(R.string.chat_api_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                label = { Text(stringResource(R.string.chat_api_label)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                trailingIcon = {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(stringResource(if (showKey) R.string.chat_api_hide else R.string.chat_api_show))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTest,
                    enabled = apiKey.isNotBlank() && status != ApiKeyStatus.TESTING,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.chat_api_test), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDelete,
                    enabled = canDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.chat_api_delete), maxLines = 1)
                }
            }
            val message = when {
                status == ApiKeyStatus.TESTING -> R.string.chat_api_testing to false
                status == ApiKeyStatus.CONNECTED -> R.string.chat_api_connected to false
                status == ApiKeyStatus.FAILED -> R.string.chat_api_failed to true
                status == ApiKeyStatus.SAVED || isSaved -> R.string.chat_api_saved to false
                else -> null
            }
            if (message != null) {
                Text(
                    text = stringResource(message.first),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (message.second) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = NoriTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardContainer,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
        }
    }
}

/** Pílula selecionável: azul-claro quando ativa, branca com borda quando inativa. */
@Composable
private fun Pill(
    label: String,
    selected: Boolean,
    role: Role,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    Surface(
        modifier = modifier.selectable(selected = selected, role = role, onClick = onClick),
        shape = CircleShape,
        color = if (selected) colors.accentContainer else colors.cardContainer,
        contentColor = if (selected) colors.onAccentContainer else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, colors.cardBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@StringRes
private fun TextSize.labelRes(): Int = when (this) {
    TextSize.SMALL -> R.string.chat_text_size_small
    TextSize.MEDIUM -> R.string.chat_text_size_medium
    TextSize.LARGE -> R.string.chat_text_size_large
}

@Preview(name = "AiSettingsDialog — Claro", showBackground = true, heightDp = 820)
@Preview(
    name = "AiSettingsDialog — Escuro",
    showBackground = true,
    heightDp = 820,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AiSettingsDialogPreview() {
    NoriWeatherAppTheme {
        AiSettingsDialog(
            settings = ChatSettings(
                interests = setOf(AiInterest.WALKING, AiInterest.SKINCARE),
                showQuickPrompts = true,
                textSize = TextSize.MEDIUM,
                language = AppLanguage.PORTUGUESE,
            ),
            savedApiKey = "AIzaSyFakeKey123",
            apiKeyStatus = ApiKeyStatus.CONNECTED,
            hasHistory = true,
            onDismiss = {},
            onSave = { _, _ -> },
            onTestApiKey = {},
            onDeleteApiKey = {},
            onApiKeyEdited = {},
            onClearHistory = {},
        )
    }
}
