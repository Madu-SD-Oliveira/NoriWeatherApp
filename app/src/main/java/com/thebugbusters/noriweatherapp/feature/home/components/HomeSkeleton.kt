package com.thebugbusters.noriweatherapp.feature.home.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.component.SkeletonBlock
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme

/** Skeleton com o mesmo formato da Home, exibido quando ainda não há cache. */
@Composable
fun HomeSkeleton(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = NoriTheme.spacing
    val loadingDescription = stringResource(R.string.loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = spacing.pageMargin,
                end = spacing.pageMargin,
                top = contentPadding.calculateTopPadding() + spacing.gutterMd,
            )
            .semantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBlock(Modifier.size(width = 160.dp, height = 40.dp), CircleShape)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                SkeletonBlock(Modifier.size(44.dp), CircleShape)
                SkeletonBlock(Modifier.size(44.dp), CircleShape)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd),
        ) {
            SkeletonBlock(Modifier.size(width = 190.dp, height = 28.dp), CircleShape)
            SkeletonBlock(Modifier.size(width = 120.dp, height = 26.dp))
            SkeletonBlock(Modifier.size(width = 130.dp, height = 96.dp), MaterialTheme.shapes.extraLarge)
            SkeletonBlock(Modifier.size(width = 220.dp, height = 18.dp))
        }
        Spacer(Modifier.height(spacing.gutterSm))
        SkeletonBlock(Modifier.fillMaxWidth().height(150.dp), MaterialTheme.shapes.extraLarge)
        SkeletonBlock(Modifier.fillMaxWidth().height(100.dp), MaterialTheme.shapes.extraLarge)
        SkeletonBlock(Modifier.width(150.dp).height(22.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(170.dp), MaterialTheme.shapes.extraLarge)
    }
}

@Preview(name = "HomeSkeleton — Light", showBackground = true)
@Preview(
    name = "HomeSkeleton — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun HomeSkeletonPreview() {
    NoriWeatherAppTheme {
        HomeSkeleton(contentPadding = PaddingValues(0.dp))
    }
}

