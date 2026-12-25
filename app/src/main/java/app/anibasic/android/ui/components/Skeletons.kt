package app.anibasic.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.rememberReducedMotion

/**
 * Shared shimmer clock for one skeleton screen. Skeleton containers provide the sweep through this
 * local so every [SkeletonBone] below them follows the same phase. Each bone still reads the
 * sweep inside its draw lambda, so a clock tick only invalidates drawing and never recomposes.
 */
val LocalSkeletonSweep = compositionLocalOf<State<Float>?> { null }

/**
 * Hosts a single infinite transition and shares its sweep with all [SkeletonBone]s underneath.
 * Nested skeletons reuse the sweep they find (no second clock) and reduced-motion users start no
 * clock at all; bones then render as flat tonal blocks.
 */
@Composable
fun SkeletonShimmer(content: @Composable () -> Unit) {
    if (LocalSkeletonSweep.current != null || rememberReducedMotion()) {
        content()
        return
    }
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val sweep = transition.animateFloat(
        initialValue = -320f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeletonSweep",
    )
    CompositionLocalProvider(LocalSkeletonSweep provides sweep, content = content)
}

/** Fallback clock for a lone [SkeletonBone] that sits outside any [SkeletonShimmer] container. */
@Composable
private fun rememberStandaloneSweep(): State<Float> {
    val transition = rememberInfiniteTransition(label = "boneShimmer")
    return transition.animateFloat(
        initialValue = -320f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "boneSweep",
    )
}

/**
 * Quiet shimmer bone used by every skeleton on AniBasic. All bones inside a [SkeletonShimmer]
 * container share one clock; otherwise the bone falls back to its own. Motion is disabled when the
 * user asks for reduced motion, and the bone then renders as a flat tonal block. Colours come from
 * the active theme so skeletons stay inside the same Smoked Gold tonal family in dark and light.
 */
@Composable
fun SkeletonBone(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AniRadius.compact),
) {
    val surfaces = LocalAniSurfaces.current
    val sharedSweep = LocalSkeletonSweep.current
    val sweepState: State<Float>? = when {
        rememberReducedMotion() -> null
        sharedSweep != null -> sharedSweep
        else -> rememberStandaloneSweep()
    }
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = if (surfaces.isDark) 0.075f else 0.05f)
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = base)
                // Draw-phase state read: each tick redraws this bone only, without recomposing it.
                val sweep = sweepState?.value
                if (sweep != null) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, highlight, Color.Transparent),
                            start = Offset(sweep, 0f),
                            end = Offset(sweep + 280f, 280f),
                        ),
                    )
                }
            },
    )
}

@Composable
fun PosterCardSkeleton(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    aspectRatio: Float = 0.67f,
) {
    Column(modifier = modifier.then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())) {
        SkeletonTile(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio),
            shape = MaterialTheme.shapes.medium,
        )
        Spacer(Modifier.height(9.dp))
        SkeletonBone(modifier = Modifier.fillMaxWidth(0.82f).height(12.dp), shape = RoundedCornerShape(AniRadius.tiny))
        Spacer(Modifier.height(6.dp))
        SkeletonBone(modifier = Modifier.fillMaxWidth(0.48f).height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
    }
}

@Composable
fun PosterRailSkeleton(
    cardWidth: Dp = 140.dp,
    aspectRatio: Float = 0.67f,
    count: Int = 4,
) {
    SkeletonShimmer {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false,
        ) {
            items(count) {
                PosterCardSkeleton(width = cardWidth, aspectRatio = aspectRatio)
            }
        }
    }
}

@Composable
fun SectionHeadingSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBone(modifier = Modifier.width(18.dp).height(2.dp), shape = RoundedCornerShape(50))
            Spacer(Modifier.width(7.dp))
            SkeletonBone(modifier = Modifier.width(84.dp).height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
        }
        Spacer(Modifier.height(10.dp))
        SkeletonBone(modifier = Modifier.width(190.dp).height(24.dp), shape = RoundedCornerShape(8.dp))
    }
}

/**
 * Mirrors the Gilded Night Library loading state: search field, status selector track, filter row,
 * collection heading, feature/list rows or poster grid, and the Collections shelf row. The caller
 * supplies its own horizontal padding (Library renders this inside a padded grid), and every
 * placeholder uses the theme's tonal skeleton material rather than glass.
 */
