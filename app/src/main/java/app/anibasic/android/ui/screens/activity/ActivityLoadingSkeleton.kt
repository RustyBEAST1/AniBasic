package app.anibasic.android.ui.screens.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.components.SkeletonTile
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.LocalAppSpacing

/**
 * Screen-local loading sketch for Activity: overview card, three tiles, a section card and
 * timeline rows. Mirrors the final Gilded Night hierarchy without fabricating any data.
 */
@Composable
fun ActivityLoadingSkeleton(modifier: Modifier = Modifier) {
    val spacing = LocalAppSpacing.current
    val tiny = RoundedCornerShape(AniRadius.tiny)
    SkeletonShimmer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBone(
                modifier = Modifier.fillMaxWidth().height(148.dp),
                shape = MaterialTheme.shapes.large,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    SkeletonBone(
                        modifier = Modifier.weight(1f).height(62.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            SkeletonBone(modifier = Modifier.width(184.dp).height(22.dp), shape = tiny)
            SkeletonBone(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                shape = MaterialTheme.shapes.large,
            )
            Spacer(Modifier.height(6.dp))
            SkeletonBone(modifier = Modifier.width(150.dp).height(22.dp), shape = tiny)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBone(modifier = Modifier.width(96.dp).height(14.dp), shape = tiny)
                repeat(3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SkeletonTile(
                            modifier = Modifier.width(58.dp).height(82.dp),
                            shape = MaterialTheme.shapes.small,
                            markSize = 16.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f).padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBone(modifier = Modifier.width(86.dp).height(12.dp), shape = tiny)
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.7f).height(15.dp), shape = tiny)
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.45f).height(11.dp), shape = tiny)
                        }
                    }
                }
            }
        }
    }
}
