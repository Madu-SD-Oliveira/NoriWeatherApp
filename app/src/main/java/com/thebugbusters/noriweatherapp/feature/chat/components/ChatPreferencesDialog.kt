package com.thebugbusters.noriweatherapp.feature.chat.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.AiInterest
import com.thebugbusters.noriweatherapp.feature.chat.labelRes

@Composable
internal fun ChatPreferencesDialog(
    interests: Set<AiInterest>,
    onDismiss: () -> Unit,
    onSave: (Set<AiInterest>) -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(ArrayList(interests)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_preferences)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AiInterest.entries.forEach { interest ->
                    val checked = interest in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(value = checked, role = Role.Checkbox) { enabled ->
                                selected = ArrayList(if (enabled) selected + interest else selected - interest)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(
                            stringResource(interest.labelRes()),
                            modifier = Modifier.padding(start = NoriTheme.spacing.gutterMd),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected.toSet()) }) { Text(stringResource(R.string.chat_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.chat_cancel)) }
        },
    )
}

@Preview(name = "ChatPreferencesDialog — Claro", showBackground = true)
@Preview(name = "ChatPreferencesDialog — Escuro", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChatPreferencesDialogPreview() {
    NoriWeatherAppTheme {
        ChatPreferencesDialog(
            interests = setOf(AiInterest.WALKING, AiInterest.CLOTHING),
            onDismiss = {},
            onSave = {},
        )
    }
}
