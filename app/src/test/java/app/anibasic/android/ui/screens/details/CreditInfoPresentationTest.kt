package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.CreditCharacter
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.CreditWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditInfoPresentationTest {

    private fun work(
        id: Int,
        title: String = "Work $id",
        format: String? = "TV",
        year: Int? = 2023,
    ) = CreditWork(
        remoteId = id,
        title = title,
        format = format,
        releaseYear = year,
        averageRating = 8.2,
        posterImage = null,
        siteUrl = null,
    )

    private fun character(id: Int?, name: String) = CreditCharacter(
        remoteId = id,
        name = name,
        imageUrl = null,
    )

    private fun profile(
        description: String? = null,
        occupations: List<String> = emptyList(),
        topWorks: List<CreditWork> = emptyList(),
        characters: List<CreditCharacter> = emptyList(),
    ) = CreditProfile(
        kind = CreditKind.STAFF,
        remoteId = 10,
        name = "Provider Person",
        description = description,
        occupations = occupations,
        topWorks = topWorks,
        characters = characters,
    )

    private fun info(
        description: String = "",
        otherWorks: List<String> = emptyList(),
        sourceUrl: String? = null,
    ) = CreditInfo(
        name = "Provider Person",
        role = "Director (Japanese)",
        description = description,
        otherWorks = otherWorks,
        sourceUrl = sourceUrl,
        kind = CreditKind.STAFF,
        remoteId = 10,
    )

    @Test
    fun `provider order is preserved for occupations, top works, characters and other credits`() {
        val works = listOf(work(9), work(2), work(5))
        val characters = listOf(character(7, "Second"), character(1, "First"))
        val otherWorks = listOf("Japanese \u00B7 Voice: First", "English \u00B7 Voice: First")
        val state = CreditProfileUiState(
            kind = CreditKind.STAFF,
            remoteId = 10,
            profile = profile(
                occupations = listOf("Director", "Series Composition", "Script"),
                topWorks = works,
                characters = characters,
            ),
        )

        val sections = creditSheetSections(
            info(
                description = "Local summary",
                otherWorks = otherWorks,
                sourceUrl = "https://anilist.co/staff/10",
            ),
            state,
        )

        assertEquals(listOf("Director", "Series Composition", "Script"), sections.occupations)
        assertEquals(listOf(9, 2, 5), sections.topWorks.map { it.remoteId })
        assertEquals(listOf("Second", "First"), sections.characters.map { it.name })
        assertEquals(otherWorks, sections.otherWorks)
        assertEquals("https://anilist.co/staff/10", sections.sourceUrl)
    }

    @Test
    fun `non-blank provider description wins while blank descriptions fall back to the local summary`() {
        val providerInfo = info(description = "Local summary")
        assertEquals(
            "Provider bio",
            creditSheetSections(
                providerInfo,
                CreditProfileUiState(profile = profile(description = "Provider bio")),
            ).providerDescription,
        )
        assertEquals(
            "Local summary",
            creditSheetSections(
                providerInfo,
                CreditProfileUiState(profile = profile(description = "   ")),
            ).localDescription,
        )
        assertNull(
            creditSheetSections(
                providerInfo,
                CreditProfileUiState(profile = profile(description = "   ")),
            ).providerDescription,
        )
        assertNull(creditSheetSections(info(description = "  "), CreditProfileUiState()).localDescription)
    }

    @Test
    fun `empty sections and blank source links stay hidden`() {
        val sections = creditSheetSections(
            info(description = "", otherWorks = emptyList(), sourceUrl = "   "),
            CreditProfileUiState(profile = profile()),
        )

        assertTrue(sections.occupations.isEmpty())
        assertTrue(sections.topWorks.isEmpty())
        assertTrue(sections.characters.isEmpty())
        assertTrue(sections.otherWorks.isEmpty())
        assertNull(sections.sourceUrl)
        assertFalse(sections.showProfileSkeleton)
        assertNull(sections.profileErrorMessage)
    }

    @Test
    fun `skeleton and error show only without a loaded profile`() {
        val loading = creditSheetSections(
            info(),
            CreditProfileUiState(isLoading = true, profile = null, errorMessage = null),
        )
        assertTrue(loading.showProfileSkeleton)
        assertNull(loading.profileErrorMessage)

        val failed = creditSheetSections(
            info(),
            CreditProfileUiState(isLoading = false, profile = null, errorMessage = "Network unavailable"),
        )
        assertFalse(failed.showProfileSkeleton)
        assertEquals("Network unavailable", failed.profileErrorMessage)

        val loaded = profile(occupations = listOf("Director"))
        val refreshing = creditSheetSections(
            info(),
            CreditProfileUiState(isLoading = true, profile = loaded, errorMessage = "Late error"),
        )
        assertFalse(refreshing.showProfileSkeleton)
        assertNull(refreshing.profileErrorMessage)
        assertEquals(listOf("Director"), refreshing.occupations)

        val failedWithProfile = creditSheetSections(
            info(),
            CreditProfileUiState(isLoading = false, profile = loaded, errorMessage = "Late error"),
        )
        assertNull(failedWithProfile.profileErrorMessage)
    }

    @Test
    fun `work metadata joins year then format and omits missing parts`() {
        assertEquals("2023 \u00B7 TV", creditWorkMeta(work(1, format = "TV", year = 2023)))
        assertEquals("2023", creditWorkMeta(work(1, format = null, year = 2023)))
        assertEquals("Movie", creditWorkMeta(work(1, format = "Movie", year = null)))
        assertEquals("", creditWorkMeta(work(1, format = null, year = null)))
    }

    @Test
    fun `work and character keys are stable and fall back to the character name`() {
        assertEquals(42, creditWorkKey(work(42)))
        assertEquals(7, creditCharacterKey(character(7, "Frieren")))
        assertEquals("Frieren", creditCharacterKey(character(null, "Frieren")))
        assertEquals("Frieren", creditCharacterKey(character(null, "Frieren")))
        assertEquals("Fern", creditCharacterKey(character(null, "Fern")))
    }

    @Test
    fun `top works hint mentions tapping only when opening is wired`() {
        assertTrue(creditTopWorksHint(canOpenWork = true).contains("Tap a title to open it in AniBasic."))
        assertFalse(creditTopWorksHint(canOpenWork = false).contains("Tap"))
        assertEquals("In AniList's popularity order.", creditTopWorksHint(canOpenWork = false))
    }

    @Test
    fun `credit info defaults preserve role, language text and provider source label`() {
        val defaultInfo = CreditInfo(name = "Studio", role = "Animation Studio")
        assertEquals("Studio", defaultInfo.name)
        assertEquals("Animation Studio", defaultInfo.role)
        assertEquals("Open on AniList", defaultInfo.sourceLabel)
        assertEquals(emptyList<String>(), defaultInfo.otherWorks)
        assertNull(defaultInfo.sourceUrl)
    }
}
