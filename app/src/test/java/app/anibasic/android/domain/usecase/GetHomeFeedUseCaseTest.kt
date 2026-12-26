package app.anibasic.android.domain.usecase

import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.repository.AnimeRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetHomeFeedUseCaseTest {

    @Test
    fun `home feed fetches trending popular and seasonal concurrently`() = runTest {
        val allStarted = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0
        val repo = FakeHomeRepository(
            trending = {
                active++
                maxActive = maxOf(maxActive, active)
                if (active == 3) allStarted.complete(Unit)
                withTimeout(1_000) { allStarted.await() }
                active--
                AppResult.Success(page("Trending"))
            },
            popular = {
                active++
                maxActive = maxOf(maxActive, active)
                if (active == 3) allStarted.complete(Unit)
                withTimeout(1_000) { allStarted.await() }
                active--
                AppResult.Success(page("Popular"))
            },
            seasonal = {
                active++
                maxActive = maxOf(maxActive, active)
                if (active == 3) allStarted.complete(Unit)
                withTimeout(1_000) { allStarted.await() }
                active--
                AppResult.Success(page("Seasonal"))
            },
        )

        val feed = GetHomeFeedUseCase(repo)(Provider.ANILIST, 2026, AnimeSeason.WINTER)

        assertEquals(3, maxActive)
        assertEquals(Provider.ANILIST, feed.provider)
        assertEquals("Trending", (feed.trending as AppResult.Success).data.items.single().title)
        assertEquals("Popular", (feed.popular as AppResult.Success).data.items.single().title)
        assertEquals("Seasonal", (feed.seasonal as AppResult.Success).data.items.single().title)
    }

    @Test
    fun `one failing feed does not hide the other sections`() = runTest {
        val repo = FakeHomeRepository(
            trending = { AppResult.Failure(AppError.Network(detail = "offline")) },
            popular = {
                delay(10)
                AppResult.Success(page("Popular"))
            },
            seasonal = { AppResult.Success(page("Seasonal")) },
        )

        val feed = GetHomeFeedUseCase(repo)(Provider.ANILIST, 2026, AnimeSeason.WINTER)

        assertTrue(feed.trending is AppResult.Failure)
        assertEquals("Popular", (feed.popular as AppResult.Success).data.items.single().title)
        assertEquals("Seasonal", (feed.seasonal as AppResult.Success).data.items.single().title)
    }

    private fun page(title: String) = AnimePage(
        items = listOf(Anime(anilistId = title.hashCode(), title = title, sourceProvider = Provider.ANILIST)),
        page = 1,
        hasNextPage = false,
    )

    private class FakeHomeRepository(
        private val trending: suspend () -> AppResult<AnimePage>,
        private val popular: suspend () -> AppResult<AnimePage>,
        private val seasonal: suspend () -> AppResult<AnimePage>,
    ) : AnimeRepository {
        override fun observeAnime(animeId: Long): Flow<Anime?> = flowOf(null)
        override suspend fun getAnime(animeId: Long): Anime? = null
        override suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime? = null
        override suspend fun search(query: String, provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
            AppResult.Failure(AppError.NotFound())
        override suspend fun details(provider: Provider, remoteId: String): AppResult<Anime> =
            AppResult.Failure(AppError.NotFound())
        override suspend fun refreshAnime(animeId: Long): AppResult<Anime> =
            AppResult.Failure(AppError.NotFound())
        override suspend fun trending(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> = trending.invoke()
        override suspend fun popular(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> = popular.invoke()
        override suspend fun seasonal(
            provider: Provider,
            year: Int,
            season: AnimeSeason,
            page: Int,
            perPage: Int,
        ): AppResult<AnimePage> = seasonal.invoke()
        override suspend fun genres(provider: Provider): AppResult<List<String>> = AppResult.Success(emptyList())
        override suspend fun tags(provider: Provider): AppResult<List<String>> = AppResult.Success(emptyList())
    }
}
