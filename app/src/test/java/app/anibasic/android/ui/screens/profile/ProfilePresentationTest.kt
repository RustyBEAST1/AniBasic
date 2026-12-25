package app.anibasic.android.ui.screens.profile

import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncConflictReason
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncRunStatus
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ProfilePresentationTest {

    private fun overview(
        totalAnime: Int = 12,
        completedAnime: Int = 4,
        episodesWatched: Int = 96,
        currentlyWatching: Int = 3,
        planned: Int = 0,
        estimatedWatchMinutes: Int = 1_440,
        averageRating: Double? = null,
        currentStreakDays: Int = 0,
        mostWatchedYear: Int? = null,
        mostWatchedYearEpisodes: Int = 0,
        collectionsCount: Int = 0,
        showCollections: Boolean = true,
    ): ProfileOverview = profileOverview(
        totalAnime = totalAnime,
        completedAnime = completedAnime,
        episodesWatched = episodesWatched,
        currentlyWatching = currentlyWatching,
        planned = planned,
        estimatedWatchMinutes = estimatedWatchMinutes,
        averageRating = averageRating,
        currentStreakDays = currentStreakDays,
        mostWatchedYear = mostWatchedYear,
        mostWatchedYearEpisodes = mostWatchedYearEpisodes,
        collectionsCount = collectionsCount,
        showCollections = showCollections,
        locale = Locale.US,
    )

    private fun trackState(
        status: TrackingStatus = TrackingStatus.WATCHING,
        progress: Int = 7,
        rating: Double? = 8.0,
        notes: String = "Watching weekly",
    ): TrackState = TrackState(
        status = status,
        progress = progress,
        rating = rating,
        isFavourite = false,
        startDate = null,
        finishDate = null,
        notes = notes,
    )

    // ------------------------------------------------------------------ overview and zero handling

    @Test
    fun `empty library shows onboarding instead of zero metrics`() {
        val empty = overview(totalAnime = 0, completedAnime = 0, episodesWatched = 0, currentlyWatching = 0)
        assertFalse(empty.hasTrackedTitles)
        assertTrue(empty.primary.isEmpty())
        assertTrue(empty.details.isEmpty())

        val negative = overview(totalAnime = -3)
        assertFalse(negative.hasTrackedTitles)
        assertTrue(negative.primary.isEmpty())
        assertTrue(negative.details.isEmpty())
    }

    @Test
    fun `tracked library shows four unique primary metrics including meaningful zeros`() {
        val result = overview(
            totalAnime = 3,
            completedAnime = 0,
            episodesWatched = 0,
            currentlyWatching = 2,
        )
        assertTrue(result.hasTrackedTitles)
        assertEquals(listOf("Titles", "Episodes", "Completed", "Watching"), result.primary.map { it.label })
        assertEquals(listOf("3", "0", "0", "2"), result.primary.map { it.value })
        assertEquals(result.primary.size, result.primary.map { it.id }.toSet().size)
    }

    @Test
    fun `primary counts use locale grouping for large libraries`() {
        val result = overview(totalAnime = 1_234, completedAnime = 1_000, episodesWatched = 12_345, currentlyWatching = 12)
        assertEquals("1,234", result.primary.first { it.id == "titles" }.value)
        assertEquals("12,345", result.primary.first { it.id == "episodes" }.value)
        assertEquals("1,000", result.primary.first { it.id == "completed" }.value)
    }

    @Test
    fun `supporting facts omit absent data and keep honest empty labels`() {
        val result = overview(
            planned = 0,
            estimatedWatchMinutes = 0,
            averageRating = null,
            currentStreakDays = 0,
            mostWatchedYear = null,
            collectionsCount = 5,
            showCollections = false,
        )
        assertEquals(listOf("watch_time", "streak", "rating"), result.details.map { it.id })
        assertEquals("0m", result.details.first { it.id == "watch_time" }.value)
        assertEquals("No streak", result.details.first { it.id == "streak" }.value)
        assertEquals("Not rated yet", result.details.first { it.id == "rating" }.value)
    }

    @Test
    fun `supporting facts include populated values once with shared formatting`() {
        val result = overview(
            planned = 3,
            estimatedWatchMinutes = 90,
            averageRating = 8.0,
            currentStreakDays = 4,
            mostWatchedYear = 2026,
            mostWatchedYearEpisodes = 1_234,
            collectionsCount = 2,
            showCollections = true,
        )
        assertEquals(
            listOf("watch_time", "streak", "rating", "busiest_year", "planned", "collections"),
            result.details.map { it.id },
        )
        assertEquals("1h 30m", result.details.first { it.id == "watch_time" }.value)
        assertEquals("4 days", result.details.first { it.id == "streak" }.value)
        assertEquals("8.0", result.details.first { it.id == "rating" }.value)
        assertEquals("2026 · 1,234 ep", result.details.first { it.id == "busiest_year" }.value)
        assertEquals("3", result.details.first { it.id == "planned" }.value)
        assertEquals("2", result.details.first { it.id == "collections" }.value)
        val ids = result.primary.map { it.id } + result.details.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `busiest year without episode count still shows the year`() {
        val result = overview(mostWatchedYear = 2025, mostWatchedYearEpisodes = 0)
        assertEquals("2025", result.details.first { it.id == "busiest_year" }.value)
    }

    @Test
    fun `collections fact requires both the setting and a non-zero count`() {
        assertTrue(overview(collectionsCount = 0, showCollections = true).details.none { it.id == "collections" })
        assertTrue(overview(collectionsCount = 2, showCollections = false).details.none { it.id == "collections" })
        assertTrue(overview(collectionsCount = 1, showCollections = true).details.any { it.id == "collections" })
    }

    @Test
    fun `watch time uses day and hour buckets from the stats calculator`() {
        assertEquals("2d 3h", overview(estimatedWatchMinutes = 3_060).details.first { it.id == "watch_time" }.value)
        assertEquals("59m", overview(estimatedWatchMinutes = 59).details.first { it.id == "watch_time" }.value)
        assertEquals("0m", overview(estimatedWatchMinutes = -12).details.first { it.id == "watch_time" }.value)
    }

    @Test
    fun `streak labels distinguish none one and many days`() {
        assertEquals("No streak", profileStreakLabel(0))
        assertEquals("No streak", profileStreakLabel(-2))
        assertEquals("1 day", profileStreakLabel(1))
        assertEquals("9 days", profileStreakLabel(9))
    }

    // ------------------------------------------------------------------ identity and artwork policy

    @Test
    fun `identity falls back for blank fields and trims populated copy`() {
        val blank = profileIdentity(
            profile = ProfileCustomization(displayName = "   ", bio = "  "),
            connectedProvider = null,
            joinedAt = "  ",
        )
        assertEquals("Your display name", blank.displayName)
        assertNull(blank.avatarUrl)
        assertNull(blank.connectedLabel)
        assertNull(blank.joinedLabel)
        assertNull(blank.bio)
        assertNull(blank.characterStudioLine)
        assertNull(blank.favouriteGenresLine)

        val filled = profileIdentity(
            profile = ProfileCustomization(
                displayName = "  Rin  ",
                bio = "  Space opera enjoyer  ",
                avatarUrl = "https://cdn.example/avatar.png",
                favouriteCharacter = "  Lina Inverse ",
                favouriteStudio = " MAPPA ",
                favouriteGenres = listOf("Action", "Sci-Fi"),
            ),
            connectedProvider = Provider.ANILIST,
            joinedAt = " Jan 2026 ",
        )
        assertEquals("Rin", filled.displayName)
        assertEquals("https://cdn.example/avatar.png", filled.avatarUrl)
        assertEquals("AniList connected", filled.connectedLabel)
        assertEquals("Joined Jan 2026", filled.joinedLabel)
        assertEquals("Space opera enjoyer", filled.bio)
        assertEquals("Character: Lina Inverse  \u00B7  Studio: MAPPA", filled.characterStudioLine)
        assertEquals("Favourite genres: Action · Sci-Fi", filled.favouriteGenresLine)
    }

    @Test
    fun `identity renders a single favourite character or studio cleanly`() {
        val characterOnly = profileIdentity(
            profile = ProfileCustomization(favouriteCharacter = "Luffy", favouriteStudio = "  "),
            connectedProvider = Provider.KITSU,
            joinedAt = null,
        )
        assertEquals("Character: Luffy", characterOnly.characterStudioLine)
        assertEquals("Kitsu connected", characterOnly.connectedLabel)

        val studioOnly = profileIdentity(
            profile = ProfileCustomization(favouriteCharacter = "", favouriteStudio = "Trigger"),
            connectedProvider = Provider.MYANIMELIST,
            joinedAt = null,
        )
        assertEquals("Studio: Trigger", studioOnly.characterStudioLine)
        assertEquals("MyAnimeList connected", studioOnly.connectedLabel)
    }

    @Test
    fun `only https artwork is passed to image loaders`() {
        assertNull(profileAvatarUrl(null))
        assertNull(profileAvatarUrl("   "))
        assertNull(profileAvatarUrl("http://cdn.example/avatar.png"))
        assertNull(profileAvatarUrl("javascript:alert(1)"))
        assertEquals("https://cdn.example/a.png", profileAvatarUrl("  https://cdn.example/a.png  "))
    }

    @Test
    fun `backdrop prefers an https banner then an https avatar`() {
        val banner = ProfileCustomization(
            bannerUrl = " https://cdn.example/banner.png ",
            avatarUrl = "https://cdn.example/avatar.png",
        )
        assertEquals("https://cdn.example/banner.png", profileBackdropArt(banner))

        val avatarOnly = ProfileCustomization(
            bannerUrl = "http://insecure.example/banner.png",
            avatarUrl = "https://cdn.example/avatar.png",
        )
        assertEquals("https://cdn.example/avatar.png", profileBackdropArt(avatarOnly))

        val none = ProfileCustomization(
            bannerUrl = "http://insecure.example/banner.png",
            avatarUrl = "  ",
        )
        assertNull(profileBackdropArt(none))
        assertNull(profileBackdropArt(ProfileCustomization()))
    }

    // ------------------------------------------------------------------ accounts and sync copy

    @Test
    fun `provider hints describe each sign-in route`() {
        val hints = Provider.entries.map { providerHint(it) }
        assertEquals(Provider.entries.size, hints.toSet().size)
        assertTrue(providerHint(Provider.ANILIST).contains("AniList"))
        assertTrue(providerHint(Provider.MYANIMELIST).contains("MyAnimeList"))
        assertTrue(providerHint(Provider.KITSU).contains("Kitsu"))
        hints.forEach { assertTrue(it.isNotBlank()) }
    }

    @Test
    fun `account subtitle switches from hint to signed-in username`() {
        assertEquals("Signed in as rin", profileAccountSubtitle(Provider.ANILIST, "rin"))
        assertEquals(providerHint(Provider.KITSU), profileAccountSubtitle(Provider.KITSU, null))
    }

    @Test
    fun `accounts subtitle counts linked services and clamps negative input`() {
        assertTrue(profileAccountsSubtitle(0).contains("Link a list"))
        assertTrue(profileAccountsSubtitle(-2).contains("Link a list"))
        assertEquals("1 of 3 services linked", profileAccountsSubtitle(1))
        assertEquals("3 of 3 services linked", profileAccountsSubtitle(3))
        assertEquals("5 of 3 services linked", profileAccountsSubtitle(5))
    }

    @Test
    fun `sync buttons label idle and busy states`() {
        assertEquals("Sync all accounts", syncAllLabel(false))
        assertEquals("Syncing…", syncAllLabel(true))
        assertEquals("Syncing…", PROFILE_SYNCING_LABEL)
        assertEquals("Sync in progress…", PROFILE_SYNC_IN_PROGRESS_LABEL)
    }

    @Test
    fun `sync triggers and statuses map to complete labels and tones`() {
        assertEquals("Manual", syncTriggerLabel(SyncTrigger.MANUAL))
        assertEquals("On connect", syncTriggerLabel(SyncTrigger.CONNECT))
        assertEquals("Automatic", syncTriggerLabel(SyncTrigger.AUTO))

        assertEquals("Success", syncRunStatusLabel(SyncRunStatus.SUCCESS))
        assertEquals("Partial", syncRunStatusLabel(SyncRunStatus.PARTIAL))
        assertEquals("Failed", syncRunStatusLabel(SyncRunStatus.FAILED))
        assertEquals("Cancelled", syncRunStatusLabel(SyncRunStatus.CANCELLED))

        assertEquals(SyncRunTone.SUCCESS, syncRunTone(SyncRunStatus.SUCCESS))
        assertEquals(SyncRunTone.WARNING, syncRunTone(SyncRunStatus.PARTIAL))
        assertEquals(SyncRunTone.ERROR, syncRunTone(SyncRunStatus.FAILED))
        assertEquals(SyncRunTone.NEUTRAL, syncRunTone(SyncRunStatus.CANCELLED))
    }

    @Test
    fun `sync history line includes only non-zero optional counters`() {
        val base = SyncRecord(
            provider = Provider.ANILIST,
            trigger = SyncTrigger.MANUAL,
            status = SyncRunStatus.SUCCESS,
            startedAt = 1_000L,
            importedCount = 2,
            pulledCount = 3,
            pushedCount = 4,
        )
        assertEquals("Imported 2  ·  Pulled 3  ·  Pushed 4", syncHistoryLine(base))

        val full = base.copy(
            deletedCount = 1,
            conflictCount = 2,
            failedCount = 5,
            skippedCount = 9,
        )
        assertEquals(
            "Imported 2  ·  Pulled 3  ·  Pushed 4  ·  Deleted 1  ·  Conflicts 2  ·  Failed 5",
            syncHistoryLine(full),
        )
    }

    @Test
    fun `relative sync time keeps the minute hour day and week buckets`() {
        val now = 10_000_000_000L
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        assertEquals("Just now", relativeSyncTime(now + 5_000L, now))
        assertEquals("Just now", relativeSyncTime(now, now))
        assertEquals("Just now", relativeSyncTime(now - 59_999L, now))
        assertEquals("1m ago", relativeSyncTime(now - minute, now))
        assertEquals("59m ago", relativeSyncTime(now - 59 * minute, now))
        assertEquals("1h ago", relativeSyncTime(now - hour, now))
        assertEquals("23h ago", relativeSyncTime(now - 23 * hour, now))
        assertEquals("1d ago", relativeSyncTime(now - day, now))
        assertEquals("6d ago", relativeSyncTime(now - 6 * day, now))
        assertEquals("1w ago", relativeSyncTime(now - 7 * day, now))
        assertEquals("2w ago", relativeSyncTime(now - 14 * day, now))
    }

    // ------------------------------------------------------------------ conflicts

    private fun conflict(
        localExists: Boolean = true,
        remoteExists: Boolean = true,
        localSnapshot: TrackState? = null,
        remoteSnapshot: TrackState? = null,
    ): SyncConflict = SyncConflict(
        id = 42L,
        provider = Provider.MYANIMELIST,
        animeId = 7L,
        animeTitle = "Cowboy Bebop",
        reason = SyncConflictReason.BOTH_CHANGED,
        localExists = localExists,
        remoteExists = remoteExists,
        localSnapshot = localSnapshot,
        remoteSnapshot = remoteSnapshot,
        detectedAt = 1_000L,
    )

    @Test
    fun `conflict copy names provider reason and remote side`() {
        val item = conflict()
        assertEquals("MyAnimeList  ·  Changed locally and on the provider", conflictMeta(item))
        assertEquals("On MyAnimeList", conflictRemoteTitle(Provider.MYANIMELIST))
        assertEquals("On this device", PROFILE_LOCAL_SNAPSHOT_TITLE)
    }

    @Test
    fun `missing conflict snapshots distinguish removed from unavailable`() {
        val unavailable = conflictSnapshotText(snapshot = null, exists = true)
        assertEquals("Details unavailable", unavailable.emptyLabel)
        assertNull(unavailable.statusLabel)
        assertNull(unavailable.detail)

        val removed = conflictSnapshotText(snapshot = null, exists = false)
        assertEquals("Removed", removed.emptyLabel)
        assertNull(removed.statusLabel)
    }

    @Test
    fun `present conflict snapshots expose status progress rating and notes`() {
        val formatted = conflictSnapshotText(
            snapshot = trackState(status = TrackingStatus.COMPLETED, progress = 26, rating = 9.0, notes = "  Classic  "),
            exists = true,
        )
        assertNull(formatted.emptyLabel)
        assertEquals("Completed", formatted.statusLabel)
        assertEquals("EP 26  ·  Rated 9.0", formatted.detail)
        assertEquals("  Classic  ", formatted.notes)

        val unrated = conflictSnapshotText(
            snapshot = trackState(status = TrackingStatus.PLANNING, progress = 0, rating = null, notes = "   "),
            exists = true,
        )
        assertEquals("Planning", unrated.statusLabel)
        assertEquals("EP 0", unrated.detail)
        assertNull(unrated.notes)
    }

    // ------------------------------------------------------------------ keys and copy hygiene

    @Test
    fun `grouped profile count never renders negative values`() {
        assertEquals("0", groupedProfileCount(-10, Locale.US))
        assertEquals("1,234,567", groupedProfileCount(1_234_567, Locale.US))
    }

    @Test
    fun `keys stay stable and unique across sections`() {
        val favouriteKeys = listOf(1L, 2L, 3L).map { profileFavouriteKey(it) }
        assertEquals(listOf("fav_1", "fav_2", "fav_3"), favouriteKeys)

        val accountKeys = Provider.entries.map { profileAccountKey(it) }
        assertEquals(accountKeys.size, accountKeys.toSet().size)
        assertEquals("account_ANILIST", profileAccountKey(Provider.ANILIST))

        assertEquals("conflict_42", profileConflictKey(42L))
        assertNotEquals(profileConflictKey(1L), profileConflictKey(2L))
    }

    @Test
    fun `presentation copy contains no mojibake sequences`() {
        val populated = overview(
            planned = 2,
            averageRating = 8.0,
            currentStreakDays = 3,
            mostWatchedYear = 2026,
            mostWatchedYearEpisodes = 12,
            collectionsCount = 1,
            showCollections = true,
        )
        val identity = profileIdentity(
            profile = ProfileCustomization(
                displayName = "Rin",
                bio = "Space opera enjoyer",
                favouriteCharacter = "Lina",
                favouriteStudio = "MAPPA",
                favouriteGenres = listOf("Action", "Sci-Fi"),
            ),
            connectedProvider = Provider.ANILIST,
            joinedAt = "Jan 2026",
        )
        val snapshot = conflictSnapshotText(trackState(), exists = true)
        val samples = listOf(
            PROFILE_TITLE,
            PROFILE_OVERVIEW_HEADING,
            PROFILE_EMPTY_TITLE,
            PROFILE_EMPTY_MESSAGE,
            PROFILE_STATUS_HEADING,
            PROFILE_GENRE_HEADING,
            PROFILE_FAVOURITES_HEADING,
            PROFILE_ACCOUNTS_HEADING,
            PROFILE_CONFLICTS_HEADING,
            PROFILE_CONFLICTS_SUBTITLE,
            PROFILE_HISTORY_HEADING,
            PROFILE_SHORTCUTS_HEADING,
            PROFILE_ACTIVITY_LABEL,
            PROFILE_SYNC_ALL_LABEL,
            PROFILE_SYNCING_LABEL,
            PROFILE_SYNC_IN_PROGRESS_LABEL,
            PROFILE_SYNC_REPORT_LABEL,
            PROFILE_KEEP_LOCAL_LABEL,
            PROFILE_KEEP_REMOTE_LABEL,
            PROFILE_LOCAL_SNAPSHOT_TITLE,
            profileAccountSubtitle(Provider.ANILIST, "rin"),
            profileAccountSubtitle(Provider.KITSU, null),
            profileAccountsSubtitle(0),
            profileAccountsSubtitle(2),
            identity.displayName,
            identity.connectedLabel.orEmpty(),
            identity.joinedLabel.orEmpty(),
            identity.bio.orEmpty(),
            identity.characterStudioLine.orEmpty(),
            identity.favouriteGenresLine.orEmpty(),
            conflictMeta(conflict()),
            conflictRemoteTitle(Provider.ANILIST),
            snapshot.statusLabel.orEmpty(),
            snapshot.detail.orEmpty(),
            snapshot.notes.orEmpty(),
        ) + populated.primary.map { it.label to it.value }
            .plus(populated.details.map { it.label to it.value })
            .map { "${it.first} ${it.second}" }
        samples.forEach { text ->
            assertFalse("Mojibake in: $text", text.contains('\u00C2'))
            assertFalse("Mojibake in: $text", text.contains('\u00E2'))
            assertFalse("Replacement char in: $text", text.contains('\uFFFD'))
            assertTrue("Blank presentation copy", text.isNotBlank())
        }
    }
}