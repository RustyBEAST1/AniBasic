package app.anibasic.android.domain.model

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TitlePreferenceTest {

    @Before
    fun setUp() {
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
    }

    @After
    fun tearDown() {
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
    }

    @Test
    fun `English keeps the primary romaji-friendly title and falls back gracefully`() {
        assertEquals(
            "Sousou no Frieren",
            resolvePreferredTitle("Sousou no Frieren", "Frieren: Beyond Journey's End", "葬送のフリーレン", PreferredTitleLanguage.ENGLISH),
        )
        assertEquals(
            "Frieren: Beyond Journey's End",
            resolvePreferredTitle("  ", "Frieren: Beyond Journey's End", "葬送のフリーレン", PreferredTitleLanguage.ENGLISH),
        )
        assertEquals(
            "葬送のフリーレン",
            resolvePreferredTitle(null, null, "葬送のフリーレン", PreferredTitleLanguage.ENGLISH),
        )
        assertEquals("Untitled", resolvePreferredTitle("", " ", null, PreferredTitleLanguage.ENGLISH))
    }

    @Test
    fun `Japanese prefers the native title and falls back to other real titles`() {
        assertEquals(
            "葬送のフリーレン",
            resolvePreferredTitle("Sousou no Frieren", "Frieren: Beyond Journey's End", "葬送のフリーレン", PreferredTitleLanguage.JAPANESE),
        )
        assertEquals(
            "Sousou no Frieren",
            resolvePreferredTitle("Sousou no Frieren", "Frieren: Beyond Journey's End", null, PreferredTitleLanguage.JAPANESE),
        )
        assertEquals(
            "Frieren: Beyond Journey's End",
            resolvePreferredTitle("", "Frieren: Beyond Journey's End", " ", PreferredTitleLanguage.JAPANESE),
        )
        assertEquals("Untitled", resolvePreferredTitle(null, null, null, PreferredTitleLanguage.JAPANESE))
    }

    @Test
    fun `Anime preferredTitle follows the reactive global preference`() {
        val anime = Anime(
            title = "Sousou no Frieren",
            englishTitle = "Frieren: Beyond Journey's End",
            japaneseTitle = "葬送のフリーレン",
        )
        assertEquals("Sousou no Frieren", anime.preferredTitle)
        TitlePreference.language = PreferredTitleLanguage.JAPANESE
        assertEquals("葬送のフリーレン", anime.preferredTitle)
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
        assertEquals("Sousou no Frieren", anime.preferredTitle)
    }

    @Test
    fun `storage keys round-trip and unknown keys are rejected`() {
        assertEquals(PreferredTitleLanguage.ENGLISH, PreferredTitleLanguage.fromKey("en"))
        assertEquals(PreferredTitleLanguage.JAPANESE, PreferredTitleLanguage.fromKey(" JA "))
        assertEquals(null, PreferredTitleLanguage.fromKey("fr"))
        assertEquals(null, PreferredTitleLanguage.fromKey(null))
    }
}
