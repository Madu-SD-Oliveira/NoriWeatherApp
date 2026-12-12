package com.thebugbusters.noriweatherapp.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriMotion

@Immutable
data class SegmentedColors(
    val track: Color,
    val trackBorder: Color,
    val selectedContainer: Color,
    val selectedContent: Color,
    val unselectedContent: Color,
)

/**
 * Controle segmentado com seleção única (abas de período e de dicas).
 * Troca de cor animada em 150 ms (state-change).
 */
@Composable
fun <T> NoriSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    colors: SegmentedColors,
    shape: Shape,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    segmentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
) {
    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.track, shape)
            .border(1.dp, colors.trackBorder, shape)
            .padding(3.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) colors.selectedContainer else Color.Transparent,
                animationSpec = NoriMotion.stateChange(),
                label = "segmentContainer",
            )
            val content by animateColorAsState(
                targetValue = if (isSelected) colors.selectedContent else colors.unselectedContent,
                animationSpec = NoriMotion.stateChange(),
                label = "segmentContent",
            )
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(container, shape)
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(value) },
                    )
                    .padding(segmentPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = label, style = textStyle, color = content, maxLines = 1, softWrap = false)
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "NoriSegmentedControl — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "NoriSegmentedControl — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NoriSegmentedControlPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        NoriSegmentedControl(
            options = listOf("1" to "Hoje", "2" to "Amanhã"),
            selected = "1",
            onSelect = {},
            colors = SegmentedColors(
                track = Color.LightGray,
                trackBorder = Color.Transparent,
                selectedContainer = Color.White,
                selectedContent = Color.Black,
                unselectedContent = Color.Gray,
            ),
            shape = androidx.compose.foundation.shape.CircleShape,
            textStyle = androidx.compose.material3.MaterialTheme.typography.labelLarge,
        )
    }
}
