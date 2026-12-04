package com.thebugbusters.noriweatherapp.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.ui.components.NoriSegmentedControl
import com.thebugbusters.noriweatherapp.ui.components.SegmentedColors
import com.thebugbusters.noriweatherapp.ui.components.glassSurface
import com.thebugbusters.noriweatherapp.ui.home.CurrentConditions
import com.thebugbusters.noriweatherapp.ui.home.DayPeriod
import com.thebugbusters.noriweatherapp.ui.theme.HeroDegreeStyle
import com.thebugbusters.noriweatherapp.ui.theme.HeroTemperatureStyle
import com.thebugbusters.noriweatherapp.ui.theme.NoriTheme
import com.thebugbusters.noriweatherapp.ui.theme.tabular

@Composable
fun HomeTopBar(
    city: String,
    localTime: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LocationPill(city = city, localTime = localTime)
        Row(horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterSm)) {
            GlassIconButton(
                icon = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(
                    if (isDarkTheme) R.string.home_switch_to_light else R.string.home_switch_to_dark,
                ),
                onClick = onToggleTheme,
            )
            GlassIconButton(
                icon = Icons.Outlined.Tune,
                contentDescription = stringResource(R.string.home_open_settings),
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun LocationPill(city: String, localTime: String) {
    val description = stringResource(R.string.home_location_description, city, localTime)
    Row(
        modifier = Modifier
            .height(40.dp)
            .glassSurface(CircleShape)
            .padding(horizontal = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterSm),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(NoriTheme.colors.liveIndicator, CircleShape),
        )
        Text(
            text = city,
            style = MaterialTheme.typography.titleMedium,
            color = NoriTheme.gradientContent.onGradient,
        )
        Text(
            text = localTime,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = NoriTheme.gradientContent.onGradientMuted,
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .glassSurface(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = NoriTheme.gradientContent.onGradient,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun CurrentWeatherHero(
    conditions: CurrentConditions,
    selectedPeriod: DayPeriod,
    onSelectPeriod: (DayPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    val content = NoriTheme.gradientContent
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoriSegmentedControl(
            options = listOf(
                DayPeriod.MORNING to stringResource(R.string.period_morning),
                DayPeriod.AFTERNOON to stringResource(R.string.period_afternoon),
                DayPeriod.NIGHT to stringResource(R.string.period_night),
            ),
            selected = selectedPeriod,
            onSelect = onSelectPeriod,
            colors = SegmentedColors(
                track = colors.heroSegmentTrack,
                trackBorder = colors.glassBorder,
                selectedContainer = colors.heroSegmentSelected,
                selectedContent = colors.onHeroSegmentSelected,
                unselectedContent = content.onGradientMuted,
            ),
            shape = CircleShape,
            textStyle = MaterialTheme.typography.labelMedium,
            segmentPadding = PaddingValues(horizontal = 12.dp, vertical = 3.dp),
        )

        Spacer(Modifier.height(NoriTheme.spacing.gutterMd))

        Row(
            modifier = Modifier
                .glassSurface(MaterialTheme.shapes.large)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = conditions.highlightCondition.icon,
                contentDescription = null,
                tint = content.onGradient,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = conditions.highlight,
                style = MaterialTheme.typography.labelLarge,
                color = content.onGradient,
            )
        }

        val temperatureDescription =
            stringResource(R.string.home_current_temperature_description, conditions.temperature)
        Row(
            modifier = Modifier
                .padding(top = NoriTheme.spacing.gutterXs)
                .clearAndSetSemantics { contentDescription = temperatureDescription },
        ) {
            Text(
                text = conditions.temperature.toString(),
                style = HeroTemperatureStyle,
                color = content.onGradient,
            )
            Text(
                text = "°",
                style = HeroDegreeStyle,
                color = content.onGradient,
                modifier = Modifier.padding(top = 10.dp),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterSm),
        ) {
            val style = MaterialTheme.typography.bodyMedium.tabular()
            val color = content.onGradientMuted
            Text(stringResource(R.string.home_feels_like, conditions.feelsLike), style = style, color = color)
            DotSeparator()
            Text(stringResource(R.string.home_max, conditions.max), style = style, color = color)
            DotSeparator()
            Text(stringResource(R.string.home_min, conditions.min), style = style, color = color)
        }
    }
}

@Composable
private fun DotSeparator() {
    Box(
        modifier = Modifier
            .size(3.dp)
            .background(NoriTheme.gradientContent.onGradientMuted.copy(alpha = 0.6f), CircleShape),
    )
}
