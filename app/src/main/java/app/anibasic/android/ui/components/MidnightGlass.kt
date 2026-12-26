package app.anibasic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale
import app.anibasic.android.ui.theme.rememberReducedMotion

/**
 * Smoked Liquid Glass × Warm Gold design system.
 *
 * One shared vocabulary for every screen: a smoked navy canvas, layered frosted-glass surfaces
 * with a rim highlight and sheen, low-opacity cool outlines and a restrained warm gold accent.
 * Screens compose these components instead of re-styling cards, chips, rows and navigation
 * locally. Reduced-effects preferences fall back to opaque tonal fills through [aniSurface].
 */

/** Full-screen canvas. Delegates to the shared cinematic backdrop so every screen matches. */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    glowColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    AniBackground(
        modifier = modifier,
        artworkUrl = artworkUrl,
        glowColor = glowColor,
        content = content,
    )
}

/** The four glass materials used across the app. */
enum class GlassVariant {
    /** Normal cards and grouped information. */
    STANDARD,

    /** Important cards and floating controls. */
    ELEVATED,

    /** Translucent bottom navigation and other chrome. */
    NAVIGATION,

    /** Buttons, selected filters and active controls. */
    INTERACTIVE,
}

/**
 * Frosted smoked-glass pane with a fine warm-gold rim and a soft ambient shadow.
 *
 * Standard and elevated panes keep a readable tonal fill; navigation panes use the slightly
 * brighter dock wash; interactive panes add a restrained gold edge. Reduced-effects preferences
 * (Simplified glass / Minimal style) fall back to an opaque tonal fill automatically through
 * [aniSurface].
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.STANDARD,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val base = modifier.aniSurface(
        shape = shape,
        elevated = variant == GlassVariant.ELEVATED || variant == GlassVariant.INTERACTIVE,
        floating = variant == GlassVariant.NAVIGATION,
    )
    val tinted = if (variant == GlassVariant.INTERACTIVE) {
        base.border(1.dp, primary.copy(alpha = 0.34f), shape)
    } else {
        base
    }
    Box(
        modifier = tinted.padding(contentPadding),
        content = content,
    )
}

/** Primary or tonal action with a 48dp+ touch target. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    primary: Boolean = true,
) {
    if (primary) {
        AniPrimaryButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            icon = icon,
            enabled = enabled,
        )
    } else {
        AniTonalButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            icon = icon,
            enabled = enabled,
        )
    }
}

/** Circular glass icon action. The click target is always at least 48dp. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    AniIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        tint = if (selected) MaterialTheme.colorScheme.primary else tint,
        filled = false,
    )
}

/**
 * Filter chip. Chips are rectangular (12dp corners); selected chips use a solid warm-gold fill
 * with deep ink while unselected chips stay as smoked glass, so selection is shape and fill, not
 * colour alone.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val shape = AniShapes.pill
    val base = modifier
        .defaultMinHeight()
        .pressScale(interactionSource, 0.96f)
        .clip(shape)
    val styled = if (selected) {
        base
            .background(primary, shape)
            .border(1.dp, primary.copy(alpha = 0.9f), shape)
    } else {
        base.aniSurface(shape = shape, floating = true, shadow = false)
    }
    val content by animateColorAsState(
        targetValue = if (selected) onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "chipContent",
    )
    Row(
        modifier = styled
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Modifier.defaultMinHeight(): Modifier = this.heightIn(min = 48.dp)

/** One destination in the floating glass navigation bar. */
data class GlassNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Floating smoked-glass navigation bar: a soft gold capsule glides behind the active destination
 * with a gentle spring, the active icon and label switch to deep ink, and every target is 48dp.
 */