@Composable
fun LibrarySkeleton(
    modifier: Modifier = Modifier,
    isGridView: Boolean = false,
    gridColumns: Int = 2,
    aspectRatio: Float = 0.67f,
) {
    val tiny = RoundedCornerShape(AniRadius.tiny)
    val pill = RoundedCornerShape(50)
    val rowShape = MaterialTheme.shapes.medium
    val rowTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search field with its trailing sort control.
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(58.dp), shape = pill)
            // Status selector track.
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(56.dp), shape = pill)
            // Favourites and clear-filter chips.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBone(modifier = Modifier.width(124.dp).height(48.dp), shape = pill)
                SkeletonBone(modifier = Modifier.width(96.dp).height(48.dp), shape = pill)
            }
            // Collection heading plus count chip.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBone(modifier = Modifier.width(110.dp).height(20.dp), shape = RoundedCornerShape(8.dp))
                Spacer(Modifier.weight(1f))
                SkeletonBone(modifier = Modifier.width(68.dp).height(24.dp), shape = pill)
            }
            if (isGridView) {
                val columns = gridColumns.coerceIn(2, 4)
                repeat(2) { rowIndex ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(columns) {
                            Column(modifier = Modifier.weight(1f)) {
                                SkeletonBone(
                                    modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio),
                                    shape = MaterialTheme.shapes.medium,
                                )
                                Spacer(Modifier.height(8.dp))
                                SkeletonBone(modifier = Modifier.fillMaxWidth(0.86f).height(13.dp), shape = tiny)
                                Spacer(Modifier.height(6.dp))
                                SkeletonBone(modifier = Modifier.fillMaxWidth().height(6.dp), shape = pill)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SkeletonBone(modifier = Modifier.width(64.dp).height(10.dp), shape = tiny)
                                    Spacer(Modifier.weight(1f))
                                    SkeletonBone(modifier = Modifier.size(44.dp), shape = pill)
                                }
                            }
                        }
                    }
                    if (rowIndex == 0) Spacer(Modifier.height(2.dp))
                }
            } else {
                // In-progress feature card placeholder.
                SkeletonBone(modifier = Modifier.fillMaxWidth().height(214.dp), shape = rowShape)
                // List rows: poster thumbnail, text column and trailing +1 control.
                repeat(3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(rowTint)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SkeletonBone(
                            modifier = Modifier.width(56.dp).aspectRatio(aspectRatio),
                            shape = RoundedCornerShape(AniRadius.compact),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.52f).height(10.dp), shape = tiny)
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.88f).height(16.dp), shape = tiny)
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.64f).height(11.dp), shape = tiny)
                            SkeletonBone(modifier = Modifier.fillMaxWidth().height(6.dp), shape = pill)
                        }
                        SkeletonBone(modifier = Modifier.size(44.dp), shape = pill)
                    }
                }
            }
            // Collections shelf row placeholder.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(rowShape)
                    .background(rowTint)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBone(modifier = Modifier.size(40.dp), shape = RoundedCornerShape(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.46f).height(14.dp), shape = tiny)
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.74f).height(11.dp), shape = tiny)
                }
            }
        }
    }
}

/**
 * Mirrors the Gilded Night Search loading state while results arrive: a full-span results heading
 * with count chip and sort line, then the artwork-first poster grid. The caller supplies its own
 * horizontal padding (Search renders this inside a padded grid), and every placeholder uses the
 * theme's tonal skeleton material rather than glass.
 */
@Composable
fun SearchSkeleton(
    modifier: Modifier = Modifier,
    aspectRatio: Float = 0.67f,
) {
    val tiny = RoundedCornerShape(AniRadius.tiny)
    val pill = RoundedCornerShape(50)
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Results heading row: title on the left, count chip trailing.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBone(modifier = Modifier.width(92.dp).height(20.dp), shape = RoundedCornerShape(8.dp))
                Spacer(Modifier.weight(1f))
                SkeletonBone(modifier = Modifier.width(78.dp).height(24.dp), shape = pill)
            }
            // Sort summary line plus provider note.
            SkeletonBone(modifier = Modifier.width(148.dp).height(10.dp), shape = tiny)
            SkeletonBone(modifier = Modifier.width(112.dp).height(10.dp), shape = tiny)
            Spacer(Modifier.height(4.dp))
            // Two-column poster grid with the same card hierarchy as loaded results.
            repeat(3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    repeat(2) {
                        PosterCardSkeleton(
                            modifier = Modifier.weight(1f),
                            aspectRatio = aspectRatio,
                        )
                    }
                }
                if (it < 2) Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/**
 * Mirrors the Gilded Night Calendar loading state: mode selector track, season and title filter
 * chips, the active month grid or week strip, selected-day heading, next-airing card and keyed
 * schedule rows. The caller supplies its own horizontal padding (Calendar renders this inside a
 * padded list), and every placeholder uses the theme's tonal skeleton material rather than glass.
 */
