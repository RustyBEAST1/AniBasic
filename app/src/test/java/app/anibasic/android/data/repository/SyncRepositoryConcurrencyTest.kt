package app.anibasic.android.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.ProviderException
import app.anibasic.android.core.getOrThrow
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.entity.AnimeEntity
import app.anibasic.android.data.local.entity.ConnectedAccountEntity
import app.anibasic.android.data.local.entity.EpisodeProgressEntity
import app.anibasic.android.data.local.entity.FavouriteEntity
import app.anibasic.android.data.local.entity.LibraryEntryEntity
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.entity.SyncBaselineEntity
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AuthLaunch
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteAccount
import app.anibasic.android.domain.model.RemoteLibraryDataSource
import app.anibasic.android.domain.model.RemoteListUpdate
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.repository.PreferencesRepository
import app.anibasic.android.domain.sync.SyncPlanner
import app.anibasic.android.domain.sync.TrackSnapshots
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncRepositoryConcurrencyTest {

    lateinit var database: AniBasicDatabase
    private lateinit var coordinator: LibraryMutationCoordinator
    private lateinit var animeRepository: AnimeRepositoryImpl
    private lateinit var libraryRepository: LibraryRepositoryImpl
    private lateinit var syncRepository: SyncRepositoryImpl
    private lateinit var source: GatedRemoteSource
    private lateinit var preferences: FakePreferencesRepository

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AniBasicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        coordinator = LibraryMutationCoordinator()
        animeRepository = AnimeRepositoryImpl(database, database.animeDao(), emptyMap())
        libraryRepository = LibraryRepositoryImpl(
            animeRepository = animeRepository,
            database = database,
            libraryDao = database.libraryDao(),
            episodeProgressDao = database.episodeProgressDao(),
            favouriteDao = database.favouriteDao(),
            connectedAccountDao = database.connectedAccountDao(),
            syncStateDao = database.syncStateDao(),
            coordinator = coordinator,
        )
        source = GatedRemoteSource()
        preferences = FakePreferencesRepository()
        syncRepository = SyncRepositoryImpl(
            database = database,
            coordinator = coordinator,
            animeRepository = animeRepository,
            animeDao = database.animeDao(),
            libraryDao = database.libraryDao(),
            favouriteDao = database.favouriteDao(),
            episodeProgressDao = database.episodeProgressDao(),
            syncStateDao = database.syncStateDao(),
            syncConflictDao = database.syncConflictDao(),
            syncHistoryDao = database.syncHistoryDao(),
            authRepository = FakeAuthRepository(),
            preferencesRepository = preferences,
            remoteSources = mapOf(Provider.ANILIST to source),
            planner = SyncPlanner(),
        )
        database.connectedAccountDao().upsert(
            ConnectedAccountEntity(
                provider = Provider.ANILIST,
                remoteUserId = "u1",
                username = "tester",
                connectedAt = 1L,
            ),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `local edit during gated push is preserved and stays dirty while baseline uses acknowledged remote state`() =
        runBlocking {
            val animeId = seedAnime(anilistId = 101, title = "Push Anime")
            val baselineState = state(progress = 5)
            seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
            seedBaseline(animeId, baselineState)
            source.library = listOf(remoteTrack(101, progress = 5))
            source.gatePush = true

            val syncJob = async(Dispatchers.IO) {
                syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
            }
            source.pushStarted.await()
            // Newer local edit arrives while the network push is in flight.
            libraryRepository.setProgress(animeId, 9).getOrThrow()
            source.allowPush.complete(Unit)
            val outcome = syncJob.await()

            assertEquals(1, outcome.results.single().record.pushedCount)
            assertEquals(8, source.pushed.single().progress)

            val entry = database.libraryDao().getByAnimeId(animeId)!!.toDomain()
            assertEquals(9, entry.currentEpisode)
            assertTrue(Provider.ANILIST in entry.dirtyProviders)

            val baseline = database.syncStateDao().getBaseline(Provider.ANILIST, animeId)!!
            assertEquals(
                TrackSnapshots.fingerprint(TrackSnapshots.normalize(Provider.ANILIST, state(progress = 8))),
                baseline.fingerprint,
            )
        }

    @Test
    fun `successful push clears dirty and records the acknowledged baseline`() = runBlocking {
        val animeId = seedAnime(anilistId = 102, title = "Clean Push")
        seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        // First push for this entry: no remote entry ID exists yet, so the acknowledgment assigns one.
        seedBaseline(animeId, state(progress = 5), remoteEntryId = null)
        source.library = listOf(remoteTrack(102, progress = 5, remoteEntryId = null))

        val outcome = syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()

        assertEquals(1, outcome.results.single().record.pushedCount)
        val entry = database.libraryDao().getByAnimeId(animeId)!!
        assertTrue(entry.dirtyProviders.isEmpty())
        val baseline = database.syncStateDao().getBaseline(Provider.ANILIST, animeId)!!
        assertEquals("entry-ack", baseline.remoteEntryId)
        assertEquals(
            TrackSnapshots.fingerprint(TrackSnapshots.normalize(Provider.ANILIST, state(progress = 8))),
            baseline.fingerprint,
        )
    }

    @Test
    fun `pull does not overwrite a local edit made after planning`() = runBlocking {
        // A is a gated push used to pause the run after the planner has snapshotted both entries.
        val animeA = seedAnime(anilistId = 201, title = "Gate Push")
        seedEntry(animeA, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        seedBaseline(animeA, state(progress = 5))

        // B is planned as PullRemote because its baseline has not changed but the remote row has.
        val animeB = seedAnime(anilistId = 202, title = "Pull Target")
        seedEntry(animeB, state = state(progress = 2), dirty = emptySet())
        seedBaseline(animeB, state(progress = 2))

        source.library = listOf(
            remoteTrack(201, progress = 5),
            remoteTrack(202, progress = 20),
        )
        source.gatePush = true

        val syncJob = async(Dispatchers.IO) {
            syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        }
        source.pushStarted.await()
        libraryRepository.setProgress(animeB, 3).getOrThrow()
        source.allowPush.complete(Unit)
        val outcome = syncJob.await()

        val summary = outcome.results.single()
        assertEquals(1, summary.record.pushedCount)
        assertEquals(0, summary.record.pulledCount)

        val entryB = database.libraryDao().getByAnimeId(animeB)!!.toDomain()
        assertEquals(3, entryB.currentEpisode)
        assertTrue(Provider.ANILIST in entryB.dirtyProviders)
        // The stale PullRemote action must not advance B's baseline to the unapplied remote value.
        val baselineB = database.syncStateDao().getBaseline(Provider.ANILIST, animeB)!!
        assertEquals(
            TrackSnapshots.fingerprint(TrackSnapshots.normalize(Provider.ANILIST, state(progress = 2))),
            baselineB.fingerprint,
        )
    }

    @Test
    fun `deletion during gated push is queued as tombstone and removed on the next sync`() = runBlocking {
        val animeId = seedAnime(anilistId = 301, title = "Delete During Push")
        seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        seedBaseline(animeId, state(progress = 5))
        source.library = listOf(remoteTrack(301, progress = 5))
        source.gatePush = true

        val syncJob = async(Dispatchers.IO) {
            syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        }
        source.pushStarted.await()
        libraryRepository.removeAnime(animeId).getOrThrow()
        source.allowPush.complete(Unit)
        syncJob.await()

        assertNull(database.libraryDao().getByAnimeId(animeId))
        val tombstone = database.syncStateDao().getTombstone(animeId)
        assertNotNull(tombstone)
        assertTrue(Provider.ANILIST in tombstone!!.dirtyProviders)

        // Next sync sees the acknowledged push baseline, so it deletes the remote entry.
        val second = syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        assertEquals(1, second.results.single().record.deletedCount)
        assertEquals(1, source.deleted.size)
        assertNull(database.syncStateDao().getTombstone(animeId))
        assertNull(database.syncStateDao().getBaseline(Provider.ANILIST, animeId))
    }

    @Test
    fun `re-add during gated deletion keeps new local entry dirty and clears remote baseline`() = runBlocking {
        val animeId = seedAnime(anilistId = 302, title = "Readd During Delete")
        val baselineState = state(progress = 5)
        seedBaseline(animeId, baselineState)
        database.syncStateDao().upsertTombstone(
            LibraryTombstoneEntity(
                animeId = animeId,
                dirtyProviders = setOf(Provider.ANILIST),
                deletedAt = 50L,
            ),
        )
        source.library = listOf(remoteTrack(302, progress = 5))
        source.gateDelete = true

        val syncJob = async(Dispatchers.IO) {
            syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        }
        source.deleteStarted.await()
        libraryRepository.addAnime(
            anime = Anime(id = animeId, anilistId = 302, title = "Readd During Delete", sourceProvider = Provider.ANILIST),
            status = TrackingStatus.WATCHING,
            currentEpisode = 7,
        ).getOrThrow()
        source.allowDelete.complete(Unit)
        syncJob.await()

        val entry = database.libraryDao().getByAnimeId(animeId)!!
        assertEquals(7, entry.currentEpisode)
        assertTrue(Provider.ANILIST in entry.dirtyProviders)
        assertNull(database.syncStateDao().getTombstone(animeId))
        assertNull(database.syncStateDao().getBaseline(Provider.ANILIST, animeId))
        assertEquals(1, source.deleted.size)
    }

    @Test
    fun `failed push retains dirty flag and previous baseline`() = runBlocking {
        val animeId = seedAnime(anilistId = 303, title = "Failed Push")
        seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        val baselineState = state(progress = 5)
        seedBaseline(animeId, baselineState)
        source.library = listOf(remoteTrack(303, progress = 5))
        source.failPush = ProviderException(AppError.Network(Provider.ANILIST, "offline"))

        val outcome = syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()

        assertEquals(1, outcome.results.single().record.failedCount)
        val entry = database.libraryDao().getByAnimeId(animeId)!!
        assertEquals(8, entry.currentEpisode)
        assertTrue(Provider.ANILIST in entry.dirtyProviders)
        val baseline = database.syncStateDao().getBaseline(Provider.ANILIST, animeId)!!
        assertEquals(
            TrackSnapshots.fingerprint(TrackSnapshots.normalize(Provider.ANILIST, baselineState)),
            baseline.fingerprint,
        )
    }

    @Test
    fun `conflict use local preserves a concurrent edit and marks conflict resolved atomically`() = runBlocking {
        val animeId = seedAnime(anilistId = 401, title = "Conflict Local")
        seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        seedBaseline(animeId, state(progress = 5))
        source.library = listOf(remoteTrack(401, progress = 12))

        // ASK policy turns the both-changed case into a durable conflict.
        syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        val conflict = database.syncConflictDao().observeUnresolved().first().single()
        source.gatePush = true

        val resolveJob = async(Dispatchers.IO) {
            syncRepository.resolveConflict(conflict.id, ConflictResolution.USE_LOCAL).getOrThrow()
        }
        source.pushStarted.await()
        libraryRepository.setProgress(animeId, 9).getOrThrow()
        source.allowPush.complete(Unit)
        resolveJob.await()

        assertEquals(8, source.pushed.single().progress)
        val entry = database.libraryDao().getByAnimeId(animeId)!!
        assertEquals(9, entry.currentEpisode)
        assertTrue(Provider.ANILIST in entry.dirtyProviders)
        val resolved = database.syncConflictDao().getById(conflict.id)!!
        assertNotNull(resolved.resolvedAt)
        assertEquals(ConflictResolution.USE_LOCAL, resolved.resolution)
    }

    @Test
    fun `conflict use remote refuses to overwrite a local edit made after conflict detection`() = runBlocking {
        val animeId = seedAnime(anilistId = 402, title = "Conflict Remote")
        seedEntry(animeId, state = state(progress = 8), dirty = setOf(Provider.ANILIST))
        seedBaseline(animeId, state(progress = 5))
        source.library = listOf(remoteTrack(402, progress = 12))
        syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        val conflict = database.syncConflictDao().observeUnresolved().first().single()

        Thread.sleep(5)
        libraryRepository.setProgress(animeId, 9).getOrThrow()

        val result = syncRepository.resolveConflict(conflict.id, ConflictResolution.USE_REMOTE)
        assertTrue(result is AppResult.Failure)
        val entry = database.libraryDao().getByAnimeId(animeId)!!
        assertEquals(9, entry.currentEpisode)
        assertNull(database.syncConflictDao().getById(conflict.id)!!.resolvedAt)
    }

    @Test
    fun `delete local also removes favourites and episode progress`() = runBlocking {
        preferences.update { it.copy(conflictPolicy = ConflictPolicy.PREFER_REMOTE) }
        val animeId = seedAnime(anilistId = 501, title = "Delete Local")
        val baselineState = state(progress = 5)
        seedEntry(animeId, state = baselineState, dirty = emptySet())
        seedBaseline(animeId, baselineState)
        database.favouriteDao().upsert(FavouriteEntity(animeId = animeId, createdAt = 1L))
        database.episodeProgressDao().insertAll(
            (1..5).map { EpisodeProgressEntity(animeId = animeId, episodeNumber = it, watchedAt = 10L) },
        )
        source.library = emptyList()

        val outcome = syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()

        assertEquals(1, outcome.results.single().record.deletedCount)
        assertNull(database.libraryDao().getByAnimeId(animeId))
        assertTrue(database.episodeProgressDao().observeForAnime(animeId).first().isEmpty())
        assertTrue(database.favouriteDao().observeIds().first().isEmpty())
    }

    @Test
    fun `conflict use remote on deleted remote also removes favourites and episode progress`() = runBlocking {
        val animeId = seedAnime(anilistId = 502, title = "Conflict Remote Delete")
        val baselineState = state(progress = 5)
        seedEntry(animeId, state = baselineState, dirty = emptySet())
        seedBaseline(animeId, baselineState)
        source.library = emptyList()

        syncRepository.sync(Provider.ANILIST, SyncTrigger.MANUAL).getOrThrow()
        val conflict = database.syncConflictDao().observeUnresolved().first().single()
        database.favouriteDao().upsert(FavouriteEntity(animeId = animeId, createdAt = 1L))
        database.episodeProgressDao().insertAll(
            (1..5).map { EpisodeProgressEntity(animeId = animeId, episodeNumber = it, watchedAt = 10L) },
        )

        syncRepository.resolveConflict(conflict.id, ConflictResolution.USE_REMOTE).getOrThrow()

        assertNull(database.libraryDao().getByAnimeId(animeId))
        assertTrue(database.episodeProgressDao().observeForAnime(animeId).first().isEmpty())
        assertTrue(database.favouriteDao().observeIds().first().isEmpty())
    }
}

private fun state(progress: Int): TrackState =
    TrackState(
        status = TrackingStatus.WATCHING,
        progress = progress,
        rating = null,
        isFavourite = false,
        startDate = null,
        finishDate = null,
        notes = "",
    )

private suspend fun SyncRepositoryConcurrencyTest.seedAnime(anilistId: Int, title: String): Long =
    database.animeDao().upsert(
        AnimeEntity(
            anilistId = anilistId,
            title = title,
            sourceProvider = Provider.ANILIST,
            updatedAt = 1L,
        ),
    )

private suspend fun SyncRepositoryConcurrencyTest.seedEntry(
    animeId: Long,
    state: TrackState,
    dirty: Set<Provider>,
): Long = database.libraryDao().upsert(
    LibraryEntryEntity(
        animeId = animeId,
        status = state.status,
        currentEpisode = state.progress,
        personalRating = state.rating,
        isFavourite = state.isFavourite,
        startDate = state.startDate,
        finishDate = state.finishDate,
        notes = state.notes,
        createdAt = 10L,
        updatedAt = 20L,
        dirtyProviders = dirty,
    ),
)

private suspend fun SyncRepositoryConcurrencyTest.seedBaseline(
    animeId: Long,
    state: TrackState,
    remoteEntryId: String? = "old-entry-$animeId",
) {
    database.syncStateDao().upsertBaseline(
        SyncBaselineEntity(
            provider = Provider.ANILIST,
            animeId = animeId,
            remoteEntryId = remoteEntryId,
            fingerprint = TrackSnapshots.fingerprint(
                TrackSnapshots.normalize(Provider.ANILIST, state),
            ),
            syncedAt = 30L,
        ),
    )
}

private fun remoteTrack(
    anilistId: Int,
    progress: Int,
    provider: Provider = Provider.ANILIST,
    remoteEntryId: String? = "remote-$anilistId",
): RemoteTrack =
    RemoteTrack(
        provider = provider,
        remoteAnimeId = anilistId.toString(),
        remoteEntryId = remoteEntryId,
        status = TrackingStatus.WATCHING,
        progress = progress,
        updatedAt = 40L,
    )

private class GatedRemoteSource(
    override val provider: Provider = Provider.ANILIST,
) : RemoteLibraryDataSource {
    @Volatile var library: List<RemoteTrack> = emptyList()
    @Volatile var failPush: Throwable? = null
    @Volatile var gatePush: Boolean = false
    @Volatile var gateDelete: Boolean = false
    var pushStarted = CompletableDeferred<Unit>()
    var allowPush = CompletableDeferred<Unit>()
    var deleteStarted = CompletableDeferred<Unit>()
    var allowDelete = CompletableDeferred<Unit>()
    val pushed = mutableListOf<RemoteListUpdate>()
    val deleted = mutableListOf<Pair<String, String?>>()

    override suspend fun fetchCurrentAccount(accessToken: String): RemoteAccount =
        RemoteAccount(userId = "u1", username = "tester")

    override suspend fun fetchUserLibrary(accessToken: String, remoteUserId: String): List<RemoteTrack> = library

    override suspend fun pushEntry(
        accessToken: String,
        remoteAnimeId: String,
        remoteEntryId: String?,
        update: RemoteListUpdate,
    ): RemoteTrack {
        if (gatePush) {
            pushStarted.complete(Unit)
            allowPush.await()
        }
        failPush?.let { throw it }
        pushed += update
        val ack = RemoteTrack(
            provider = provider,
            remoteAnimeId = remoteAnimeId,
            remoteEntryId = remoteEntryId ?: "entry-ack",
            status = update.status,
            progress = update.progress,
            rating = update.rating,
            isFavourite = update.isFavourite ?: false,
            startDate = update.startDate,
            finishDate = update.finishDate,
            notes = update.notes,
            updatedAt = 50L,
        )
        library = listOf(ack)
        return ack
    }

    override suspend fun deleteEntry(accessToken: String, remoteAnimeId: String, remoteEntryId: String?) {
        if (gateDelete) {
            deleteStarted.complete(Unit)
            allowDelete.await()
        }
        deleted += remoteAnimeId to remoteEntryId
        library = library.filterNot { it.remoteAnimeId == remoteAnimeId }
    }
}

private class FakeAuthRepository(
    private val providers: Set<Provider> = setOf(Provider.ANILIST),
) : AuthRepository {
    override fun observeAccounts(): Flow<List<ConnectedAccount>> = flowOf(emptyList())
    override suspend fun getAccount(provider: Provider): ConnectedAccount? =
        if (provider in providers) ConnectedAccount(provider, "u1", "tester", connectedAt = 1L) else null

    override suspend fun getConnectedProviders(): Set<Provider> = providers
    override suspend fun beginAuth(provider: Provider): AppResult<AuthLaunch> = error("unused")
    override suspend fun handleRedirect(uri: String): AppResult<ConnectedAccount> = error("unused")
    override suspend fun signInWithPassword(
        provider: Provider,
        identifier: String,
        password: String,
    ): AppResult<ConnectedAccount> = error("unused")

    override suspend fun refreshAccount(provider: Provider): AppResult<ConnectedAccount> = error("unused")
    override suspend fun disconnect(provider: Provider) = Unit
    override suspend fun getAccessToken(provider: Provider): AppResult<String> = AppResult.Success("token")
}

private class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(conflictPolicy = ConflictPolicy.ASK),
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    override suspend fun get(): UserPreferences = state.value
    override suspend fun update(
        transform: (UserPreferences) -> UserPreferences,
    ): AppResult<UserPreferences> {
        val updated = transform(state.value)
        state.value = updated
        return AppResult.Success(updated)
    }
}
