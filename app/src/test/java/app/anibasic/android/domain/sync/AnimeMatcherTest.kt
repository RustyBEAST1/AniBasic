package app.anibasic.android.domain.sync

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeMatcherTest {

    @Test
    fun `provider id match wins across providers`() {
        val local = anime(id = 4L, anilistId = 100, malId = 52991, title = "Sousou no Frieren")
        val remote = RemoteTrack(
            provider = Provider.MYANIMELIST,
            remoteAnimeId = "999",
            remoteEntryId = "e1",
            anime = anime(malId = 52991, title = "Completely Different Title"),
            status = TrackingStatus.WATCHING,
            progress = 3,
        )

        assertTrue(AnimeMatcher.matches(remote, local, Provider.MYANIMELIST))
    }

    @Test
    fun `provider id conflict vetoes title matching`() {
        val local = anime(anilistId = 100, title = "Fullmetal Alchemist", releaseYear = 2003, format = AnimeFormat.TV)
        val incoming = anime(anilistId = 200, title = "Fullmetal Alchemist", releaseYear = 2003, format = AnimeFormat.TV)

        assertTrue(AnimeMatcher.hasProviderIdConflict(local, incoming))
        assertFalse(AnimeMatcher.matchesCatalog(local, incoming))
    }

    @Test
    fun `provider id conflict vetoes external id overlap on another provider`() {
        val first = anime(anilistId = 100, malId = 500, title = "Same Title")
        val second = anime(anilistId = 200, malId = 500, title = "Same Title")

        assertFalse(AnimeMatcher.externalIdsOverlap(first, second))
    }

    @Test
    fun `exact normalized primary titles match case punctuation and ampersand variants`() {
        val first = anime(title = "Re:Zero - Starting Life in Another World")
        val second = anime(title = "re zero starting life in another world")
        val amp = anime(title = "Rock & Roll")
        val and = anime(title = "Rock and Roll")

        assertTrue(AnimeMatcher.matchesCatalog(first, second))
        assertTrue(AnimeMatcher.matchesCatalog(amp, and))
    }

    @Test
    fun `normalized primary titles match non latin japanese titles`() {
        val first = anime(title = "進撃の巨人")
        val second = anime(title = "進撃の巨人")

        assertTrue(AnimeMatcher.matchesCatalog(first, second))
    }

    @Test
    fun `primary title match is rejected when known years conflict`() {
        val first = anime(title = "Fullmetal Alchemist", releaseYear = 2003)
        val second = anime(title = "Fullmetal Alchemist", releaseYear = 2009)

        assertFalse(AnimeMatcher.matchesCatalog(first, second))
    }

    @Test
    fun `primary title match allows an unknown year`() {
        val first = anime(title = "Fullmetal Alchemist", releaseYear = 2003)
        val second = anime(title = "Fullmetal Alchemist", releaseYear = null)

        assertTrue(AnimeMatcher.matchesCatalog(first, second))
    }

    @Test
    fun `alternative title overlap alone does not merge unrelated anime`() {
        val existing = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.TV,
            episodeCount = 25,
            studios = listOf("Wit Studio"),
        )
        // Same year, but no format/episode/studio signal to corroborate the alias.
        val incoming = anime(
            title = "Attack on Titan",
            alternativeTitles = emptyList(),
            releaseYear = 2013,
            format = AnimeFormat.UNKNOWN,
        )

        assertFalse(AnimeMatcher.matchesCatalog(existing, incoming))
    }

    @Test
    fun `alternative title match requires known equal year`() {
        val existing = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.TV,
            episodeCount = 25,
            studios = listOf("Wit Studio"),
        )
        val incoming = anime(
            title = "Attack on Titan",
            releaseYear = null,
            format = AnimeFormat.TV,
            episodeCount = 25,
            studios = listOf("Wit Studio"),
        )

        assertFalse(AnimeMatcher.matchesCatalog(existing, incoming))
    }

    @Test
    fun `alternative title match succeeds with equal year and corroborating format`() {
        val existing = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.TV,
        )
        val incoming = anime(
            title = "Attack on Titan",
            releaseYear = 2013,
            format = AnimeFormat.TV,
        )

        assertTrue(AnimeMatcher.matchesCatalog(existing, incoming))
    }

    @Test
    fun `alternative title match succeeds with equal year and corroborating episode count or studio`() {
        val existing = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.UNKNOWN,
            episodeCount = 25,
        )
        val sameEpisodes = anime(
            title = "Attack on Titan",
            releaseYear = 2013,
            episodeCount = 25,
        )
        val sameStudio = anime(
            title = "Attack on Titan",
            releaseYear = 2013,
            studios = emptyList(),
        )
        val existingWithStudio = existing.copy(studios = listOf("Wit Studio"))
        val incomingWithStudio = sameStudio.copy(studios = listOf("WIT STUDIO"))

        assertTrue(AnimeMatcher.matchesCatalog(existing, sameEpisodes))
        assertTrue(AnimeMatcher.matchesCatalog(existingWithStudio, incomingWithStudio))
    }

    @Test
    fun `alternative title match rejects conflicting known formats`() {
        val existing = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.TV,
        )
        val incoming = anime(
            title = "Attack on Titan",
            releaseYear = 2013,
            format = AnimeFormat.MOVIE,
        )

        assertFalse(AnimeMatcher.matchesCatalog(existing, incoming))
    }

    @Test
    fun `unsafe fuzzy title containment is not treated as a match`() {
        val first = anime(title = "Attack on Titan", releaseYear = 2013, format = AnimeFormat.TV)
        val sequel = anime(title = "Attack on Titan Final Season", releaseYear = 2013, format = AnimeFormat.TV)

        assertFalse(AnimeMatcher.matchesCatalog(first, sequel))
    }

    @Test
    fun `match rank prefers primary title over corroborated alias`() {
        val target = anime(title = "Attack on Titan", releaseYear = 2013, format = AnimeFormat.TV)
        val primaryMatch = anime(title = "attack on titan", releaseYear = 2013, format = AnimeFormat.TV)
        val aliasMatch = anime(
            title = "Shingeki no Kyojin",
            alternativeTitles = listOf("Attack on Titan"),
            releaseYear = 2013,
            format = AnimeFormat.TV,
        )
        val unrelated = anime(title = "Berserk", releaseYear = 2013, format = AnimeFormat.TV)

        assertEquals(0, AnimeMatcher.matchRank(target, primaryMatch))
        assertEquals(1, AnimeMatcher.matchRank(target, aliasMatch))
        assertEquals(2, AnimeMatcher.matchRank(target, unrelated))
    }

    @Test
    fun `candidate needles include tokens from aliases and are deterministic`() {
        val target = anime(
            title = "Re:Zero",
            alternativeTitles = listOf("Re Zero", "Zero Kara Hajimeru"),
        )

        assertEquals(listOf("zero", "hajimeru"), AnimeMatcher.candidateTitleNeedles(target))
    }

    private fun anime(
        id: Long = 0L,
        anilistId: Int? = null,
        malId: Int? = null,
        kitsuId: String? = null,
        title: String,
        alternativeTitles: List<String> = emptyList(),
        releaseYear: Int? = null,
        format: AnimeFormat = AnimeFormat.UNKNOWN,
        episodeCount: Int? = null,
        studios: List<String> = emptyList(),
    ): Anime = Anime(
        id = id,
        anilistId = anilistId,
        malId = malId,
        kitsuId = kitsuId,
        title = title,
        alternativeTitles = alternativeTitles,
        releaseYear = releaseYear,
        format = format,
        episodeCount = episodeCount,
        studios = studios,
    )
}
