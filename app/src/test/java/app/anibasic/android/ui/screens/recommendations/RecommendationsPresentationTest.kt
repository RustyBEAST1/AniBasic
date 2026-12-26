package app.anibasic.android.ui.screens.recommendations

import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationsPresentationTest {

    @Test
    fun refreshControlMappingDistinguishesIdleAndBusy() {
        val idle = refreshControlPresentation(isRefreshing = false)
        assertFalse(idle.busy)
        assertTrue(idle.enabled)
        assertEquals("Refresh recommendations", idle.contentDescription)

        val busy = refreshControlPresentation(isRefreshing = true)
        assertTrue(busy.busy)
        assertFalse(busy.enabled)
        assertEquals("Refreshing recommendations", busy.contentDescription)
        assertEquals("Refreshing", busy.label)
    }

    @Test
    fun emptyStateOffersRefreshOnlyWhenNotAlreadyRefreshing() {
        assertEquals("Refresh", emptyStateActionLabel(isRefreshing = false))
        assertNull(emptyStateActionLabel(isRefreshing = true))

        val idleCopy = emptyRecommendationsMessage(Provider.ANILIST, isRefreshing = false)
        val busyCopy = emptyRecommendationsMessage(Provider.ANILIST, isRefreshing = true)
        assertTrue(idleCopy.contains("AniList"))
        assertTrue(busyCopy.contains("AniList"))
        assertTrue(idleCopy != busyCopy)
    }

    @Test
    fun headerAndNoticeCopyUseRealProviderAndCacheState() {
        assertTrue(recommendationsSubtitle(Provider.KITSU).contains("Kitsu"))
        assertTrue(recommendationsSubtitle(Provider.KITSU).contains("Not a remote recommendation service"))
        assertEquals("Cached picks", recommendationNoticeLabel(fromCache = true))
        assertEquals("Recommendation notes", recommendationNoticeLabel(fromCache = false))
        assertEquals("Your library is empty", RECOMMENDATIONS_EMPTY_LIBRARY_TITLE)
        assertTrue(emptyLibraryHint().contains("Because You Watched"))
    }

    @Test
    fun metadataLineDoesNotDuplicateThePosterRating() {
        val anime = Anime(
            id = 1L,
            title = "Frieren",
            format = AnimeFormat.TV,
            releaseYear = 2023,
            episodeCount = 28,
            airingStatus = AiringStatus.FINISHED,
            averageRating = 9.1,
        )
        val meta = recommendationMetaLine(anime)
        assertTrue(meta.contains("TV"))
        assertTrue(meta.contains("2023"))
        assertTrue(meta.contains("28 eps"))
        assertFalse(meta.contains("9.1"))
        assertFalse(meta.contains("/10"))
    }

    @Test
    fun keysPreserveExistingRecommendationAndAddPickerKeys() {
        assertEquals("rec_head_TRENDING_SEASON", sectionHeaderKey(RecommendationSection.TRENDING_SEASON))
        assertEquals("rec_SIMILAR_42", recommendationItemKey(RecommendationSection.SIMILAR, 42L))
        assertEquals("rec_picker_collection_7", pickerCollectionKey(7L))

        val sectionKeys = RecommendationSection.entries.map { sectionHeaderKey(it) }
        assertEquals(sectionKeys.size, sectionKeys.distinct().size)
    }

    @Test
    fun feedbackActionsAreImperativeLabelsThatReflectActiveReaction() {
        assertEquals(
            listOf(
                RecommendationFeedbackAction.LIKE,
                RecommendationFeedbackAction.DISLIKE,
                RecommendationFeedbackAction.HIDE,
            ),
            feedbackActions(null).map { it.action },
        )
        assertEquals(listOf("Like", "Dislike", "Hide"), feedbackActions(null).map { it.label })
        assertEquals(
            listOf("Remove like", "Dislike", "Hide"),
            feedbackActions(RecommendationFeedbackAction.LIKE).map { it.label },
        )
        assertEquals(
            listOf("Like", "Remove dislike", "Hide"),
            feedbackActions(RecommendationFeedbackAction.DISLIKE).map { it.label },
        )
        assertEquals(
            listOf("Like", "Dislike", "Unhide"),
            feedbackActions(RecommendationFeedbackAction.HIDE).map { it.label },
        )
    }

    @Test
    fun pickerCopyNamesTheActualAnimeAndCollection() {
        assertEquals("Add to collection", RECOMMENDATIONS_PICKER_TITLE)
        assertEquals("Cancel", RECOMMENDATIONS_PICKER_CANCEL)
        assertEquals("Try again", RECOMMENDATIONS_PICKER_RETRY)
        assertEquals("0 titles", collectionCountLabel(0))
        assertEquals("1 title", collectionCountLabel(1))
        assertEquals("2 titles", collectionCountLabel(2))
        assertEquals("Choose a collection for Frieren.", pickerDescription("Frieren"))
        assertEquals("Add Frieren to Favourites", pickerCollectionOnClickLabel("Frieren", "Favourites"))
        assertEquals("Added Frieren to Favourites.", pickerAddSuccess("Frieren", "Favourites"))
        assertEquals("Frieren is already in Favourites.", pickerAddAlready("Frieren", "Favourites"))
        assertEquals(
            "Couldn't add Frieren to Favourites. Try again.",
            pickerAddFailure("Frieren", "Favourites"),
        )
        assertTrue(RECOMMENDATIONS_PICKER_NO_COLLECTIONS.contains("Library > Collections"))
    }
}
