package app.anibasic.android.data.remote

import app.anibasic.android.core.ProviderException
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.data.remote.anilist.AniListApi
import app.anibasic.android.data.remote.anilist.AniListClient
import app.anibasic.android.data.remote.anilist.AniListRemoteDataSource
import app.anibasic.android.data.remote.kitsu.KitsuApi
import app.anibasic.android.data.remote.kitsu.KitsuClient
import app.anibasic.android.data.remote.kitsu.KitsuRemoteDataSource
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RemoteDataSourcesTest {

    private lateinit var server: MockWebServer
    private lateinit var okHttp: OkHttpClient

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        okHttp = OkHttpClient()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun `AniListRemoteDataSource parses search response`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Page": {
                      "pageInfo": { "currentPage": 1, "hasNextPage": true },
                      "media": [
                        {
                          "id": 1,
                          "idMal": 1,
                          "title": { "romaji": "Cowboy Bebop", "english": "Cowboy Bebop" },
                          "format": "TV",
                          "episodes": 26,
                          "averageScore": 87,
                          "genres": ["Action", "Sci-Fi"],
                          "coverImage": { "large": "https://img.example.com/bebop.jpg" }
                        }
                      ]
                    }
                  }
                }
                """.trimIndent(),
            ),
        )

        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(okHttp)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)

        val ds = AniListRemoteDataSource(AniListClient(api))
        val page = ds.search("Bebop", page = 1, perPage = 10)
        assertEquals(1, page.items.size)
        assertTrue(page.hasNextPage)
        assertEquals("Cowboy Bebop", page.items.first().preferredTitle)

        val recorded = server.takeRequest()
        val bodyText = recorded.body.readUtf8()
        assertTrue(bodyText.contains("search: \$search"))
        assertTrue(bodyText.contains("\"search\":\"Bebop\""))
    }

    @Test
    fun `KitsuRemoteDataSource handles rate limit error`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Retry-After", "30")
                .setBody("""{"errors":[{"title":"Rate limit exceeded"}]}"""),
        )

        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(okHttp)
            .addConverterFactory(NetworkJson.asConverterFactory("application/vnd.api+json".toMediaType()))
            .build()
            .create(KitsuApi::class.java)

        val ds = KitsuRemoteDataSource(KitsuClient(api))
        val result = runCatching { ds.search("Naruto", page = 1, perPage = 10) }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ProviderException)
    }

    @Test
    fun `AniListRemoteDataSource airingSchedule parses, filters and sorts nodes`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Media": {
                      "airingSchedule": {
                        "nodes": [
                          { "episode": 3, "airingAt": 1784000003 },
                          { "episode": 1, "airingAt": 1784000001 },
                          { "episode": 3, "airingAt": 1784000003 },
                          { "episode": null, "airingAt": 1784000004 },
                          { "episode": 4, "airingAt": null },
                          { "episode": 0, "airingAt": 1784000005 },
                          { "episode": 2, "airingAt": 0 },
                          { "episode": 2, "airingAt": 1784000002 }
                        ]
                      }
                    }
                  }
                }
                """.trimIndent(),
            ),
        )

        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(okHttp)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)

        val ds = AniListRemoteDataSource(AniListClient(api))
        val schedule = ds.airingSchedule("21")

        assertEquals(
            listOf(
                AiringEpisode(episode = 1, airingAtEpochSeconds = 1_784_000_001L),
                AiringEpisode(episode = 2, airingAtEpochSeconds = 1_784_000_002L),
                AiringEpisode(episode = 3, airingAtEpochSeconds = 1_784_000_003L),
            ),
            schedule,
        )

        val recorded = server.takeRequest()
        val bodyText = recorded.body.readUtf8()
        assertTrue(bodyText.contains("airingSchedule"))
        assertTrue(bodyText.contains("\"id\":21"))

        // A non-numeric AniList id is rejected locally and never reaches the network.
        val invalid = runCatching { ds.airingSchedule("not-a-number") }
        assertTrue(invalid.isFailure)
        assertTrue(invalid.exceptionOrNull() is ProviderException)
        assertEquals(1, server.requestCount)
    }
}
