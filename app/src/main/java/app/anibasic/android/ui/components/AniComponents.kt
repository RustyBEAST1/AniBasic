package app.anibasic.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import app.anibasic.android.R
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.GridColumns
import app.anibasic.android.domain.model.PosterDisplay
import app.anibasic.android.domain.model.TrackingStatus
import androidx.compose.ui.text.style.TextAlign
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.AppDimensions
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAniListPosterRepository
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusOnHold
import app.anibasic.android.ui.theme.StatusPlanning
import app.anibasic.android.ui.theme.StatusWatching
import app.anibasic.android.ui.theme.StatusWatchingLight
import app.anibasic.android.ui.theme.StatusPlanningLight
import app.anibasic.android.ui.theme.StatusCompletedLight
import app.anibasic.android.ui.theme.StatusOnHoldLight
import app.anibasic.android.ui.theme.StatusDroppedLight
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale
import java.util.Locale

fun gridCellsFor(appearance: AppearanceSettings, dims: AppDimensions): GridCells =
    when (appearance.gridColumns) {
        GridColumns.AUTO -> GridCells.Adaptive(dims.posterWidth)
        else -> GridCells.Fixed(appearance.gridColumns.count)
    }

fun Anime.metaLine(): String = buildList {
    if (format.label != "Unknown") add(format.label)
    releaseYear?.let { add(it.toString()) }
    episodeCount?.let { add("$it eps") }
}.joinToString("  ·  ")

fun formatRating(rating: Double): String = String.format(Locale.US, "%.1f", rating)

/**
 * Full-screen canvas shared by every screen: the base background plus the reusable blurred
 * cinematic backdrop ([CinematicBackdrop]) tinted by [glowColor] or the accent colour.
 *
 * When [artworkUrl] is null the backdrop inherits the most recently focused artwork from
 * [BackdropMemory], so the blurred colour field stays continuous while navigating instead of
 * flashing to a flat canvas. Foreground content drawn in [content] always stays crisp above the
 * blurred layer.
 */
@Composable
fun AniBackground(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    artworkUrl: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
    ) {
        CinematicBackdrop(
            modifier = Modifier.matchParentSize(),
            artworkUrl = artworkUrl,
            glowColor = glowColor,
        )
        content()
    }
}

@Composable
fun AniDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

// ---------------------------------------------------------------------------
// Artwork
// ---------------------------------------------------------------------------

/** Current AniList-only poster URL for [anime] plus whether the lookup is still in flight. */
data class AniListPosterState(
    val url: String?,
    val isLoading: Boolean,
)

/**
 * Resolves the poster for [anime] from AniList only. AniList-sourced titles reuse their own
 * cover immediately; MAL/Kitsu titles are matched to an AniList cover by the shared
 * [app.anibasic.android.data.repository.AniListPosterRepository].
 */
@Composable
fun rememberAniListPoster(anime: Anime?): AniListPosterState {
    val repository = LocalAniListPosterRepository.current
    val initialUrl = remember(anime?.coverImage, anime?.posterImage) {
        anime?.let { record ->
            listOfNotNull(record.coverImage, record.posterImage).firstOrNull(ArtworkPolicy::isValidImageUrl)
        }
    }
    val lookupKey = remember(anime?.id, anime?.anilistId, anime?.malId, anime?.kitsuId, anime?.title, initialUrl) {
        listOf(anime?.id, anime?.anilistId, anime?.malId, anime?.kitsuId, anime?.title, initialUrl)
    }
    val state by produceState(
        initialValue = AniListPosterState(
            url = initialUrl,
            isLoading = anime != null && initialUrl == null,
        ),
        key1 = lookupKey,
    ) {
        if (anime == null) {
            value = AniListPosterState(url = null, isLoading = false)
            return@produceState
        }
        if (initialUrl != null) {
            value = AniListPosterState(url = initialUrl, isLoading = false)
            return@produceState
        }
        value = AniListPosterState(url = null, isLoading = true)
        val resolved = repository?.resolvePoster(anime)
        value = AniListPosterState(url = resolved, isLoading = false)
    }
    return state
}

