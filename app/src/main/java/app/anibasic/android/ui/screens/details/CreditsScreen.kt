package app.anibasic.android.ui.screens.details

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.VoiceActorCredit
import app.anibasic.android.domain.model.mediaSourceLabel
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

private const val TAB_STAFF = "staff"
private const val TAB_CAST = "cast"
private const val TAB_PRODUCTION = "production"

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
                        searchOpen = false,
                        onToggleSearch = {},
                        subtitle = "Loading credits\u2026",
                        showSearch = false,
                    )
                    CreditsSkeleton(
                        modifier = Modifier.padding(horizontal = 20.dp),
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
                    EmptyState(
                        title = "Credits unavailable",
                        message = "This title isn't available right now.",
                        actionLabel = "Go back",
                        onAction = onBack,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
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
    val extras = anime.extras
    val staffGroups = remember(extras.staff) { groupStaffCredits(extras.staff) }
    val cast = remember(extras.characters) { extras.characters }
    val studios = remember(anime.studios) { anime.studios }

    // All three segments always stay visible; a tab with no real provider data shows its own
    // empty state instead of disappearing or inventing credits.
    val tabs = listOf(TAB_STAFF, TAB_CAST, TAB_PRODUCTION)
    var selectedTab by remember { mutableStateOf<String?>(null) }
    val activeTab = selectedTab ?: TAB_STAFF
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                CreditsTopBar(
                    onBack = onBack,
                    searchOpen = searchOpen,
                    onToggleSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    },
                    subtitle = "People, studios and characters behind ${anime.preferredTitle}",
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
            val segments = tabs.map { tab ->
                when (tab) {
                    TAB_STAFF -> GlassSegment("Main Staff")
                    TAB_CAST -> GlassSegment("Cast")
                    else -> GlassSegment("Production")
                }
            }
            GlassSegmentedControl(
                segments = segments,
                selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0),
                onSelect = { index -> selectedTab = tabs.getOrNull(index) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        item(key = "tab_content") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    TAB_STAFF -> StaffTab(anime, extras, staffGroups, query, onOpenCredit)
                    TAB_CAST -> CastTab(anime, cast, query, onOpenCredit)
                    TAB_PRODUCTION -> ProductionTab(anime, extras, studios, query, onOpenCredit)
                }
            }
        }
    }
}

/** Compact Staff & Credits top bar with the title, subtitle and optional search action. */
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
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
        ) {
            Text(
                text = "Staff & Credits",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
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
            GlassIconButton(
                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (searchOpen) "Close credits search" else "Search credits",
                onClick = onToggleSearch,
            )
        }
    }
}

