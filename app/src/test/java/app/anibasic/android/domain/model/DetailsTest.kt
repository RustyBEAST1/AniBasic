package app.anibasic.android.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsTest {

    // ---- RelatedAnime -------------------------------------------------------------------------

    @Test
    fun `relation labels are humanised from provider enum values`() {
        fun label(type: String) = RelatedAnime(relationType = type, title = "X").relationLabel
        assertEquals("Sequel", label("SEQUEL"))
        assertEquals("Prequel", label("PREQUEL"))
        assertEquals("Side Story", label("SIDE_STORY"))
        assertEquals("Alternative", label("ALTERNATIVE"))
        assertEquals("Summary", label("SUMMARY"))
        assertEquals("Parent", label("PARENT"))
        assertEquals("Spin Off", label("SPIN_OFF"))
        assertEquals("Related", label(""))
    }

    @Test
    fun `related items can only be opened when a positive AniList id exists`() {
        assertTrue(RelatedAnime(relationType = "SEQUEL", anilistId = 154587, title = "Frieren S2").canOpen)
        assertFalse(RelatedAnime(relationType = "SEQUEL", anilistId = null, malId = 1, title = "No AniList id").canOpen)
        assertFalse(RelatedAnime(relationType = "SEQUEL", anilistId = 0, title = "Zero id").canOpen)
        assertFalse(RelatedAnime(relationType = "SEQUEL", anilistId = -3, title = "Negative id").canOpen)
    }

    // ---- TrailerInfo --------------------------------------------------------------------------

    @Test
    fun `youtube trailer builds a watch url and falls back to YouTube's own thumbnail`() {
        val trailer = TrailerInfo(id = "b7SgLqN0HrE", site = "youtube", thumbnailUrl = null)
        assertEquals("b7SgLqN0HrE", trailer.youtubeId)
        assertEquals("https://www.youtube.com/watch?v=b7SgLqN0HrE", trailer.watchUrl)
        assertEquals("https://img.youtube.com/vi/b7SgLqN0HrE/hqdefault.jpg", trailer.previewImageUrl)
        assertTrue(trailer.isPlayable)
    }

    @Test
    fun `provider thumbnail is preferred over the YouTube fallback`() {
        val trailer = TrailerInfo(id = "abc123", site = "YouTube", thumbnailUrl = "https://img.example.com/t.jpg")
        assertEquals("https://img.example.com/t.jpg", trailer.previewImageUrl)
    }

    @Test
    fun `non-youtube or incomplete trailers are not playable`() {
        val otherSite = TrailerInfo(id = "abc123", site = "vimeo", thumbnailUrl = "https://img.example.com/t.jpg")
        assertNull(otherSite.youtubeId)
        assertNull(otherSite.watchUrl)
        assertEquals("https://img.example.com/t.jpg", otherSite.previewImageUrl)
        assertFalse(otherSite.isPlayable)

        val noTrailer = TrailerInfo()
        assertNull(noTrailer.youtubeId)
        assertNull(noTrailer.watchUrl)
        assertNull(noTrailer.previewImageUrl)
        assertFalse(noTrailer.isPlayable)

        val blankId = TrailerInfo(id = "  ", site = "youtube")
        assertNull(blankId.youtubeId)
        assertNull(blankId.watchUrl)
        assertFalse(blankId.isPlayable)
    }

    // ---- AnimeDetailsExtras -------------------------------------------------------------------

    private val director = StaffCredit(name = "Keiichiro Saito", role = "Director")
    private val originalCreator = StaffCredit(name = "Kanehito Yamada", role = "Original Story")
    private val characterDesigner = StaffCredit(name = "Reiko Nagasawa", role = "Character Design")
    private val composer = StaffCredit(name = "Evan Call", role = "Music")

    @Test
    fun `authors are picked from writing and original-creator staff roles`() {
        val extras = AnimeDetailsExtras(
            staff = listOf(director, originalCreator, characterDesigner, composer),
        )
        assertEquals(listOf(originalCreator), extras.authors)
        assertEquals(listOf(director, characterDesigner, composer), extras.otherStaff)
    }

    @Test
    fun `authors recognise story creator author manga and novel roles`() {
        val roles = listOf(
            "Original Creator",
            "Original Story & Art",
            "Story",
            "Creator",
            "Author",
            "Manga",
            "Light Novel",
        )
        val extras = AnimeDetailsExtras(staff = roles.mapIndexed { index, role -> StaffCredit(name = "P$index", role = role) })
        assertEquals(roles.size, extras.authors.size)
        assertTrue(extras.otherStaff.isEmpty())
    }

    @Test
    fun `empty extras are detected`() {
        assertTrue(AnimeDetailsExtras().isEmpty)
        assertFalse(AnimeDetailsExtras(sourceMaterial = "Manga").isEmpty)
        assertFalse(AnimeDetailsExtras(trailer = TrailerInfo(id = "x", site = "youtube")).isEmpty)
        assertFalse(AnimeDetailsExtras(relations = listOf(RelatedAnime("SEQUEL", 1, title = "X"))).isEmpty)
    }

    @Test
    fun `mergeFrom keeps existing data when fresh data is missing and replaces it when present`() {
        val oldTrailer = TrailerInfo(id = "old", site = "youtube")
        val newTrailer = TrailerInfo(id = "new", site = "youtube")
        val cached = AnimeDetailsExtras(
            relations = listOf(RelatedAnime("SEQUEL", 2, title = "Cached sequel")),
            characters = listOf(CharacterCredit("Frieren", "MAIN")),
            staff = listOf(originalCreator, director),
            trailer = oldTrailer,
            sourceMaterial = "Manga",
            externalLinks = listOf(ExternalLink("Official Site", "https://example.com")),
        )

        // A fresh fetch without extras (for example Manga only) must not wipe cached details.
        val kept = cached.mergeFrom(AnimeDetailsExtras())
        assertEquals(cached, kept)

        // Fresh values win where they exist, while a missing trailer keeps the cached one.
        val fresh = AnimeDetailsExtras(
            staff = listOf(characterDesigner),
            trailer = null,
            sourceMaterial = "Light novel",
        )
        val merged = cached.mergeFrom(fresh)
        assertEquals(listOf(characterDesigner), merged.staff)
        assertEquals(oldTrailer, merged.trailer)
        assertEquals("Light novel", merged.sourceMaterial)
        assertEquals(cached.relations, merged.relations)
        assertEquals(cached.characters, merged.characters)
        assertEquals(cached.externalLinks, merged.externalLinks)

        assertEquals(newTrailer, cached.mergeFrom(AnimeDetailsExtras(trailer = newTrailer)).trailer)
    }

    // ---- Ranking / favourite chips ------------------------------------------------------------

    @Test
    fun `ranking chips use only provider numbers and match the title's season`() {
        val extras = AnimeDetailsExtras(
            rankings = listOf(
                AnimeRanking(rank = 12, type = "RATED", season = "SPRING", year = 2024, allTime = false),
                AnimeRanking(rank = 2, type = "RATED", season = "FALL", year = 2023, allTime = false),
                AnimeRanking(rank = 18, type = "RATED", allTime = true),
                AnimeRanking(rank = 4, type = "POPULARITY", allTime = true),
                AnimeRanking(rank = 0, type = "RATED", season = "FALL", year = 2023),
            ),
            favourites = 123456,
        )

        val chips = extras.rankingChips(releaseYear = 2023, season = AnimeSeason.FALL)
        assertEquals(
            listOf("#2 of Fall 2023", "#18 Globally", "#4 Most Popular", "123,456 Favourites"),
            chips.map { it.label },
        )
        assertTrue(chips.all { it.description.isNotBlank() })
    }

    @Test
    fun `unavailable or mismatched rankings are omitted instead of invented`() {
        assertTrue(AnimeDetailsExtras().rankingChips(2023, AnimeSeason.FALL).isEmpty())

        // A seasonal rank for another year must not be shown against this title.
        val mismatched = AnimeDetailsExtras(
            rankings = listOf(AnimeRanking(rank = 3, type = "RATED", season = "FALL", year = 2022, allTime = false)),
            favourites = 0,
        )
        assertTrue(mismatched.rankingChips(2023, AnimeSeason.FALL).isEmpty())

        val globalOnly = AnimeDetailsExtras(
            rankings = listOf(AnimeRanking(rank = 9, type = "RATED", allTime = true)),
        )
        assertEquals(listOf("#9 Globally"), globalOnly.rankingChips(2023, AnimeSeason.FALL).map { it.label })
    }

    // ---- Source labels and serialization ------------------------------------------------------

    @Test
    fun `media source labels cover AniList enum values`() {
        assertEquals("Manga", mediaSourceLabel("MANGA"))
        assertEquals("Original work", mediaSourceLabel("ORIGINAL"))
        assertEquals("Light novel", mediaSourceLabel("LIGHT_NOVEL"))
        assertEquals("Visual novel", mediaSourceLabel("visual_novel"))
        assertEquals("Video game", mediaSourceLabel("VIDEO_GAME"))
        assertEquals("Web novel", mediaSourceLabel("WEB_NOVEL"))
        assertEquals("Multimedia project", mediaSourceLabel("MULTIMEDIA_PROJECT"))
        assertEquals("Picture book", mediaSourceLabel("PICTURE_BOOK"))
        // Unknown non-blank values are passed through unchanged instead of invented.
        assertEquals("STAGE_PLAY", mediaSourceLabel("STAGE_PLAY"))
        assertEquals("Stage play", mediaSourceLabel("Stage play"))
        assertNull(mediaSourceLabel(null))
        assertNull(mediaSourceLabel("   "))
    }

    @Test
    fun `extras round-trip through JSON for Room persistence`() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val extras = AnimeDetailsExtras(
            relations = listOf(
                RelatedAnime(
                    relationType = "SEQUEL",
                    anilistId = 160000,
                    malId = 55000,
                    title = "Frieren Season 2",
                    format = "TV",
                    releaseYear = 2026,
                    episodeCount = 12,
                    averageRating = 8.9,
                    posterImage = "https://img.example.com/rel.jpg",
                    airingStatus = "Airing",
                ),
            ),
            characters = listOf(
                CharacterCredit(
                    name = "Frieren",
                    role = "MAIN",
                    imageUrl = "https://img.example.com/f.jpg",
                    voiceActors = listOf(
                        VoiceActorCredit(name = "Atsumi Tanezaki", language = "Japanese", imageUrl = "https://img.example.com/va.jpg"),
                    ),
                ),
            ),
            staff = listOf(originalCreator, director),
            trailer = TrailerInfo(id = "b7SgLqN0HrE", site = "youtube", thumbnailUrl = "https://img.example.com/t.jpg"),
            sourceMaterial = "Manga",
            externalLinks = listOf(ExternalLink("Official Site", "https://frieren.jp", "streaming")),
            rankings = listOf(
                AnimeRanking(rank = 2, type = "RATED", season = "FALL", year = 2023, allTime = false),
                AnimeRanking(rank = 18, type = "RATED", allTime = true),
            ),
            favourites = 123456,
        )
        val encoded = json.encodeToString(extras)
        val decoded = json.decodeFromString<AnimeDetailsExtras>(encoded)
        assertEquals(extras, decoded)
        // Unknown keys from future schema versions must not break existing rows.
        val tolerant = json.decodeFromString<AnimeDetailsExtras>("""{"relations":[],"futureField":42}""")
        assertTrue(tolerant.isEmpty)
    }
}
