package app.anibasic.android.ui.screens.profile

import androidx.compose.ui.semantics.Role
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.ChoiceRowKind
import app.anibasic.android.ui.components.choiceRowOnClick
import app.anibasic.android.ui.components.choiceRowSemantics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileCustomizePresentationTest {

    private fun item(
        id: Long,
        title: String = "Title " + id,
        status: TrackingStatus = TrackingStatus.WATCHING,
        favourite: Boolean = false,
    ) = LibraryItem(
        entry = LibraryEntry(animeId = id, status = status, isFavourite = favourite),
        anime = Anime(id = id, title = title),
    )

    // ------------------------------------------------------------------ URL validation and cleaning

    @Test
    fun `optional image URLs accept blank and https but reject other schemes`() {
        assertNull(profileAvatarValidationError(null))
        assertNull(profileAvatarValidationError(""))
        assertNull(profileAvatarValidationError("   "))
        assertNull(profileAvatarValidationError("  https://cdn.example/avatar.png  "))
        assertEquals(PROFILE_AVATAR_URL_ERROR, profileAvatarValidationError("http://cdn.example/avatar.png"))
        assertEquals(PROFILE_AVATAR_URL_ERROR, profileAvatarValidationError("javascript:alert(1)"))

        assertNull(profileBannerValidationError(null))
        assertNull(profileBannerValidationError("   "))
        assertNull(profileBannerValidationError(" https://cdn.example/banner.png "))
        assertEquals(PROFILE_BANNER_URL_ERROR, profileBannerValidationError("http://cdn.example/banner.png"))
        assertEquals(PROFILE_BANNER_URL_ERROR, profileBannerValidationError("//cdn.example/banner.png"))
    }

    @Test
    fun `draft validation reports the avatar error before the banner error`() {
        assertEquals(
            PROFILE_AVATAR_URL_ERROR,
            validateProfileDraft(
                ProfileCustomization(
                    avatarUrl = "http://cdn.example/avatar.png",
                    bannerUrl = "http://cdn.example/banner.png",
                ),
            ),
        )
        assertEquals(
            PROFILE_BANNER_URL_ERROR,
            validateProfileDraft(ProfileCustomization(avatarUrl = null, bannerUrl = "http://cdn.example/banner.png")),
        )
        assertNull(
            validateProfileDraft(
                ProfileCustomization(
                    avatarUrl = " https://cdn.example/avatar.png ",
                    bannerUrl = "https://cdn.example/banner.png",
                ),
            ),
        )
    }

    @Test
    fun `clean profile trims enforces limits turns blank URLs into null and stamps updatedAt`() {
        val dirty = ProfileCustomization(
            displayName = "  " + "A".repeat(50) + "  ",
            bio = "  " + "B".repeat(250) + "  ",
            avatarUrl = "  https://cdn.example/avatar.png  ",
            bannerUrl = "   ",
            favouriteAnimeIds = listOf(1L, 2L),
            favouriteGenres = listOf("Action", "Drama"),
            favouriteCharacter = "  " + "C".repeat(70) + "  ",
            favouriteStudio = "  MAPPA  ",
            accentColor = 0xFF123456L,
            themeMode = ThemeMode.DARK,
            isPublic = true,
            showStats = false,
            showCollections = false,
            updatedAt = 5L,
        )
        val clean = cleanProfileForSave(dirty, nowMillis = 1_234L)
        assertEquals("A".repeat(ProfileCustomizeViewModel.MAX_NAME), clean.displayName)
        assertEquals("B".repeat(ProfileCustomizeViewModel.MAX_BIO), clean.bio)
        assertEquals("https://cdn.example/avatar.png", clean.avatarUrl)
        assertNull(clean.bannerUrl)
        assertEquals(listOf(1L, 2L), clean.favouriteAnimeIds)
        assertEquals(listOf("Action", "Drama"), clean.favouriteGenres)
        assertEquals("C".repeat(ProfileCustomizeViewModel.MAX_SHORT), clean.favouriteCharacter)
        assertEquals("MAPPA", clean.favouriteStudio)
        assertEquals(0xFF123456L, clean.accentColor)
        assertEquals(ThemeMode.DARK, clean.themeMode)
        assertTrue(clean.isPublic)
        assertFalse(clean.showStats)
        assertFalse(clean.showCollections)
        assertEquals(1_234L, clean.updatedAt)
    }

    // ------------------------------------------------------------------ labels, summaries and copy

    @Test
    fun `character counters and limit summaries use the shared limits`() {
        assertEquals(6, ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME)
        assertEquals(5, ProfileCustomizeViewModel.MAX_FAVOURITE_GENRES)
        assertEquals(40, ProfileCustomizeViewModel.MAX_NAME)
        assertEquals(200, ProfileCustomizeViewModel.MAX_BIO)
        assertEquals(60, ProfileCustomizeViewModel.MAX_SHORT)

        assertEquals("0 / 200 characters", profileBioCountLabel(0))
        assertEquals("200 / 200 characters", profileBioCountLabel(200))
        assertEquals("0 of 6 featured from your library", profileFavouriteAnimeSummary(0))
        assertEquals("6 of 6 featured from your library", profileFavouriteAnimeSummary(6))
        assertTrue(profileFavouriteGenresSummary(3).startsWith("3 of 5 chosen"))
        assertTrue(favouriteAnimeLimitMessage().contains("6"))
        assertTrue(favouriteAnimeLimitMessage().contains("Remove one first"))
        assertTrue(favouriteGenreLimitMessage().contains("5"))
        assertTrue(favouriteGenreLimitMessage().contains("Remove one first"))
    }

    @Test
    fun `candidate genre and theme copy describe each option`() {
        assertEquals(
            "Library favourite \u00B7 Completed",
            favouriteAnimeCandidateDescription(item(1L, status = TrackingStatus.COMPLETED, favourite = true)),
        )
        assertEquals(
            "Watching",
            favouriteAnimeCandidateDescription(item(2L, status = TrackingStatus.WATCHING, favourite = false)),
        )
        assertEquals("1 tracked title", genreOptionDescription(1))
        assertEquals("3 tracked titles", genreOptionDescription(3))

        val labels = ThemeMode.entries.map { themeModeLabel(it) }
        assertEquals(listOf("System", "Light", "Dark"), labels)
        val descriptions = ThemeMode.entries.map { themeModeDescription(it) }
        assertTrue(descriptions.all { it.isNotBlank() })
        assertEquals(descriptions.size, descriptions.toSet().size)
        assertEquals("Save profile", profileSaveButtonLabel(isSaving = false))
        assertEquals("Saving profile\u2026", profileSaveButtonLabel(isSaving = true))
        assertTrue(PROFILE_ACCENT_THEME_NOTICE.contains("not applied app-wide yet"))
        assertTrue(PROFILE_PUBLIC_DESCRIPTION.contains("nothing is published"))
    }

    @Test
    fun `preview helpers trim bio and only pass https banner URLs`() {
        assertEquals(
            "No bio yet. Tell people what you are tracking.",
            profilePreviewBio(ProfileCustomization(bio = "   ")),
        )
        assertEquals("Space opera enjoyer", profilePreviewBio(ProfileCustomization(bio = "  Space opera enjoyer  ")))
        assertEquals(
            "https://cdn.example/banner.png",
            profilePreviewBannerUrl(ProfileCustomization(bannerUrl = " https://cdn.example/banner.png ")),
        )
        assertNull(profilePreviewBannerUrl(ProfileCustomization(bannerUrl = null)))
        assertNull(profilePreviewBannerUrl(ProfileCustomization(bannerUrl = "   ")))
        assertNull(profilePreviewBannerUrl(ProfileCustomization(bannerUrl = "http://cdn.example/banner.png")))
        assertNull(
            profilePreviewBannerUrl(
                ProfileCustomization(
                    bannerUrl = "http://insecure.example/banner.png",
                    avatarUrl = "https://cdn.example/avatar.png",
                ),
            ),
        )
    }

    @Test
    fun `preview identity uses https-only avatar and the shared display-name fallback`() {
        val blank = profileIdentity(
            profile = ProfileCustomization(displayName = "  ", avatarUrl = "http://insecure.example/a.png"),
            connectedProvider = null,
            joinedAt = null,
        )
        assertEquals("Your display name", blank.displayName)
        assertNull(blank.avatarUrl)

        val filled = profileIdentity(
            profile = ProfileCustomization(
                displayName = "  Rin  ",
                avatarUrl = " https://cdn.example/a.png ",
                favouriteCharacter = "Lina",
                favouriteStudio = "MAPPA",
                favouriteGenres = listOf("Action", "Drama"),
            ),
            connectedProvider = null,
            joinedAt = null,
        )
        assertEquals("Rin", filled.displayName)
        assertEquals("https://cdn.example/a.png", filled.avatarUrl)
        assertEquals("Character: Lina  \u00B7  Studio: MAPPA", filled.characterStudioLine)
        assertEquals("Favourite genres: Action \u00B7 Drama", filled.favouriteGenresLine)
    }

    // ------------------------------------------------------------------ semantics used by the picker rows

    @Test
    fun `multi-select rows are checkboxes and single-choice theme rows are radios`() {
        val checkbox = choiceRowSemantics(ChoiceRowKind.Checkbox, enabled = true, hasOnClick = true)
        assertEquals(Role.Checkbox, checkbox.role)
        assertFalse(checkbox.exposesSelected)
        assertTrue(checkbox.usesToggleState)
        assertTrue(checkbox.interactive)

        val radio = choiceRowSemantics(ChoiceRowKind.Radio, enabled = true, hasOnClick = true)
        assertEquals(Role.RadioButton, radio.role)
        assertTrue(radio.exposesSelected)
        assertFalse(radio.usesToggleState)
        assertTrue(radio.interactive)

        ChoiceRowKind.entries.forEach { kind ->
            assertNotEquals(Role.Tab, choiceRowSemantics(kind).role)
        }
    }

    @Test
    fun `row click handling is single-target and disabled or info rows ignore taps`() {
        val callback: () -> Unit = {}
        assertSame(
            callback,
            choiceRowOnClick(ChoiceRowKind.Checkbox, enabled = true, onClick = callback),
        )
        assertSame(
            callback,
            choiceRowOnClick(ChoiceRowKind.Radio, enabled = true, onClick = callback),
        )
        assertNull(choiceRowOnClick(ChoiceRowKind.Checkbox, enabled = false, onClick = callback))
        assertNull(choiceRowOnClick(ChoiceRowKind.Radio, enabled = false, onClick = callback))
        assertNull(choiceRowOnClick(ChoiceRowKind.Info, enabled = true, onClick = callback))
    }
}