/** Convenience wrapper for backdrops and other places that only need the resolved URL. */
@Composable
fun rememberAniListPosterUrl(anime: Anime?): String? = rememberAniListPoster(anime).url

/**
 * Centralized poster component. Artwork comes from AniList only; while a non-AniList title is
 * being matched it shows the skeleton placeholder, and when AniList has no cover it falls back to
 * the typographic tile or the local placeholder.
 */
@Composable
fun AniListPosterImage(
    anime: Anime,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    sizePx: Pair<Int, Int> = 480 to 720,
    contentDescription: String? = anime.preferredTitle,
    onResolvedUrl: ((String?) -> Unit)? = null,
) {
    val appearance = LocalAppearanceSettings.current
    val poster = rememberAniListPoster(anime)
    val activeUrl = poster.url
    LaunchedEffect(activeUrl, poster.isLoading) {
        if (!poster.isLoading) onResolvedUrl?.invoke(activeUrl)
    }

    if (poster.isLoading) {
        SkeletonTile(modifier = modifier)
        return
    }

    val context = LocalContext.current
    val imageRequest = remember(activeUrl, sizePx.first, sizePx.second) {
        ImageRequest.Builder(context)
            .data(activeUrl)
            .crossfade(true)
            .size(sizePx.first, sizePx.second)
            .build()
    }
    var isImageLoading by remember(activeUrl) { mutableStateOf(!activeUrl.isNullOrBlank()) }
    var loadFailed by remember(activeUrl) { mutableStateOf(false) }

    Box(modifier = modifier) {
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            error = painterResource(R.drawable.artwork_fallback),
            fallback = painterResource(R.drawable.artwork_fallback),
            onLoading = { isImageLoading = true },
            onSuccess = {
                isImageLoading = false
                loadFailed = false
            },
            onError = {
                isImageLoading = false
                loadFailed = true
            },
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        if (!activeUrl.isNullOrBlank() && isImageLoading) {
            SkeletonTile(
                modifier = Modifier.matchParentSize(),
                shape = RoundedCornerShape(0.dp),
            )
        }
        // Default "Text" poster display: a calm typographic tile instead of the illustrated
        // fallback whenever no artwork is available or loading failed. Loaded posters are untouched.
        if (appearance.posterDisplay == PosterDisplay.TEXT && (activeUrl == null || loadFailed)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Plain URL-backed artwork for images that are not tied to an [Anime] record: timeline rows,
 * avatars, related-anime cards, trailer thumbnails and cast portraits. Shows the cat-on-skeleton
 * placeholder while the bytes are in flight and the standard fallback when loading fails. Pass
 * [sizePx] so Coil downsamples to the display size instead of decoding full-resolution art.
 */
@Composable
fun RemoteArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    sizePx: Pair<Int, Int>? = null,
    markSize: Dp = 24.dp,
) {
    val context = LocalContext.current
    val request = remember(url, sizePx) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(true)
            .apply { if (sizePx != null) size(sizePx.first, sizePx.second) }
            .build()
    }
    var isLoading by remember(url) { mutableStateOf(!url.isNullOrBlank()) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            error = painterResource(R.drawable.artwork_fallback),
            fallback = painterResource(R.drawable.artwork_fallback),
            onLoading = { isLoading = true },
            onSuccess = { isLoading = false },
            onError = { isLoading = false },
            contentScale = contentScale,
            modifier = Modifier.matchParentSize(),
        )
        if (!url.isNullOrBlank() && isLoading) {
            SkeletonTile(
                modifier = Modifier.matchParentSize(),
                shape = RoundedCornerShape(0.dp),
                markSize = markSize,
            )
        }
    }
}

