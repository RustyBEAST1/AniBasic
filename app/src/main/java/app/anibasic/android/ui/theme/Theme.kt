package app.anibasic.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.ExtendedThemeMode

@Composable
fun AniBasicTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    atmosphere: AnimeAtmosphere? = null,
    content: @Composable () -> Unit,
) {
    val isDark = when (appearance.themeMode) {
        ExtendedThemeMode.SYSTEM -> isSystemInDarkTheme()
        ExtendedThemeMode.LIGHT -> false
        ExtendedThemeMode.DARK, ExtendedThemeMode.AMOLED -> true
    }
    val isAmoled = appearance.themeMode == ExtendedThemeMode.AMOLED

    // Midnight Glass is the base world until the user picks another colour in Appearance.
    val world = remember(appearance.accentPalette, appearance.customAccentArgb, isDark) {
        AniColorWorlds.resolve(
            palette = appearance.accentPalette,
            customAccentArgb = appearance.customAccentArgb,
            isDark = isDark,
        )
    }
    val palettePrimary = world.accent
    val primary = if (appearance.dynamicDetailAtmosphere && atmosphere != null) atmosphere.accent else palettePrimary
    // Bright accents such as warm gold take near-black ink; deeper accents keep white ink.
    val onPrimary = if (primary.luminance() > 0.32f) Color(0xFF0D0D0F) else Color.White

    val colorScheme = if (isDark) {
        // AMOLED pins the canvas to true black and keeps surfaces neutral near-black; the
        // selected world still drives accents, buttons and chrome.
        val ink = if (isAmoled) Color(0xFF000000) else world.background
        val surface = if (isAmoled) Color(0xFF07080A) else world.surface
        val variant = if (isAmoled) Color(0xFF0D0F13) else world.surfaceVariant
        val elevated = if (isAmoled) Color(0xFF121419) else world.surfaceElevated
        val onBg = world.onBackground
        val onSurface = world.onBackground
        val outline = if (isAmoled) Color(0x3DE6EDFA) else world.border.copy(alpha = 0.30f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = onBg,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = elevated,
            onSecondaryContainer = onSurface,
            tertiary = primary.copy(alpha = 0.8f),
            onTertiary = onPrimary,
            background = ink,
            onBackground = onBg,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = variant,
            onSurfaceVariant = world.muted,
            // The whole surface-container family is pinned to the active world so Material
            // components (sheets, dialogs, menus) never fall back to baseline purple-greys.
            surfaceContainerLowest = ink,
            surfaceContainerLow = surface,
            surfaceContainer = variant,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = elevated,
            surfaceDim = ink,
            surfaceBright = elevated,
            inverseSurface = onBg,
            inverseOnSurface = world.background,
            inversePrimary = primary,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.14f),
            error = GildedNightPalette.Error,
            onError = Color(0xFF1B0808),
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = world.onBackground,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = world.surfaceVariant,
            onSecondaryContainer = world.onBackground,
            background = world.background,
            onBackground = world.onBackground,
            surface = world.surface,
            onSurface = world.onBackground,
            surfaceVariant = world.surfaceVariant,
            onSurfaceVariant = world.muted,
            surfaceContainerLowest = world.background,
            surfaceContainerLow = world.surface,
            surfaceContainer = world.surfaceVariant,
            surfaceContainerHigh = world.surfaceElevated,
            surfaceContainerHighest = world.surfaceElevated,
            surfaceDim = world.surfaceVariant,
            surfaceBright = world.surface,
            inverseSurface = world.onBackground,
            inverseOnSurface = world.background,
            inversePrimary = primary,
            outline = world.accent.copy(alpha = 0.30f),
            outlineVariant = world.accent.copy(alpha = 0.14f),
            error = Color(0xFFB3261E),
            onError = Color.White,
            scrim = Color.Black,
        )
    }

    val spacing = AppSpacing.forDensity(appearance.layoutDensity)
    val dimensions = AppDimensions.from(appearance)
    // Base insets; the app shell refines contentBottom with the live dock height, dock
    // visibility and the measured system navigation-bar inset via LocalAniInsets.
    val insets = remember(spacing) { AniInsets.from(spacing) }
    val typography = AppTypography.from(appearance)
    val shapes = AppShapes.from(appearance.cardCornerRadiusDp)
    val surfaces = rememberAniSurfaces(isDark = isDark, isAmoled = isAmoled, world = world, appearance = appearance)
    val gradients = remember(
        primary,
        colorScheme.background,
        isDark,
        world,
        appearance.style,
        appearance.glassOpacity,
        appearance.backgroundTintStrength,
    ) {
        AniGradientTokens.from(
            primary = primary,
            background = colorScheme.background,
            isDark = isDark,
            cinematic = appearance.style != AppearanceStyle.MINIMAL,
            glassOpacity = appearance.glassOpacity,
            tintStrength = appearance.backgroundTintStrength,
            world = world,
        )
    }

    CompositionLocalProvider(
        LocalAppearanceSettings provides appearance,
        LocalAppSpacing provides spacing,
        LocalAppDimensions provides dimensions,
        LocalAniInsets provides insets,
        LocalAniWorld provides world,
        LocalAniSurfaces provides surfaces,
        LocalAniGradients provides gradients,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
