package app.anibasic.android.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.anibasic.android.core.getOrThrow
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryRepositoryProgressTest {

    private lateinit var database: AniBasicDatabase
    private lateinit var repository: LibraryRepositoryImpl

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AniBasicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LibraryRepositoryImpl(
            animeRepository = AnimeRepositoryImpl(database, database.animeDao(), emptyMap()),
            database = database,
            libraryDao = database.libraryDao(),
            episodeProgressDao = database.episodeProgressDao(),
            favouriteDao = database.favouriteDao(),
            connectedAccountDao = database.connectedAccountDao(),
            syncStateDao = database.syncStateDao(),
            coordinator = LibraryMutationCoordinator(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun addAnime(
        anilistId: Int,
        episodes: Int?,
        status: TrackingStatus = TrackingStatus.WATCHING,
        currentEpisode: Int = 0,
    ): Long {
        val anime = Anime(
            anilistId = anilistId,
            title = "Show $anilistId",
            episodeCount = episodes,
            sourceProvider = Provider.ANILIST,
        )
        return repository.addAnime(anime = anime, status = status, currentEpisode = currentEpisode).getOrThrow().animeId
    }

    @Test
    fun `decrementing a completed title reopens it and clears finish date`() = runBlocking {
        val animeId = addAnime(anilistId = 101, episodes = 12, currentEpisode = 12)
        val completed = repository.setProgress(animeId, 12).getOrThrow()
        assertEquals(TrackingStatus.COMPLETED, completed.status)
        assertNotNull(completed.finishDate)

        val reopened = repository.decrementEpisode(animeId).getOrThrow()

        assertEquals(11, reopened.currentEpisode)
        assertEquals(TrackingStatus.WATCHING, reopened.status)
        assertNull(reopened.finishDate)
        assertEquals(11, database.episodeProgressDao().observeForAnime(animeId).first().size)
    }

    @Test
    fun `setting progress below total after completion reopens the entry`() = runBlocking {
        val animeId = addAnime(anilistId = 102, episodes = 10, status = TrackingStatus.COMPLETED)
        assertNotNull(database.libraryDao().getByAnimeId(animeId)!!.finishDate)

        repository.setProgress(animeId, 8).getOrThrow()

        val entry = database.libraryDao().getByAnimeId(animeId)!!.toDomain()
        assertEquals(8, entry.currentEpisode)
        assertEquals(TrackingStatus.WATCHING, entry.status)
        assertNull(entry.finishDate)
    }

    @Test
    fun `changing status away from completed clears finish date`() = runBlocking {
        val animeId = addAnime(anilistId = 103, episodes = 12, status = TrackingStatus.COMPLETED)
        assertNotNull(database.libraryDao().getByAnimeId(animeId)!!.finishDate)

        repository.updateStatus(animeId, TrackingStatus.WATCHING).getOrThrow()

        val entry = database.libraryDao().getByAnimeId(animeId)!!.toDomain()
        assertEquals(TrackingStatus.WATCHING, entry.status)
        assertNull(entry.finishDate)
    }
}