/**
 * Editorial poster card: rounded artwork, quiet hairline, rating in the corner, and a
 * Barlow title block beneath. Used in rails and grids across Discover, Search and Library.
 */
@Composable
fun AniPoster(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    aspectRatio: Float = LocalAppDimensions.current.posterAspectRatio,
    badge: String? = null,
    isFavourite: Boolean = false,
    showTitle: Boolean = true,
    rank: Int? = null,
    trackingStatus: TrackingStatus? = null,
) {
    val artShape = MaterialTheme.shapes.medium
    val surfaces = LocalAniSurfaces.current
    val gradients = LocalAniGradients.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .pressScale(interactionSource)
            .clip(artShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(artShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = anime,
                contentDescription = anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft top and bottom shades keep badges and rank numerals legible on bright posters.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(OverlayScrim.copy(alpha = 0.34f), Color.Transparent),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, OverlayScrim.copy(alpha = 0.74f)),
                        ),
                    ),
            )
            if (rank != null) {
                Text(
                    text = rank.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = AniDisplay,
                        fontSize = 34.sp,
                        lineHeight = 34.sp,
                    ),
                    color = OverlayOnArt,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 4.dp),
                )
            }
            anime.averageRating?.let { rating ->
                RatingBadge(
                    rating = rating,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
            }
            if (isFavourite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(OverlayScrim.copy(alpha = 0.5f))
                        .padding(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            if (trackingStatus != null) {
                StatusBadge(
                    status = trackingStatus,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp, top = if (isFavourite) 42.dp else 8.dp),
                )
            }
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(OverlayScrim.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = OverlayOnArtStrong,
                        maxLines = 1,
                    )
                }
            }
            // Hairline edge on top of the artwork so poster tiles read as a consistent surface;
            // in Liquid Glass the edge picks up the same specular rim as every other pane.
            val posterRim = gradients.glassRim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (surfaces.useGlass && surfaces.glassBorderHighlight && posterRim.isNotEmpty()) {
                            Modifier.border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = posterRim,
                                    start = Offset.Zero,
                                    end = Offset.Infinite,
                                ),
                                shape = artShape,
                            )
                        } else {
                            Modifier.border(1.dp, surfaces.cardBorder, artShape)
                        },
                    ),
            )
        }
        if (showTitle) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = anime.metaLine()
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun RatingBadge(
    rating: Double,
    modifier: Modifier = Modifier,
) {
    val shape = AniShapes.pill
    Row(
        modifier = modifier
            .clip(shape)
            .background(OverlayScrim.copy(alpha = 0.74f))
            .border(1.dp, OverlayOnArt.copy(alpha = 0.24f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = "Rating",
            tint = RatingGold,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = formatRating(rating),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = OverlayOnArt,
        )
    }
}

// ---------------------------------------------------------------------------
// Section headers, chips, buttons
// ---------------------------------------------------------------------------

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = LocalAppSpacing.current
    val horizontal = spacing.screenHorizontal
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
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
                // Plain gold action link with a chevron, matching "View Staff & Cast >" in the mockup.
                // The 48dp hit area keeps the compact action thumb-sized.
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
                        .padding(start = 4.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun AniPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val base = modifier
        .defaultMinSize(minHeight = 48.dp)
        .pressScale(interactionSource, 0.96f)
    // Smoked Gold: pills are fully rounded; the selected state is a solid warm-gold fill with
    // near-black ink so selection reads through shape and fill, not colour alone.
    val styled = if (selected) {
        base
            .clip(shape)
            .background(accent, shape)
            .border(1.dp, accent.copy(alpha = 0.9f), shape)
    } else {
        base.aniSurface(shape = shape, floating = true, shadow = false)
    }
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = styled
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Imperative action pill: Role.Button semantics with no selected state. Use this (not [AniPill])
 * for actions such as Connect, Disconnect, Clear, Retry, Load more and Add to collection.
 * [AniPill] stays the single-choice/filter control with Role.Tab and selected semantics.
 */
@Composable
fun AniActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val scheme = MaterialTheme.colorScheme
    val contentColor = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.6f)
        primary -> scheme.onPrimary
        else -> scheme.onSurface
    }
    val styled = modifier
        .defaultMinSize(minHeight = 48.dp)
        .pressScale(interactionSource, 0.96f)
        .then(
            if (primary) {
                Modifier
                    .clip(shape)
                    .background(
                        if (enabled) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.7f),
                        shape,
                    )
                    .border(
                        width = 1.dp,
                        color = if (enabled) scheme.primary.copy(alpha = 0.9f) else scheme.outlineVariant,
                        shape = shape,
                    )
            } else {
                Modifier.aniContentSurface(shape = shape, raised = false)
            },
        )
    Row(
        modifier = styled
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = AniSpacingScale.space4, vertical = AniSpacingScale.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space1, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = label,
            style = AniType.button,
            color = contentColor,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AniPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val surfaces = LocalAniSurfaces.current
    val scheme = MaterialTheme.colorScheme
    val shape = AniShapes.pill
    val usesCta = surfaces.useGlass && gradients.glassCta.isNotEmpty()
    val contentColor = if (enabled) {
        if (usesCta) gradients.glassCtaContent else scheme.onPrimary
    } else {
        scheme.onSurfaceVariant.copy(alpha = 0.72f)
    }
    val rim = gradients.glassRim
    val container = if (enabled) {
        val ctaColors = if (usesCta) gradients.glassCta else gradients.primary
        val filled = Modifier.background(
            Brush.linearGradient(
                colors = ctaColors,
                start = Offset.Zero,
                end = Offset.Infinite,
            ),
            shape,
        )
        if (surfaces.useGlass && surfaces.glassBorderHighlight && rim.isNotEmpty()) {
            filled.border(1.dp, Brush.linearGradient(rim, Offset.Zero, Offset.Infinite), shape)
        } else {
            filled.border(1.dp, OverlayOnArtStrong.copy(alpha = 0.16f), shape)
        }
    } else {
        Modifier
            .background(scheme.surfaceVariant.copy(alpha = 0.7f), shape)
            .border(1.dp, scheme.outlineVariant, shape)
    }
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .pressScale(interactionSource, 0.97f)
            .clip(shape)
            .then(container)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AniTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val surfaces = LocalAniSurfaces.current
    val scheme = MaterialTheme.colorScheme
    val shape = AniShapes.pill
    val contentColor = if (enabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.6f)
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .pressScale(interactionSource, 0.97f)
            .aniSurface(shape = shape, floating = true, shadow = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AniIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    size: Dp = 44.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val surfaces = LocalAniSurfaces.current
    val gradients = LocalAniGradients.current
    val scheme = MaterialTheme.colorScheme
    val usesCta = filled && surfaces.useGlass && gradients.glassCta.isNotEmpty()
    val fg = if (filled) {
        if (usesCta) gradients.glassCtaContent else scheme.onPrimary
    } else {
        tint
    }
    // The clickable surface is always at least 48dp so the touch target clears the platform
    // minimum, while the painted circle keeps the caller's visual size centred inside it.
    Box(
        modifier = modifier
            .size(maxOf(size, 48.dp))
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        val circle = Modifier
            .size(size)
            .then(if (enabled) Modifier.pressScale(interactionSource, 0.92f) else Modifier)
        val rim = gradients.glassRim
        val glassRim = surfaces.useGlass && surfaces.glassBorderHighlight && rim.isNotEmpty()
        val styled = if (filled) {
            val filledCircle = circle
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (usesCta) gradients.glassCta else gradients.selectedNav,
                        start = Offset.Zero,
                        end = Offset.Infinite,
                    ),
                    CircleShape,
                )
            if (glassRim) {
                filledCircle.border(1.dp, Brush.linearGradient(rim, Offset.Zero, Offset.Infinite), CircleShape)
            } else {
                filledCircle.border(1.dp, OverlayOnArtStrong.copy(alpha = 0.18f), CircleShape)
            }
        } else {
            circle.aniSurface(shape = CircleShape, floating = true, shadow = false)
        }
        Box(modifier = styled, contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(size * 0.46f))
        }
    }
}

