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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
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
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.LoadingState
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

private const val TAB_STAFF = "staff"
private const val TAB_CAST = "cast"
private const val TAB_PRODUCTION = "production"

/**
 * Full Staff & Credits screen. Only shows categories that have real catalog data; the segmented
 * control offers Main Staff, Cast and Production based on what the provider actually supplied.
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

    AniBackground(artworkUrl = artwork) {
        when {
            state.isLoading && anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp),
                ) {
                    ScreenHeader(title = "Staff & Credits", onBack = onBack, statusBarsPadding = false, applyHorizontalPadding = false)
                    LoadingState(label = "Loading credits")
                }
            }

            anime == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp),
                ) {
                    ScreenHeader(title = "Staff & Credits", onBack = onBack, statusBarsPadding = false, applyHorizontalPadding = false)
                    EmptyState(
                        title = "Credits unavailable",
                        message = "This title isn't available right now.",
                        actionLabel = "Go back",
                        onAction = onBack,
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
    val staff = remember(extras.staff) { extras.staff.distinctBy { it.name.lowercase() to it.role.lowercase() } }
    val cast = remember(extras.characters) { extras.characters }
    val studios = remember(anime.studios) { anime.studios }
    val hasProduction = studios.isNotEmpty() || !extras.sourceMaterial.isNullOrBlank()

    val tabs = buildList {
        if (staff.isNotEmpty()) add(TAB_STAFF)
        if (cast.isNotEmpty()) add(TAB_CAST)
        if (hasProduction) add(TAB_PRODUCTION)
    }
    var selectedTab by remember { mutableStateOf<String?>(null) }
    val activeTab = selectedTab?.takeIf { it in tabs } ?: tabs.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Staff & Credits",
                subtitle = anime.preferredTitle,
                onBack = onBack,
                statusBarsPadding = true,
            )
        }
        if (tabs.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "No credits listed",
                    message = "The catalog doesn't list staff, cast or studios for this title.",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            return@LazyColumn
        }
        item(key = "tabs") {
            val segments = tabs.map { tab ->
                when (tab) {
                    TAB_STAFF -> GlassSegment("Main Staff", badge = staff.size.toString())
                    TAB_CAST -> GlassSegment("Cast", badge = cast.size.toString())
                    else -> GlassSegment("Production", badge = studios.size.takeIf { it > 0 }?.toString())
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (activeTab) {
                    TAB_STAFF -> StaffTab(anime, extras, staff, onOpenCredit)
                    TAB_CAST -> CastTab(anime, cast, onOpenCredit)
                    TAB_PRODUCTION -> ProductionTab(anime, extras, studios, onOpenCredit)
                }
            }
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
private fun StaffTab(
    anime: Anime,
    extras: AnimeDetailsExtras,
    staff: List<StaffCredit>,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val title = anime.preferredTitle
    val staffUrl = { name: String -> "https://anilist.co/search/staff?search=${Uri.encode(name)}" }
    // Group a person's multiple real credits onto one row instead of repeating their portrait.
    val grouped = remember(staff) {
        val order = LinkedHashMap<String, MutableList<StaffCredit>>()
        staff.forEach { credit ->
            order.getOrPut(credit.name.lowercase()) { mutableListOf() }.add(credit)
        }
        order.values.toList()
    }
    SectionLabel(
        text = "Main staff",
        subtitle = "${grouped.size} people listed by the catalog",
    )
    grouped.forEach { credits ->
        val lead = credits.first()
        CreditsPersonRow(
            name = lead.name,
            role = credits.joinToString(" \u00B7 ") { it.role },
            imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
            onClick = {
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
            },
        )
    }
}

@Composable
private fun CastTab(
    anime: Anime,
    cast: List<CharacterCredit>,
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val title = anime.preferredTitle
    val staffUrl = { name: String -> "https://anilist.co/search/staff?search=${Uri.encode(name)}" }
    val characterUrl = { name: String -> "https://anilist.co/search/character?search=${Uri.encode(name)}" }
    SectionLabel(
        text = "Cast & voice actors",
        subtitle = "${cast.size} characters listed by the catalog",
    )
    cast.forEach { character ->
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
    onOpenCredit: (CreditInfo) -> Unit,
) {
    val title = anime.preferredTitle
    val studioUrl = { name: String -> "https://anilist.co/search/studio?search=${Uri.encode(name)}" }
    if (studios.isNotEmpty()) {
        SectionLabel(
            text = "Animation studios",
            subtitle = "Studios credited by the catalog",
        )
        studios.forEach { studio ->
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
    val source = mediaSourceLabel(extras.sourceMaterial)
    if (source != null) {
        SectionLabel(text = "Production", subtitle = "Original source material")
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
            .heightIn(min = 64.dp)
            .pressScale(interactionSource, 0.985f)
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(name = name, imageUrl = imageUrl, size = 46.dp, shape = CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.size(2.dp))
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
private fun CreditsOrganisationRow(
    name: String,
    role: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(interactionSource, 0.985f)
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = false)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreditsAvatar(name = name, imageUrl = null, size = 46.dp, shape = RoundedCornerShape(AniRadius.compact))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.size(2.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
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
            CreditsAvatar(name = character.name, imageUrl = character.imageUrl, size = 58.dp, shape = CircleShape)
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
        }
        if (character.voiceActors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
