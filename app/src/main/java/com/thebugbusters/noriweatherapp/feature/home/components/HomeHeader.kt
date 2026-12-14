package com.thebugbusters.noriweatherapp.feature.home.components

import com.thebugbusters.noriweatherapp.core.designsystem.text.inDisplayUnit
import android.content.res.Configuration
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.NoriSegmentedControl
import com.thebugbusters.noriweatherapp.core.designsystem.component.SegmentedColors
import com.thebugbusters.noriweatherapp.core.designsystem.component.glassSurface
import com.thebugbusters.noriweatherapp.feature.home.CurrentConditions
import com.thebugbusters.noriweatherapp.feature.home.DayPeriod
import com.thebugbusters.noriweatherapp.feature.home.HomeSampleData
import com.thebugbusters.noriweatherapp.feature.home.SkyCondition
import com.thebugbusters.noriweatherapp.core.designsystem.theme.HeroDegreeStyle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.HeroTemperatureStyle
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.tabular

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
        // Com fonte grande, a cidade encolhe (reticências) e os botões continuam na tela.
        LocationPill(city = city, localTime = localTime, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(NoriTheme.spacing.gutterSm))
        Row(horizontalArrangement = Arrangement.spacedBy(NoriTheme.spacing.gutterSm)) {
            GlassIconButton(
                iconRes = if (isDarkTheme) R.drawable.ic_light_mode else R.drawable.ic_dark_mode,
                contentDescription = stringResource(
                    if (isDarkTheme) R.string.home_switch_to_light else R.string.home_switch_to_dark,
                ),
                onClick = onToggleTheme,
            )
            GlassIconButton(
                iconRes = R.drawable.ic_tune,
                contentDescription = stringResource(R.string.home_open_settings),
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun LocationPill(city: String, localTime: String, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.home_location_description, city, localTime)
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = localTime,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = NoriTheme.gradientContent.onGradientMuted,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun GlassIconButton(
    @DrawableRes iconRes: Int,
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
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = NoriTheme.gradientContent.onGradient,
            modifier = Modifier.size(20.dp),
        )
    }
}

private val HeroIconSize = 96.dp

@Composable
fun CurrentWeatherHero(
    conditions: CurrentConditions,
    selectedPeriod: DayPeriod,
    onSelectPeriod: (DayPeriod) -> Unit,
    onSeeDetails: () -> Unit,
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

        Spacer(Modifier.height(NoriTheme.spacing.gutterSm))

        // Decorativo: o selo logo abaixo já diz a condição para o leitor de tela.
        AnimatedWeatherIcon(
            condition = conditions.condition,
            isNight = conditions.isNight,
            modifier = Modifier.size(HeroIconSize),
        )

        Row(
            modifier = Modifier
                .glassSurface(MaterialTheme.shapes.large)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val showsRain = conditions.rainStartHour != null
            val badgeCondition = if (showsRain) SkyCondition.RAIN else conditions.condition
            val conditionLabel = stringResource(conditions.condition.labelRes(conditions.isNight))
            Icon(
                painter = painterResource(badgeCondition.iconRes(conditions.isNight)),
                contentDescription = null,
                tint = content.onGradient,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = when {
                    // Outro período: deixa claro que é previsão, não agora.
                    conditions.forecastHour != null -> stringResource(
                        R.string.home_forecast_at,
                        conditions.forecastHour,
                        conditionLabel,
                    )
                    conditions.rainStartHour != null ->
                        stringResource(R.string.home_rain_at, conditions.rainStartHour)
                    else -> conditionLabel
                },
                style = MaterialTheme.typography.labelLarge,
                color = content.onGradient,
            )
        }

        val temperatureDescription = if (conditions.forecastHour != null) {
            stringResource(
                R.string.home_forecast_temperature_description,
                conditions.forecastHour,
                conditions.temperature.inDisplayUnit(),
            )
        } else {
            stringResource(R.string.home_current_temperature_description, conditions.temperature.inDisplayUnit())
        }
        Row(
            modifier = Modifier
                .padding(top = NoriTheme.spacing.gutterXs)
                .clearAndSetSemantics { contentDescription = temperatureDescription },
        ) {
            Text(
                text = conditions.temperature.inDisplayUnit().toString(),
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
            conditions.feelsLike?.let {
                Text(stringResource(R.string.home_feels_like, it.inDisplayUnit()), style = style, color = color)
                DotSeparator()
            }
            Text(stringResource(R.string.home_max, conditions.max.inDisplayUnit()), style = style, color = color)
            DotSeparator()
            Text(stringResource(R.string.home_min, conditions.min.inDisplayUnit()), style = style, color = color)
        }

        TextButton(
            onClick = onSeeDetails,
            modifier = Modifier.padding(top = NoriTheme.spacing.gutterXs),
            colors = ButtonDefaults.textButtonColors(contentColor = content.onGradient),
        ) {
            Text(text = stringResource(R.string.home_see_details))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = NoriTheme.spacing.gutterXs)
                    .size(18.dp),
            )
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

@Preview(name = "HomeTopBar — Light", showBackground = true)
@Preview(
    name = "HomeTopBar — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun HomeTopBarPreview() {
    NoriWeatherAppTheme {
        HomeTopBar(
            city = "São Paulo",
            localTime = "14:20",
            isDarkTheme = NoriTheme.colors.isDark,
            onToggleTheme = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "CurrentWeatherHero — Light", showBackground = true)
@Preview(
    name = "CurrentWeatherHero — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun CurrentWeatherHeroPreview() {
    NoriWeatherAppTheme {
        CurrentWeatherHero(
            conditions = HomeSampleData.state.conditionsByPeriod.getValue(DayPeriod.AFTERNOON),
            selectedPeriod = DayPeriod.AFTERNOON,
            onSelectPeriod = {},
            onSeeDetails = {},
        )
    }
}

