package app.anibasic.android.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AnimationIntensity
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
import app.anibasic.android.domain.model.PosterAspectRatio
import app.anibasic.android.domain.model.PosterDisplay
import app.anibasic.android.domain.model.PosterSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppearanceUiState(
    val settings: AppearanceSettings = AppearanceSettings(),
    val canRestorePrevious: Boolean = false,
    val pendingReset: AppearanceResetTarget? = null,
    val resetInProgress: Boolean = false,
    val resetError: String? = null,
    val message: String? = null,
)

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepositoryImpl,
) : ViewModel() {

    private data class AppearanceOperationState(
        val pendingReset: AppearanceResetTarget? = null,
        val resetInProgress: Boolean = false,
        val resetError: String? = null,
        val message: String? = null,
    )

    private val operationFlow = MutableStateFlow(AppearanceOperationState())

    val uiState: StateFlow<AppearanceUiState> = combine(
        operationFlow,
        preferencesRepository.observeAppearance(),
        preferencesRepository.observePreviousAppearance(),
    ) { operations, current, previous ->
        AppearanceUiState(
            settings = current,
            canRestorePrevious = previous != null && previous != current,
            pendingReset = operations.pendingReset,
            resetInProgress = operations.resetInProgress,
            resetError = operations.resetError,
            message = operations.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppearanceUiState(),
    )

    fun setThemeMode(mode: ExtendedThemeMode) = update { it.copy(themeMode = mode) }
    fun setAccentPalette(palette: AccentPalette) = update { it.copy(accentPalette = palette) }
    fun setCustomAccentArgb(argb: Long) = update {
        it.copy(accentPalette = AccentPalette.CUSTOM, customAccentArgb = argb)
    }
    fun setStylePreset(style: AppearanceStyle) = update { it.withStylePreset(style) }
    fun setAnimationIntensity(intensity: AnimationIntensity) = update { it.copy(animationIntensity = intensity) }
    fun setReducedMotionOverride(enabled: Boolean) = update { it.copy(reducedMotionOverride = enabled) }
    fun setBackgroundStyle(style: BackgroundStyle) = update { it.copy(backgroundStyle = style) }
    fun setDynamicDetailAtmosphere(enabled: Boolean) = update { it.copy(dynamicDetailAtmosphere = enabled) }
    fun setBackgroundTintStrength(strength: Float) = update { it.copy(backgroundTintStrength = strength) }
    fun setGlassIntensity(intensity: GlassIntensity) = update { it.copy(glassIntensity = intensity) }
    fun setGlassOpacity(opacity: Float) = update { it.copy(glassOpacity = opacity) }
    fun setGlassBorderHighlight(enabled: Boolean) = update { it.copy(glassBorderHighlight = enabled) }
    fun setGlassDepthShadow(enabled: Boolean) = update { it.copy(glassDepthShadow = enabled) }
    fun setCardCornerRadius(dp: Int) = update { it.copy(cardCornerRadiusDp = dp) }
    fun setFontScale(scale: Float) = update { it.copy(fontScale = scale) }
    fun setFontWeightPreset(preset: FontWeightPreset) = update { it.copy(fontWeightPreset = preset) }
    fun setLayoutDensity(density: LayoutDensity) = update { it.copy(layoutDensity = density) }
    fun setPosterSize(size: PosterSize) = update { it.copy(posterSize = size) }
    fun setGridColumns(cols: GridColumns) = update { it.copy(gridColumns = cols) }
    fun setPosterAspectRatio(ratio: PosterAspectRatio) = update { it.copy(posterAspectRatio = ratio) }
    fun setPosterDisplay(display: PosterDisplay) = update { it.copy(posterDisplay = display) }
    fun setNavBarStyle(style: NavBarStyle) = update { it.copy(navBarStyle = style) }
    fun setShowNavLabels(show: Boolean) = update { it.copy(showNavLabels = show) }

    fun toggleHomeSection(type: HomeSectionType) = update { current ->
        val updated = current.homeSections.map {
            if (it.type == type) it.copy(visible = !it.visible) else it
        }
        current.copy(homeSections = updated)
    }

    fun moveHomeSectionUp(type: HomeSectionType) = update { current ->
        current.copy(homeSections = moveHomeSectionUp(current.homeSections, type))
    }

    /** Opens a confirmation dialog for a destructive reset; nothing changes until confirmReset. */
    fun requestReset(target: AppearanceResetTarget) {
        val current = operationFlow.value
        if (current.resetInProgress) return
        operationFlow.value = current.copy(pendingReset = target, resetError = null)
    }

    fun dismissReset() {
        val current = operationFlow.value
        if (current.resetInProgress) return
        operationFlow.value = current.copy(pendingReset = null, resetError = null)
    }

    fun confirmReset() {
        val current = operationFlow.value
        val target = current.pendingReset ?: return
        if (current.resetInProgress) return
        operationFlow.value = current.copy(resetInProgress = true, resetError = null)
        viewModelScope.launch {
            val result = runSuspendCatching { performReset(target) }
            val latest = operationFlow.value
            operationFlow.value = if (result.isSuccess) {
                latest.copy(
                    pendingReset = null,
                    resetInProgress = false,
                    resetError = null,
                    message = appearanceResetSuccessMessage(target),
                )
            } else {
                latest.copy(
                    resetInProgress = false,
                    resetError = appearanceResetFailureMessage(target),
                )
            }
        }
    }

    // Existing public reset APIs are preserved for callers/tests; the screen routes them through
    // requestReset + confirmReset so destructive actions always need confirmation.
    fun resetThemeAndColors() = performDirectReset(AppearanceResetTarget.THEME_AND_COLORS)
    fun resetGlass() = performDirectReset(AppearanceResetTarget.SURFACE_STYLE)
    fun resetLayoutAndTypography() = performDirectReset(AppearanceResetTarget.LAYOUT_AND_TYPE)
    fun resetAll() = performDirectReset(AppearanceResetTarget.EVERYTHING)

    fun restorePrevious() {
        val current = operationFlow.value
        if (current.resetInProgress) return
        val hasPrevious = preferencesRepository.observePreviousAppearance().value != null
        operationFlow.value = current.copy(resetInProgress = true, resetError = null)
        viewModelScope.launch {
            val result = runSuspendCatching { preferencesRepository.restorePreviousAppearance() }
            val latest = operationFlow.value
            operationFlow.value = if (result.isSuccess) {
                latest.copy(
                    resetInProgress = false,
                    message = if (hasPrevious) appearanceRestoreSuccessMessage() else latest.message,
                )
            } else {
                latest.copy(
                    resetInProgress = false,
                    message = appearanceRestoreFailureMessage(),
                )
            }
        }
    }

    private fun performDirectReset(target: AppearanceResetTarget) {
        val current = operationFlow.value
        if (current.resetInProgress) return
        operationFlow.value = current.copy(
            pendingReset = null,
            resetInProgress = true,
            resetError = null,
        )
        viewModelScope.launch {
            val result = runSuspendCatching { performReset(target) }
            val latest = operationFlow.value
            operationFlow.value = if (result.isSuccess) {
                latest.copy(
                    resetInProgress = false,
                    resetError = null,
                    message = appearanceResetSuccessMessage(target),
                )
            } else {
                latest.copy(
                    resetInProgress = false,
                    resetError = null,
                    message = appearanceResetFailureMessage(target),
                )
            }
        }
    }

    private suspend fun performReset(target: AppearanceResetTarget) {
        when (target) {
            AppearanceResetTarget.THEME_AND_COLORS ->
                preferencesRepository.updateAppearance(::resetThemeAndColorsSettings)
            AppearanceResetTarget.SURFACE_STYLE ->
                preferencesRepository.updateAppearance(::resetSurfaceStyleSettings)
            AppearanceResetTarget.LAYOUT_AND_TYPE ->
                preferencesRepository.updateAppearance(::resetLayoutAndTypeSettings)
            AppearanceResetTarget.EVERYTHING ->
                preferencesRepository.resetAppearanceToDefaults()
        }
    }

    private fun update(transform: (AppearanceSettings) -> AppearanceSettings) {
        viewModelScope.launch {
            preferencesRepository.updateAppearance(transform)
        }
    }
}
