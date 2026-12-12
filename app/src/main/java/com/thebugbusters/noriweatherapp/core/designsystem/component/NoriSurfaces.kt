package com.thebugbusters.noriweatherapp.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.core.designsystem.theme.AppRoundedXl
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme

/** Cartão sólido da área de conteúdo, abaixo do gradiente. */
@Composable
fun NoriCard(
    modifier: Modifier = Modifier,
    /** Com valor, o cartão inteiro é clicável (ripple no formato do cartão). */
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = NoriTheme.colors
    if (onClick == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = AppRoundedXl,
            color = colors.cardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
            content = content,
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = AppRoundedXl,
            color = colors.cardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
            content = content,
        )
    }
}

/** Superfície translúcida para elementos sobre o gradiente atmosférico. */
@Composable
fun Modifier.glassSurface(shape: Shape): Modifier {
    val colors = NoriTheme.colors
    return this
        .clip(shape)
        .background(colors.glassContainer, shape)
        .border(1.dp, colors.glassBorder, shape)
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        trailing()
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "NoriCard — Claro", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "NoriCard — Escuro", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NoriCardPreview() {
    com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme {
        NoriCard(modifier = Modifier.padding(16.dp)) {
            SectionHeader(
                title = "Título da Seção",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