// ---------------------------------------------------------------------------
// Tracking indicators
// ---------------------------------------------------------------------------

/**
 * Tracking status colours: Watching green, Planned blue, Completed purple, On Hold amber,
 * Dropped red. [isDark] picks the brighter dark-theme hues or the deeper light-theme hues so
 * every badge keeps readable contrast on both ink and paper surfaces.
 */
fun statusColor(status: TrackingStatus, isDark: Boolean = true): Color = if (isDark) {
    when (status) {
        TrackingStatus.WATCHING -> StatusWatching
        TrackingStatus.PLANNING -> StatusPlanning
        TrackingStatus.COMPLETED -> StatusCompleted
        TrackingStatus.ON_HOLD -> StatusOnHold
        TrackingStatus.DROPPED -> StatusDropped
    }
} else {
    when (status) {
        TrackingStatus.WATCHING -> StatusWatchingLight
        TrackingStatus.PLANNING -> StatusPlanningLight
        TrackingStatus.COMPLETED -> StatusCompletedLight
        TrackingStatus.ON_HOLD -> StatusOnHoldLight
        TrackingStatus.DROPPED -> StatusDroppedLight
    }
}

/** Theme-aware status colour for use inside composables. */
@Composable
fun adaptiveStatusColor(status: TrackingStatus): Color =
    statusColor(status, isDark = LocalAniSurfaces.current.isDark)