/** Quiet skeleton mirroring the segmented tabs, featured cards and structured credit rows. */
@Composable
private fun CreditsSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            SkeletonBone(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = AniShapes.pill,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    SkeletonBone(
                        modifier = Modifier
                            .weight(1f)
                            .height(88.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
            SkeletonBone(
                modifier = Modifier
                    .width(128.dp)
                    .height(14.dp),
                shape = RoundedCornerShape(AniRadius.tiny),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SkeletonBone(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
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

@Composable
private fun CreditsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = AniShapes.pill
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .aniSurface(shape = shape, floating = true, shadow = false)
            .padding(horizontal = 16.dp),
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.size(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoCreditsMatch(query: String) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = MaterialTheme.shapes.medium,
        contentPadding = 18.dp,
    ) {
        Text(
            text = "No credits match \"${query.trim()}\".",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Per-tab empty state shown when the catalog genuinely has no entries for that category. */
@Composable
private fun CreditsTabEmpty(
    title: String,
    message: String,
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = MaterialTheme.shapes.medium,
        contentPadding = 18.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun isOriginalOrCreatorRole(role: String): Boolean {
    val lower = role.lowercase()
    return "original" in lower || "creator" in lower || "story" in lower
}

/**
 * Groups one person's multiple real staff credits by name while preserving the catalog's order
 * and each person's role order. No synthetic people or roles are added.
 */
internal fun groupStaffCredits(staff: List<StaffCredit>): List<List<StaffCredit>> {
    val grouped = LinkedHashMap<String, MutableList<StaffCredit>>()
    staff.filter { it.name.isNotBlank() }.forEach { credit ->
        grouped.getOrPut(credit.name.trim().lowercase()) { mutableListOf() }.add(credit)
    }
    return grouped.values.toList()
}

internal data class FeaturedStaffSplit(
    val featured: List<List<StaffCredit>>,
    val remaining: List<List<StaffCredit>>,
)

/**
 * Picks up to [count] featured staff people, preferring an original creator/story credit first
 * and then catalog order. Everyone else stays in the structured list so nobody is duplicated.
 */
internal fun splitFeaturedStaff(
    groups: List<List<StaffCredit>>,
    count: Int = 2,
): FeaturedStaffSplit {
    val limit = count.coerceAtLeast(0)
    if (limit == 0 || groups.isEmpty()) return FeaturedStaffSplit(emptyList(), groups)
    val picked = mutableListOf<Int>()
    val originalIndex = groups.indexOfFirst { credits ->
        credits.any { isOriginalOrCreatorRole(it.role) }
    }
    if (originalIndex >= 0) picked += originalIndex
    var cursor = 0
    while (picked.size < limit && cursor < groups.size) {
        if (cursor !in picked) picked += cursor
        cursor += 1
    }
    val featuredIndices = picked.toSet()
    return FeaturedStaffSplit(
        featured = picked.map { groups[it] },
        remaining = groups.filterIndexed { index, _ -> index !in featuredIndices },
    )
}

internal fun creditsInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    return if (words.size == 1) {
        words.first().take(2).uppercase()
    } else {
        (words.first().take(1) + words.last().take(1)).uppercase()
    }
}

private fun originalRole(credits: List<StaffCredit>): String =
    credits.map { it.role }.firstOrNull(::isOriginalOrCreatorRole) ?: credits.first().role

/** Compact featured-person card with the provider portrait when available, otherwise initials. */
@Composable
private fun CreditsTopCard(
    name: String,
    role: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .pressScale(interactionSource, 0.98f)
            .aniSurface(shape = shape, elevated = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = imageUrl,
            size = 44.dp,
            shape = RoundedCornerShape(14.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .clip(AniShapes.pill)
                    .background(primary.copy(alpha = 0.12f))
                    .border(1.dp, primary.copy(alpha = 0.55f), AniShapes.pill)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = role,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
private fun StaffTab(
    anime: Anime,
    extras: AnimeDetailsExtras,
    staffGroups: List<List<StaffCredit>>,
    query: String,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    if (staffGroups.isEmpty()) {
        CreditsTabEmpty(
            title = "No staff listed",
            message = "The catalog doesn't list main staff for this title.",
        )
        return
    }
    val title = anime.preferredTitle
    val staffUrl = { name: String -> "https://anilist.co/search/staff?search=${Uri.encode(name)}" }
    val q = query.trim().lowercase()
    val filtered = remember(staffGroups, q) {
        if (q.isEmpty()) {
            staffGroups
        } else {
            staffGroups.filter { credits ->
                credits.any { it.name.lowercase().contains(q) || it.role.lowercase().contains(q) }
            }
        }
    }
    if (filtered.isEmpty()) {
        NoCreditsMatch(query)
        return
    }
    var showAll by remember(q) { mutableStateOf(false) }

    fun openPerson(credits: List<StaffCredit>) {
        val lead = credits.first()
        onOpenCredit(
            CreditInfo(
                name = lead.name,
                role = lead.role,
                imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
                description = "Credited on \"$title\" as ${credits.joinToString(", ") { it.role }}.",
                otherWorks = extras.staff
                    .filter { it.name.equals(lead.name, ignoreCase = true) && it.role !in credits.map { c -> c.role } }
                    .map { "Also credited as ${it.role}" },
                sourceUrl = staffUrl(lead.name),
                sourceLabel = "Open ${lead.name} on AniList",
                kind = CreditKind.STAFF,
                remoteId = credits.firstNotNullOfOrNull { it.remoteId },
            ),
        )
    }

    val split = remember(filtered) { splitFeaturedStaff(filtered, count = 2) }
    val displayed = if (showAll) split.remaining else split.remaining.take(4)
    val additional = (split.remaining.sumOf { it.size } - displayed.sumOf { it.size }).coerceAtLeast(0)

    if (split.featured.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            split.featured.forEachIndexed { index, credits ->
                val lead = credits.first()
                CreditsTopCard(
                    modifier = Modifier.weight(1f),
                    name = lead.name,
                    role = if (index == 0 && credits.any { isOriginalOrCreatorRole(it.role) }) {
                        originalRole(credits)
                    } else {
                        credits.joinToString(" \u00B7 ") { it.role }
                    },
                    imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
                    onClick = { openPerson(credits) },
                )
            }
        }
    }

    if (displayed.isNotEmpty()) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.STANDARD,
            shape = MaterialTheme.shapes.medium,
            contentPadding = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                displayed.forEachIndexed { index, credits ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                        )
                    }
                    val lead = credits.first()
                    CreditsPersonRow(
                        name = lead.name,
                        role = credits.joinToString(" \u00B7 ") { it.role },
                        imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
                        onClick = { openPerson(credits) },
                    )
                }
            }
        }
    }

    if (additional > 0 || showAll) {
        AdditionalCrewFooter(
            label = if (showAll) {
                "Show fewer crew credits"
            } else {
                "$additional more crew credits"
            },
            onClick = { showAll = !showAll },
        )
    }
}

@Composable
private fun CastTab(
    anime: Anime,
    cast: List<CharacterCredit>,
    query: String,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    if (cast.isEmpty()) {
        CreditsTabEmpty(
            title = "No cast listed",
            message = "The catalog doesn't list characters or voice actors for this title.",
        )
        return
    }
    val title = anime.preferredTitle
    val staffUrl = { name: String -> "https://anilist.co/search/staff?search=${Uri.encode(name)}" }
    val characterUrl = { name: String -> "https://anilist.co/search/character?search=${Uri.encode(name)}" }
    val q = query.trim().lowercase()
    val filteredCast = remember(cast, q) {
        if (q.isEmpty()) {
            cast
        } else {
            cast.filter { character ->
                character.name.lowercase().contains(q) ||
                    character.role?.lowercase()?.contains(q) == true ||
                    character.voiceActors.any { va ->
                        va.name.lowercase().contains(q) || va.language.lowercase().contains(q)
                    }
            }
        }
    }
    if (filteredCast.isEmpty()) {
        NoCreditsMatch(query)
        return
    }
    SectionLabel(
        text = "Cast & voice actors",
        subtitle = "${filteredCast.size} characters listed by the catalog",
    )
    filteredCast.forEach { character ->
        val leadVa = character.voiceActors.firstOrNull()
        CreditsCastCard(
            character = character,
            onOpenCharacter = {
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

@Composable
private fun ProductionTab(
    anime: Anime,
    extras: AnimeDetailsExtras,
    studios: List<String>,
    query: String,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val source = mediaSourceLabel(extras.sourceMaterial)
    if (studios.isEmpty() && source == null) {
        CreditsTabEmpty(
            title = "No production details listed",
            message = "The catalog doesn't list studios or source material for this title.",
        )
        return
    }
    val title = anime.preferredTitle
    val studioUrl = { name: String -> "https://anilist.co/search/studio?search=${Uri.encode(name)}" }
    val q = query.trim().lowercase()
    val filteredStudios = if (q.isEmpty()) {
        studios
    } else {
        studios.filter { it.lowercase().contains(q) || "animation studio".contains(q) }
    }
    val sourceMatches = source != null && (
        q.isEmpty() || source.lowercase().contains(q) || "source material".contains(q) || "production".contains(q)
    )
    if (filteredStudios.isEmpty() && !sourceMatches) {
        NoCreditsMatch(query)
        return
    }
    if (filteredStudios.isNotEmpty()) {
        SectionLabel(
            text = "Companies",
            subtitle = "Animation studios credited by the catalog",
        )
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.STANDARD,
            shape = MaterialTheme.shapes.medium,
            contentPadding = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                filteredStudios.forEachIndexed { index, studio ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                        )
                    }
                    CreditsOrganisationRow(
                        name = studio,
                        role = "Animation studio",
                        onClick = {
                            onOpenCredit(
                                CreditInfo(
                                    name = studio,
                                    role = "Animation studio",
                                    description = "Listed by the catalog as an animation studio for \"$title\".",
                                    otherWorks = studios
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
    }
    if (sourceMatches && source != null) {
        SectionLabel(text = "Source", subtitle = "Original source material")
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.STANDARD,
            shape = MaterialTheme.shapes.medium,
            contentPadding = 14.dp,
        ) {
            Column {
                Text(
                    text = "Source material",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(2.dp))
                Text(
                    text = source,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun CreditsAvatar(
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
                text = creditsInitials(name),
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
private fun CreditsPersonRow(
    name: String,
    role: String,
    imageUrl: String?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .pressScale(interactionSource, 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = imageUrl,
            size = 44.dp,
            shape = RoundedCornerShape(14.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.size(3.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .pressScale(interactionSource, 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(
            name = name,
            imageUrl = null,
            size = 44.dp,
            shape = RoundedCornerShape(14.dp),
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
            Spacer(Modifier.size(3.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CreditsCastCard(
    character: CharacterCredit,
    onOpenCharacter: () -> Unit,
    onOpenVoiceActor: (VoiceActorCredit) -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aniSurface(shape = shape, elevated = false)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AniRadius.control))
                .clickable(role = Role.Button, onClick = onOpenCharacter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CreditsAvatar(name = character.name, imageUrl = character.imageUrl, size = 52.dp, shape = CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                character.role?.let { role ->
                    Spacer(Modifier.size(2.dp))
                    Text(
                        text = vaRoleLabel(role),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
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
                character.voiceActors.forEach { va ->
                    val interactionSource = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(interactionSource, 0.98f)
                            .clip(RoundedCornerShape(AniRadius.compact))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.66f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                RoundedCornerShape(AniRadius.compact),
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = { onOpenVoiceActor(va) },
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CreditsAvatar(name = va.name, imageUrl = va.imageUrl, size = 30.dp, shape = CircleShape)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = va.name,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        // Explicit language badge: voice actors are always distinguished by language.
                        val languageShape = RoundedCornerShape(AniRadius.compact)
                        Box(
                            modifier = Modifier
                                .clip(languageShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), languageShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = va.language,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun vaRoleLabel(raw: String): String = when (raw.trim().uppercase()) {
    "MAIN" -> "Main character"
    "SUPPORTING" -> "Supporting character"
    "BACKGROUND" -> "Background character"
    else -> raw.trim().lowercase().replaceFirstChar { it.uppercase() }
}

private fun openCreditUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
