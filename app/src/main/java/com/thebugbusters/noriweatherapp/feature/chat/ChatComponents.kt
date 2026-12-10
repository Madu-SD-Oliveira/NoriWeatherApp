package com.thebugbusters.noriweatherapp.feature.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ai.ChatMessage
import com.thebugbusters.noriweatherapp.ai.ChatRole
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.domain.model.AiInterest

@Composable
internal fun ChatHeader(location: String?, interests: Set<AiInterest>?, onOpenPreferences: () -> Unit) {
    val spacing = NoriTheme.spacing
    val preferences = interests?.let { active ->
        if (active.isEmpty()) {
            stringResource(R.string.chat_no_preferences)
        } else {
            val labels = AiInterest.entries.filter { it in active }.map { stringResource(it.labelRes()) }
            stringResource(R.string.chat_active_preferences, labels.joinToString(", "))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.chat_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            val subtitle = listOfNotNull(location, preferences).joinToString(" • ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalIconButton(
            onClick = onOpenPreferences,
            enabled = interests != null,
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(painterResource(R.drawable.ic_tune), stringResource(R.string.chat_preferences))
        }
    }
}

@Composable
internal fun ChatSummaryCard(summary: String?) {
    val spacing = NoriTheme.spacing
    NoriCard {
        Column(
            modifier = Modifier.padding(spacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = NoriTheme.colors.accentContainer,
                    contentColor = NoriTheme.colors.onAccentContainer,
                ) {
                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_auto_awesome), null, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = stringResource(if (summary != null) R.string.chat_summary_title else R.string.chat_welcome_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                text = summary ?: stringResource(R.string.chat_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ChatMessageBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    val colors = MaterialTheme.colorScheme
    val corner = 12.dp
    val tail = 4.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isUser) NoriTheme.spacing.sectionMargin else 0.dp,
                end = if (isUser) 0.dp else NoriTheme.spacing.sectionMargin,
            ),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp),
            shape = RoundedCornerShape(corner, corner, if (isUser) tail else corner, if (isUser) corner else tail),
            color = if (isUser) colors.primary else NoriTheme.colors.cardContainer,
            contentColor = if (isUser) colors.onPrimary else colors.onSurface,
            border = if (isUser) null else BorderStroke(1.dp, NoriTheme.colors.cardBorder),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(NoriTheme.spacing.gutterLg),
            )
        }
    }
}

@StringRes
internal fun AiInterest.labelRes(): Int = when (this) {
    AiInterest.WALKING -> R.string.chat_interest_walking
    AiInterest.SKINCARE -> R.string.chat_interest_skincare
    AiInterest.CLOTHING -> R.string.chat_interest_clothing
    AiInterest.BIKE -> R.string.chat_interest_bike
    AiInterest.RUNNING -> R.string.chat_interest_running
    AiInterest.LAUNDRY -> R.string.chat_interest_laundry
}
