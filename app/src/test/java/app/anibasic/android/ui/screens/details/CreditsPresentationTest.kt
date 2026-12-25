package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.VoiceActorCredit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditsPresentationTest {

    @Test
    fun `featured staff follows real role semantics before catalog order`() {
        val groups = groupStaffCredits(
            listOf(
                StaffCredit(name = "Music Person", role = "Music"),
                StaffCredit(name = "Production Person", role = "Production Coordinator"),
                StaffCredit(name = "Designer", role = "Character Designer"),
                StaffCredit(name = "Composition Writer", role = "Series Composition"),
                StaffCredit(name = "Director", role = "Director"),
                StaffCredit(name = "Creator", role = "Original Creator"),
            ),
        )

        val topTwo = splitFeaturedStaff(groups, count = 2)
        assertEquals(
            listOf("Creator", "Director"),
            topTwo.featured.map { it.first().name },
        )
        assertEquals(
            listOf("Music Person", "Production Person", "Designer", "Composition Writer"),
            topTwo.remaining.map { it.first().name },
        )

        val topFour = splitFeaturedStaff(groups, count = 4).featured.map { it.first().name }
        assertEquals(
            listOf("Creator", "Director", "Composition Writer", "Designer"),
            topFour,
        )

        val topFive = splitFeaturedStaff(groups, count = 5).featured.map { it.first().name }
        assertEquals(
            listOf("Creator", "Director", "Composition Writer", "Designer", "Production Person"),
            topFive,
        )
    }

    @Test
    fun `role priority does not treat secondary directing or storyboard as primary creator roles`() {
        assertEquals(0, staffRolePriority("Original Story"))
        assertEquals(0, staffRolePriority("Original Creator"))
        assertEquals(1, staffRolePriority("Director"))
        assertEquals(1, staffRolePriority("  Director  "))
        assertEquals(1, staffRolePriority("Chief Director"))
        assertEquals(1, staffRolePriority("Series Director"))
        assertEquals(1, staffRolePriority("Co-Director"))
        assertEquals(2, staffRolePriority("Series Composition"))
        assertEquals(3, staffRolePriority("Character Design"))
        assertEquals(4, staffRolePriority("Line Producer"))
        assertEquals(5, staffRolePriority("Music"))
        assertEquals(5, staffRolePriority("Animation Director"))
        assertEquals(5, staffRolePriority("Episode Director"))
        assertEquals(5, staffRolePriority("Assistant Director"))
        assertEquals(5, staffRolePriority("Sound Director"))
        assertEquals(5, staffRolePriority("Art Director"))
        assertEquals(5, staffRolePriority("Director of Photography"))
        assertFalse(isOriginalOrCreatorRole("Storyboard"))
        assertFalse(isOriginalOrCreatorRole("Original Character Design"))
        assertTrue(isOriginalOrCreatorRole("Original Manga"))

        val withDepartmentDirector = groupStaffCredits(
            listOf(
                StaffCredit(name = "Sound Director", role = "Sound Director"),
                StaffCredit(name = "Designer", role = "Character Design"),
            ),
        )
        val featured = splitFeaturedStaff(withDepartmentDirector, count = 1)
        assertEquals(listOf("Designer"), featured.featured.map { it.first().name })
        assertEquals(listOf("Sound Director"), featured.remaining.map { it.first().name })
    }

    @Test
    fun `multi-role staff stays grouped and keeps exact provider roles in order`() {
        val credits = listOf(
            StaffCredit(name = "Kanehito Yamada", role = "Original Story"),
            StaffCredit(name = "Kanehito Yamada", role = "Series Composition"),
            StaffCredit(name = "Kanehito Yamada", role = "Script"),
        )
        val grouped = groupStaffCredits(
            credits + StaffCredit(name = "Director", role = "Director"),
        )
        assertEquals(2, grouped.size)
        assertEquals(
            "Original Story \u00B7 Series Composition \u00B7 Script",
            staffRoleSummary(grouped[0]),
        )
        assertEquals("", staffRoleSummary(listOf(StaffCredit(name = "Blank", role = "   "))))

        val split = splitFeaturedStaff(grouped, count = 1)
        assertEquals(1, split.featured.size)
        assertEquals("Kanehito Yamada", split.featured.first().first().name)
        assertEquals(3, split.featured.first().size)
        assertEquals(listOf("Director"), split.remaining.map { it.first().name })
    }

    @Test
    fun `character role labels and voice languages never invent missing values`() {
        assertEquals("Main character", characterRoleLabel("MAIN"))
        assertEquals("Supporting character", characterRoleLabel(" SUPPORTING "))
        assertEquals("Background character", characterRoleLabel("BACKGROUND"))
        assertEquals("Guest star", characterRoleLabel("guest star"))
        assertNull(characterRoleLabel(null))
        assertNull(characterRoleLabel("   "))

        assertEquals("Japanese", voiceActorLanguage(VoiceActorCredit(name = "A")))
        assertEquals("English", voiceActorLanguage(VoiceActorCredit(name = "B", language = "English")))
        assertEquals(
            "Language not listed",
            voiceActorLanguage(VoiceActorCredit(name = "C", language = "   ")),
        )
    }

    @Test
    fun `cast search matches character, role and every voice actor language or name`() {
        val cast = listOf(
            CharacterCredit(
                name = "Frieren",
                role = "MAIN",
                voiceActors = listOf(
                    VoiceActorCredit(name = "Atsumi Tanezaki", language = "Japanese"),
                    VoiceActorCredit(name = "Mallorie Rodak", language = "English"),
                ),
            ),
            CharacterCredit(
                name = "Himmel",
                role = "SUPPORTING",
                voiceActors = listOf(
                    VoiceActorCredit(name = "Nobuhiko Okamoto", language = "Japanese"),
                ),
            ),
        )
        assertEquals(cast, filterCastCredits(cast, "   "))
        assertEquals(listOf("Frieren"), filterCastCredits(cast, "frieren").map { it.name })
        assertEquals(listOf("Himmel"), filterCastCredits(cast, "supporting").map { it.name })
        assertEquals(listOf("Frieren"), filterCastCredits(cast, "English").map { it.name })
        assertEquals(listOf("Himmel"), filterCastCredits(cast, "okamoto").map { it.name })
        assertEquals(listOf("Frieren"), filterCastCredits(cast, "main").map { it.name })
        assertTrue(filterCastCredits(cast, "no match").isEmpty())
    }

    @Test
    fun `character and voice actor targets remain distinct and include every voice actor`() {
        val character = CharacterCredit(
            name = "Frieren",
            role = "MAIN",
            imageUrl = "https://img.example/frieren.jpg",
            voiceActors = listOf(
                VoiceActorCredit(name = "Atsumi Tanezaki", language = "Japanese", remoteId = 101),
                VoiceActorCredit(name = "Mallorie Rodak", language = "English", remoteId = 202),
            ),
            remoteId = 55,
        )
        val characterTarget = characterCreditInfo("Frieren: Beyond Journey's End", character)
        assertEquals(CreditKind.CHARACTER, characterTarget.kind)
        assertEquals(55, characterTarget.remoteId)
        assertEquals("Main character", characterTarget.role)
        assertEquals(2, characterTarget.otherWorks.size)
        assertTrue(characterTarget.description.contains("Atsumi Tanezaki (Japanese)"))
        assertTrue(characterTarget.description.contains("Mallorie Rodak (English)"))
        assertFalse(characterTarget.description.contains("primary", ignoreCase = true))

        val japaneseVa = voiceActorCreditInfo("Frieren: Beyond Journey's End", character, character.voiceActors[0])
        val englishVa = voiceActorCreditInfo("Frieren: Beyond Journey's End", character, character.voiceActors[1])
        assertEquals(CreditKind.STAFF, japaneseVa.kind)
        assertEquals(CreditKind.STAFF, englishVa.kind)
        assertEquals(101, japaneseVa.remoteId)
        assertEquals(202, englishVa.remoteId)
        assertEquals("Japanese voice of Frieren", japaneseVa.role)
        assertEquals("English voice of Frieren", englishVa.role)
        assertNotEquals(japaneseVa.name, englishVa.name)
        assertNotEquals(japaneseVa.remoteId, englishVa.remoteId)
        assertNotEquals(japaneseVa.sourceUrl, englishVa.sourceUrl)
        assertTrue(japaneseVa.sourceUrl.orEmpty().contains("Atsumi%20Tanezaki"))
        assertTrue(englishVa.sourceUrl.orEmpty().contains("Mallorie%20Rodak"))
        assertEquals(characterTarget.remoteId, 55)
        assertNotEquals(characterTarget.kind, japaneseVa.kind)

        val blankLanguage = voiceActorCreditInfo(
            "Title",
            character.copy(voiceActors = emptyList()),
            VoiceActorCredit(name = "Unknown VA", language = " "),
        )
        assertEquals("Language not listed voice of Frieren", blankLanguage.role)
        assertFalse(blankLanguage.role.contains("Japanese"))
    }

    @Test
    fun `staff target keeps exact roles, real id and same-title additional credits`() {
        val credits = listOf(
            StaffCredit(name = "Kanehito Yamada", role = "Original Story", remoteId = -1),
            StaffCredit(name = "Kanehito Yamada", role = "Series Composition", remoteId = 77),
        )
        val allStaff = credits + StaffCredit(name = "Kanehito Yamada", role = "Script")
        val target = staffCreditInfo("Frieren", allStaff, credits)
        assertNotNull(target)
        assertEquals("Original Story \u00B7 Series Composition", target!!.role)
        assertEquals(CreditKind.STAFF, target.kind)
        assertEquals(77, target.remoteId)
        assertEquals("Kanehito%20Yamada", target.sourceUrl.orEmpty().substringAfter("search="))
        assertEquals(listOf("Also credited as Script"), target.otherWorks)
        assertTrue(target.description.contains("as Original Story \u00B7 Series Composition."))

        val noId = staffCreditInfo(
            "Frieren",
            credits.map { it.copy(remoteId = null) },
            credits.map { it.copy(remoteId = null) },
        )
        assertNull(noId?.remoteId)
        assertNull(staffCreditInfo("Frieren", emptyList(), emptyList()))
    }

    @Test
    fun `production helpers trim and dedupe studios and resolve real source only`() {
        assertEquals(
            listOf("Madhouse", "MAPPA"),
            productionStudios(listOf("  Madhouse ", "", "madhouse", "MAPPA", "   ")),
        )
        assertEquals("Manga", productionSource(AnimeDetailsExtras(sourceMaterial = "MANGA")))
        assertNull(productionSource(AnimeDetailsExtras(sourceMaterial = "   ")))
        assertNull(productionSource(AnimeDetailsExtras()))

        val studios = listOf("Madhouse", "MAPPA")
        val all = filterProduction(studios, "Manga", "  ")
        assertEquals(ProductionSearchResult(studios, "Manga"), all)

        val sourceOnly = filterProduction(studios, "Manga", "manga")
        assertEquals(emptyList<String>(), sourceOnly.studios)
        assertEquals("Manga", sourceOnly.source)

        val studioByRole = filterProduction(studios, "Manga", "animation studio")
        assertEquals(studios, studioByRole.studios)
        assertNull(studioByRole.source)

        val studioByName = filterProduction(studios, "Manga", "mad")
        assertEquals(listOf("Madhouse"), studioByName.studios)
        assertNull(studioByName.source)

        val none = filterProduction(studios, "Manga", "zzz")
        assertTrue(none.studios.isEmpty())
        assertNull(none.source)
    }

    @Test
    fun `studio target uses exact production role and only a positive provider id`() {
        val withId = studioCreditInfo(
            title = "Frieren",
            allStudios = listOf("Madhouse", "MAPPA"),
            studio = "Madhouse",
            studioId = 11,
        )
        assertEquals("Animation studio", withId.role)
        assertEquals(CreditKind.STUDIO, withId.kind)
        assertEquals(11, withId.remoteId)
        assertEquals(listOf("Co-credited on \"Frieren\" with MAPPA"), withId.otherWorks)
        assertTrue(withId.description.contains("animation studio"))
        assertEquals("Madhouse", withId.sourceUrl.orEmpty().substringAfter("search="))

        val missing = studioCreditInfo("Frieren", listOf("Madhouse"), "Madhouse", 0)
        assertNull(missing.remoteId)
        assertNull(studioCreditInfo("Frieren", listOf("Madhouse"), "Madhouse", -3).remoteId)
    }

    @Test
    fun `staff search filters by name or exact role and preserves group order`() {
        val groups = groupStaffCredits(
            listOf(
                StaffCredit(name = "Kanehito Yamada", role = "Series Composition"),
                StaffCredit(name = "Evan Call", role = "Music"),
                StaffCredit(name = "Kanehito Yamada", role = "Script"),
            ),
        )
        assertEquals(groups, filterStaffGroups(groups, ""))
        assertEquals(1, filterStaffGroups(groups, "kanehito").size)
        assertEquals(2, filterStaffGroups(groups, "kanehito").first().size)
        assertEquals(listOf("Evan Call"), filterStaffGroups(groups, "music").map { it.first().name })
        assertTrue(filterStaffGroups(groups, "zzz").isEmpty())
    }

    @Test
    fun `category empty copy, search message and lazy keys stay stable and distinct`() {
        assertEquals("No staff listed", emptyCopyFor(CreditsTab.STAFF).title)
        assertEquals("No cast listed", emptyCopyFor(CreditsTab.CAST).title)
        assertEquals("No production details listed", emptyCopyFor(CreditsTab.PRODUCTION).title)
        assertTrue(emptyCopyFor(CreditsTab.CAST).message.contains("characters or voice actors"))
        assertEquals("No credits match \"evan\".", creditsSearchEmptyMessage("  evan  "))
        assertEquals(listOf("Main Staff", "Cast", "Production"), CreditsTab.entries.map { it.label })

        val staffA = listOf(StaffCredit(name = "Kanehito Yamada", role = "Original Story"))
        val staffB = listOf(StaffCredit(name = "Evan Call", role = "Music"))
        assertEquals(staffGroupKey(0, staffA), staffGroupKey(3, staffA))
        assertNotEquals(staffGroupKey(0, staffA), staffGroupKey(1, staffB))

        val characterA = CharacterCredit(name = "Frieren", remoteId = 55)
        val characterB = CharacterCredit(name = "Himmel", remoteId = 56)
        assertNotEquals(castCharacterKey(0, characterA), castCharacterKey(1, characterB))
        val vaA = VoiceActorCredit(name = "Atsumi Tanezaki", remoteId = 101)
        val vaB = VoiceActorCredit(name = "Mallorie Rodak", remoteId = 202)
        assertNotEquals(voiceActorKey(characterA, vaA, 0), voiceActorKey(characterA, vaB, 1))
        assertNotEquals(productionStudioKey("Madhouse"), productionStudioKey("MAPPA"))
    }

    @Test
    fun `credits subtitle is the preferred anime title only`() {
        val anime = Anime(
            id = 1L,
            title = "Sousou no Frieren",
            englishTitle = "Frieren: Beyond Journey's End",
            sourceProvider = Provider.ANILIST,
        )
        assertEquals(anime.preferredTitle, creditsSubtitle(anime))
    }
}
