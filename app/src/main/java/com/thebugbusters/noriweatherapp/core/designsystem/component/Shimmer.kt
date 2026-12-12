package com.thebugbusters.noriweatherapp.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.core.designsystem.animation.rememberReducedMotion
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme

private const val SHIMMER_DURATION_MS = 1100

/**
 * Brilho de carregamento com as cores do tema (claro e escuro), sem biblioteca.
 * Com «reduzir animações» ativo, mostra só o bloco estático.
 */
@Composable
fun Modifier.shimmer(): Modifier {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerLowest
    if (rememberReducedMotion()) return background(base)

    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(SHIMMER_DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerProgress",
    )
    return drawWithCache {
        onDrawBehind {
            val x = size.width * progress
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(x - size.width, 0f),
                    end = Offset(x, size.height),
                ),
            )
        }
    }
}

/** Bloco de skeleton com o formato do conteúdo final. */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    Box(modifier = modifier.clip(shape).shimmer())
}

@Preview(name = "SkeletonBlock — Claro", showBackground = true)
@Preview(name = "SkeletonBlock — Escuro", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SkeletonBlockPreview() {
    NoriWeatherAppTheme {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(16.dp),
        )
    }
}
