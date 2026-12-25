package app.anibasic.android.ui.screens.settings

import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.BackgroundStyle
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.FontWeightPreset
import app.anibasic.android.domain.model.GlassIntensity
import app.anibasic.android.domain.model.GridColumns
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.domain.model.LayoutDensity
import app.anibasic.android.domain.model.NavBarStyle
import app.anibasic.android.domain.model.PosterSize
import app.anibasic.android.domain.model.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class AppearanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var store: FakeSettingsKeyValueStore
    private lateinit var dao: FakeSettingsPrefsDao
    private lateinit var repo: PreferencesRepositoryImpl
    private lateinit var vm: AppearanceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        store = FakeSettingsKeyValueStore()
        dao = FakeSettingsPrefsDao()
        repo = PreferencesRepositoryImpl(dao, store)
        vm = AppearanceViewModel(repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.startCollecting() {
        backgroundScope.launch { vm.uiState.collect {} }
    }

    @Test
    fun `theme and accent choices update state and persist to the appearance key`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        vm.setAccentPalette(AccentPalette.EMERALD)
        advanceUntilIdle()

        var state = vm.uiState.value
        assertEquals(ExtendedThemeMode.LIGHT, state.settings.themeMode)
        assertEquals(AccentPalette.EMERALD, state.settings.accentPalette)
        assertTrue(state.canRestorePrevious)
        val raw = store.values["ui.appearance_settings_v1"]
        assertNotNull(raw)
        assertTrue(raw!!.contains("\"LIGHT\""))
        assertTrue(raw.contains("\"EMERALD\""))
        assertTrue(store.values.containsKey("ui.previous_appearance_v1"))
        assertEquals(ThemeMode.LIGHT, repo.get().themeMode)

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(ExtendedThemeMode.LIGHT, reopened.observeAppearance().value.themeMode)
        assertEquals(AccentPalette.EMERALD, reopened.observeAppearance().value.accentPalette)

        // A fresh view model over the same repository shows the persisted selection state.
        val freshVm = AppearanceViewModel(reopened)
        backgroundScope.launch { freshVm.uiState.collect {} }
        advanceUntilIdle()
        state = freshVm.uiState.value
        assertEquals(ExtendedThemeMode.LIGHT, state.settings.themeMode)
        assertEquals(AccentPalette.EMERALD, state.settings.accentPalette)
    }

    @Test
    fun `custom accent shade selects the custom palette and persists the argb`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.setCustomAccentArgb(0xFF5CD6A4)
        advanceUntilIdle()

        assertEquals(AccentPalette.CUSTOM, vm.uiState.value.settings.accentPalette)
        assertEquals(0xFF5CD6A4, vm.uiState.value.settings.customAccentArgb)

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(AccentPalette.CUSTOM, reopened.observeAppearance().value.accentPalette)
        assertEquals(0xFF5CD6A4, reopened.observeAppearance().value.customAccentArgb)
    }

    @Test
    fun `style preset selection persists its mapped surface tokens`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.setStylePreset(AppearanceStyle.MINIMAL)
        advanceUntilIdle()

        val settings = vm.uiState.value.settings
        assertEquals(AppearanceStyle.MINIMAL, settings.style)
        assertEquals(GlassIntensity.SIMPLIFIED, settings.glassIntensity)
        assertEquals(BackgroundStyle.SOLID, settings.backgroundStyle)
        assertFalse(settings.glassBorderHighlight)
        assertFalse(settings.glassDepthShadow)
        assertEquals(16, settings.cardCornerRadiusDp)

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(AppearanceStyle.MINIMAL, reopened.observeAppearance().value.style)
        assertEquals(GlassIntensity.SIMPLIFIED, reopened.observeAppearance().value.glassIntensity)
    }

    @Test
    fun `moving the first Discover section up is a no-op and writes nothing`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.moveHomeSectionUp(HomeSectionType.FEATURED)
        advanceUntilIdle()

        assertEquals(AppearanceSettings.DEFAULT_HOME_SECTIONS, vm.uiState.value.settings.homeSections)
        assertFalse(store.values.containsKey("ui.appearance_settings_v1"))
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `moving a later Discover section up reorders and toggling hides it`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()

        vm.moveHomeSectionUp(HomeSectionType.TRENDING)
        advanceUntilIdle()
        assertEquals(
            listOf(
                HomeSectionType.FEATURED,
                HomeSectionType.TRENDING,
                HomeSectionType.CONTINUE_WATCHING,
                HomeSectionType.SEASONAL,
                HomeSectionType.POPULAR,
                HomeSectionType.RECENTLY_UPDATED,
            ),
            vm.uiState.value.settings.homeSections.map { it.type },
        )

        vm.toggleHomeSection(HomeSectionType.TRENDING)
        advanceUntilIdle()
        val sections = vm.uiState.value.settings.homeSections
        assertEquals(6, sections.size)
        assertFalse(sections.first { it.type == HomeSectionType.TRENDING }.visible)
        assertTrue(sections.filterNot { it.type == HomeSectionType.TRENDING }.all { it.visible })

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(sections, reopened.observeAppearance().value.homeSections)
    }

    @Test
    fun `reset request opens confirmation without changing settings and cancel leaves them unchanged`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.AMOLED)
        vm.setAccentPalette(AccentPalette.CRIMSON)
        vm.setGlassOpacity(0.9f)
        advanceUntilIdle()
        val before = vm.uiState.value.settings
        val putsBefore = store.puts.size

        vm.requestReset(AppearanceResetTarget.THEME_AND_COLORS)
        advanceUntilIdle()
        var state = vm.uiState.value
        assertEquals(AppearanceResetTarget.THEME_AND_COLORS, state.pendingReset)
        assertFalse(state.resetInProgress)
        assertNull(state.resetError)
        assertNull(state.message)
        assertEquals(before, state.settings)
        assertEquals(putsBefore, store.puts.size)

        vm.dismissReset()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingReset)
        assertNull(state.resetError)
        assertEquals(before, state.settings)
        assertEquals(putsBefore, store.puts.size)
    }

    @Test
    fun `confirming theme reset applies only that group and closes with a success notice`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        vm.setAccentPalette(AccentPalette.CUSTOM)
        vm.setCustomAccentArgb(0xFF5CD6A4)
        vm.setGlassOpacity(0.9f)
        vm.setFontScale(1.2f)
        vm.setNavBarStyle(NavBarStyle.DOCKED_BAR)
        advanceUntilIdle()

        vm.requestReset(AppearanceResetTarget.THEME_AND_COLORS)
        vm.confirmReset()
        advanceUntilIdle()

        val state = vm.uiState.value
        val defaults = AppearanceSettings()
        assertNull(state.pendingReset)
        assertFalse(state.resetInProgress)
        assertNull(state.resetError)
        assertEquals(appearanceResetSuccessMessage(AppearanceResetTarget.THEME_AND_COLORS), state.message)
        assertEquals(defaults.themeMode, state.settings.themeMode)
        assertEquals(defaults.accentPalette, state.settings.accentPalette)
        assertEquals(defaults.customAccentArgb, state.settings.customAccentArgb)
        // Unrelated surface, typography and navigation choices stay put.
        assertEquals(0.9f, state.settings.glassOpacity)
        assertEquals(1.2f, state.settings.fontScale)
        assertEquals(NavBarStyle.DOCKED_BAR, state.settings.navBarStyle)
    }

    @Test
    fun `confirming surface reset applies only surface chrome`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        vm.setAccentPalette(AccentPalette.EMERALD)
        vm.setStylePreset(AppearanceStyle.CINEMATIC)
        vm.setGlassOpacity(0.95f)
        vm.setGlassBorderHighlight(false)
        vm.setGlassDepthShadow(false)
        vm.setCardCornerRadius(24)
        advanceUntilIdle()

        vm.requestReset(AppearanceResetTarget.SURFACE_STYLE)
        vm.confirmReset()
        advanceUntilIdle()

        val settings = vm.uiState.value.settings
        val defaults = AppearanceSettings()
        assertEquals(defaults.glassIntensity, settings.glassIntensity)
        assertEquals(defaults.glassOpacity, settings.glassOpacity)
        assertEquals(defaults.glassBorderHighlight, settings.glassBorderHighlight)
        assertEquals(defaults.glassDepthShadow, settings.glassDepthShadow)
        assertEquals(defaults.cardCornerRadiusDp, settings.cardCornerRadiusDp)
        assertEquals(ExtendedThemeMode.LIGHT, settings.themeMode)
        assertEquals(AccentPalette.EMERALD, settings.accentPalette)
        assertEquals(AppearanceStyle.CINEMATIC, settings.style)
        assertEquals(appearanceResetSuccessMessage(AppearanceResetTarget.SURFACE_STYLE), vm.uiState.value.message)
    }

    @Test
    fun `confirming layout reset restores typography, layout, navigation and Discover sections`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        vm.setAccentPalette(AccentPalette.EMERALD)
        vm.setFontScale(1.2f)
        vm.setFontWeightPreset(FontWeightPreset.BOLD)
        vm.setLayoutDensity(LayoutDensity.COMPACT)
        vm.setPosterSize(PosterSize.LARGE)
        vm.setGridColumns(GridColumns.FOUR)
        vm.setNavBarStyle(NavBarStyle.DOCKED_BAR)
        vm.setShowNavLabels(false)
        vm.moveHomeSectionUp(HomeSectionType.TRENDING)
        vm.toggleHomeSection(HomeSectionType.TRENDING)
        advanceUntilIdle()
        val before = vm.uiState.value.settings

        vm.requestReset(AppearanceResetTarget.LAYOUT_AND_TYPE)
        vm.confirmReset()
        advanceUntilIdle()

        val settings = vm.uiState.value.settings
        val defaults = AppearanceSettings()
        assertEquals(defaults.fontScale, settings.fontScale)
        assertEquals(defaults.fontWeightPreset, settings.fontWeightPreset)
        assertEquals(defaults.layoutDensity, settings.layoutDensity)
        assertEquals(defaults.posterSize, settings.posterSize)
        assertEquals(defaults.gridColumns, settings.gridColumns)
        assertEquals(defaults.navBarStyle, settings.navBarStyle)
        assertEquals(defaults.showNavLabels, settings.showNavLabels)
        assertEquals(defaults.homeSections, settings.homeSections)
        assertEquals(before.themeMode, settings.themeMode)
        assertEquals(before.accentPalette, settings.accentPalette)
        assertEquals(appearanceResetSuccessMessage(AppearanceResetTarget.LAYOUT_AND_TYPE), vm.uiState.value.message)
    }

    @Test
    fun `reset everything asks for confirmation, restores defaults and keeps the previous look for restore`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        vm.setAccentPalette(AccentPalette.EMERALD)
        vm.setFontScale(1.2f)
        vm.setShowNavLabels(false)
        advanceUntilIdle()
        val before = vm.uiState.value.settings

        vm.requestReset(AppearanceResetTarget.EVERYTHING)
        advanceUntilIdle()
        var state = vm.uiState.value
        assertEquals(AppearanceResetTarget.EVERYTHING, state.pendingReset)
        assertEquals(before, state.settings)

        vm.confirmReset()
        advanceUntilIdle()
        state = vm.uiState.value
        assertNull(state.pendingReset)
        assertFalse(state.resetInProgress)
        assertNull(state.resetError)
        assertEquals(AppearanceSettings(), state.settings)
        assertEquals(appearanceResetSuccessMessage(AppearanceResetTarget.EVERYTHING), state.message)
        assertTrue(state.canRestorePrevious)

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(AppearanceSettings(), reopened.observeAppearance().value)
        assertEquals(before, reopened.observePreviousAppearance().value)
    }

    @Test
    fun `repeat taps and cancel are ignored while a reset is in progress`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.AMOLED)
        advanceUntilIdle()
        val appearancePutsBefore = store.puts.count { it == "ui.appearance_settings_v1" }
        val gate = CompletableDeferred<Unit>()
        store.putGate = gate

        vm.requestReset(AppearanceResetTarget.THEME_AND_COLORS)
        vm.confirmReset()
        advanceUntilIdle()

        var state = vm.uiState.value
        assertTrue(state.resetInProgress)
        assertEquals(AppearanceResetTarget.THEME_AND_COLORS, state.pendingReset)

        vm.confirmReset()
        vm.requestReset(AppearanceResetTarget.EVERYTHING)
        vm.dismissReset()
        advanceUntilIdle()
        state = vm.uiState.value
        assertTrue(state.resetInProgress)
        assertEquals(AppearanceResetTarget.THEME_AND_COLORS, state.pendingReset)

        gate.complete(Unit)
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.resetInProgress)
        assertNull(state.pendingReset)
        assertNull(state.resetError)
        assertEquals(appearanceResetSuccessMessage(AppearanceResetTarget.THEME_AND_COLORS), state.message)
        assertEquals(appearancePutsBefore + 1, store.puts.count { it == "ui.appearance_settings_v1" })
    }

    @Test
    fun `reset failure keeps the dialog open with an honest error`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setGlassOpacity(0.9f)
        advanceUntilIdle()
        store.failPutKeys += "ui.appearance_settings_v1"

        vm.requestReset(AppearanceResetTarget.SURFACE_STYLE)
        vm.confirmReset()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(AppearanceResetTarget.SURFACE_STYLE, state.pendingReset)
        assertFalse(state.resetInProgress)
        assertEquals(
            appearanceResetFailureMessage(AppearanceResetTarget.SURFACE_STYLE),
            state.resetError,
        )
        assertNull(state.message)
    }

    @Test
    fun `restore previous applies the last look without opening a confirmation`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        vm.setThemeMode(ExtendedThemeMode.LIGHT)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canRestorePrevious)
        assertNull(vm.uiState.value.pendingReset)

        vm.restorePrevious()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertNull(state.pendingReset)
        assertFalse(state.resetInProgress)
        assertEquals(ExtendedThemeMode.DARK, state.settings.themeMode)
        assertEquals(appearanceRestoreSuccessMessage(), state.message)

        val reopened = PreferencesRepositoryImpl(FakeSettingsPrefsDao(), store)
        reopened.loadExtras()
        assertEquals(ExtendedThemeMode.DARK, reopened.observeAppearance().value.themeMode)
    }

    @Test
    fun `appearance edits share the repository keys read by settings`() = runTest(testDispatcher) {
        startCollecting()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.canRestorePrevious)

        vm.setThemeMode(ExtendedThemeMode.AMOLED)
        vm.setAccentPalette(AccentPalette.GOLD)
        advanceUntilIdle()

        // SettingsViewModel maps this shared palette back to its own AccentPreset.
        assertEquals(AccentPalette.GOLD, repo.observeAppearance().value.accentPalette)
        assertEquals(ExtendedThemeMode.AMOLED, repo.observeAppearance().value.themeMode)
        assertTrue(vm.uiState.value.canRestorePrevious)

        val settingsVm = SettingsViewModel(
            context = android.content.ContextWrapper(null),
            preferencesRepository = repo,
            authRepository = FakeSettingsAuthRepository(),
            syncProvider = app.anibasic.android.domain.usecase.SyncProviderUseCase(FakeSettingsSyncRepository()),
        )
        backgroundScope.launch { settingsVm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(ExtendedThemeMode.AMOLED, settingsVm.uiState.value.extendedThemeMode)
        assertEquals(AccentPalette.GOLD, settingsVm.uiState.value.accentPalette)
        assertEquals(app.anibasic.android.ui.theme.AccentPreset.GOLD, settingsVm.uiState.value.accentPreset)
    }
}
