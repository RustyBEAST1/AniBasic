package app.anibasic.android.ui.screens.profile

import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ThemeMode

const val PROFILE_CUSTOMIZE_HEADER_TITLE = "Edit profile"
const val PROFILE_CUSTOMIZE_HEADER_SUBTITLE =
    "Your profile lives on this device. It never includes sign-in tokens or email addresses, and nothing is uploaded from this screen."
const val PROFILE_SAVE_SUCCESS_MESSAGE =
    "Profile saved. It stays on this device - nothing is uploaded."
const val PROFILE_SAVE_FAILURE_MESSAGE =
    "Couldn't save the profile. Try again."
const val PROFILE_AVATAR_URL_ERROR = "Avatar image URL must start with https://."
const val PROFILE_BANNER_URL_ERROR = "Banner image URL must start with https://."
const val PROFILE_IMAGE_HELP =
    "Images load from https:// links only. Leave a field blank for the default emblem and ink banner."
const val PROFILE_ACCENT_THEME_NOTICE =
    "Both are saved with your profile and shown in the preview above. The interface colours and dark/light theme used by the rest of AniBasic are still controlled from Appearance, so these two choices are not applied app-wide yet."
const val PROFILE_SAVE_FOOTNOTE =
    "Theme preference is stored with the profile; the active app theme is still the one chosen in Appearance."
const val PROFILE_PUBLIC_DESCRIPTION =
    "Marks the profile as public. AniBasic has no online profile or sharing service yet, so this flag is stored on this device and nothing is published."

fun profileAvatarValidationError(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    return if (value.isNotEmpty() && !value.startsWith("https://")) PROFILE_AVATAR_URL_ERROR else null
}

fun profileBannerValidationError(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    return if (value.isNotEmpty() && !value.startsWith("https://")) PROFILE_BANNER_URL_ERROR else null
}

/** First blocking validation message for a save attempt, or null when the draft can be saved. */
fun validateProfileDraft(profile: ProfileCustomization): String? =
    profileAvatarValidationError(profile.avatarUrl) ?: profileBannerValidationError(profile.bannerUrl)

/** Trim, enforce limits and turn blank optional URLs into null before persistence. */
fun cleanProfileForSave(
    profile: ProfileCustomization,
    nowMillis: Long = System.currentTimeMillis(),
): ProfileCustomization = profile.copy(
    displayName = profile.displayName.trim().take(ProfileCustomizeViewModel.MAX_NAME),
    bio = profile.bio.trim().take(ProfileCustomizeViewModel.MAX_BIO),
    avatarUrl = profile.avatarUrl?.trim()?.takeIf { it.isNotEmpty() },
    bannerUrl = profile.bannerUrl?.trim()?.takeIf { it.isNotEmpty() },
    favouriteCharacter = profile.favouriteCharacter.trim().take(ProfileCustomizeViewModel.MAX_SHORT),
    favouriteStudio = profile.favouriteStudio.trim().take(ProfileCustomizeViewModel.MAX_SHORT),
    updatedAt = nowMillis,
)

fun profileBioCountLabel(length: Int): String =
    "$length / ${ProfileCustomizeViewModel.MAX_BIO} characters"

fun profileFavouriteAnimeSummary(count: Int): String =
    "$count of ${ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME} featured from your library"

fun profileFavouriteGenresSummary(count: Int): String =
    "$count of ${ProfileCustomizeViewModel.MAX_FAVOURITE_GENRES} chosen - ordered by how many tracked titles carry each genre"

fun favouriteAnimeLimitMessage(): String =
    "You can feature up to ${ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME} favourite anime on your profile. Remove one first."

fun favouriteGenreLimitMessage(): String =
    "You can feature up to ${ProfileCustomizeViewModel.MAX_FAVOURITE_GENRES} favourite genres. Remove one first."

fun favouriteAnimeCandidateDescription(item: LibraryItem): String =
    if (item.entry.isFavourite) "Library favourite \u00B7 ${item.entry.status.label}" else item.entry.status.label

fun genreOptionDescription(count: Int): String =
    "$count tracked ${if (count == 1) "title" else "titles"}"

fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

fun themeModeDescription(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Follow the device light or dark setting."
    ThemeMode.LIGHT -> "Prefer the light theme for your profile."
    ThemeMode.DARK -> "Prefer the dark theme for your profile."
}

fun profileSaveButtonLabel(isSaving: Boolean): String =
    if (isSaving) "Saving profile\u2026" else "Save profile"

fun profilePreviewBio(profile: ProfileCustomization): String =
    profile.bio.trim().ifBlank { "No bio yet. Tell people what you are tracking." }

fun profilePreviewBannerUrl(profile: ProfileCustomization): String? =
    profile.bannerUrl?.trim()?.takeIf { it.startsWith("https://") }