@Composable
fun CalendarSkeleton(
    modifier: Modifier = Modifier,
    monthView: Boolean = false,
) {
    val tiny = RoundedCornerShape(AniRadius.tiny)
    val pill = RoundedCornerShape(50)
    val cardShape = MaterialTheme.shapes.large
    val cardTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    val rowShape = MaterialTheme.shapes.medium
    val rowTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val dayShape = RoundedCornerShape(AniRadius.control)
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Month / Week / Upcoming selector track.
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(56.dp), shape = pill)
            // Season and title filter chips.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBone(modifier = Modifier.width(132.dp).height(48.dp), shape = pill)
                SkeletonBone(modifier = Modifier.width(112.dp).height(48.dp), shape = pill)
            }
            Spacer(Modifier.height(2.dp))
            // Date navigation card: month grid or seven-day week strip.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardTint)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBone(modifier = Modifier.size(40.dp), shape = pill)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(128.dp).height(20.dp), shape = RoundedCornerShape(8.dp))
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.size(40.dp), shape = pill)
                }
                if (monthView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(7) {
                            SkeletonBone(modifier = Modifier.weight(1f).height(10.dp), shape = tiny)
                        }
                    }
                    repeat(5) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            repeat(7) {
                                SkeletonBone(modifier = Modifier.weight(1f).height(44.dp), shape = dayShape)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(7) {
                            SkeletonBone(modifier = Modifier.weight(1f).height(72.dp), shape = dayShape)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBone(modifier = Modifier.width(104.dp).height(10.dp), shape = tiny)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(64.dp).height(32.dp), shape = pill)
                }
            }
            // Selected-day heading.
            Spacer(Modifier.height(2.dp))
            SkeletonBone(modifier = Modifier.width(196.dp).height(20.dp), shape = RoundedCornerShape(8.dp))
            // Raised next-airing card.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardTint)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBone(modifier = Modifier.width(68.dp).height(12.dp), shape = tiny)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(86.dp).height(26.dp), shape = pill)
                    SkeletonBone(modifier = Modifier.size(40.dp), shape = pill)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier.width(78.dp).height(108.dp),
                        shape = RoundedCornerShape(AniRadius.compact),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SkeletonBone(modifier = Modifier.width(96.dp).height(10.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.82f).height(18.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.56f).height(11.dp), shape = tiny)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBone(modifier = Modifier.weight(1f).height(6.dp), shape = pill)
                    SkeletonBone(modifier = Modifier.width(56.dp).height(10.dp), shape = tiny)
                }
            }
            // Timeline / upcoming rows: poster, time and title block, hide control.
            repeat(3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(rowTint)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier.width(52.dp).height(72.dp),
                        shape = RoundedCornerShape(AniRadius.compact),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBone(modifier = Modifier.width(88.dp).height(10.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.86f).height(15.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.54f).height(11.dp), shape = tiny)
                    }
                    SkeletonBone(modifier = Modifier.size(40.dp), shape = pill)
                }
            }
        }
    }
}

/**
 * Mirrors the Gilded Night Discover feed while it loads: compact header, featured spotlight,
 * weekly pulse, airing strip, Up next, recommendation entry and a poster rail. Every placeholder
 * uses the current theme's tonal skeleton material, so the loading state matches the hierarchy
 * of the loaded feed without glass cards.
 */