@Composable
fun StatusPill(
    status: TrackingStatus,
    modifier: Modifier = Modifier,
) {
    val color = adaptiveStatusColor(status)
    val shape = AniShapes.pill
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.42f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Compact status badge for use on top of artwork or in dense rows. Uses a fixed dark scrim so
 * the coloured dot and ivory label stay legible over any poster in either theme.
 */
@Composable
fun StatusBadge(
    status: TrackingStatus,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val color = adaptiveStatusColor(status)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(OverlayScrim.copy(alpha = 0.80f))
            .border(1.dp, color.copy(alpha = 0.70f), CircleShape)
            .padding(horizontal = if (showLabel) 8.dp else 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        if (showLabel) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = OverlayOnArt,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AniProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = AppMotion.standardTween(320),
        label = "aniProgress",
    )
    val surfaces = LocalAniSurfaces.current
    val gradients = LocalAniGradients.current
    val highlight = Color(
        red = (color.red + (1f - color.red) * 0.30f).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * 0.30f).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * 0.30f).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
    val fillColors = if (surfaces.useGlass && color == MaterialTheme.colorScheme.primary && gradients.glassCta.isNotEmpty()) {
        listOf(gradients.glassCta.first(), gradients.glassCta.last())
    } else {
        listOf(color, highlight)
    }
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(fillColors), CircleShape),
        )
    }
}

// ---------------------------------------------------------------------------
// Empty / error states
// ---------------------------------------------------------------------------

@Composable
fun EmptyStateView(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val gradients = LocalAniGradients.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
            .padding(horizontal = 24.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradients.featured), CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AniBasicEmblem(size = 40.dp)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            AniPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = "We couldn't load this",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        AniPrimaryButton(text = "Try again", onClick = onRetry, icon = Icons.Rounded.Refresh)
    }
}

/** Floating tonal panel with hairline border and top sheen — the standard container on settings and detail screens. */
@Composable
fun AniCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .aniSurface(shape = shape, elevated = elevated)
            .padding(contentPadding),
        content = content,
    )
}