@Composable
fun GlassNavigationBar(
    destinations: List<GlassNavDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    compact: Boolean = false,
    shape: Shape = AniShapes.nav,
) {
    val appearance = LocalAppearanceSettings.current
    val reducedMotion = rememberReducedMotion()
    val gradients = LocalAniGradients.current
    val motionMillis = AppMotion.duration(220, appearance)
    val selectedColors = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(MaterialTheme.colorScheme.primary)
    val selectedInk = MaterialTheme.colorScheme.onPrimary
    val idleColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = shape, floating = true, border = true)
            .padding(horizontal = if (compact) 8.dp else 6.dp, vertical = if (compact) 6.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        destinations.forEach { dest ->
            val selected = currentRoute == dest.route
            val contentColor by animateColorAsState(
                targetValue = if (selected) selectedInk else idleColor,
                animationSpec = tween(motionMillis.coerceAtLeast(0)),
                label = "navTint",
            )
            val activeFraction by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                },
                label = "navActive",
            )
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .pressScale(interactionSource, 0.95f)
                    .clip(AniShapes.pill)
                    .drawBehind {
                        if (activeFraction > 0.001f) {
                            // Soft gold capsule fill: the active state is carried by fill + shape,
                            // not by colour of the icon alone.
                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = selectedColors.map { it.copy(alpha = it.alpha * activeFraction) },
                                ),
                                cornerRadius = radius,
                            )
                            // Hairline top rim highlight so the capsule reads as polished glass.
                            val inset = 0.5.dp.toPx()
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.38f * activeFraction),
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(0f),
                                    (size.height - inset * 2f).coerceAtLeast(0f),
                                ),
                                cornerRadius = CornerRadius(
                                    (size.height - inset * 2f).coerceAtLeast(0f) / 2f,
                                    (size.height - inset * 2f).coerceAtLeast(0f) / 2f,
                                ),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = selected
                        contentDescription = dest.label
                    }
                    .clickable(interactionSource = interactionSource, indication = null) {
                        onNavigate(dest.route)
                    }
                    .padding(horizontal = 3.dp, vertical = if (compact) 8.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 21.dp else 22.dp),
                )
                if (showLabels && !compact) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 0.1.sp,
                        ),
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Screen title block with an optional back affordance and trailing actions. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    statusBarsPadding: Boolean = true,
    applyHorizontalPadding: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    AniScreenHeader(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        onBack = onBack,
        statusBarsPadding = statusBarsPadding,
        applyHorizontalPadding = applyHorizontalPadding,
        trailing = trailing,
    )
}

/** 18sp semibold section title with an optional see-all action. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = LocalAppSpacing.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.width(10.dp))
                val interactionSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource, 0.95f)
                        .clip(AniShapes.pill)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onAction,
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Genuine catalogue poster tile with rating, favourite and tracking badges. */
@Composable
fun AnimePoster(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    badge: String? = null,
    isFavourite: Boolean = false,
    showTitle: Boolean = true,
    rank: Int? = null,
    trackingStatus: TrackingStatus? = null,
) {
    AniPoster(
        anime = anime,
        onClick = onClick,
        modifier = modifier,
        width = width,
        badge = badge,
        isFavourite = isFavourite,
        showTitle = showTitle,
        rank = rank,
        trackingStatus = trackingStatus,
    )
}

/**
 * Dense library/search row: poster, title, format and episode count, rating, status, progress bar
 * and a 48dp episode-log action.
 */
@Composable
fun AnimeListItem(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: TrackingStatus? = null,
    currentEpisode: Int = 0,
    totalEpisodes: Int? = null,
    progressFraction: Float? = null,
    personalRating: Double? = null,
    isFavourite: Boolean = false,
    onLogEpisode: (() -> Unit)? = null,
) {
    val total = totalEpisodes ?: anime.episodeCount
    val progress = progressFraction
        ?: if (total != null && total > 0) currentEpisode.toFloat() / total else 0f
    val interactionSource = remember { MutableInteractionSource() }
    val posterShape = RoundedCornerShape(AniRadius.control)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(108.dp)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = anime,
                contentDescription = anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 240 to 360,
            )
            if (isFavourite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(OverlayScrim.copy(alpha = 0.5f))
                        .padding(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val rating = personalRating ?: anime.averageRating
                if (rating != null) {
                    Spacer(Modifier.width(8.dp))
                    RatingBadge(rating = rating)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (status != null) StatusPill(status = status)
                Text(
                    text = anime.metaLine(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                EpisodeProgressBar(
                    progress = progress,
                    modifier = Modifier.weight(1f),
                    color = status?.let { adaptiveStatusColor(it) } ?: MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$currentEpisode / ${total?.toString() ?: "?"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onLogEpisode != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    LogEpisodeButton(onClick = onLogEpisode)
                }
            }
        }
    }
}

/** 48dp pill action that logs the next episode. */
@Composable
fun LogEpisodeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "+1",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val fill = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp, max = 48.dp)
            .pressScale(interactionSource, 0.94f)
            .clip(AniShapes.pill)
            .background(Brush.verticalGradient(fill), AniShapes.pill)
            .border(1.dp, primary.copy(alpha = 0.55f), AniShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Log next episode",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = onPrimary, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = onPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Gold progress bar used for episode and completion progress. */
@Composable
fun EpisodeProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    AniProgressBar(progress = progress, modifier = modifier, color = color)
}

/** Compact statistic card: value, label and an optional accent icon. */
@Composable
fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    AniStatTile(value = value, label = label, modifier = modifier, accent = accent, icon = icon)
}

