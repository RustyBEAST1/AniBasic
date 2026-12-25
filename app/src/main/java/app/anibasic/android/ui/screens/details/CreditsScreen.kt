package app.anibasic.android.ui.screens.details

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.VoiceActorCredit
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.CreditsSkeleton
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale

/**
 * Full Staff & Credits screen. Main Staff, Cast and Production are always offered as segments,
 * but each one only renders real catalog data and shows its own empty state when the provider
 * has nothing for that category.
 */
@Composable
fun CreditsScreen(
    onBack: () -> Unit,
    viewModel: CreditsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val creditProfileState by viewModel.creditProfile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var creditSheet by remember { mutableStateOf<CreditInfo?>(null) }

    val anime = state.anime
    val artwork = rememberAniListPosterUrl(anime)

    AniScreenScaffold(artworkUrl = artwork) {
        when {
            state.isLoading && anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    CreditsTopBar(
                        onBack = onBack,
                        subtitle = "Loading credits\u2026",
                        searchOpen = false,
                        onToggleSearch = {},
                        showSearch = false,
                    )
                    CreditsSkeleton(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp),
                    )
                }
            }

            anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    CreditsTopBar(
                        onBack = onBack,
                        searchOpen = false,
                        onToggleSearch = {},
                        showSearch = false,
                    )
                    CreditsTabEmpty(
                        copy = CreditsEmptyCopy(
                            title = "Credits unavailable",
                            message = "This title isn't available right now.",
                        ),
                        actionLabel = "Go back",
                        onAction = onBack,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 24.dp),
                    )
                }
            }

            else -> {
                CreditsContent(
                    anime = anime,
                    onBack = onBack,
                    onOpenCredit = { info ->
                        creditSheet = info
                        viewModel.openCreditProfile(info)
                    },
                )
            }
        }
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
            onOpenUrl = { url -> openCreditUrl(context, url) },
            onRetryProfile = { viewModel.retryCreditProfile() },
            onOpenWork = { work -> work.siteUrl?.takeIf { it.isNotBlank() }?.let { openCreditUrl(context, it) } },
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

@Composable
private fun CreditsContent(
    anime: Anime,
    onBack: () -> Unit,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val title = anime.preferredTitle
    val extras = anime.extras
    val staffGroups = remember(extras.staff) { groupStaffCredits(extras.staff) }
    val cast = remember(extras.characters) { extras.characters }
    val studios = remember(anime.studios) { productionStudios(anime.studios) }
    val source = remember(extras.sourceMaterial) { productionSource(extras) }

    // All three segments always stay visible; a tab with no real provider data shows its own
    // empty state instead of disappearing or inventing credits.
    var selectedTabName by rememberSaveable { mutableStateOf(CreditsTab.STAFF.name) }
    val activeTab = CreditsTab.entries.firstOrNull { it.name == selectedTabName } ?: CreditsTab.STAFF
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var showAllStaff by rememberSaveable(activeTab, query) { mutableStateOf(false) }

    val filteredStaff = remember(staffGroups, query) { filterStaffGroups(staffGroups, query) }
    val filteredCast = remember(cast, query) { filterCastCredits(cast, query) }
    val productionResult = remember(studios, source, query) {
        filterProduction(studios, source, query)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LocalAniInsets.current.contentBottom),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                CreditsTopBar(
                    onBack = onBack,
                    subtitle = creditsSubtitle(anime),
                    searchOpen = searchOpen,
                    onToggleSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    },
                )
                if (searchOpen) {
                    CreditsSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp),
                    )
                }
            }
        }
        item(key = "tabs") {
            CreditsSegmentedTabs(
                selected = activeTab,
                onSelect = { tab -> selectedTabName = tab.name },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 4.dp),
            )
        }
        when (activeTab) {
            CreditsTab.STAFF -> staffTabItems(
                title = title,
                allStaff = extras.staff,
                allGroups = staffGroups,
                filteredGroups = filteredStaff,
                query = query,
                showAll = showAllStaff,
                onToggleShowAll = { showAllStaff = !showAllStaff },
                onOpenCredit = onOpenCredit,
            )

            CreditsTab.CAST -> castTabItems(
                title = title,
                allCast = cast,
                filteredCast = filteredCast,
                query = query,
                onOpenCredit = onOpenCredit,
            )

            CreditsTab.PRODUCTION -> productionTabItems(
                title = title,
                allStudios = studios,
                filteredStudios = productionResult.studios,
                source = productionResult.source,
                hasSource = source != null,
                studioIds = extras.studioIds,
                query = query,
                onOpenCredit = onOpenCredit,
            )
        }
    }
}

