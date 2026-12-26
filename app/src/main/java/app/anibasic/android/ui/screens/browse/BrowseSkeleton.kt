package app.anibasic.android.ui.screens.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.components.PosterCardSkeleton
import app.anibasic.android.ui.components.SkeletonShimmer

/**
 * Screen-local loading sketch for the Browse result grid: solid poster-card placeholders in the
 * same two-column hierarchy used by the Search results skeleton. No fabricated titles or counts.
 */
@Composable
fun BrowseGridSkeleton(
    modifier: Modifier = Modifier,
    aspectRatio: Float = 0.67f,
    rows: Int = 3,
) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            repeat(rows) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(2) {
                        PosterCardSkeleton(
                            modifier = Modifier.weight(1f),
                            aspectRatio = aspectRatio,
                        )
                    }
                }
                if (row < rows - 1) Spacer(Modifier.height(2.dp))
            }
        }
    }
}
