package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.text.asString
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriCard
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriSegmentedControl
import com.thebugbusters.noriweatherapp.core.designsystem.component.SegmentedColors
import com.thebugbusters.noriweatherapp.feature.home.Advice
import com.thebugbusters.noriweatherapp.feature.home.AdviceCategory
import com.thebugbusters.noriweatherapp.feature.home.HomeSampleData
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriMotion
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme

@Composable
fun AdviceCard(
    adviceByCategory: Map<AdviceCategory, Advice>,
    selectedCategory: AdviceCategory,
    onSelectCategory: (AdviceCategory) -> Unit,
    modifier: Modifier = Modifier,
    isAiAdvice: Boolean = false,
) {
    val colors = NoriTheme.colors
    val spacing = NoriTheme.spacing
    NoriCard(modifier = modifier) {
        Column(modifier = Modifier.padding(spacing.gutterLg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoriSegmentedControl(
                    options = listOf(
                        AdviceCategory.CLOTHING to stringResource(R.string.advice_clothing),
                        AdviceCategory.OUTING to stringResource(R.string.advice_outing),
                        AdviceCategory.WIND_UV to stringResource(R.string.advice_wind_uv),
                    ),
                    selected = selectedCategory,
                    onSelect = onSelectCategory,
                    colors = SegmentedColors(
                        track = colors.cardSegmentTrack,
                        trackBorder = Color.Transparent,
                        selectedContainer = colors.cardSegmentSelected,
                        selectedContent = MaterialTheme.colorScheme.onSurface,
                        unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    textStyle = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(spacing.gutterSm))
                // O selo "IA" só aparece quando as dicas vieram do Gemini.
                if (isAiAdvice) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_auto_awesome),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.advice_ai_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(spacing.gutterLg))

            val advice = adviceByCategory.getValue(selectedCategory)
            AnimatedContent(
                targetState = advice,
                transitionSpec = {
                    fadeIn(NoriMotion.surfaceEnter()) togetherWith fadeOut(NoriMotion.surfaceExit())
                },
                label = "adviceContent",
            ) { current ->
                AdviceContent(current)
            }
        }
    }
}

@Composable
private fun AdviceContent(advice: Advice) {
    val colors = NoriTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterMd),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(colors.accentContainer, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(advice.icon.iconRes),
                contentDescription = null,
                tint = colors.onAccentContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = advice.title.asString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = advice.description.asString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "AdviceCard — Light", showBackground = true)
@Preview(
    name = "AdviceCard — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun AdviceCardPreview() {
    NoriWeatherAppTheme {
        AdviceCard(
            adviceByCategory = HomeSampleData.state.adviceByCategory,
            selectedCategory = AdviceCategory.CLOTHING,
            onSelectCategory = {},
        )
    }
}