/** Shared empty state with an optional action. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    EmptyStateView(
        title = title,
        message = message,
        modifier = modifier,
        actionLabel = actionLabel,
        onAction = onAction,
    )
}

/** Shared loading state: three quiet shimmer rows in the glass surface language. */
@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    label: String = "Loading",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SkeletonShimmer {
            repeat(3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aniSurface(shape = MaterialTheme.shapes.medium)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier
                            .width(74.dp)
                            .height(108.dp),
                        shape = RoundedCornerShape(AniRadius.control),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(15.dp),
                        )
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(12.dp),
                        )
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Shared error state with a retry action. */
@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ErrorStateView(message = message, onRetry = onRetry, modifier = modifier)
}

/** One option in a [GlassSegmentedControl]. */
data class GlassSegment(
    val label: String,
    val badge: String? = null,
    val enabled: Boolean = true,
)

/**
 * Rectangular segmented control used for top-level filters and tabs. The selected segment is a
 * warm-gold fill with deep ink; inactive segments stay transparent over the smoked glass track.
 * Set [scrollable] when there are more segments than fit on a narrow screen.
 */
@Composable
fun GlassSegmentedControl(
    segments: List<GlassSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val trackShape = AniShapes.pill
    val gradients = LocalAniGradients.current
    val selectedFill: Brush = Brush.verticalGradient(
        if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(MaterialTheme.colorScheme.primary)
    )
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    val rowModifier = if (scrollable) {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = trackShape, floating = true, shadow = false)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            segments.forEachIndexed { index, segment ->
                val selected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val contentColor by animateColorAsState(
                    targetValue = when {
                        !segment.enabled -> idle.copy(alpha = 0.45f)
                        selected -> onPrimary
                        else -> idle
                    },
                    animationSpec = tween(180),
                    label = "segmentTint",
                )
                val itemShape = AniShapes.pill
                val base = if (scrollable) Modifier else Modifier.weight(1f)
                val itemBackground = if (selected) {
                    Modifier.background(selectedFill, itemShape)
                } else {
                    Modifier
                }
                Row(
                    modifier = base
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource, 0.97f)
                        .clip(itemShape)
                        .then(itemBackground)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            this.selected = selected
                            if (!segment.enabled) disabled()
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = segment.enabled,
                        ) { onSelect(index) }
                        .padding(horizontal = if (scrollable) 14.dp else 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = segment.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!segment.badge.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = segment.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Warm/cool accent dots used on pill tag chips, matching the Smoked Gold mockup palette. */
fun tagDotColor(index: Int): Color {
    val palette = listOf(
        Color(0xFFF2CE7A),
        Color(0xFFF5A54C),
        Color(0xFF5AA9FF),
        Color(0xFFF26D9E),
        Color(0xFFB388FF),
        Color(0xFF3DDC97),
        Color(0xFFF26D6D),
    )
    if (palette.isEmpty()) return Color(0xFFF2CE7A)
    val wrapped = ((index % palette.size) + palette.size) % palette.size
    return palette[wrapped]
}

/** Pill tag chip with a small colour dot, used inside a nested [GlassTagGroup] container. */
@Composable
fun GlassTagChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    dotColor: Color? = null,
    showDot: Boolean = true,
) {
    val shape = AniShapes.pill
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val contentColor = if (selected) onPrimary else MaterialTheme.colorScheme.onSurface
    val base = modifier
        .pressScale(interactionSource, 0.96f)
        .clip(shape)
        .then(
            if (selected) {
                Modifier
                    .background(
                        Brush.verticalGradient(
                            if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
                        ),
                        shape,
                    )
                    .border(1.dp, primary.copy(alpha = 0.9f), shape)
            } else {
                Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f), shape)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            },
        )
    val interactive = if (onClick != null) {
        base
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.selected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
    } else {
        base
            .semantics(mergeDescendants = true) { this.selected = selected }
            .heightIn(min = 40.dp)
    }
    Row(
        modifier = interactive.padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background((if (selected) onPrimary else dotColor ?: primary).copy(alpha = if (selected) 0.9f else 1f)),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Nested darker panel that groups tag pills (genres, themes, demographics) inside one glass
 * container. Tags wrap in a flow row; the panel is hidden when there are no real tags.
 */
/** Number of tags visible before the Show more toggle when a group is collapsible. */
internal fun collapsedTagLimit(collapsedCount: Int): Int = collapsedCount.coerceAtLeast(1)

/** True when a tag group has more tags than its collapsed limit can show. */
internal fun canCollapseTags(tagCount: Int, collapsedCount: Int): Boolean =
    tagCount > collapsedTagLimit(collapsedCount)

/** Real tags to render for the current expanded/collapsed state, preserving provider order. */
internal fun visibleTagLabels(
    tags: List<String>,
    collapsedCount: Int,
    expanded: Boolean,
): List<String> {
    val limit = collapsedTagLimit(collapsedCount)
    return if (expanded || tags.size <= limit) tags else tags.take(limit)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassTagGroup(
    title: String,
    tags: List<String>,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    metaLabel: String? = null,
    selectedTags: Set<String> = emptySet(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    collapsible: Boolean = false,
    collapsedCount: Int = 5,
    showDots: Boolean = true,
) {
    val selectedLookup = remember(selectedTags) { selectedTags.map { it.lowercase() }.toSet() }
    if (tags.isEmpty()) return
    var expanded by remember(tags) { mutableStateOf(false) }
    val canCollapse = collapsible && canCollapseTags(tags.size, collapsedCount)
    val shownTags = if (canCollapse) {
        visibleTagLabels(tags, collapsedCount, expanded)
    } else {
        tags
    }
    val actionInteraction = remember { MutableInteractionSource() }
    val toggleInteraction = remember { MutableInteractionSource() }
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = MaterialTheme.shapes.medium,
        contentPadding = 16.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(actionInteraction, 0.95f)
                            .clip(AniShapes.pill)
                            .clickable(
                                interactionSource = actionInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onAction,
                            )
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else if (!metaLabel.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            val innerShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(innerShape)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.52f), innerShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), innerShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shownTags.forEachIndexed { index, tag ->
                        GlassTagChip(
                            label = tag,
                            selected = tag.lowercase() in selectedLookup,
                            onClick = onTagClick?.let { click -> { click(tag) } },
                            dotColor = if (showDots) tagDotColor(index) else null,
                            showDot = showDots,
                        )
                    }
                }
                if (canCollapse) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .pressScale(toggleInteraction, 0.96f)
                            .clip(AniShapes.pill)
                            .clickable(
                                interactionSource = toggleInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = if (expanded) "Show fewer tags" else "Show all tags",
                                onClick = { expanded = !expanded },
                            )
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (expanded) "Show less" else "Show more",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact numeric score block: the real value and its source label, nothing invented. Used on the
 * details hero and in compact summary rows.
 */
@Composable
fun ScoreBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = true,
) {
    val shape = RoundedCornerShape(AniRadius.control)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.86f), shape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 26.sp,
            ),
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Deterministic palette index for initials tiles derived from a title or name. */
fun initialsPaletteIndex(seed: String): Int = (seed.hashCode() and 0x7fffffff) % 4

