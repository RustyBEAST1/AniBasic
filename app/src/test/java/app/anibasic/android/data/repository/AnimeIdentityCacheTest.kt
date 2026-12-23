package app.anibasic.android.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.Provider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AnimeIdentityCacheTest {

    private lateinit var database: AniBasicDatabase
    private lateinit var repository: AnimeRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AniBasicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnimeRepositoryImpl(database, database.animeDao(), emptyMap())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `cross provider alias match with corroborating metadata reuses one row`() = runBlocking {
        val existing = repository.cacheAnime(
            Anime(
                anilistId = 16498,
                title = "Shingeki no Kyojin",
                alternativeTitles = listOf("Attack on Titan"),
                releaseYear = 2013,
                format = AnimeFormat.TV,
                episodeCount = 25,
                studios = listOf("Wit Studio"),
                sourceProvider = Provider.ANILIST,
            ),
        )

        val incoming = repository.cacheAnime(
            Anime(
                kitsuId = "kitsu-1",
                title = "Attack on Titan",
                releaseYear = 2013,
                format = AnimeFormat.TV,
                sourceProvider = Provider.KITSU,
            ),
        )

        assertEquals(existing.id, incoming.id)
        val rows = database.animeDao().getAll()
        assertEquals(1, rows.size)
        assertEquals(16498, rows.single().anilistId)
        assertEquals("kitsu-1", rows.single().kitsuId)
        // The previous canonical title is preserved as an alias instead of being dropped.
        assertTrue("Shingeki no Kyojin" in rows.single().alternativeTitles)
        assertTrue("Attack on Titan" !in rows.single().alternativeTitles)
    }

    @Test
    fun `alternative title overlap without corroborating metadata creates a separate row`() = runBlocking {
        repository.cacheAnime(
            Anime(
                anilistId = 1,
                title = "Shingeki no Kyojin",
                alternativeTitles = listOf("Attack on Titan"),
                releaseYear = 2013,
                format = AnimeFormat.TV,
                episodeCount = 25,
                studios = listOf("Wit Studio"),
                sourceProvider = Provider.ANILIST,
            ),
        )

        repository.cacheAnime(
            Anime(
                malId = 2,
                title = "Attack on Titan",
                releaseYear = 2013,
                format = AnimeFormat.UNKNOWN,
                sourceProvider = Provider.MYANIMELIST,
            ),
        )

        assertEquals(2, database.animeDao().getAll().size)
    }

    @Test
    fun `punctuation and case variants of a primary title reuse one row`() = runBlocking {
        val first = repository.cacheAnime(
            Anime(
                anilistId = 31240,
                title = "Re:Zero - Starting Life in Another World",
                releaseYear = 2016,
                sourceProvider = Provider.ANILIST,
            ),
        )

        val second = repository.cacheAnime(
            Anime(
                kitsuId = "rezero",
                title = "re zero starting life in another world",
                releaseYear = 2016,
                sourceProvider = Provider.KITSU,
            ),
        )

        assertEquals(first.id, second.id)
        val rows = database.animeDao().getAll()
        assertEquals(1, rows.size)
        assertEquals("rezero", rows.single().kitsuId)
    }

    @Test
    fun `conflicting provider ids with identical titles are kept as separate rows`() = runBlocking {
        repository.cacheAnime(
            Anime(
                anilistId = 100,
                title = "Fullmetal Alchemist",
                releaseYear = 2003,
                format = AnimeFormat.TV,
                sourceProvider = Provider.ANILIST,
            ),
        )

        repository.cacheAnime(
            Anime(
                anilistId = 200,
                malId = 500,
                title = "Fullmetal Alchemist",
                releaseYear = 2003,
                format = AnimeFormat.TV,
                sourceProvider = Provider.MYANIMELIST,
            ),
        )

        val rows = database.animeDao().getAll()
        assertEquals(2, rows.size)
        assertEquals(setOf(100, 200), rows.mapNotNull { it.anilistId }.toSet())
    }

    @Test
    fun `provider id owned by another row is not attached during merge`() = runBlocking {
        repository.cacheAnime(
            Anime(
                anilistId = 100,
                title = "Alpha Show",
                sourceProvider = Provider.ANILIST,
            ),
        )
        repository.cacheAnime(
            Anime(
                kitsuId = "owned-kitsu",
                title = "Beta Show",
                sourceProvider = Provider.KITSU,
            ),
        )

        repository.cacheAnime(
            Anime(
                anilistId = 100,
                kitsuId = "owned-kitsu",
                title = "Alpha Show",
                sourceProvider = Provider.ANILIST,
            ),
        )

        val rows = database.animeDao().getAll()
        assertEquals(2, rows.size)
        val alpha = rows.single { it.title == "Alpha Show" }
        val beta = rows.single { it.title == "Beta Show" }
        assertNull(alpha.kitsuId)
        assertEquals("owned-kitsu", beta.kitsuId)
    }
}