@Composable
fun DiscoverSkeleton(modifier: Modifier = Modifier) {
    val cardTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
    val cardShape = MaterialTheme.shapes.medium
    val tiny = RoundedCornerShape(AniRadius.tiny)
    val pill = RoundedCornerShape(50)
    SkeletonShimmer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Compact header: wordmark, provider chip, refresh control, page title and subtitle.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBone(modifier = Modifier.width(116.dp).height(20.dp), shape = tiny)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(68.dp).height(28.dp), shape = pill)
                    Spacer(Modifier.width(6.dp))
                    SkeletonBone(modifier = Modifier.size(48.dp), shape = pill)
                }
                SkeletonBone(modifier = Modifier.width(142.dp).height(34.dp), shape = RoundedCornerShape(8.dp))
                SkeletonBone(modifier = Modifier.width(214.dp).height(12.dp), shape = tiny)
            }

            // Featured spotlight: wide artwork with title and action resting near the bottom.
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(cardTint),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBone(modifier = Modifier.width(72.dp).height(20.dp), shape = pill)
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.72f).height(26.dp), shape = tiny)
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.46f).height(11.dp), shape = tiny)
                    SkeletonBone(modifier = Modifier.width(94.dp).height(14.dp), shape = tiny)
                }
            }

            // Weekly pulse: heading, episode count, streak chip, seven day bars and footer action.
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardTint)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SkeletonBone(modifier = Modifier.width(76.dp).height(15.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.width(132.dp).height(28.dp), shape = RoundedCornerShape(8.dp))
                    }
                    SkeletonBone(modifier = Modifier.width(90.dp).height(26.dp), shape = pill)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    listOf(14.dp, 26.dp, 10.dp, 32.dp, 18.dp, 8.dp, 22.dp).forEach { barHeight ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(36.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                SkeletonBone(
                                    modifier = Modifier.fillMaxWidth(0.58f).height(barHeight),
                                    shape = pill,
                                )
                            }
                            SkeletonBone(modifier = Modifier.width(12.dp).height(8.dp), shape = tiny)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBone(modifier = Modifier.width(112.dp).height(10.dp), shape = tiny)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(82.dp).height(34.dp), shape = pill)
                }
            }

            // Airing strip: heading, summary and three stacked airing rows.
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardTint)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(modifier = Modifier.width(124.dp).height(17.dp), shape = tiny)
                SkeletonBone(modifier = Modifier.width(98.dp).height(10.dp), shape = tiny)
                Spacer(Modifier.height(2.dp))
                repeat(3) { index ->
                    if (index > 0) {
                        SkeletonBone(
                            modifier = Modifier.fillMaxWidth().height(1.dp),
                            shape = RoundedCornerShape(0.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SkeletonBone(modifier = Modifier.size(32.dp), shape = pill)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SkeletonBone(
                                modifier = Modifier.fillMaxWidth(if (index == 1) 0.62f else 0.78f).height(13.dp),
                                shape = tiny,
                            )
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.42f).height(9.dp), shape = tiny)
                        }
                        SkeletonBone(modifier = Modifier.width(28.dp).height(10.dp), shape = tiny)
                    }
                }
            }

            // Up next: status row, poster plus progress, and the full-width log action.
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardTint)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBone(modifier = Modifier.width(86.dp).height(20.dp), shape = tiny)
                    Spacer(Modifier.weight(1f))
                    SkeletonBone(modifier = Modifier.width(62.dp).height(24.dp), shape = pill)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SkeletonBone(
                        modifier = Modifier.width(64.dp).height(92.dp),
                        shape = RoundedCornerShape(AniRadius.compact),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.88f).height(15.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.54f).height(15.dp), shape = tiny)
                        Spacer(Modifier.height(2.dp))
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.42f).height(10.dp), shape = tiny)
                        SkeletonBone(modifier = Modifier.fillMaxWidth().height(6.dp), shape = pill)
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.36f).height(9.dp), shape = tiny)
                    }
                }
                SkeletonBone(modifier = Modifier.fillMaxWidth().height(48.dp), shape = pill)
            }

            // Recommendation entry: emblem circle, two lines of copy and trailing arrow tile.
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(cardTint)
                    .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBone(modifier = Modifier.size(44.dp), shape = pill)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.58f).height(14.dp), shape = tiny)
                    SkeletonBone(modifier = Modifier.fillMaxWidth(0.9f).height(10.dp), shape = tiny)
                }
                SkeletonBone(modifier = Modifier.size(36.dp), shape = pill)
            }

            // First home-section rail: heading, subtitle and a horizontal poster row.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SkeletonBone(modifier = Modifier.width(128.dp).height(20.dp), shape = RoundedCornerShape(8.dp))
                    SkeletonBone(modifier = Modifier.width(204.dp).height(11.dp), shape = tiny)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    repeat(2) {
                        PosterCardSkeleton(
                            modifier = Modifier.weight(1f),
                            aspectRatio = 0.67f,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GridSkeleton(
    columns: GridCells,
    modifier: Modifier = Modifier,
    itemCount: Int = 9,
    aspectRatio: Float = 0.67f,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp),
) {
    SkeletonShimmer {
        LazyVerticalGrid(
            columns = columns,
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            userScrollEnabled = false,
        ) {
            items(itemCount) {
                PosterCardSkeleton(aspectRatio = aspectRatio)
            }
        }
    }
}

@Composable
fun ListRowsSkeleton(
    rows: Int = 5,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 104.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            repeat(rows) {
                Row(
                    modifier = Modifier.padding(contentPadding),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SkeletonTile(
                        modifier = Modifier
                            .width(rowHeight * 0.72f)
                            .height(rowHeight),
                        shape = MaterialTheme.shapes.small,
                        markSize = 18.dp,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.72f).height(18.dp), shape = RoundedCornerShape(AniRadius.tiny))
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.4f).height(11.dp), shape = RoundedCornerShape(AniRadius.tiny))
                        SkeletonBone(modifier = Modifier.fillMaxWidth().height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
                        SkeletonBone(modifier = Modifier.fillMaxWidth(0.82f).height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(modifier = modifier.fillMaxWidth()) {
            // Artwork hero: full-bleed tonal block with eyebrow, title block and score card.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                SkeletonBone(
                    modifier = Modifier.matchParentSize(),
                    shape = RoundedCornerShape(0.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 20.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier.width(112.dp).height(10.dp),
                        shape = RoundedCornerShape(50),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBone(
                                modifier = Modifier.fillMaxWidth(0.94f).height(30.dp),
                                shape = RoundedCornerShape(AniRadius.compact),
                            )
                            SkeletonBone(
                                modifier = Modifier.fillMaxWidth(0.66f).height(30.dp),
                                shape = RoundedCornerShape(AniRadius.compact),
                            )
                            SkeletonBone(
                                modifier = Modifier.fillMaxWidth(0.52f).height(12.dp),
                                shape = RoundedCornerShape(AniRadius.tiny),
                            )
                        }
                        SkeletonBone(
                            modifier = Modifier.width(116.dp).height(94.dp),
                            shape = MaterialTheme.shapes.medium,
                        )
                    }
                }
            }
            // Metadata chips row.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(74.dp, 58.dp, 68.dp).forEach { w ->
                    SkeletonBone(
                        modifier = Modifier.width(w).height(30.dp),
                        shape = RoundedCornerShape(AniRadius.compact),
                    )
                }
            }
            // Ranking chips row.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(98.dp, 86.dp).forEach { w ->
                    SkeletonBone(
                        modifier = Modifier.width(w).height(32.dp),
                        shape = RoundedCornerShape(50),
                    )
                }
            }
            // Add-to-library or control deck card.
            SkeletonBone(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
                    .height(132.dp),
                shape = MaterialTheme.shapes.large,
            )
            // Synopsis and tags cards.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.fillMaxWidth().height(136.dp),
                    shape = MaterialTheme.shapes.large,
                )
                SkeletonBone(
                    modifier = Modifier.fillMaxWidth().height(108.dp),
                    shape = MaterialTheme.shapes.large,
                )
            }
            // Trailer section heading and 16:9 frame.
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.width(58.dp).height(10.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.width(170.dp).height(24.dp),
                    shape = RoundedCornerShape(AniRadius.compact),
                )
            }
            Spacer(Modifier.height(12.dp))
            SkeletonBone(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .aspectRatio(16f / 9f),
                shape = MaterialTheme.shapes.large,
            )
            // Related rail.
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.width(58.dp).height(10.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.width(190.dp).height(24.dp),
                    shape = RoundedCornerShape(AniRadius.compact),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(3) {
                    Column(
                        modifier = Modifier.width(128.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkeletonBone(
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.70f),
                            shape = MaterialTheme.shapes.medium,
                        )
                        SkeletonBone(
                            modifier = Modifier.fillMaxWidth(0.86f).height(12.dp),
                            shape = RoundedCornerShape(50),
                        )
                        SkeletonBone(
                            modifier = Modifier.fillMaxWidth(0.55f).height(10.dp),
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }
            // Credits preview rows.
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.width(58.dp).height(10.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.width(150.dp).height(24.dp),
                    shape = RoundedCornerShape(AniRadius.compact),
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(2) {
                    SkeletonBone(
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        shape = MaterialTheme.shapes.large,
                    )
                }
            }
            // Facts card.
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.width(72.dp).height(10.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.width(120.dp).height(24.dp),
                    shape = RoundedCornerShape(AniRadius.compact),
                )
            }
            Spacer(Modifier.height(12.dp))
            SkeletonBone(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(188.dp),
                shape = MaterialTheme.shapes.large,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ActivitySkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBone(modifier = Modifier.width(96.dp).height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
                SkeletonBone(modifier = Modifier.width(210.dp).height(36.dp), shape = RoundedCornerShape(10.dp))
                SkeletonBone(modifier = Modifier.fillMaxWidth(0.86f).height(12.dp), shape = RoundedCornerShape(AniRadius.tiny))
            }
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(118.dp), shape = MaterialTheme.shapes.large)
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(2) {
                        SkeletonBone(
                            modifier = Modifier.weight(1f).height(78.dp),
                            shape = MaterialTheme.shapes.medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBone(modifier = Modifier.width(96.dp).height(10.dp), shape = RoundedCornerShape(AniRadius.tiny))
                SkeletonBone(modifier = Modifier.width(190.dp).height(24.dp), shape = RoundedCornerShape(8.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SkeletonTile(
                            modifier = Modifier
                                .width(58.dp)
                                .height(82.dp),
                            shape = MaterialTheme.shapes.small,
                            markSize = 16.dp,
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            SkeletonBone(modifier = Modifier.width(78.dp).height(22.dp), shape = RoundedCornerShape(50))
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.7f).height(16.dp), shape = RoundedCornerShape(AniRadius.tiny))
                            SkeletonBone(modifier = Modifier.fillMaxWidth(0.45f).height(11.dp), shape = RoundedCornerShape(AniRadius.tiny))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSkeleton(
    modifier: Modifier = Modifier,
    applyHorizontalPadding: Boolean = true,
) {
    val horizontalModifier = if (applyHorizontalPadding) {
        Modifier.padding(horizontal = 20.dp)
    } else {
        Modifier
    }
    SkeletonShimmer {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(horizontalModifier),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Identity card: avatar, display name, connected badge and joined date.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier.size(64.dp),
                    shape = RoundedCornerShape(50),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier.width(150.dp).height(20.dp),
                        shape = RoundedCornerShape(AniRadius.tiny),
                    )
                    SkeletonBone(
                        modifier = Modifier.width(92.dp).height(18.dp),
                        shape = RoundedCornerShape(50),
                    )
                    SkeletonBone(
                        modifier = Modifier.width(112.dp).height(10.dp),
                        shape = RoundedCornerShape(AniRadius.tiny),
                    )
                }
            }

            // Tracking overview heading and the single de-duplicated metrics card.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBone(
                    modifier = Modifier.width(148.dp).height(18.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.fillMaxWidth().height(196.dp),
                    shape = MaterialTheme.shapes.large,
                )
            }

            // Status distribution card.
            SkeletonBone(
                modifier = Modifier.fillMaxWidth().height(84.dp),
                shape = MaterialTheme.shapes.large,
            )

            // Favourites heading and poster rail.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBone(
                    modifier = Modifier.width(120.dp).height(18.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) {
                        SkeletonBone(
                            modifier = Modifier.width(108.dp).height(162.dp),
                            shape = MaterialTheme.shapes.medium,
                        )
                    }
                }
            }

            // Connected accounts heading and the three provider rows.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBone(
                    modifier = Modifier.width(130.dp).height(18.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                repeat(3) {
                    SkeletonBone(
                        modifier = Modifier.fillMaxWidth().height(68.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }

            // Sync-all row with the activity action.
            SkeletonBone(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
            )

            // Settings shortcuts grouped in one card.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBone(
                    modifier = Modifier.width(112.dp).height(18.dp),
                    shape = RoundedCornerShape(AniRadius.tiny),
                )
                SkeletonBone(
                    modifier = Modifier.fillMaxWidth().height(256.dp),
                    shape = MaterialTheme.shapes.large,
                )
            }
        }
    }
}
/**
 * Staff & Credits loading skeleton. Mirrors the real segmented track, two-card featured row,
 * section label and stacked crew/cast rows using only shared tonal bones (no fake content).
 */
@Composable
fun CreditsSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Segmented tab track.
            SkeletonBone(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(50),
            )
            // Two featured cards.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    SkeletonBone(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
            // Section label.
            SkeletonBone(
                modifier = Modifier
                    .width(104.dp)
                    .height(14.dp),
                shape = RoundedCornerShape(AniRadius.tiny),
            )
            // Structured crew rows.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(LocalAniSurfaces.current.contentSurface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SkeletonBone(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(AniRadius.control),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(13.dp),
                                shape = RoundedCornerShape(AniRadius.tiny),
                            )
                            SkeletonBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.36f)
                                    .height(10.dp),
                                shape = RoundedCornerShape(AniRadius.tiny),
                            )
                        }
                    }
                }
            }
        }
    }
}
