package app.anibasic.android.ui.screens.settings

import android.content.ContextWrapper
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.PreferredTitleLanguage
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.usecase.SyncProviderUseCase
import app.anibasic.android.ui.theme.AccentPreset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var store: FakeSettingsKeyValueStore
    private lateinit var dao: FakeSettingsPrefsDao
    private lateinit var repo: PreferencesRepositoryImpl
    private lateinit var auth: FakeSettingsAuthRepository
    private lateinit var vm: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        store = FakeSettingsKeyValueStore()
        dao = FakeSettingsPrefsDao()
        repo = PreferencesRepositoryImpl(dao, store)
        auth = FakeSettingsAuthRepository()
        vm = SettingsViewModel(
            context = ContextWrapper(null),
            preferencesRepository = repo,
            authRepository = auth,
            syncProvider = SyncProviderUseCase(FakeSettingsSyncRepository()),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.startCollecting() {
        backgroundScope.launch { vm.uiState.collect {} }
    }

    private fun connected(provider: Provider) = ConnectedAccount(
        provider = provider,
        remoteUserId = "1",
        username = "tester",
        connectedAt = 1L,
    )

    @Test
    fun `opening disconnect confirmation does not disconnect and cancel does not execute`() = runTest(testDispatcher) {
        auth.accounts.value = listOf(connected(Provider.KITSU))
        startCollecting()
        advanceUntilIdle()

        vm.requestDisconnectProvider(Provider.KITSU)
        advanceUntilIdle()
        var state = vm.uiState.value
        assertEquals(SettingsDestructiveAction.DisconnectProvider(Provider.KITSU), state.pendingDestructive)
        assertFalse(state.destructiveInProgress)
        assertTrue(auth.disconnectCalls.isEmpty())
        assertNotNull(state.accounts[Provider.KITSU])

        vm.dismissDestructiveAction()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingDestructive)
        assertNull(state.destructiveError)
        assertTrue(auth.disconnectCalls.isEmpty())
        assertEquals(listOf(Provider.KITSU), state.accounts.keys.toList())
        assertNull(state.statusMessage)
    }

    @Test
    fun `confirming disconnect executes once and closes on success`() = runTest(testDispatcher) {
        auth.accounts.value = listOf(connected(Provider.KITSU))
        startCollecting()
        advanceUntilIdle()

        vm.requestDisconnectProvider(Provider.KITSU)
        advanceUntilIdle()
        vm.confirmDestructiveAction()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(listOf(Provider.KITSU), auth.disconnectCalls)
        assertNull(state.pendingDestructive)
        assertFalse(state.destructiveInProgress)
        assertNull(state.destructiveError)
        assertEquals("Disconnected Kitsu", state.statusMessage)
        assertFalse(state.accounts.containsKey(Provider.KITSU))
    }

    @Test
    fun `disconnect failure keeps the dialog open with an honest error and retry closes it`() = runTest(testDispatcher) {
        auth.accounts.value = listOf(connected(Provider.ANILIST))
        startCollecting()
        advanceUntilIdle()
        auth.failDisconnect = true

        vm.requestDisconnectProvider(Provider.ANILIST)
        vm.confirmDestructiveAction()
        advanceUntilIdle()

        var state = vm.uiState.value
        assertEquals(SettingsDestructiveAction.DisconnectProvider(Provider.ANILIST), state.pendingDestructive)
        assertFalse(state.destructiveInProgress)
        assertEquals(
            settingsDestructiveFailureMessage(SettingsDestructiveAction.DisconnectProvider(Provider.ANILIST)),
            state.destructiveError,
        )
        assertNull(state.statusMessage)

        auth.failDisconnect = false
        vm.confirmDestructiveAction()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingDestructive)
        assertNull(state.destructiveError)
        assertEquals("Disconnected AniList", state.statusMessage)
        assertEquals(listOf(Provider.ANILIST, Provider.ANILIST), auth.disconnectCalls)
    }

    @Test
    fun `repeat taps and cancel are ignored while a destructive action is in progress`() = runTest(testDispatcher) {
        auth.accounts.value = listOf(connected(Provider.KITSU))
        startCollecting()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        auth.disconnectGate = gate

        vm.requestDisconnectProvider(Provider.KITSU)
        advanceUntilIdle()
        vm.confirmDestructiveAction()
        advanceUntilIdle()

        var state = vm.uiState.value
        assertTrue(state.destructiveInProgress)
        assertEquals(SettingsDestructiveAction.DisconnectProvider(Provider.KITSU), state.pendingDestructive)
        assertEquals(1, auth.disconnectCalls.size)

        // A second confirm, a new request and a dismiss must all be ignored while busy.
        vm.confirmDestructiveAction()
        vm.requestDisconnectProvider(Provider.ANILIST)
        vm.dismissDestructiveAction()
        advanceUntilIdle()
        state = vm.uiState.value
        assertTrue(state.destructiveInProgress)
        assertEquals(SettingsDestructiveAction.DisconnectProvider(Provider.KITSU), state.pendingDestructive)
        assertEquals(1, auth.disconnectCalls.size)

        gate.complete(Unit)
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.destructiveInProgress)
        assertNull(state.pendingDestructive)
        assertNull(state.destructiveError)
        assertEquals(1, auth.disconnectCalls.size)
        assertEquals("Disconnected Kitsu", state.statusMessage)
    }

    @Test
    fun `clear search history asks first, cancel keeps it and confirm clears the stored key`() = runTest(testDispatcher) {
        repo.addSearchQuery("Frieren")
        assertNotNull(store.values["ui.search_history"])
        startCollecting()
        advanceUntilIdle()

        vm.requestClearSearchHistory()
        advanceUntilIdle()
        var state = vm.uiState.value
        assertEquals(SettingsDestructiveAction.ClearSearchHistory, state.pendingDestructive)
        assertEquals(listOf("Frieren"), repo.observeSearchHistory().first())
        assertNotNull(store.values["ui.search_history"])

        vm.dismissDestructiveAction()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingDestructive)
        assertEquals(listOf("Frieren"), repo.observeSearchHistory().first())
        assertNotNull(store.values["ui.search_history"])

        vm.requestClearSearchHistory()
        vm.confirmDestructiveAction()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingDestructive)
        assertNull(state.destructiveError)
        assertEquals(emptyList<String>(), repo.observeSearchHistory().first())
        assertFalse(store.values.containsKey("ui.search_history"))
        assertEquals("Search history cleared", state.statusMessage)
    }

    @Test
    fun `clear search history failure keeps the dialog open with the failure message`() = runTest(testDispatcher) {
        repo.addSearchQuery("Bebop")
        startCollecting()
        advanceUntilIdle()
        store.failRemove = true

        vm.requestClearSearchHistory()
        vm.confirmDestructiveAction()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(SettingsDestructiveAction.ClearSearchHistory, state.pendingDestructive)
        assertFalse(state.destructiveInProgress)
        assertEquals(
            settingsDestructiveFailureMessage(SettingsDestructiveAction.ClearSearchHistory),
            state.destructiveError,
        )
        assertNull(state.statusMessage)
    }

    @Test
    fun `settings appearance controls persist through the shared appearance keys and legacy theme`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.setExtendedThemeMode(ExtendedThemeMode.AMOLED)
        vm.setAccentPreset(AccentPreset.GOLD)
        vm.setPreferredTitleLanguage(PreferredTitleLanguage.JAPANESE)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ExtendedThemeMode.AMOLED, state.extendedThemeMode)
        assertEquals(AccentPalette.GOLD, state.accentPalette)
        assertEquals(AccentPreset.GOLD, state.accentPreset)
        assertEquals(PreferredTitleLanguage.JAPANESE, state.preferredTitleLanguage)

        assertEquals(ExtendedThemeMode.AMOLED, repo.observeAppearance().value.themeMode)
        assertEquals(AccentPalette.GOLD, repo.observeAppearance().value.accentPalette)
        assertEquals(ThemeMode.DARK, repo.get().themeMode)
        assertEquals("ja", store.values["ui.preferred_title_language"])
        val rawAppearance = store.values["ui.appearance_settings_v1"]
        assertNotNull(rawAppearance)
        assertTrue(rawAppearance!!.contains("\"AMOLED\""))
        assertTrue(rawAppearance.contains("\"GOLD\""))

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(ExtendedThemeMode.AMOLED, reopened.observeAppearance().value.themeMode)
        assertEquals(AccentPalette.GOLD, reopened.observeAppearance().value.accentPalette)
        assertEquals(PreferredTitleLanguage.JAPANESE, reopened.observePreferredTitle().value)
    }

    @Test
    fun `existing non-appearance settings still persist`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.setDefaultCatalogProvider(Provider.KITSU)
        vm.setConflictPolicy(ConflictPolicy.PREFER_LOCAL)
        vm.setAutoSyncOnConnect(false)
        vm.setHighQualityArtworkOnly(false)
        vm.setShowTrailers(false)
        advanceUntilIdle()

        val prefs = repo.get()
        assertEquals(Provider.KITSU, prefs.defaultCatalogProvider)
        assertEquals(ConflictPolicy.PREFER_LOCAL, prefs.conflictPolicy)
        assertFalse(prefs.autoSyncOnConnect)
        assertFalse(prefs.highQualityArtworkOnly)
        assertFalse(prefs.showTrailers)
        assertEquals(
            UserPreferences(
                defaultCatalogProvider = Provider.KITSU,
                conflictPolicy = ConflictPolicy.PREFER_LOCAL,
                autoSyncOnConnect = false,
                highQualityArtworkOnly = false,
                showTrailers = false,
                updatedAt = prefs.updatedAt,
            ),
            prefs,
        )
    }
}
