package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeRanking
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsPresentationTest {

    private fun sampleAnime(
        title: String = "Frieren: Beyond Journey's End",
        englishTitle: String? = "Frieren: Beyond Journey's End (English)",
        japaneseTitle: String? = "葬送のフリーレン",
        alternativeTitles: List<String> = emptyList(),
        averageRating: Double? = 8.42,
        sourceProvider: Provider = Provider.ANILIST,
        extras: AnimeDetailsExtras = AnimeDetailsExtras(),
        studios: List<String> = listOf("Madhouse"),
        genres: List<String> = listOf("Adventure", "Drama"),
        tags: List<String> = emptyList(),
        format: AnimeFormat = AnimeFormat.TV,
        season: AnimeSeason = AnimeSeason.FALL,
        releaseYear: Int? = 2023,
        episodeCount: Int? = 28,
        airingStatus: AiringStatus = AiringStatus.FINISHED,
        imdbId: String? = "tt22248376",
    ): Anime = Anime(
        title = title,
        englishTitle = englishTitle,
        japaneseTitle = japaneseTitle,
        alternativeTitles = alternativeTitles,
        averageRating = averageRating,
        sourceProvider = sourceProvider,
        extras = extras,
        studios = studios,
        genres = genres,
        tags = tags,
        format = format,
        season = season,
        releaseYear = releaseYear,
        episodeCount = episodeCount,
        airingStatus = airingStatus,
        imdbId = imdbId,
    )

    @Test
    fun `hero eyebrow uses season year and plural episode count`() {
        assertEquals("FALL 2023 \u00B7 28 EPS", detailsHeroEyebrow(sampleAnime()))
    }

    @Test
    fun `hero eyebrow handles singular episode and missing season`() {
        assertEquals(
            "1997 \u00B7 1 EP",
            detailsHeroEyebrow(
                sampleAnime(season = AnimeSeason.UNKNOWN, releaseYear = 1997, episodeCount = 1),
            ),
        )
    }

    @Test
    fun `hero eyebrow falls back to format and omits unknown values`() {
        assertEquals(
            "MOVIE",
            detailsHeroEyebrow(
                sampleAnime(
                    format = AnimeFormat.MOVIE,
                    season = AnimeSeason.UNKNOWN,
                    releaseYear = null,
                    episodeCount = null,
                ),
            ),
        )
        assertNull(
            detailsHeroEyebrow(
                sampleAnime(
                    format = AnimeFormat.UNKNOWN,
                    season = AnimeSeason.UNKNOWN,
                    releaseYear = null,
                    episodeCount = null,
                ),
            ),
        )
    }

    @Test
    fun `alternate title prefers a different non-Japanese title`() {
        val anime = sampleAnime(
            englishTitle = "Frieren: Beyond Journey's End (English)",
            alternativeTitles = listOf("Frieren", "葬送のフリーレン"),
        )
        assertEquals("Frieren: Beyond Journey's End (English)", detailsAlternateTitle(anime))
    }

    @Test
    fun `alternate title skips duplicates, blanks and native Japanese script`() {
        val duplicate = sampleAnime(
            englishTitle = "Frieren: Beyond Journey's End",
            alternativeTitles = listOf("  ", "葬送のフリーレン", "Frieren"),
        )
        assertEquals("Frieren", detailsAlternateTitle(duplicate))

        val none = sampleAnime(
            englishTitle = "Frieren: Beyond Journey's End",
            alternativeTitles = listOf("葬送のフリーレン", "ソーサラー"),
        )
        assertNull(detailsAlternateTitle(none))
    }

    @Test
    fun `japanese script guard recognises kana and kanji but not latin text`() {
        assertTrue("葬送のフリーレン".containsJapaneseScript())
        assertTrue("フリーレン".containsJapaneseScript())
        assertFalse("Frieren: Beyond Journey's End".containsJapaneseScript())
        assertFalse("".containsJapaneseScript())
    }

    @Test
    fun `score is absent without a real provider rating`() {
        assertNull(detailsScore(sampleAnime(averageRating = null)))
    }

    @Test
    fun `score is labelled with the provider and keeps all-time rated rank only`() {
        val rankings = listOf(
            AnimeRanking(rank = 12, type = "RATED", allTime = true),
            AnimeRanking(rank = 4, type = "rated", allTime = true),
            AnimeRanking(rank = 1, type = "POPULARITY", allTime = true),
            AnimeRanking(rank = 2, type = "RATED", allTime = false),
            AnimeRanking(rank = 0, type = "RATED", allTime = true),
        )
        val score = detailsScore(
            sampleAnime(
                averageRating = 8.42,
                sourceProvider = Provider.MYANIMELIST,
                extras = AnimeDetailsExtras(rankings = rankings),
            ),
        )
        assertEquals("8.4", score?.value)
        assertEquals("MyAnimeList", score?.sourceLabel)
        assertEquals("Global #4", score?.rankLabel)
        assertEquals("Rated 8.4 out of 10 by MyAnimeList, global rank 4", score?.description)
    }

    @Test
    fun `score omits global rank when provider supplied none`() {
        val score = detailsScore(
            sampleAnime(
                sourceProvider = Provider.KITSU,
                extras = AnimeDetailsExtras(
                    rankings = listOf(
                        AnimeRanking(rank = 3, type = "POPULARITY", allTime = true),
                        AnimeRanking(rank = 2, type = "RATED", allTime = false),
                    ),
                ),
            ),
        )
        assertEquals("8.4", score?.value)
        assertEquals("Kitsu", score?.sourceLabel)
        assertNull(score?.rankLabel)
        assertEquals("Rated 8.4 out of 10 by Kitsu", score?.description)
    }

    @Test
    fun `meta chips use real status, first studio and first genre only`() {
        val chips = detailsMetaChips(
            sampleAnime(
                studios = listOf("  Madhouse  ", "Another Studio"),
                genres = listOf("Adventure", "Drama"),
            ),
        )
        assertEquals(
            listOf(
                DetailsMetaChip("Finished", "Finished", DetailsMetaKind.STATUS),
                DetailsMetaChip("Madhouse", "Studio: Madhouse", DetailsMetaKind.STUDIO),
                DetailsMetaChip("Adventure", "Genre: Adventure", DetailsMetaKind.GENRE),
            ),
            chips,
        )
    }

    @Test
    fun `meta chips omit unknown status and blank studio or genre`() {
        assertTrue(
            detailsMetaChips(
                sampleAnime(
                    airingStatus = AiringStatus.UNKNOWN,
                    studios = listOf(" ", ""),
                    genres = emptyList(),
                ),
            ).isEmpty(),
        )
    }

    @Test
    fun `tag list trims, removes blanks and de-duplicates genres before tags`() {
        assertEquals(
            listOf("Adventure", "Drama", "Fantasy", "Magic"),
            detailsTagList(
                genres = listOf(" Adventure ", "Drama", "", "adventure"),
                tags = listOf("Drama", "Fantasy", "  ", "Magic"),
            ),
        )
    }

    @Test
    fun `visible tags collapse to five and expand to the full real list`() {
        val tags = listOf("One", "Two", "Three", "Four", "Five", "Six", "Seven")
        assertEquals(listOf("One", "Two", "Three", "Four", "Five"), detailsVisibleTags(tags, expanded = false))
        assertEquals(tags, detailsVisibleTags(tags, expanded = true))
        assertEquals(listOf("One", "Two"), detailsVisibleTags(tags, expanded = false, collapsedCount = 2))
        assertTrue(detailsVisibleTags(tags, expanded = false, collapsedCount = 0).isEmpty())
    }

    @Test
    fun `tag toggle appears only when tags exceed the collapsed count`() {
        assertNull(detailsTagToggleLabel(totalTags = 4, expanded = false))
        assertNull(detailsTagToggleLabel(totalTags = 5, expanded = false))
        assertEquals("Show more", detailsTagToggleLabel(totalTags = 6, expanded = false))
        assertEquals("Show less", detailsTagToggleLabel(totalTags = 6, expanded = true))
        assertEquals("Show more", detailsTagToggleLabel(totalTags = 4, expanded = false, collapsedCount = 3))
        assertEquals("Show more", detailsTagToggleLabel(totalTags = 3, expanded = false, collapsedCount = 0))
        assertNull(detailsTagToggleLabel(totalTags = 0, expanded = false, collapsedCount = 0))
    }

    @Test
    fun `credits gate follows real staff, characters and studios`() {
        assertFalse(detailsHasCredits(sampleAnime(studios = emptyList())))
        assertTrue(detailsHasCredits(sampleAnime(studios = listOf("Madhouse"))))
        assertTrue(
            detailsHasCredits(
                sampleAnime(
                    studios = emptyList(),
                    extras = AnimeDetailsExtras(staff = listOf(StaffCredit("Kanehito Yamada", "Original Story"))),
                ),
            ),
        )
        assertTrue(
            detailsHasCredits(
                sampleAnime(
                    studios = emptyList(),
                    extras = AnimeDetailsExtras(characters = listOf(CharacterCredit("Frieren"))),
                ),
            ),
        )
    }

    @Test
    fun `status hints keep the existing copy for every tracking status`() {
        assertEquals("Watching it now", detailsStatusHint(TrackingStatus.WATCHING))
        assertEquals("Finished the whole thing", detailsStatusHint(TrackingStatus.COMPLETED))
        assertEquals("Saved to watch later", detailsStatusHint(TrackingStatus.PLANNING))
        assertEquals("Paused for now", detailsStatusHint(TrackingStatus.ON_HOLD))
        assertEquals("Stopped watching", detailsStatusHint(TrackingStatus.DROPPED))
    }

    @Test
    fun `facts include every real populated field in stable order`() {
        val facts = detailsFacts(
            sampleAnime(
                tags = listOf("T1", "T2", "T3", "T4", "T5", "T6", "T7"),
                extras = AnimeDetailsExtras(sourceMaterial = "MANGA"),
            ),
        )
        assertEquals(
            listOf(
                DetailsFact("Format", "TV"),
                DetailsFact("Episodes", "28"),
                DetailsFact("Status", "Finished"),
                DetailsFact("Season", "Fall 2023"),
                DetailsFact("Studio", "Madhouse"),
                DetailsFact("Source", "MANGA"),
                DetailsFact("Genres", "Adventure, Drama"),
                DetailsFact("Themes", "T1, T2, T3, T4, T5, T6"),
                DetailsFact("IMDb", "tt22248376"),
                DetailsFact("Catalog", "AniList"),
            ),
            facts,
        )
    }

    @Test
    fun `facts omit absent optional fields and keep catalog plus ongoing episodes`() {
        val facts = detailsFacts(
            sampleAnime(
                format = AnimeFormat.UNKNOWN,
                season = AnimeSeason.UNKNOWN,
                releaseYear = null,
                episodeCount = null,
                airingStatus = AiringStatus.UNKNOWN,
                studios = emptyList(),
                genres = emptyList(),
                tags = emptyList(),
                imdbId = null,
                sourceProvider = Provider.ANILIST,
            ),
        )
        assertEquals(
            listOf(
                DetailsFact("Episodes", "Unknown / ongoing"),
                DetailsFact("Catalog", "AniList"),
            ),
            facts,
        )
    }

    @Test
    fun `related keys prefer the provider id and fall back to the title hash`() {
        assertEquals("rel_0_21", detailsRelatedKey(0, RelatedAnime("SEQUEL", anilistId = 21, title = "Next")))
        val fallback = RelatedAnime("SIDE_STORY", title = "Side")
        assertEquals("rel_3_${"Side".hashCode()}", detailsRelatedKey(3, fallback))
    }

    @Test
    fun `character keys include the position and name`() {
        assertEquals("char_2_Frieren", detailsCharacterKey(2, CharacterCredit(name = "Frieren")))
    }

    @Test
    fun `user-facing constants carry no mojibake or replacement glyphs`() {
        val copy = listOf(
            DETAILS_SYNOPSIS_EMPTY,
            DETAILS_ERROR_FALLBACK,
            DETAILS_TRAILER_SUBTITLE,
            DETAILS_SYNOPSIS_HEADING,
            DETAILS_TAGS_HEADING,
        ).joinToString(" ")
        assertFalse(copy.contains("\u00C3"))
        assertFalse(copy.contains("\u00E2\u20AC"))
        assertFalse(copy.contains("\uFFFD"))
    }
}
