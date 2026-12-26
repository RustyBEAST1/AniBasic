package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.CreditCharacter
import app.anibasic.android.domain.model.CreditWork

/** Provider-profile content and section visibility resolved once for [CreditInfoSheet]. */
internal data class CreditSheetSections(
    val occupations: List<String>,
    val providerDescription: String?,
    val localDescription: String?,
    val showProfileSkeleton: Boolean,
    val profileErrorMessage: String?,
    val topWorks: List<CreditWork>,
    val characters: List<CreditCharacter>,
    val otherWorks: List<String>,
    val sourceUrl: String?,
)

/**
 * Resolves the credit sheet's sections without changing provider order or copy:
 * - occupations, top works and characters keep the provider's own list order and are hidden
 *   when the provider profile has not supplied any;
 * - a non-blank provider description wins over the local summary while the profile is loaded;
 * - the skeleton shows only while loading with no profile yet, and the error only with no
 *   profile and a recorded error message;
 * - other credits and the source link are hidden when empty/blank.
 */
internal fun creditSheetSections(
    info: CreditInfo,
    profileState: CreditProfileUiState,
): CreditSheetSections {
    val profile = profileState.profile
    return CreditSheetSections(
        occupations = profile?.occupations.orEmpty(),
        providerDescription = profile?.description?.takeIf { it.isNotBlank() },
        localDescription = info.description.takeIf { it.isNotBlank() },
        showProfileSkeleton = profileState.isLoading && profile == null,
        profileErrorMessage = if (profile == null) profileState.errorMessage else null,
        topWorks = profile?.topWorks.orEmpty(),
        characters = profile?.characters.orEmpty(),
        otherWorks = info.otherWorks,
        sourceUrl = info.sourceUrl?.takeIf { it.isNotBlank() },
    )
}

/** Stable key for a top-work card; the provider's work id is unique within a profile. */
internal fun creditWorkKey(work: CreditWork): Int = work.remoteId

/** Stable key for a voiced-character chip: provider id when present, otherwise the name. */
internal fun creditCharacterKey(character: CreditCharacter): Any = character.remoteId ?: character.name

/** "Year · Format" metadata line for a top work; empty when the provider has neither. */
internal fun creditWorkMeta(work: CreditWork): String = buildList {
    work.releaseYear?.let { add(it.toString()) }
    work.format?.let { add(it) }
}.joinToString(" \u00B7 ")

/** Hint shown under the top-works heading; mentions tapping only when opening is wired. */
internal fun creditTopWorksHint(canOpenWork: Boolean): String =
    if (canOpenWork) {
        "In AniList's popularity order. Tap a title to open it in AniBasic."
    } else {
        "In AniList's popularity order."
    }
