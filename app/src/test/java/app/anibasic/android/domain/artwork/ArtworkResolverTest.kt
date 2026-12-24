package app.anibasic.android.domain.artwork

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkResolverTest {

    private val resolver = ArtworkResolver()

    @Test
    fun `accepts only AniList CDN URLs while rejecting other hosts`() {
        assertFalse(ArtworkPolicy.isValidImageUrl(null))
        assertFalse(ArtworkPolicy.isValidImageUrl(""))
        assertFalse(ArtworkPolicy.isValidImageUrl("http://insecure.anilist.co/poster.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://evil.example.com/poster.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://btttr.cc/poster-qa/imdb/poster-default/tt26743760.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://cdn.myanimelist.net/images/anime/4/19644l.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://media.kitsu.app/poster.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://image.tmdb.org/t/p/w500/poster.jpg"))
        assertFalse(ArtworkPolicy.isValidImageUrl("https://anilist.co.evil.example.com/poster.jpg"))
        assertTrue(ArtworkPolicy.isValidImageUrl("https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1.jpg"))
        assertTrue(ArtworkPolicy.isValidImageUrl("https://anilist.co/file/anilistcdn/media/anime/cover/large/bx1.jpg"))
    }

    @Test
    fun `uses the AniList poster and ignores non-AniList artwork`() {
        val anime = Anime(
            id = 7L,
            imdbId = "tt0213338",
            title = "Cowboy Bebop",
            posterImage = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1.jpg",
            coverImage = "https://cdn.myanimelist.net/images/anime/4/19644l.jpg",
            sourceProvider = Provider.MYANIMELIST,
        )

        val resolved = resolver.resolve(anime, highQualityOnly = true)
        assertEquals(7L, resolved.animeId)
        assertNotNull(resolved.poster)
        assertEquals("https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1.jpg", resolved.poster?.url)
        assertFalse(resolved.usePosterFallback)
    }

    @Test
    fun `resolves AniList artwork when available`() {
        val anime = Anime(
            id = 8L,
            title = "Frieren",
            posterImage = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx154587.jpg",
            sourceProvider = Provider.ANILIST,
        )

        val resolved = resolver.resolve(anime, highQualityOnly = true)
        assertEquals("https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx154587.jpg", resolved.poster?.url)
        assertFalse(resolved.usePosterFallback)
    }

    @Test
    fun `uses placeholder fallback when no valid URLs exist`() {
        val anime = Anime(id = 9L, title = "No Art", sourceProvider = Provider.KITSU)
        val resolved = resolver.resolve(anime)
        assertNull(resolved.poster)
        assertNull(resolved.banner)
        assertTrue(resolved.usePosterFallback)
    }
}