/**
 * Two-letter monogram for a title or person name. Separators such as "·", "•", "/" and quotes
 * are stripped first so titles like "Dandadan · Season 2" never render a punctuation initial.
 */
internal fun initialsFor(name: String): String {
    val words = name
        .replace(Regex("[\\u00B7\\u2022|/\\\\]"), " ")
        .replace(Regex("[\"'\\u2018\\u2019\\u201C\\u201D`]"), "")
        .split(Regex("\\s+"))
        .map { it.trim { ch -> !ch.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    return if (words.size == 1) {
        words.first().take(2).uppercase()
    } else {
        (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/** Gradient initials tile used by library episode rows and calendar timeline cards. */
@Composable
fun AniInitialsTile(
    name: String,
    paletteIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val palettes = listOf(
        Color(0xFFF4D488) to Color(0xFFB08334),
        Color(0xFF6D9BFF) to Color(0xFF3152C4),
        Color(0xFFA57BEE) to Color(0xFF6740B8),
        Color(0xFF4CC7A2) to Color(0xFF1F8B6B),
    )
    val wrapped = ((paletteIndex % palettes.size) + palettes.size) % palettes.size
    val pair = palettes[wrapped]
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsFor(name),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
        )
    }
}

/** Segmented progress bar (small rounded ticks) matching the mockup feature/up-next cards. */
@Composable
fun SegmentProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segments: Int = 24,
    activeColor: Color = MaterialTheme.colorScheme.primary,
) {
    val count = segments.coerceIn(1, 40)
    val filled = (progress.coerceIn(0f, 1f) * count + 0.0001f).toInt().coerceIn(0, count)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (index < filled) activeColor
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f),
                    ),
            )
        }
    }
}

/** Compact circular gold +1 logger used on library and calendar episode rows. */
@Composable
fun GoldLogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "+1",
    contentDescription: String = "Log next episode",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val fill = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
    val shape = AniShapes.pill
    Box(
        modifier = modifier
            .size(48.dp)
            .pressScale(interactionSource, 0.92f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(Brush.verticalGradient(fill), shape)
                .border(1.dp, primary.copy(alpha = 0.55f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
                maxLines = 1,
            )
        }
    }
}
