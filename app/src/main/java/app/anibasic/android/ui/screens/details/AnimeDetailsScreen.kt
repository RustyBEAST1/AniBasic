package app.anibasic.android.ui.screens.details

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.RankingChip
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.TrailerInfo
import app.anibasic.android.domain.model.VoiceActorCredit
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.DetailsSkeleton
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.components.ErrorStateView
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassTagGroup
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScoreBlock
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SynopsisBlock
import app.anibasic.android.ui.components.SynopsisParser
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.pressScale
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailsScreen(
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit = {},
    onOpenCredits: (Long) -> Unit = {},
    onOpenTrailer: (String) -> Unit = {},
    viewModel: AnimeDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val creditProfileState by viewModel.creditProfile.collectAsStateWithLifecycle()
    val appearance = LocalAppearanceSettings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showStatusSheet by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var synopsisExpanded by remember { mutableStateOf(false) }
    var notesDraft by remember { mutableStateOf("") }
    var notesDirty by remember { mutableStateOf(false) }
    var creditSheet by remember { mutableStateOf<CreditInfo?>(null) }
    var showHeroMenu by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val anime = state.anime
    val entry = state.libraryEntry

    LaunchedEffect(entry?.animeId, entry?.notes) {
        if (!notesDirty) {
            notesDraft = entry?.notes.orEmpty()
        }
    }

    LaunchedEffect(state.relatedTargetId) {
        val target = state.relatedTargetId
        if (target != null) {
            onOpenAnime(target)
            viewModel.consumeRelatedTarget()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    val glow = if (appearance.dynamicDetailAtmosphere) {
        state.atmosphere?.ambientGlow ?: state.atmosphere?.accent
    } else {
        null
    }

    // Artwork-led hero: the title's poster also feeds the blurred cinematic backdrop.
    val backdropArt = rememberAniListPosterUrl(anime)

    AniScreenScaffold(glowColor = glow, artworkUrl = backdropArt) {
        when {
            state.isLoading && anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    DetailsSkeleton()
                }
            }

            anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    Row(modifier = Modifier.padding(16.dp)) {
                        AniIconButton(
                            icon = Icons.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                    }
                    ErrorStateView(
                        message = state.errorMessage ?: "This title isn't available right now.",
                        onRetry = { viewModel.retry() },
                        modifier = Modifier.padding(top = 40.dp),
                    )
                }
            }

            else -> {
                val extras = anime.extras
                val tagList = remember(anime.genres, anime.tags) {
                    (anime.genres + anime.tags)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                }
                val rankingChips = remember(extras.rankings, extras.favourites, anime.releaseYear, anime.season) {
                    extras.rankingChips(anime.releaseYear, anime.season)
                }
                val hasCredits = extras.hasCredits(anime)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                ) {
                    item(key = "hero") {
                        DetailsHero(anime = anime)
                    }

                    item(key = "hero_meta") {
                        HeroMetaRow(
                            anime = anime,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }

                    if (rankingChips.isNotEmpty()) {
                        item(key = "ranking_chips") {
                            RankingChipRow(
                                chips = rankingChips,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }

                    if (entry == null) {
                        item(key = "add_actions") {
                            AddToLibraryRow(
                                onAdd = { showStatusSheet = true },
                                onPresetStatus = { viewModel.addOrUpdateStatus(it) },
                                onBell = {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Episode reminders are managed in Calendar \u2192 Schedule options \u2192 Notification settings.",
                                        )
                                    }
                                },
                            )
                        }
                    } else {
                        item(key = "control_deck") {
                            ControlDeck(
                                entry = entry,
                                anime = anime,
                                onStatus = { viewModel.addOrUpdateStatus(it) },
                                onIncrement = { viewModel.incrementEpisode() },
                                onDecrement = { viewModel.decrementEpisode() },
                                onSetEpisode = { viewModel.setEpisode(it) },
                                onRating = { viewModel.updateRating(it) },
                                onToggleFavourite = { viewModel.toggleFavourite() },
                                onRemove = { showRemoveDialog = true },
                            )
                        }
                    }

                    item(key = "synopsis") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SynopsisPanel(
                                synopsis = anime.synopsis.orEmpty(),
                                expanded = synopsisExpanded,
                                onToggle = { synopsisExpanded = !synopsisExpanded },
                            )
                            if (tagList.isNotEmpty()) {
                                GlassTagGroup(
                                    title = "Tags",
                                    tags = tagList,
                                    collapsible = true,
                                    collapsedCount = 5,
                                    showDots = false,
                                    actionLabel = if (hasCredits) "View Staff & Cast" else null,
                                    onAction = if (hasCredits) {
                                        { onOpenCredits(anime.id) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }

                    val trailer = extras.trailer
                    if (state.showTrailers && trailer != null && trailer.isPlayable) {
                        item(key = "trailer") {
                            TrailerSection(
                                trailer = trailer,
                                onPlay = { url ->
                                    val youtubeId = trailer.youtubeId
                                    if (youtubeId != null && isSafeYoutubeVideoId(youtubeId)) {
                                        onOpenTrailer(youtubeId)
                                    } else {
                                        openExternalUrl(context, url)
                                    }
                                },
                            )
                        }
                    }

                    if (extras.relations.isNotEmpty()) {
                        item(key = "related") {
                            Column(modifier = Modifier.padding(top = 22.dp)) {
                                SectionHeading(
                                    title = "Related anime",
                                    subtitle = "Sequels, prequels and side stories linked by the catalog.",
                                )
                                Spacer(Modifier.height(2.dp))
                                if (state.relatedLoading) {
                                    // Poster-shaped placeholders match the RelatedCard dimensions, so the
                                    // rail does not jump when the relation list arrives.
                                    SkeletonShimmer {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 20.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(count = 3) {
                                                Column(
                                                    modifier = Modifier.width(128.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    SkeletonBone(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(0.70f),
                                                        shape = RoundedCornerShape(AniRadius.card),
                                                    )
                                                    SkeletonBone(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.86f)
                                                            .height(12.dp),
                                                        shape = AniShapes.pill,
                                                    )
                                                    SkeletonBone(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.55f)
                                                            .height(10.dp),
                                                        shape = AniShapes.pill,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(
                                        items = extras.relations,
                                        key = { index, related ->
                                            "rel_${index}_${related.anilistId ?: related.title.hashCode()}"
                                        },
                                    ) { _, related ->
                                        RelatedCard(
                                            related = related,
                                            enabled = related.canOpen && !state.relatedLoading,
                                            onClick = { viewModel.openRelated(related) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }

                    if (hasCredits) {
                        item(key = "credits") {
                            CreditsSection(
                                anime = anime,
                                extras = extras,
                                onOpenCredit = { credit ->
                                    creditSheet = credit
                                    viewModel.openCreditProfile(credit)
                                },
                                onOpenAll = { onOpenCredits(anime.id) },
                            )
                        }
                    }

                    item(key = "facts") {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            SectionHeading(
                                title = "Details",
                            )
                            FactsCard(anime = anime)
                        }
                    }

                    if (entry != null) {
                        item(key = "notes") {
                            Column(modifier = Modifier.padding(top = 22.dp)) {
                                SectionHeading(
                                    title = "Private notes",
                                )
                                AniCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    OutlinedTextField(
                                        value = notesDraft,
                                        onValueChange = {
                                            notesDraft = it
                                            notesDirty = true
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 4,
                                        maxLines = 10,
                                        placeholder = {
                                            Text(
                                                text = "What did you think? Favourite arcs, quotes, reminders…",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        shape = RoundedCornerShape(AniRadius.control),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                            focusedContainerColor = LocalAniSurfaces.current.card,
                                            unfocusedContainerColor = LocalAniSurfaces.current.card,
                                            disabledContainerColor = LocalAniSurfaces.current.card,
                                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                            cursorColor = MaterialTheme.colorScheme.primary,
                                            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (notesDirty) "Unsaved changes" else "Notes are saved",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (notesDirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        AniPrimaryButton(
                                            text = "Save notes",
                                            onClick = {
                                                viewModel.updateNotes(notesDraft.trim())
                                                notesDirty = false
                                            },
                                            icon = Icons.Rounded.Check,
                                            enabled = notesDirty && notesDraft.trim() != entry.notes.trim(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (anime != null) {
            val hasCredits = anime.extras.hasCredits(anime)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AniIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Spacer(Modifier.weight(1f))
                AniIconButton(
                    icon = Icons.Rounded.BookmarkAdd,
                    contentDescription = if (entry == null) "Add to library" else "Change library status",
                    onClick = { showStatusSheet = true },
                    filled = true,
                )
                if (entry != null || hasCredits) {
                    Spacer(Modifier.width(6.dp))
                    Box {
                        AniIconButton(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            onClick = { showHeroMenu = true },
                        )
                        DropdownMenu(
                            expanded = showHeroMenu,
                            onDismissRequest = { showHeroMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            if (entry != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (entry.isFavourite) "Remove from favourites" else "Add to favourites",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (entry.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (entry.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    onClick = {
                                        showHeroMenu = false
                                        viewModel.toggleFavourite()
                                    },
                                )
                            }
                            if (hasCredits) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "View Staff & Cast",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    onClick = {
                                        showHeroMenu = false
                                        onOpenCredits(anime.id)
                                    },
                                )
                            }
                            if (entry != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Remove from library",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showHeroMenu = false
                                        showRemoveDialog = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        )
    }

    if (showStatusSheet && anime != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStatusSheet = false },
            sheetState = sheetState,
            shape = AniShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 30.dp),
            ) {
                Text(
                    text = "Where does “${anime.preferredTitle}” go?",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp, lineHeight = 29.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackingStatus.entries.forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = false)
                            .clickable(role = Role.Button) {
                                showStatusSheet = false
                                viewModel.addOrUpdateStatus(status)
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(adaptiveStatusColor(status)),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = statusHint(status),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showRemoveDialog && entry != null && anime != null) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Remove from library?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                val queueNote = if (entry.dirtyProviders.isNotEmpty()) {
                    " This also queues removal from ${entry.dirtyProviders.joinToString { it.displayName }} on the next sync."
                } else {
                    ""
                }
                Text(
                    text = "Your progress, rating and notes for “${anime.preferredTitle}” will be deleted from this device.$queueNote",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveDialog = false
                        viewModel.removeFromLibrary()
                    },
                ) {
                    Text(
                        text = "Remove",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(
                        text = "Keep",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
    }

    creditSheet?.let { info ->
        // Only show profile state that belongs to the credit currently in the sheet, so a late
        // answer for a previously opened credit can never appear under another name.
        val profileMatchesSheet = creditProfileState.kind == info.kind &&
            creditProfileState.remoteId == info.remoteId
        CreditInfoSheet(
            info = info,
            profileState = if (profileMatchesSheet) creditProfileState else CreditProfileUiState(),
            onDismiss = {
                creditSheet = null
                viewModel.closeCreditProfile()
            },
            onOpenUrl = { url -> openExternalUrl(context, url) },
            onRetryProfile = { viewModel.retryCreditProfile() },
            onOpenWork = { work ->
                if (work.isOpenable) {
                    creditSheet = null
                    viewModel.closeCreditProfile()
                    viewModel.openRelated(work.asRelated())
                }
            },
            onOpenCharacter = { character ->
                val characterId = character.remoteId
                if (characterId != null && characterId > 0) {
                    val next = CreditInfo(
                        name = character.name,
                        role = "Character",
                        imageUrl = character.imageUrl,
                        kind = CreditKind.CHARACTER,
                        remoteId = characterId,
                    )
                    creditSheet = next
                    viewModel.openCreditProfile(next)
                }
            },
        )
    }
}

private fun statusHint(status: TrackingStatus): String = when (status) {
    TrackingStatus.WATCHING -> "Watching it now"
    TrackingStatus.COMPLETED -> "Finished the whole thing"
    TrackingStatus.PLANNING -> "Saved to watch later"
    TrackingStatus.ON_HOLD -> "Paused for now"
    TrackingStatus.DROPPED -> "Stopped watching"
}

/**
 * Smoked-glass synopsis panel. Long synopses clip to six lines and expand smoothly with the
 * header-right "Read more" toggle (snapping instantly when reduced motion is active).
 */
@Composable
private fun SynopsisPanel(
    synopsis: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val blocks = remember(synopsis) { SynopsisParser.parse(synopsis) }
    val annotated = remember(blocks) { synopsisAnnotated(blocks) }
    // Measure real visual overflow instead of guessing from character count, so large font
    // scales still get the Read more toggle and short synopses never show a dead control.
    var hasOverflow by remember(synopsis) { mutableStateOf(false) }
    val plainLength = remember(blocks) { blocks.sumOf { it.plainText.length } }
    val expandable = hasOverflow || plainLength > 260
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = MaterialTheme.shapes.medium,
        contentPadding = 16.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "Synopsis",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if ((expandable || hasOverflow) && blocks.isNotEmpty()) {
                    val toggleInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(AniShapes.pill)
                            .clickable(
                                interactionSource = toggleInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = if (expanded) "Collapse synopsis" else "Expand synopsis",
                                onClick = onToggle,
                            )
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (expanded) "Show less" else "Read more",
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
            if (blocks.isEmpty()) {
                Text(
                    text = "No synopsis was provided by the catalog for this title.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 6,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (!expanded && result.hasVisualOverflow) hasOverflow = true
                    },
                    modifier = if (reducedMotion) {
                        Modifier
                    } else {
                        Modifier.animateContentSize(animationSpec = tween(durationMillis = 240))
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroMetaRow(
    anime: Anime,
    modifier: Modifier = Modifier,
) {
    val chips = remember(anime) {
        buildList {
            anime.averageRating?.let { rating ->
                val formatted = formatRating(rating)
                add(Triple(Icons.Rounded.Star, "$formatted Rating", "Rating $formatted out of 10"))
            }
            anime.episodeCount?.let { count ->
                add(Triple(Icons.Rounded.PlayArrow, "$count Episodes", "$count episodes"))
            }
            if (anime.airingStatus != AiringStatus.UNKNOWN) {
                add(Triple(Icons.Rounded.Schedule, anime.airingStatus.label, anime.airingStatus.label))
            }
            if (size < 3) {
                anime.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { genre ->
                    add(Triple(Icons.Rounded.Category, genre, genre))
                }
            }
            if (size < 3 && anime.format.label != "Unknown") {
                add(Triple(Icons.Rounded.Category, anime.format.label, anime.format.label))
            }
            if (size < 3) {
                anime.releaseYear?.let { year ->
                    add(Triple(Icons.Rounded.Schedule, year.toString(), year.toString()))
                }
            }
        }.take(3)
    }
    if (chips.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { (icon, label, description) ->
            GlassSurface(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = description
                },
                variant = GlassVariant.STANDARD,
                shape = AniShapes.pill,
                contentPadding = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Horizontal row of provider-supplied ranking and favourite chips. Only chips derived from real
 * catalog numbers are passed in, so an unavailable rank simply means no chip is shown.
 */
@Composable
private fun RankingChipRow(
    chips: List<RankingChip>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { chip ->
            GlassSurface(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = chip.description
                },
                variant = GlassVariant.STANDARD,
                shape = AniShapes.pill,
                contentPadding = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = chip.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddToLibraryRow(
    onAdd: () -> Unit,
    onPresetStatus: (TrackingStatus) -> Unit,
    onBell: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var statusOpen by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val fill = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlassSurface(
            modifier = Modifier.weight(1f),
            variant = GlassVariant.STANDARD,
            shape = AniShapes.pill,
            contentPadding = 4.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource, 0.97f)
                        .clip(AniShapes.pill)
                        .background(Brush.verticalGradient(fill), AniShapes.pill)
                        .border(1.dp, primary.copy(alpha = 0.55f), AniShapes.pill)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Add to Library",
                            onClick = onAdd,
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0D0D0F)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Add to Library",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(AniShapes.pill)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Add to Planning",
                                onClick = { statusOpen = true },
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Planning",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = onSurface,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = statusOpen,
                        onDismissRequest = { statusOpen = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        TrackingStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(adaptiveStatusColor(status)),
                                    )
                                },
                                onClick = {
                                    statusOpen = false
                                    onPresetStatus(status)
                                },
                            )
                        }
                    }
                }
            }
        }
        AniIconButton(
            icon = Icons.Rounded.Notifications,
            contentDescription = "Episode reminder settings",
            onClick = onBell,
            size = 46.dp,
        )
    }
}

@Composable
private fun HeroScoreCard(
    rating: Double,
    sourceLabel: String? = null,
    rankLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val bars = listOf(7.dp, 10.dp, 13.dp, 17.dp, 22.dp)
    val primary = MaterialTheme.colorScheme.primary
    // Bar fill follows the real score: each step lights up as the rating crosses it.
    val level = (rating / 10.0).coerceIn(0.0, 1.0) * bars.size
    GlassSurface(
        modifier = modifier.width(126.dp),
        variant = GlassVariant.ELEVATED,
        shape = RoundedCornerShape(18.dp),
        contentPadding = 12.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatRating(rating),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "/10",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                bars.forEachIndexed { index, height ->
                    val fill = (level - index).coerceIn(0.0, 1.0).toFloat()
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(height)
                            .clip(RoundedCornerShape(2.dp))
                            .background(primary.copy(alpha = 0.24f + fill * 0.76f)),
                    )
                }
            }
            Text(
                text = sourceLabel
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { "${it.uppercase()} SCORE" }
                    ?: "SCORE SPECTRUM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (!rankLabel.isNullOrBlank()) {
                Text(
                    text = rankLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = primary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DetailsHero(anime: Anime) {
    val bg = MaterialTheme.colorScheme.background
    val dims = LocalAppDimensions.current
    // Compact hero: the poster stays cinematic while actions, rankings and synopsis sit higher.
    val heroHeight = (dims.heroHeight + 36.dp).coerceAtMost(340.dp)
    val primary = MaterialTheme.colorScheme.primary
    val globalRank = remember(anime.extras.rankings) {
        anime.extras.rankings
            .filter { it.rank > 0 && it.type.equals("RATED", ignoreCase = true) && it.allTime }
            .minByOrNull { it.rank }
            ?.rank
    }
    val metaLabel = remember(anime) {
        buildList {
            if (anime.season != AnimeSeason.UNKNOWN) {
                add(
                    listOfNotNull(
                        anime.season.label.uppercase(),
                        anime.releaseYear?.toString(),
                    ).joinToString(" "),
                )
            } else {
                anime.releaseYear?.let { add(it.toString()) }
            }
            anime.episodeCount?.let { count ->
                add("$count ${if (count == 1) "EP" else "EPS"}")
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(" \u00B7 ")
            ?: anime.format.takeIf { it.label != "Unknown" }?.label?.uppercase()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        AniListPosterImage(
            anime = anime,
            contentDescription = anime.preferredTitle,
            modifier = Modifier.fillMaxSize(),
            sizePx = 1080 to 1620,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to OverlayScrim.copy(alpha = 0.52f),
                        0.24f to Color.Transparent,
                        0.44f to bg.copy(alpha = 0.48f),
                        0.70f to bg.copy(alpha = 0.94f),
                        1.0f to bg,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to bg.copy(alpha = 0.42f),
                        0.55f to Color.Transparent,
                        1.0f to bg.copy(alpha = 0.22f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (metaLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(primary),
                        )
                        Text(
                            text = metaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                            ),
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 34.sp,
                    ),
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                // Prefer English / romaji alternatives and never show the native Japanese title.
                val altTitle = (listOfNotNull(anime.englishTitle) + anime.alternativeTitles)
                    .firstOrNull { candidate ->
                        candidate.isNotBlank() &&
                            !candidate.equals(anime.preferredTitle, ignoreCase = true) &&
                            !candidate.containsJapaneseScript()
                    }
                if (altTitle != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = altTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OverlayOnArt.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            anime.averageRating?.let { rating ->
                HeroScoreCard(
                    rating = rating,
                    sourceLabel = anime.sourceProvider.displayName,
                    rankLabel = globalRank?.let { "GLOBAL #$it" },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlDeck(
    entry: LibraryEntry,
    anime: Anime,
    onStatus: (TrackingStatus) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onSetEpisode: (Int) -> Unit,
    onRating: (Double?) -> Unit,
    onToggleFavourite: () -> Unit,
    onRemove: () -> Unit,
) {
    val totalEpisodes = entry.totalEpisodes ?: anime.episodeCount
    val rating = entry.personalRating
    val canDecrease = entry.currentEpisode > 0
    val canDecreaseRating = (rating ?: 0.0) > 0.0

    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp),
        shape = MaterialTheme.shapes.large,
        elevated = true,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "In your library",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            AniIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Remove from library",
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 36.dp,
            )
        }

        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrackingStatus.entries.forEach { status ->
                StatusChoicePill(
                    status = status,
                    selected = entry.status == status,
                    onClick = { onStatus(status) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        val insetShape = RoundedCornerShape(AniRadius.control)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aniSurface(shape = insetShape, floating = true, shadow = false)
                .padding(horizontal = 8.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AniIconButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Decrease episode count",
                    onClick = { if (canDecrease) onDecrement() },
                    tint = if (canDecrease) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    size = 46.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        EpisodeNumberField(
                            current = entry.currentEpisode,
                            total = totalEpisodes,
                            onCommit = onSetEpisode,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "/ ${totalEpisodes?.toString() ?: "?"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                    Text(
                        text = "Episodes logged · Tap the number to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                AniIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Log next episode",
                    onClick = onIncrement,
                    filled = true,
                    size = 50.dp,
                )
            }

            Spacer(Modifier.height(14.dp))
            AniProgressBar(
                progress = entry.progressFraction ?: 0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                color = MaterialTheme.colorScheme.primary,
            )
            if (entry.progressFraction == null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Episode total unknown — progress is tracked by count.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        AniDivider()
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your rating",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = rating?.let { "${formatRating(it)} / 10" } ?: "Not rated yet",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (rating != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AniIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Lower rating by 0.5",
                onClick = {
                    if (canDecreaseRating) {
                        val next = nudgeRating(rating, -0.5)
                        onRating(if (next != null && next <= 0.0) null else next)
                    }
                },
                tint = if (canDecreaseRating) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                size = 40.dp,
            )
            Spacer(Modifier.width(8.dp))
            AniIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Raise rating by 0.5",
                onClick = { onRating(nudgeRating(rating, 0.5)) },
                tint = MaterialTheme.colorScheme.onSurface,
                size = 40.dp,
            )
        }

        Spacer(Modifier.height(14.dp))
        AniDivider()
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AniRadius.control))
                .semantics { role = Role.Switch }
                .clickable(onClick = onToggleFavourite)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (entry.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (entry.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Favourite",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (entry.isFavourite) "Pinned to your favourites" else "Tap to pin this title",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (entry.isFavourite) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (entry.isFavourite) "On" else "Off",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (entry.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private fun nudgeRating(current: Double?, delta: Double): Double? {
    if (current == null) return if (delta > 0) 7.0 else null
    val next = ((current + delta) * 10.0).roundToInt() / 10.0
    return next.coerceIn(0.0, 10.0)
}

@Composable
private fun StatusChoicePill(
    status: TrackingStatus,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(AniRadius.compact)
    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape,
            )
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!selected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(adaptiveStatusColor(status)),
            )
        }
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun FactsCard(anime: Anime) {
    val seasonLabel = buildList {
        if (anime.season != AnimeSeason.UNKNOWN) add(anime.season.label)
        anime.releaseYear?.let { add(it.toString()) }
    }.joinToString(" ")

    val facts = buildList {
        if (anime.format.label != "Unknown") add("Format" to anime.format.label)
        add("Episodes" to (anime.episodeCount?.toString() ?: "Unknown / ongoing"))
        if (anime.airingStatus != AiringStatus.UNKNOWN) add("Status" to anime.airingStatus.label)
        if (seasonLabel.isNotEmpty()) add("Season" to seasonLabel)
        if (anime.studios.isNotEmpty()) add("Studio" to anime.studios.joinToString(", "))
        anime.extras.sourceMaterial?.takeIf { it.isNotBlank() }?.let { add("Source" to it) }
        if (anime.genres.isNotEmpty()) add("Genres" to anime.genres.joinToString(", "))
        if (anime.tags.isNotEmpty()) add("Themes" to anime.tags.take(6).joinToString(", "))
        anime.imdbId?.let { add("IMDb" to it) }
        add("Catalog" to anime.sourceProvider.displayName)
    }

    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    ) {
        facts.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .width(92.dp)
                        .padding(top = 2.dp),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            if (index < facts.lastIndex) {
                AniDivider()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Synopsis
// ---------------------------------------------------------------------------------------------

/** Joins parsed synopsis paragraphs with a blank line and applies bold/italic spans. */
private fun synopsisAnnotated(blocks: List<SynopsisBlock>): AnnotatedString = buildAnnotatedString {
    blocks.forEachIndexed { index, block ->
        if (index > 0) append("\n\n")
        block.segments.forEach { segment ->
            if (segment.bold || segment.italic) {
                withStyle(
                    SpanStyle(
                        fontWeight = if (segment.bold) FontWeight.Bold else null,
                        fontStyle = if (segment.italic) FontStyle.Italic else null,
                    ),
                ) {
                    append(segment.text)
                }
            } else {
                append(segment.text)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Links
// ---------------------------------------------------------------------------------------------

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

// ---------------------------------------------------------------------------------------------
// Trailer
// ---------------------------------------------------------------------------------------------

@Composable
private fun TrailerSection(
    trailer: TrailerInfo,
    onPlay: (String) -> Unit,
) {
    val watchUrl = trailer.watchUrl ?: return
    Column(modifier = Modifier.padding(top = 22.dp)) {
        SectionHeading(
            title = "Trailer",
            subtitle = "Plays inside AniBasic through YouTube's official embedded player.",
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, OverlayOnArt.copy(alpha = 0.16f), MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClickLabel = "Play trailer") { onPlay(watchUrl) },
            contentAlignment = Alignment.Center,
        ) {
            val preview = trailer.previewImageUrl
            if (preview != null) {
                RemoteArtwork(
                    url = preview,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 640 to 360,
                    markSize = 28.dp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OverlayScrim.copy(alpha = 0.22f)),
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(OverlayScrim.copy(alpha = 0.45f))
                    .border(1.dp, OverlayOnArt.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play trailer",
                    tint = OverlayOnArtStrong,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Related anime
// ---------------------------------------------------------------------------------------------

private fun relatedFormatLabel(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("UNKNOWN", ignoreCase = true) }
        ?: return null
    return when (value.uppercase()) {
        "TV" -> "TV"
        "TV_SHORT" -> "TV Short"
        "OVA" -> "OVA"
        "ONA" -> "ONA"
        "MOVIE" -> "Movie"
        "SPECIAL" -> "Special"
        "MUSIC" -> "Music"
        else -> value.lowercase().split('_').joinToString(" ") { part ->
            part.replaceFirstChar { ch -> ch.uppercase() }
        }
    }
}

@Composable
private fun RelatedCard(
    related: RelatedAnime,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val posterShape = RoundedCornerShape(AniRadius.card)
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(posterShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val image = related.posterImage
            if (image != null) {
                RemoteArtwork(
                    url = image,
                    contentDescription = related.title,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 300 to 440,
                    markSize = 24.dp,
                )
            } else {
                // Default "Text" poster display: a typographic tile when the catalog has no art.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = related.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(OverlayScrim.copy(alpha = 0.80f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = related.relationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = OverlayOnArt,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = related.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = buildList {
            related.releaseYear?.let { add(it.toString()) }
            relatedFormatLabel(related.format)?.let { add(it) }
            related.episodeCount?.let { add("$it eps") }
        }.joinToString(" \u00B7 ")
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        related.averageRating?.let { rating ->
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = formatRating(rating),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Credits (authors, studios, characters + voice actors, staff)
// ---------------------------------------------------------------------------------------------

private fun AnimeDetailsExtras.hasCredits(anime: Anime): Boolean =
    staff.isNotEmpty() || characters.isNotEmpty() || anime.studios.isNotEmpty()

private fun vaRoleLabel(raw: String): String = when (raw.trim().uppercase()) {
    "MAIN" -> "Main character"
    "SUPPORTING" -> "Supporting character"
    "BACKGROUND" -> "Background character"
    else -> raw.trim().lowercase().replaceFirstChar { it.uppercase() }
}

@Composable
private fun CreditGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun CreditAvatar(
    name: String,
    imageUrl: String?,
    size: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.ui.graphics.Shape,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            RemoteArtwork(
                url = imageUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                sizePx = 160 to 160,
                markSize = 20.dp,
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = AniDisplay,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CreditRow(
    name: String,
    role: String,
    imageUrl: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aniSurface(shape = MaterialTheme.shapes.large, elevated = false)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditAvatar(name = name, imageUrl = imageUrl, size = 42.dp, shape = CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = "More about $name",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CharacterCreditCard(
    character: CharacterCredit,
    onOpenCharacter: () -> Unit,
    onOpenVoiceActor: (VoiceActorCredit) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(116.dp)
            .aniSurface(shape = MaterialTheme.shapes.large, elevated = false)
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AniRadius.control))
                .clickable(role = Role.Button, onClick = onOpenCharacter)
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CreditAvatar(name = character.name, imageUrl = character.imageUrl, size = 72.dp, shape = CircleShape)
            Spacer(Modifier.height(6.dp))
            Text(
                text = character.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            character.role?.let { role ->
                Text(
                    text = vaRoleLabel(role),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        character.voiceActors.forEach { va ->
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AniRadius.compact))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f))
                    .clickable(role = Role.Button, onClick = { onOpenVoiceActor(va) })
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreditAvatar(name = va.name, imageUrl = va.imageUrl, size = 24.dp, shape = CircleShape)
                Spacer(Modifier.width(5.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = va.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = va.language,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreditsSection(
    anime: Anime,
    extras: AnimeDetailsExtras,
    onOpenCredit: (CreditInfo) -> Unit,
    onOpenAll: () -> Unit,
) {
    val title = anime.preferredTitle
    val staffUrl = { name: String -> "https://anilist.co/search/staff?search=${Uri.encode(name)}" }
    val studioUrl = { name: String -> "https://anilist.co/search/studio?search=${Uri.encode(name)}" }
    val characterUrl = { name: String -> "https://anilist.co/search/character?search=${Uri.encode(name)}" }

    Column(modifier = Modifier.padding(top = 22.dp)) {
        SectionHeading(
            title = "Credits",
            subtitle = "People, studios and characters listed by the catalog. Tap any name for details.",
            actionLabel = "View all",
            onAction = onOpenAll,
        )

        // ---- Authors / original creators ---------------------------------------
        val authors = extras.authors
        if (authors.isNotEmpty()) {
            CreditGroupLabel("Authors & original creators")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                authors.forEach { credit ->
                    CreditRow(
                        name = credit.name,
                        role = credit.role,
                        imageUrl = credit.imageUrl,
                        onClick = {
                            onOpenCredit(
                                CreditInfo(
                                    name = credit.name,
                                    role = credit.role,
                                    imageUrl = credit.imageUrl,
                                    description = "Credited as ${credit.role} on \"$title\".",
                                    otherWorks = extras.staff
                                        .filter { it.name.equals(credit.name, ignoreCase = true) && it.role != credit.role }
                                        .map { "Also credited as ${it.role}" },
                                    sourceUrl = staffUrl(credit.name),
                                    sourceLabel = "Open ${credit.name} on AniList",
                                    kind = CreditKind.STAFF,
                                    remoteId = credit.remoteId,
                                ),
                            )
                        },
                    )
                }
            }
        }

        // ---- All studios ---------------------------------------------------------
        if (anime.studios.isNotEmpty()) {
            CreditGroupLabel("Studios")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                anime.studios.forEach { studio ->
                    AniPill(
                        label = studio,
                        selected = false,
                        onClick = {
                            onOpenCredit(
                                CreditInfo(
                                    name = studio,
                                    role = "Animation studio",
                                    description = "Listed by the catalog as an animation studio for \"$title\".",
                                    otherWorks = anime.studios
                                        .filter { it != studio }
                                        .map { "Co-credited on \"$title\" with $it" },
                                    sourceUrl = studioUrl(studio),
                                    sourceLabel = "Open $studio on AniList",
                                    kind = CreditKind.STUDIO,
                                    remoteId = extras.studioIds[studio],
                                ),
                            )
                        },
                    )
                }
            }
        }

        // ---- Characters + voice actors -------------------------------------------
        if (extras.characters.isNotEmpty()) {
            CreditGroupLabel("Characters & voice actors")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = extras.characters,
                    key = { index, character -> "char_${index}_${character.name}" },
                ) { _, character ->
                    CharacterCreditCard(
                        character = character,
                        onOpenCharacter = {
                            val leadVa = character.voiceActors.firstOrNull()
                            onOpenCredit(
                                CreditInfo(
                                    name = character.name,
                                    role = character.role?.let { vaRoleLabel(it) } ?: "Character",
                                    imageUrl = character.imageUrl,
                                    description = buildString {
                                        append("Character from \"$title\".")
                                        if (leadVa != null) {
                                            append(" Voiced by ${leadVa.name} (${leadVa.language}).")
                                        }
                                    },
                                    otherWorks = character.voiceActors.map { va ->
                                        "Voiced by ${va.name} (${va.language})"
                                    },
                                    sourceUrl = characterUrl(character.name),
                                    sourceLabel = "Open ${character.name} on AniList",
                                    kind = CreditKind.CHARACTER,
                                    remoteId = character.remoteId,
                                ),
                            )
                        },
                        onOpenVoiceActor = { va ->
                            onOpenCredit(
                                CreditInfo(
                                    name = va.name,
                                    role = "${va.language} voice of ${character.name}",
                                    imageUrl = va.imageUrl,
                                    description = "Voiced ${character.name} in ${va.language} on \"$title\".",
                                    otherWorks = buildList {
                                        add("Voice of ${character.name} (${va.language})")
                                        character.role?.let { add("Character role: ${vaRoleLabel(it)}") }
                                    },
                                    sourceUrl = staffUrl(va.name),
                                    sourceLabel = "Open ${va.name} on AniList",
                                    kind = CreditKind.STAFF,
                                    remoteId = va.remoteId,
                                ),
                            )
                        },
                    )
                }
            }
        }

        // ---- Other staff ---------------------------------------------------------
        val otherStaff = extras.otherStaff
        if (otherStaff.isNotEmpty()) {
            CreditGroupLabel("Staff")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                otherStaff.forEach { credit ->
                    CreditRow(
                        name = credit.name,
                        role = credit.role,
                        imageUrl = credit.imageUrl,
                        onClick = {
                            onOpenCredit(
                                CreditInfo(
                                    name = credit.name,
                                    role = credit.role,
                                    imageUrl = credit.imageUrl,
                                    description = "Credited as ${credit.role} on \"$title\".",
                                    otherWorks = extras.staff
                                        .filter { it.name.equals(credit.name, ignoreCase = true) && it.role != credit.role }
                                        .map { "Also credited as ${it.role}" },
                                    sourceUrl = staffUrl(credit.name),
                                    sourceLabel = "Open ${credit.name} on AniList",
                                    kind = CreditKind.STAFF,
                                    remoteId = credit.remoteId,
                                ),
                            )
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Direct numeric episode input
// ---------------------------------------------------------------------------------------------

/**
 * Tappable episode counter. Tapping the number opens a numeric-keyboard field; the value is
 * clamped to 0..total when the episode total is known, or any non-negative count when unknown,
 * and committed on IME Done, focus loss or the check button.
 */
@Composable
private fun EpisodeNumberField(
    current: Int,
    total: Int?,
    onCommit: (Int) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(current.toString()) }
    var hadFocus by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    fun clamp(value: Int): Int {
        val max = total?.takeIf { it > 0 }
        return if (max != null) value.coerceIn(0, max) else value.coerceAtLeast(0)
    }

    fun commit() {
        val parsed = draft.toIntOrNull() ?: current
        val resolved = clamp(parsed)
        editing = false
        hadFocus = false
        draft = resolved.toString()
        if (resolved != current) onCommit(resolved)
    }

    LaunchedEffect(current) {
        if (!editing) draft = current.toString()
    }
    LaunchedEffect(editing) {
        if (editing) focusRequester.requestFocus()
    }

    if (!editing) {
        Text(
            text = current.toString(),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(role = Role.Button, onClickLabel = "Edit episodes logged") {
                    draft = current.toString()
                    hadFocus = false
                    editing = true
                }
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = draft,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(5)
                    val max = total?.takeIf { it > 0 }
                    draft = when {
                        digits.isEmpty() -> ""
                        max != null && (digits.toIntOrNull() ?: 0) > max -> max.toString()
                        else -> digits.trimStart('0').ifEmpty { "0" }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.displaySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        commit()
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier
                    .width(92.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            hadFocus = true
                        } else if (hadFocus && editing) {
                            val parsed = draft.toIntOrNull() ?: current
                            val resolved = clamp(parsed)
                            editing = false
                            hadFocus = false
                            draft = resolved.toString()
                            if (resolved != current) onCommit(resolved)
                        }
                    }
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(AniRadius.control),
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(4.dp))
            AniIconButton(
                icon = Icons.Rounded.Check,
                contentDescription = "Save episode number",
                onClick = {
                    commit()
                    focusManager.clearFocus()
                },
                size = 34.dp,
            )
        }
    }
}

// Kana, kanji and related CJK blocks used by native Japanese titles.
private val JapaneseScript = Regex("[\\u3040-\\u30FF\\u31F0-\\u31FF\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]")

private fun String.containsJapaneseScript(): Boolean = JapaneseScript.containsMatchIn(this)