private fun LazyListScope.staffTabItems(
    title: String,
    allStaff: List<StaffCredit>,
    allGroups: List<List<StaffCredit>>,
    filteredGroups: List<List<StaffCredit>>,
    query: String,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    if (allGroups.isEmpty()) {
        item(key = "staff_empty") {
            CreditsTabEmpty(
                copy = emptyCopyFor(CreditsTab.STAFF),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }
    if (filteredGroups.isEmpty()) {
        item(key = "staff_no_match") {
            NoCreditsMatch(
                query = query,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }

    val split = splitFeaturedStaff(filteredGroups, count = 2)
    if (split.featured.isNotEmpty()) {
        item(key = "staff_featured") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                split.featured.forEach { credits ->
                    val lead = credits.first()
                    val info = staffCreditInfo(title, allStaff, credits)
                    CreditsFeaturedCard(
                        name = lead.name,
                        role = staffRoleSummary(credits),
                        imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
                        modifier = Modifier.weight(1f),
                        onClick = { info?.let(onOpenCredit) },
                    )
                }
            }
        }
    }

    val displayed = if (showAll) split.remaining else split.remaining.take(4)
    val hiddenCount = (split.remaining.size - displayed.size).coerceAtLeast(0)
    if (displayed.isNotEmpty()) {
        item(key = "staff_crew_label") {
            SectionLabel(
                text = "Crew",
                subtitle = if (query.trim().isEmpty()) {
                    "${filteredGroups.size} ${if (filteredGroups.size == 1) "person" else "people"} credited"
                } else {
                    "${filteredGroups.size} matching ${if (filteredGroups.size == 1) "person" else "people"}"
                },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp, bottom = 8.dp),
            )
        }
        itemsIndexed(
            items = displayed,
            key = { index, credits -> staffGroupKey(index, credits) },
        ) { _, credits ->
            val lead = credits.first()
            val info = staffCreditInfo(title, allStaff, credits)
            CreditsPersonRow(
                name = lead.name,
                role = staffRoleSummary(credits),
                imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
                onClick = { info?.let(onOpenCredit) },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp),
            )
        }
    }

    if (hiddenCount > 0 || showAll) {
        item(key = "staff_toggle") {
            AdditionalCrewFooter(
                label = if (showAll) {
                    "Show fewer crew"
                } else {
                    "$hiddenCount more crew ${if (hiddenCount == 1) "member" else "members"}"
                },
                onClick = onToggleShowAll,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

private fun LazyListScope.castTabItems(
    title: String,
    allCast: List<CharacterCredit>,
    filteredCast: List<CharacterCredit>,
    query: String,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    if (allCast.isEmpty()) {
        item(key = "cast_empty") {
            CreditsTabEmpty(
                copy = emptyCopyFor(CreditsTab.CAST),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }
    if (filteredCast.isEmpty()) {
        item(key = "cast_no_match") {
            NoCreditsMatch(
                query = query,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }

    item(key = "cast_label") {
        SectionLabel(
            text = "Cast & voice actors",
            subtitle = "${filteredCast.size} ${if (filteredCast.size == 1) "character" else "characters"} listed by the catalog",
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 8.dp),
        )
    }
    itemsIndexed(
        items = filteredCast,
        key = { index, character -> castCharacterKey(index, character) },
    ) { _, character ->
        CreditsCastCard(
            character = character,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            onOpenCharacter = { onOpenCredit(characterCreditInfo(title, character)) },
            onOpenVoiceActor = { va -> onOpenCredit(voiceActorCreditInfo(title, character, va)) },
        )
    }
}

private fun LazyListScope.productionTabItems(
    title: String,
    allStudios: List<String>,
    filteredStudios: List<String>,
    source: String?,
    hasSource: Boolean,
    studioIds: Map<String, Int>,
    query: String,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val hasAnyProduction = allStudios.isNotEmpty() || hasSource
    if (!hasAnyProduction) {
        item(key = "production_empty") {
            CreditsTabEmpty(
                copy = emptyCopyFor(CreditsTab.PRODUCTION),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }
    if (filteredStudios.isEmpty() && source == null) {
        item(key = "production_no_match") {
            NoCreditsMatch(
                query = query,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            )
        }
        return
    }

    if (filteredStudios.isNotEmpty()) {
        item(key = "production_studios_label") {
            SectionLabel(
                text = "Animation studios",
                subtitle = "Companies credited by the catalog",
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp, bottom = 8.dp),
            )
        }
        itemsIndexed(
            items = filteredStudios,
            key = { _, studio -> productionStudioKey(studio) },
        ) { _, studio ->
            CreditsOrganisationRow(
                name = studio,
                role = "Animation studio",
                onClick = {
                    onOpenCredit(
                        studioCreditInfo(
                            title = title,
                            allStudios = allStudios,
                            studio = studio,
                            studioId = studioIds[studio],
                        ),
                    )
                },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp),
            )
        }
    }

    if (source != null) {
        item(key = "production_source_label") {
            SectionLabel(
                text = "Source",
                subtitle = "Original source material",
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 8.dp),
            )
        }
        item(key = "production_source") {
            CreditsSourceCard(
                source = source,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp),
            )
        }
    }
}

/** Compact Staff & Credits top bar with the title, anime-title subtitle and optional search. */
@Composable
private fun CreditsTopBar(
    onBack: () -> Unit,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    subtitle: String? = null,
    showSearch: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CreditsIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 2.dp),
        ) {
            Text(
                text = "Staff & Credits",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showSearch) {
            CreditsIconButton(
                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (searchOpen) "Close credits search" else "Search credits",
                onClick = onToggleSearch,
            )
        }
    }
}

/** Solid circular icon control for the compact header (no glass on in-flow content). */
@Composable
private fun CreditsIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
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
                .size(42.dp)
                .aniContentSurface(shape = CircleShape, raised = true),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Solid pill segmented control with non-colour-only selected state and Role.Tab semantics. */
@Composable
private fun CreditsSegmentedTabs(
    selected: CreditsTab,
    onSelect: (CreditsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .aniContentSurface(shape = AniShapes.pill, raised = false)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val interaction = remember { MutableInteractionSource() }
            val primary = MaterialTheme.colorScheme.primary
            val selectedModifier = if (isSelected) {
                Modifier
                    .background(primary.copy(alpha = 0.14f), AniShapes.pill)
                    .border(1.dp, primary.copy(alpha = 0.55f), AniShapes.pill)
            } else {
                Modifier
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .pressScale(interaction, 0.97f)
                    .clip(AniShapes.pill)
                    .then(selectedModifier)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(primary),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CreditsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .aniContentSurface(shape = AniShapes.pill, raised = true)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search credits...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Search credits" },
            )
        }
        if (query.isNotEmpty()) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pressScale(interaction, 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Clear credits search",
                        onClick = { onQueryChange("") },
                    )
                    .semantics { contentDescription = "Clear credits search" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoCreditsMatch(
    query: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(18.dp),
    ) {
        Text(
            text = creditsSearchEmptyMessage(query),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Per-tab empty state shown when the catalog genuinely has no entries for that category. */
@Composable
private fun CreditsTabEmpty(
    copy: CreditsEmptyCopy,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = copy.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = copy.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .pressScale(interaction, 0.96f)
                    .clip(AniShapes.pill)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onAction,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Compact featured-person card: provider portrait or initials, exact roles, full card target. */
@Composable
private fun CreditsFeaturedCard(
    name: String,
    role: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .heightIn(min = 132.dp)
            .pressScale(interactionSource, 0.98f)
            .aniContentSurface(shape = shape, raised = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open profile for $name",
                onClick = onClick,
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = imageUrl,
            size = 56.dp,
            shape = RoundedCornerShape(AniRadius.control),
            contentDescription = "Portrait of $name",
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (role.isNotBlank()) {
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AdditionalCrewFooter(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, 0.97f)
            .clip(AniShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "\u2726",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor),
        )
    }
}

@Composable
private fun CreditsAvatar(
    name: String,
    imageUrl: String?,
    size: Dp,
    shape: Shape,
    contentDescription: String?,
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
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                sizePx = 160 to 160,
                markSize = 20.dp,
            )
        } else {
            Text(
                text = creditsInitials(name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = AniDisplay,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun CreditsPersonRow(
    name: String,
    role: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open profile for $name",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = imageUrl,
            size = 44.dp,
            shape = RoundedCornerShape(AniRadius.control),
            contentDescription = "Portrait of $name",
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (role.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CreditsOrganisationRow(
    name: String,
    role: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open studio profile for $name",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = null,
            size = 44.dp,
            shape = RoundedCornerShape(AniRadius.control),
            contentDescription = "Studio logo for $name",
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (role.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CreditsSourceCard(
    source: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Source material",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = source,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CreditsCastCard(
    character: CharacterCredit,
    onOpenCharacter: () -> Unit,
    onOpenVoiceActor: (VoiceActorCredit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val characterInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = shape, raised = false)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .pressScale(characterInteraction, 0.98f)
                .clip(RoundedCornerShape(AniRadius.control))
                .clickable(
                    interactionSource = characterInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open character profile for ${character.name}",
                    onClick = onOpenCharacter,
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CreditsAvatar(
                name = character.name,
                imageUrl = character.imageUrl,
                size = 52.dp,
                shape = CircleShape,
                contentDescription = "Character portrait of ${character.name}",
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Character",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                characterRoleLabel(character.role)?.let { roleLabel ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
        }
        if (character.voiceActors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Voiced by",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )
                character.voiceActors.forEachIndexed { index, va ->
                    key(character.remoteId ?: character.name, va.remoteId ?: index, va.name) {
                        CreditsVoiceActorRow(
                            va = va,
                            characterName = character.name,
                            onClick = { onOpenVoiceActor(va) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditsVoiceActorRow(
    va: VoiceActorCredit,
    characterName: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val compactShape = RoundedCornerShape(AniRadius.compact)
    val language = voiceActorLanguage(va)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressScale(interactionSource, 0.98f)
            .aniContentSurface(shape = compactShape, raised = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open voice actor profile for ${va.name}",
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(
            name = va.name,
            imageUrl = va.imageUrl,
            size = 32.dp,
            shape = CircleShape,
            contentDescription = "Voice actor portrait of ${va.name}",
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = va.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Voice of $characterName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        // Explicit provider language: never guessed or replaced with a default in the UI.
        Box(
            modifier = Modifier
                .clip(compactShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), compactShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = language,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp),
        )
    }
}

private fun openCreditUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
