package app.anibasic.android.data.remote

import app.anibasic.android.data.remote.anilist.AniListApi
import app.anibasic.android.data.remote.anilist.AniListClient
import app.anibasic.android.data.remote.anilist.AniListRemoteDataSource
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Wire-level checks for the Phase 2 AniList query changes: details extras mapping, trailer
 * opt-out (the field must not even be requested when trailers are disabled) and filter variables.
 */
class AniListDetailsAndFiltersTest {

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

    private fun dataSource(): AniListRemoteDataSource {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(okHttp)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)
        return AniListRemoteDataSource(AniListClient(api))
    }

    private fun detailsJson(includeTrailer: Boolean): String {
        val trailer = if (includeTrailer) {
            """"trailer": { "id": "b7SgLqN0HrE", "site": "youtube", "thumbnail": "https://s4.anilist.co/cdn/trailer.jpg" },"""
        } else {
            ""
        }
        return """
            {
              "data": {
                "Media": {
                  "id": 154587,
                  "idMal": 52991,
                  "title": { "romaji": "Sousou no Frieren", "english": "Frieren: Beyond Journey's End", "native": "葬送のフリーレン" },
                  "description": "A mage and her companions.",
                  "format": "TV",
                  "season": "FALL",
                  "seasonYear": 2023,
                  "episodes": 28,
                  "status": "FINISHED",
                  "averageScore": 91,
                  "genres": ["Adventure", "Drama", "Fantasy"],
                  "coverImage": { "large": "https://s4.anilist.co/cdn/frieren.jpg" },
                  "relations": {
                    "edges": [
                      {
                        "relationType": "SEQUEL",
                        "node": {
                          "id": 160000, "idMal": 55000,
                          "title": { "romaji": "Sousou no Frieren 2nd Season", "english": "Frieren Season 2" },
                          "format": "TV", "seasonYear": 2026, "episodes": 12, "status": "RELEASING",
                          "averageScore": 89, "coverImage": { "large": "https://s4.anilist.co/cdn/rel.jpg" }
                        }
                      },
                      {
                        "relationType": "SIDE_STORY",
                        "node": {
                          "id": 2, "title": { "english": "Mini Anime" }, "format": "ONA",
                          "coverImage": { "large": "https://untrusted.example.com/cover.jpg" }
                        }
                      }
                    ]
                  },
                  "characters": {
                    "edges": [
                      {
                        "role": "MAIN",
                        "node": { "id": 10, "name": { "full": "Frieren" }, "image": { "large": "https://s4.anilist.co/cdn/frieren-char.jpg" } },
                        "voiceActors": [
                          { "id": 20, "name": { "full": "Atsumi Tanezaki" }, "image": { "large": "https://s4.anilist.co/cdn/va.jpg" }, "languageV2": "Japanese" }
                        ]
                      }
                    ]
                  },
                  "staff": {
                    "edges": [
                      { "role": "Original Story", "node": { "id": 30, "name": { "full": "Kanehito Yamada" }, "image": { "large": "https://s4.anilist.co/cdn/yamada.jpg" } } },
                      { "role": "Director", "node": { "id": 31, "name": { "full": "Keiichiro Saito" } } }
                    ]
                  },
                  "studios": {
                    "nodes": [
                      { "id": 50, "name": "Madhouse" },
                      { "id": 51, "name": "Shuka" }
                    ]
                  },
                  $trailer
                  "favourites": 123456,
                  "rankings": [
                    { "rank": 2, "type": "RATED", "format": "TV", "year": 2023, "season": "FALL", "allTime": false, "context": "highest rated" },
                    { "rank": 18, "type": "RATED", "format": "TV", "year": 2023, "season": "FALL", "allTime": true, "context": "highest rated" },
                    { "rank": 4, "type": "POPULARITY", "format": "TV", "year": 2023, "season": "FALL", "allTime": true, "context": "most popular" },
                    { "rank": 0, "type": "RATED", "allTime": false }
                  ],
                  "externalLinks": [
                    { "id": 40, "url": "https://frieren.jp", "site": "Official Site", "type": "streaming" },
                    { "id": 41, "url": "javascript:alert(1)", "site": "Bad Link", "type": "streaming" },
                    { "id": 42, "url": "https://frieren.jp", "site": "Official Site", "type": "streaming" }
                  ],
                  "source": "MANGA"
                }
              }
            }
        """.trimIndent()
    }

    @Test
    fun `details maps provider extras into the Anime model`() = runTest {
        server.enqueue(MockResponse().setBody(detailsJson(includeTrailer = true)))
        val anime = dataSource().details("154587")

        val recorded = server.takeRequest()
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("trailer { id site thumbnail }"))
        assertTrue(body.contains("relations"))
        assertTrue(body.contains("characters(perPage: 12"))
        assertTrue(body.contains("externalLinks"))
        assertTrue(body.contains("studios(isMain: true) { nodes { id name } }"))
        assertTrue(body.contains("rankings { rank type format year season allTime context }"))
        assertTrue(body.contains("favourites"))

        assertEquals("Sousou no Frieren", anime.preferredTitle)
        assertEquals(52991, anime.malId)

        val extras = anime.extras
        assertFalse(extras.isEmpty)

        // Relations: only real provider edges, normalised format label and rating scale.
        assertEquals(2, extras.relations.size)
        val sequel = extras.relations.first()
        assertEquals("SEQUEL", sequel.relationType)
        assertEquals("Sequel", sequel.relationLabel)
        assertEquals(160000, sequel.anilistId)
        assertTrue(sequel.canOpen)
        // Romaji is the primary display title, even when an English title exists.
        assertEquals("Sousou no Frieren 2nd Season", sequel.title)
        assertEquals("TV", sequel.format)
        assertEquals(2026, sequel.releaseYear)
        assertEquals(12, sequel.episodeCount)
        assertEquals(8.9, sequel.averageRating ?: 0.0, 0.001)
        assertEquals("Airing", sequel.airingStatus)
        assertEquals("https://s4.anilist.co/cdn/rel.jpg", sequel.posterImage)
        assertEquals("Side Story", extras.relations[1].relationLabel)
        // Artwork on hosts outside the trusted CDN list is dropped rather than loaded.
        assertNull(extras.relations[1].posterImage)

        // Characters + voice actors.
        val character = extras.characters.single()
        assertEquals("Frieren", character.name)
        assertEquals("MAIN", character.role)
        assertEquals("https://s4.anilist.co/cdn/frieren-char.jpg", character.imageUrl)
        val va = character.voiceActors.single()
        assertEquals("Atsumi Tanezaki", va.name)
        assertEquals("Japanese", va.language)
        assertEquals("https://s4.anilist.co/cdn/va.jpg", va.imageUrl)

        // Staff: authors vs other staff.
        assertEquals(listOf("Kanehito Yamada"), extras.authors.map { it.name })
        assertEquals("Original Story", extras.authors.single().role)
        assertEquals(listOf("Keiichiro Saito"), extras.otherStaff.map { it.name })
        assertEquals("Director", extras.otherStaff.single().role)

        // Provider ids let the credit sheet open staff / studio / character profiles.
        assertEquals(10, character.remoteId)
        assertEquals(20, va.remoteId)
        assertEquals(30, extras.authors.single().remoteId)
        assertEquals(31, extras.otherStaff.single().remoteId)
        assertEquals(mapOf("Madhouse" to 50, "Shuka" to 51), extras.studioIds)

        // Trailer and source.
        val trailer = extras.trailer
        assertNotNull(trailer)
        assertEquals("b7SgLqN0HrE", trailer?.youtubeId)
        assertEquals("https://www.youtube.com/watch?v=b7SgLqN0HrE", trailer?.watchUrl)
        assertEquals("https://s4.anilist.co/cdn/trailer.jpg", trailer?.previewImageUrl)
        assertTrue(trailer?.isPlayable == true)
        assertEquals("Manga", extras.sourceMaterial)

        // External links keep only http(s) URLs and de-duplicate.
        assertEquals(listOf("https://frieren.jp"), extras.externalLinks.map { it.url })
        assertEquals("Official Site", extras.externalLinks.single().site)

        // Rankings and favourites are real provider values; invalid rank 0 is dropped.
        assertEquals(3, extras.rankings.size)
        assertEquals(2, extras.rankings.first().rank)
        assertEquals("FALL", extras.rankings.first().season)
        assertFalse(extras.rankings.first().allTime)
        assertTrue(extras.rankings[1].allTime)
        assertEquals("POPULARITY", extras.rankings[2].type)
        assertEquals(123456, extras.favourites)
        assertEquals(
            listOf("#2 of Fall 2023", "#18 Globally", "#4 Most Popular", "123,456 Favourites"),
            extras.rankingChips(anime.releaseYear, anime.season).map { it.label },
        )
    }

    @Test
    fun `details without trailers never requests the trailer field`() = runTest {
        server.enqueue(MockResponse().setBody(detailsJson(includeTrailer = false)))
        val anime = dataSource().details("154587", includeTrailers = false)

        val body = server.takeRequest().body.readUtf8()
        assertFalse("disabled trailers must not be requested from AniList", body.contains("trailer"))
        assertTrue(body.contains("relations"))
        assertTrue(body.contains("staff(perPage: 12"))

        // Everything else still maps; no trailer and no synthetic thumbnail.
        assertNull(anime.extras.trailer)
        assertEquals(2, anime.extras.relations.size)
        assertEquals(1, anime.extras.characters.size)
        assertEquals("Manga", anime.extras.sourceMaterial)
    }

    @Test
    fun `filtered search sends every active filter as an AniList variable`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Page": {
                      "pageInfo": { "currentPage": 2, "hasNextPage": false, "total": 1 },
                      "media": [
                        { "id": 1, "title": { "romaji": "Filtered Result" }, "format": "TV", "episodes": 12, "averageScore": 85 }
                      ]
                    }
                  }
                }
                """.trimIndent(),
            ),
        )
        val filters = SearchFilters(
            genres = setOf("Action", "Fantasy"),
            year = 2023,
            season = AnimeSeason.FALL,
            format = AnimeFormat.TV,
            airingStatus = AiringStatus.FINISHED,
            minRating = 8.0,
            sort = SearchSort.RATING,
        )
        val page = dataSource().search("", page = 2, perPage = 20, filters = filters)

        val body = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        val query = body.getValue("query").jsonPrimitive.content
        assertTrue(query.contains("genre_in: \$genres"))
        assertTrue(query.contains("averageScore_greater: \$minScore"))
        val vars = body.getValue("variables").jsonObject
        assertEquals(2, vars.getValue("page").jsonPrimitive.content.toInt())
        assertEquals(20, vars.getValue("perPage").jsonPrimitive.content.toInt())
        assertFalse("blank query must not send a search variable", vars.containsKey("search"))
        assertEquals(
            setOf("Action", "Fantasy"),
            (vars.getValue("genres") as JsonArray).map { it.jsonPrimitive.content }.toSet(),
        )
        assertEquals("FALL", vars.getValue("season").jsonPrimitive.content)
        assertEquals(2023, vars.getValue("year").jsonPrimitive.content.toInt())
        assertEquals("TV", vars.getValue("format").jsonPrimitive.content)
        assertEquals("FINISHED", vars.getValue("status").jsonPrimitive.content)
        // 8.0 on the 0..10 scale maps to an exclusive averageScore bound of 79 (i.e. >= 80).
        assertEquals(79, vars.getValue("minScore").jsonPrimitive.content.toInt())
        assertEquals(listOf("SCORE_DESC"), (vars.getValue("sort") as JsonArray).map { it.jsonPrimitive.content })

        assertEquals(1, page.items.size)
        assertEquals("Filtered Result", page.items.single().preferredTitle)
        assertEquals(2, page.page)
        assertFalse(page.hasNextPage)
    }

    @Test
    fun `blank query with default sort asks AniList for popular titles and omits inactive filters`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"Page":{"pageInfo":{"currentPage":1,"hasNextPage":false},"media":[]}}}""",
            ),
        )
        dataSource().search("  ", page = 1, perPage = 20, filters = SearchFilters.Default)

        val vars = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8())
            .jsonObject.getValue("variables").jsonObject
        assertFalse(vars.containsKey("search"))
        assertFalse(vars.containsKey("genres"))
        assertFalse(vars.containsKey("season"))
        assertFalse(vars.containsKey("year"))
        assertFalse(vars.containsKey("format"))
        assertFalse(vars.containsKey("status"))
        assertFalse(vars.containsKey("minScore"))
        assertEquals(listOf("POPULARITY_DESC"), (vars.getValue("sort") as JsonArray).map { it.jsonPrimitive.content })
    }

    @Test
    fun `text search keeps the query and honours the relevance sort`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"Page":{"pageInfo":{"currentPage":1,"hasNextPage":true},"media":[]}}}""",
            ),
        )
        dataSource().search("Bebop", page = 1, perPage = 10, filters = SearchFilters())

        val vars = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8())
            .jsonObject.getValue("variables").jsonObject
        assertEquals("Bebop", vars.getValue("search").jsonPrimitive.content)
        assertEquals(listOf("SEARCH_MATCH"), (vars.getValue("sort") as JsonArray).map { it.jsonPrimitive.content })
        assertFalse(vars.containsKey("genres"))
    }
}
