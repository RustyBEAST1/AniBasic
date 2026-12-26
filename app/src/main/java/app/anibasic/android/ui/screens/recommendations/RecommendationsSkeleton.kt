package app.anibasic.android.ui.screens.recommendations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.aniContentSurface

/**
 * Initial-load skeleton for Recommendations (Phase 3M). Mirrors the section heading plus solid
 * recommendation card structure (poster, title/meta/reason bones and wrapping action-pill bones)
 * without fabricating any titles, artwork or counts.
 */
@Composable
internal fun RecommendationsSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AniLayout.screenHorizontal,
                    vertical = AniSpacingScale.space2,
                ),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space5),
        ) {
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3)) {
                    Column(verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1)) {
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .height(18.dp),
                            shape = RoundedCornerShape(AniRadius.tiny),
                        )
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(11.dp),
                            shape = RoundedCornerShape(AniRadius.tiny),
                        )
                    }
                    repeat(2) {
                        SkeletonRecommendationCard()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkeletonRecommendationCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
            .padding(AniSpacingScale.space3),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3)) {
            SkeletonBone(
                modifier = Modifier.size(width = 76.dp, height = 108.dp),
                shape = RoundedCornerShape(AniRadius.control),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            ) {
                SkeletonBone(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(18.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier
                        .fillMaxWidth(0.46f)
                        .height(11.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(11.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            repeat(3) {
                SkeletonBone(
                    modifier = Modifier.size(width = 68.dp, height = 36.dp),
                    shape = AniShapes.pill,
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space2))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            SkeletonBone(
                modifier = Modifier.size(width = 118.dp, height = 36.dp),
                shape = AniShapes.pill,
            )
            SkeletonBone(
                modifier = Modifier.size(width = 142.dp, height = 36.dp),
                shape = AniShapes.pill,
            )
        }
    }
}
