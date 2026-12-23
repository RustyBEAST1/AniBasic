package app.anibasic.android.ui.screens.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anibasic.android.domain.model.CreditCharacter
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditWork
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.pressScale

/**
 * Everything shown in the credit sheet comes from real provider data: the person/studio/character
 * name and role for the current title, other credits on the same title, and — when the credit has
 * a provider id — the provider's own profile (description, top works in provider popularity order
 * and, for staff, voiced characters) loaded by [AnimeDetailsViewModel.openCreditProfile]. Nothing
 * is invented; when the provider profile cannot be loaded the local summary stays available.
 */
data class CreditInfo(
    val name: String,
    val role: String,
    val imageUrl: String? = null,
    val description: String = "",
    val otherWorks: List<String> = emptyList(),
    val sourceUrl: String? = null,
    val sourceLabel: String = "Open on AniList",
    /** Provider credit type; together with [remoteId] enables the provider profile section. */
    val kind: CreditKind? = null,
    /** Provider id for the credit (AniList staff / studio / character id). */
    val remoteId: Int? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreditInfoSheet(
    info: CreditInfo,
    profileState: CreditProfileUiState = CreditProfileUiState(),
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onRetryProfile: () -> Unit = {},
    onOpenWork: ((CreditWork) -> Unit)? = null,
    onOpenCharacter: ((CreditCharacter) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profile = profileState.profile
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = AniShapes.sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
        ) {
            // ---- Identity: avatar, name, role --------------------------------------------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!info.imageUrl.isNullOrBlank()) {
                        RemoteArtwork(
                            url = info.imageUrl,
                            contentDescription = info.name,
                            modifier = Modifier.fillMaxSize(),
                            sizePx = 160 to 160,
                            markSize = 26.dp,
                        )
                    } else {
                        AniBasicEmblem(size = 32.dp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = info.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = info.role.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.4.sp,
                    )
                }
            }

            // ---- Occupations reported by the provider ------------------------------------
            val occupations = profile?.occupations.orEmpty()
            if (occupations.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    occupations.forEach { occupation ->
                        AniMetaChip(label = occupation)
                    }
                }
            }

            // ---- Provider description, else the local summary while it is loading --------
            val providerDescription = profile?.description?.takeIf { it.isNotBlank() }
            if (providerDescription != null) {
                Spacer(Modifier.height(20.dp))
                CreditSectionLabel("ABOUT \u00B7 PROVIDER PROFILE")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = providerDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (info.description.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = info.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ---- Provider profile: layout-matching skeleton, or error with retry ----------
            if (profileState.isLoading && profile == null) {
                Spacer(Modifier.height(20.dp))
                CreditProfileSkeleton()
            } else if (profile == null && profileState.errorMessage != null) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Couldn't load the provider profile: ${profileState.errorMessage}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                AniTonalButton(
                    text = "Try again",
                    onClick = onRetryProfile,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // ---- Top works, in the provider's own popularity order ------------------------
            val topWorks = profile?.topWorks.orEmpty()
            if (topWorks.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                CreditSectionLabel("TOP WORKS \u00B7 MOST POPULAR ON ANILIST")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (onOpenWork != null) {
                        "In AniList's popularity order. Tap a title to open it in AniBasic."
                    } else {
                        "In AniList's popularity order."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items = topWorks, key = { it.remoteId }) { work ->
                        CreditWorkCard(
                            work = work,
                            enabled = work.isOpenable && onOpenWork != null,
                            onClick = { onOpenWork?.invoke(work) },
                        )
                    }
                }
            }

            // ---- Characters voiced by this person (staff only, favourites order) ----------
            val characters = profile?.characters.orEmpty()
            if (characters.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                CreditSectionLabel("CHARACTERS VOICED \u00B7 ANILIST FAVOURITES ORDER")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items = characters, key = { it.remoteId ?: it.name }) { character ->
                        CreditCharacterChip(
                            character = character,
                            enabled = character.isOpenable && onOpenCharacter != null,
                            onClick = { onOpenCharacter?.invoke(character) },
                        )
                    }
                }
            }

            // ---- Other credits on the current title (from the cached details extras) ------
            if (info.otherWorks.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                CreditSectionLabel("ALSO CREDITED ON THIS TITLE")
                Spacer(Modifier.height(8.dp))
                info.otherWorks.forEach { line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // ---- Public provider link -----------------------------------------------------
            if (!info.sourceUrl.isNullOrBlank()) {
                Spacer(Modifier.height(22.dp))
                AniTonalButton(
                    text = info.sourceLabel,
                    onClick = { onOpenUrl(info.sourceUrl) },
                    icon = Icons.Rounded.OpenInNew,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Opens the provider's public catalogue in your browser.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Quiet skeleton that mirrors the provider-profile block while it is being fetched. */
@Composable
private fun CreditProfileSkeleton() {
    SkeletonShimmer {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SkeletonBone(modifier = Modifier.width(150.dp).height(10.dp), shape = RoundedCornerShape(AniRadius.compact))
            Spacer(Modifier.height(2.dp))
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(12.dp), shape = RoundedCornerShape(AniRadius.tiny))
            SkeletonBone(modifier = Modifier.fillMaxWidth().height(12.dp), shape = RoundedCornerShape(AniRadius.tiny))
            SkeletonBone(modifier = Modifier.fillMaxWidth(0.74f).height(12.dp), shape = RoundedCornerShape(AniRadius.tiny))
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    SkeletonBone(
                        modifier = Modifier.width(96.dp).height(148.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditSectionLabel(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 16.dp, height = 2.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.6.sp,
        )
    }
}

/** Compact poster card for a top work. Tapping opens that title in AniBasic. */
@Composable
private fun CreditWorkCard(
    work: CreditWork,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val posterShape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(104.dp)
            .pressScale(interactionSource, 0.96f)
            .clip(posterShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(bottom = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            val poster = work.posterImage
            if (poster != null) {
                RemoteArtwork(
                    url = poster,
                    contentDescription = work.title,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 240 to 340,
                    markSize = 22.dp,
                )
            } else {
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp),
                )
            }
            work.averageRating?.let { rating ->
                RatingBadge(
                    rating = rating,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = work.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = buildList {
            work.releaseYear?.let { add(it.toString()) }
            work.format?.let { add(it) }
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
    }
}

/** Small person chip for a voiced character; tapping opens that character's profile. */
@Composable
private fun CreditCharacterChip(
    character: CreditCharacter,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .pressScale(interactionSource, 0.96f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            val image = character.imageUrl
            if (image != null) {
                RemoteArtwork(
                    url = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 64 to 64,
                    markSize = 14.dp,
                )
            } else {
                Text(
                    text = character.name.trim().take(1).uppercase().ifEmpty { "?" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = character.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
