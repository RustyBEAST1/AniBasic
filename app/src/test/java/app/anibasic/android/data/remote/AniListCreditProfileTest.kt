package app.anibasic.android.data.remote

import app.anibasic.android.core.AppError
import app.anibasic.android.core.ProviderException
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.remote.anilist.AniListApi
import app.anibasic.android.data.remote.anilist.AniListClient
import app.anibasic.android.data.remote.anilist.AniListMapper
import app.anibasic.android.data.remote.anilist.AniListRemoteDataSource
import app.anibasic.android.domain.model.CreditKind
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Wire-level checks for the Phase 2 credit-profile queries (Staff / Studio / Character root
 * fields) and the description cleaner. Fixtures follow the public AniList GraphQL schema; the
 * live endpoint is not reachable from the build environment, so these are fixture-based.
 */
class AniListCreditProfileTest {

    private lateinit var server: MockWebServer

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    private fun dataSource(): AniListRemoteDataSource {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)
        return AniListRemoteDataSource(AniListClient(api))
    }

    // ------------------------------------------------------------------ staff

    @Test
    fun `staff profile maps description, occupations, popular works and voiced characters`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Staff": {
                      "id": 20,
                      "name": { "full": "Atsumi Tanezaki", "native": "\u30BF\u30CD\u30B6\u30AD\u30A2\u30C4\u30DF" },
                      "description": "Japanese voice actress. ~!She dies in chapter 3!~ She voiced **Frieren**.<br>Second line with [a link](https://example.com).",
                      "primaryOccupations": ["Voice Actor", "Actor", "Voice Actor", "  "],
                      "staffMedia": {
                        "nodes": [
                          {
                            "id": 154587,
                            "title": { "romaji": "Sousou no Frieren", "english": "Frieren: Beyond Journey's End" },
                            "format": "TV", "type": "ANIME", "startDate": { "year": 2023 },
                            "averageScore": 91, "meanScore": 90,
                            "coverImage": { "large": "https://s4.anilist.co/cdn/frieren.jpg" },
                            "siteUrl": "https://anilist.co/anime/154587"
                          },
                          {
                            "id": 2,
                            "title": { "english": "Only English Title" },
                            "format": "OVA", "type": "ANIME", "startDate": { "year": 1999 },
                            "meanScore": 72,
                            "coverImage": { "large": "https://untrusted.example.com/x.jpg" },
                            "siteUrl": "http://anilist.co/anime/2"
                          },
                          {
                            "id": 154587,
                            "title": { "romaji": "Sousou no Frieren" },
                            "format": "TV", "type": "ANIME", "averageScore": 10
                          },
                          {
                            "id": 3,
                            "title": { "romaji": "A Live Action Entry" },
                            "format": "TV", "type": "LIVE_ACTION", "averageScore": 99
                          },
                          {
                            "id": 4,
                            "format": "TV", "type": "ANIME", "averageScore": 80
                          }
                        ]
                      },
                      "characters": {
                        "nodes": [
                          { "id": 10, "name": { "full": "Frieren" }, "image": { "large": "https://s4.anilist.co/cdn/char.jpg" } },
                          { "id": 11, "name": { "full": "Untrusted Portrait" }, "image": { "large": "https://evil.example.com/c.jpg" } },
                          { "id": 10, "name": { "full": "Frieren Again" } },
                          { "id": 12, "name": { "full": "  " } }
                        ]
                      }
                    }
                  }
                }
                """.trimIndent(),
            ),
        )
        val profile = dataSource().creditProfile(CreditKind.STAFF, 20)

        val body = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        val query = body.getValue("query").jsonPrimitive.content
        assertTrue(query.contains("Staff(id: \$id)"))
        assertTrue(query.contains("description(asHtml: false)"))
        assertTrue(query.contains("primaryOccupations"))
        assertTrue(query.contains("staffMedia(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME)"))
        assertTrue(query.contains("characters(page: 1, perPage: 12, sort: [FAVOURITES_DESC])"))
        assertTrue(query.contains("fragment CreditWorkFields on Media"))
        assertEquals(20, body.getValue("variables").jsonObject.getValue("id").jsonPrimitive.content.toInt())

        assertEquals(CreditKind.STAFF, profile.kind)
        assertEquals(20, profile.remoteId)
        assertEquals("Atsumi Tanezaki", profile.name)
        assertFalse(profile.isEmpty)
        // Spoiler block dropped, markdown link flattened, bold markers and <br> handled.
        assertEquals("Japanese voice actress. She voiced Frieren.\nSecond line with a link.", profile.description)
        assertEquals(listOf("Voice Actor", "Actor"), profile.occupations)

        // Top works stay in provider order: duplicate id merged, non-anime and untitled nodes dropped.
        assertEquals(listOf(154587, 2), profile.topWorks.map { it.remoteId })
        val first = profile.topWorks[0]
        assertEquals("Sousou no Frieren", first.title)
        assertEquals("TV", first.format)
        assertEquals(2023, first.releaseYear)
        assertEquals(9.1, first.averageRating ?: 0.0, 0.001)
        assertEquals("https://s4.anilist.co/cdn/frieren.jpg", first.posterImage)
        assertEquals("https://anilist.co/anime/154587", first.siteUrl)
        assertTrue(first.isOpenable)

        // Mean score is the fallback rating; untrusted art and non-https links are dropped.
        val second = profile.topWorks[1]
        assertEquals("Only English Title", second.title)
        assertEquals("OVA", second.format)
        assertEquals(1999, second.releaseYear)
        assertEquals(7.2, second.averageRating ?: 0.0, 0.001)
        assertNull(second.posterImage)
        assertNull(second.siteUrl)

        // Reusing the related-title flow: a credit work becomes a RelatedAnime.
        val related = first.asRelated()
        assertEquals("Credit", related.relationType)
        assertEquals(154587, related.anilistId)
        assertEquals("Sousou no Frieren", related.title)
        assertEquals("TV", related.format)
        assertEquals(2023, related.releaseYear)
        assertEquals(9.1, related.averageRating ?: 0.0, 0.001)
        assertEquals("https://s4.anilist.co/cdn/frieren.jpg", related.posterImage)
        assertTrue(related.canOpen)

        // Voiced characters: deduped by id, blank names dropped, untrusted portraits dropped.
        assertEquals(listOf(10, 11), profile.characters.map { it.remoteId })
        assertEquals(listOf("Frieren", "Untrusted Portrait"), profile.characters.map { it.name })
        assertEquals("https://s4.anilist.co/cdn/char.jpg", profile.characters[0].imageUrl)
        assertNull(profile.characters[1].imageUrl)
        assertTrue(profile.characters[0].isOpenable)
    }

    // ------------------------------------------------------------------ studio

    @Test
    fun `studio profile keeps provider popularity order and drops non-anime works client-side`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Studio": {
                      "id": 43,
                      "name": "Madhouse",
                      "media": {
                        "nodes": [
                          {
                            "id": 100, "title": { "romaji": "Low Rated But Listed First" },
                            "format": "TV", "type": "ANIME", "startDate": { "year": 2001 }, "averageScore": 70,
                            "coverImage": { "large": "https://s4.anilist.co/cdn/a.jpg" }
                          },
                          {
                            "id": 101, "title": { "romaji": "Higher Rated But Listed Second" },
                            "format": "MOVIE", "type": "ANIME", "startDate": { "year": 2002 }, "averageScore": 95
                          },
                          { "id": 102, "title": { "romaji": "Manga Source" }, "format": "MANGA", "type": "MANGA" },
                          { "id": 103, "title": { "english": "Entry Without Type Field" }, "format": "TV" }
                        ]
                      }
                    }
                  }
                }
                """.trimIndent(),
            ),
        )
        val profile = dataSource().creditProfile(CreditKind.STUDIO, 43)

        val body = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        val query = body.getValue("query").jsonPrimitive.content
        assertTrue(query.contains("Studio(id: \$id)"))
        assertTrue(query.contains("media(page: 1, perPage: 20, sort: [POPULARITY_DESC])"))
        assertFalse("Studio.media has no type argument on AniList", query.contains("sort: [POPULARITY_DESC], type: ANIME"))
        assertFalse(query.contains("staffMedia"))
        assertEquals(43, body.getValue("variables").jsonObject.getValue("id").jsonPrimitive.content.toInt())

        assertEquals(CreditKind.STUDIO, profile.kind)
        assertEquals(43, profile.remoteId)
        assertEquals("Madhouse", profile.name)
        assertNull(profile.description)
        assertTrue(profile.occupations.isEmpty())
        assertTrue(profile.characters.isEmpty())
        // Same order as the provider returned: not re-sorted by rating; MANGA dropped; missing type
        // field is kept because only explicitly non-anime entries are filtered out.
        assertEquals(listOf(100, 101, 103), profile.topWorks.map { it.remoteId })
        assertEquals("Entry Without Type Field", profile.topWorks[2].title)
        assertEquals(9.5, profile.topWorks[1].averageRating ?: 0.0, 0.001)
        assertEquals("https://s4.anilist.co/cdn/a.jpg", profile.topWorks[0].posterImage)
    }

    // ------------------------------------------------------------------ character

    @Test
    fun `character profile maps name, description and works with the anime type filter`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "data": {
                    "Character": {
                      "id": 10,
                      "name": { "full": "", "native": "\u30D5\u30EA\u30FC\u30EC\u30F3" },
                      "description": "An elf mage travelling the continent.",
                      "media": {
                        "nodes": [
                          { "id": 154587, "title": { "romaji": "Sousou no Frieren" }, "format": "TV", "type": "ANIME", "averageScore": 91 }
                        ]
                      }
                    }
                  }
                }
                """.trimIndent(),
            ),
        )
        val profile = dataSource().creditProfile(CreditKind.CHARACTER, 10)

        val body = NetworkJson.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        val query = body.getValue("query").jsonPrimitive.content
        assertTrue(query.contains("Character(id: \$id)"))
        assertTrue(query.contains("media(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME)"))
        assertEquals(10, body.getValue("variables").jsonObject.getValue("id").jsonPrimitive.content.toInt())

        assertEquals(CreditKind.CHARACTER, profile.kind)
        assertEquals(10, profile.remoteId)
        // Falls back to the native name when the romaji/full name is blank.
        assertEquals("\u30D5\u30EA\u30FC\u30EC\u30F3", profile.name)
        assertEquals("An elf mage travelling the continent.", profile.description)
        assertTrue(profile.occupations.isEmpty())
        assertTrue(profile.characters.isEmpty())
        val work = profile.topWorks.single()
        assertEquals(154587, work.remoteId)
        assertEquals(9.1, work.averageRating ?: 0.0, 0.001)
        assertNull(work.posterImage)
    }

    // ------------------------------------------------------------------ failure

    @Test
    fun `missing profile object is reported as NotFound instead of an empty profile`() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":{"Staff":null}}"""))
        try {
            dataSource().creditProfile(CreditKind.STAFF, 999)
            fail("Expected ProviderException for a missing profile")
        } catch (e: ProviderException) {
            assertTrue(e.error is AppError.NotFound)
            assertEquals("That staff profile could not be found.", e.error.userMessage())
        }
    }

    // ------------------------------------------------------------------ description cleaning

    @Test
    fun `credit description drops spoiler blocks and truncates at an unmatched opener`() {
        assertEquals("Visible only.", AniListMapper.cleanCreditDescription("Visible only. ~!Secret ending!~"))
        assertEquals("Middle end", AniListMapper.cleanCreditDescription("Middle ~!hidden!~ end"))
        assertEquals("Before spoiler", AniListMapper.cleanCreditDescription("Before spoiler ~!the butler did it"))
        assertNull(AniListMapper.cleanCreditDescription("~!everything is a spoiler"))
        assertNull(AniListMapper.cleanCreditDescription("   "))
        assertNull(AniListMapper.cleanCreditDescription(null))
    }

    @Test
    fun `credit description flattens markdown and html, decodes entities and folds whitespace`() {
        assertEquals(
            "Read the manga now",
            AniListMapper.cleanCreditDescription("Read [the manga](https://example.com/x) now"),
        )
        assertEquals(
            "Hello & welcome friend\nNext line <3 'quoted'",
            AniListMapper.cleanCreditDescription("<i>Hello</i> &amp; welcome&nbsp;friend<br/>Next line &lt;3 &#039;quoted&#039;"),
        )
        assertEquals(
            "A bold and strong claim",
            AniListMapper.cleanCreditDescription("A **bold** and __strong__ claim"),
        )
        // Single underscores inside identifiers are not treated as italics.
        assertEquals(
            "This is italic and snake_case_name stays",
            AniListMapper.cleanCreditDescription("This is _italic_ and snake_case_name stays"),
        )
        assertEquals(
            "first line\nsecond line",
            AniListMapper.cleanCreditDescription("  first   line  \n\n  second\tline  "),
        )
        assertEquals("Short text.", AniListMapper.cleanCreditDescription("Short text."))
    }

    @Test
    fun `credit description truncates long text at a word boundary with an ellipsis`() {
        val long = (1..120).joinToString(" ") { "word$it" }
        val cleaned = AniListMapper.cleanCreditDescription(long)
        assertTrue(cleaned != null)
        cleaned!!
        assertTrue(cleaned.endsWith("\u2026"))
        assertTrue("expected at most 360 chars plus ellipsis, got ${cleaned.length}", cleaned.length <= 361)
        val words = long.split(" ")
        val kept = cleaned.removeSuffix("\u2026").split(" ")
        assertTrue(kept.isNotEmpty())
        assertTrue(kept.size < words.size)
        // Every kept word is a whole word from the source, in order (no mid-word cut).
        assertEquals(words.take(kept.size), kept)

        // Trailing punctuation right at the cut is trimmed before the ellipsis.
        val punctuated = "x".repeat(359) + ", then more words here"
        assertEquals("x".repeat(359) + "\u2026", AniListMapper.cleanCreditDescription(punctuated))
    }
}
