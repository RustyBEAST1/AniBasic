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
import app.anibasic.android.domain.model.AccentPalette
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

    val palettePrimary = when (appearance.accentPalette) {
        AccentPalette.CUSTOM -> Color(appearance.customAccentArgb.toInt())
        else -> Color((if (isDark) appearance.accentPalette.darkHex else appearance.accentPalette.lightHex).toInt())
    }
    val primary = if (appearance.dynamicDetailAtmosphere && atmosphere != null) atmosphere.accent else palettePrimary
    val onPrimary = if (primary.luminance() > 0.5f) Color(0xFF14110B) else Color(0xFFFDFBF7)

    val colorScheme = if (isDark) {
        val ink = if (isAmoled) Color(0xFF000000) else DarkBackground
        val surface = if (isAmoled) Color(0xFF07080A) else DarkSurface
        val variant = if (isAmoled) Color(0xFF0D0F13) else DarkSurfaceVariant
        val elevated = if (isAmoled) Color(0xFF121419) else DarkSurfaceElevated
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = DarkOnBackground,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = elevated,
            onSecondaryContainer = DarkOnSurface,
            tertiary = primary.copy(alpha = 0.8f),
            onTertiary = onPrimary,
            background = ink,
            onBackground = DarkOnBackground,
            surface = surface,
            onSurface = DarkOnSurface,
            surfaceVariant = variant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            // The whole surface-container family is pinned to the ink palette: Material
            // components (sheets, dialogs, menus) otherwise fall back to baseline purple-greys.
            surfaceContainerLowest = ink,
            surfaceContainerLow = surface,
            surfaceContainer = variant,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = elevated,
            surfaceDim = ink,
            surfaceBright = elevated,
            inverseSurface = DarkOnBackground,
            inverseOnSurface = DarkBackground,
            inversePrimary = primary,
            outline = DarkOutline,
            outlineVariant = DarkOutlineSubtle,
            error = Color(0xFFF0746E),
            onError = Color(0xFF1B0808),
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = LightOnBackground,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightOnSurface,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceContainerLowest = LightBackground,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurfaceVariant,
            surfaceContainerHigh = LightSurfaceElevated,
            surfaceContainerHighest = LightSurfaceElevated,
            surfaceDim = LightSurfaceVariant,
            surfaceBright = LightSurface,
            inverseSurface = LightOnBackground,
            inverseOnSurface = LightBackground,
            inversePrimary = primary,
            outline = LightOutline,
            outlineVariant = LightOutlineSubtle,
            error = Color(0xFFB3261E),
            onError = Color.White,
            scrim = Color.Black,
        )
    }

    val spacing = AppSpacing.forDensity(appearance.layoutDensity)
    val dimensions = AppDimensions.from(appearance)
    val typography = AppTypography.from(appearance)
    val shapes = AppShapes.from(appearance.cardCornerRadiusDp)
    val surfaces = rememberAniSurfaces(isDark = isDark, isAmoled = isAmoled, appearance = appearance)
    val gradients = remember(primary, colorScheme.background, isDark, appearance.style, appearance.glassOpacity, appearance.backgroundTintStrength) {
        AniGradientTokens.from(
            primary = primary,
            background = colorScheme.background,
            isDark = isDark,
            cinematic = appearance.style != AppearanceStyle.MINIMAL,
            glassOpacity = appearance.glassOpacity,
            tintStrength = appearance.backgroundTintStrength,
        )
    }

    CompositionLocalProvider(
        LocalAppearanceSettings provides appearance,
        LocalAppSpacing provides spacing,
        LocalAppDimensions provides dimensions,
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
