package app.anibasic.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AnimationIntensity
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.BackgroundStyle
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.FontWeightPreset
import app.anibasic.android.domain.model.GlassIntensity
import app.anibasic.android.domain.model.GridColumns
import app.anibasic.android.domain.model.HomeSectionConfig
import app.anibasic.android.domain.model.LayoutDensity
import app.anibasic.android.domain.model.NavBarStyle
import app.anibasic.android.domain.model.PosterAspectRatio
import app.anibasic.android.domain.model.PosterDisplay
import app.anibasic.android.domain.model.PosterSize
import app.anibasic.android.ui.components.AniAccentSwatch
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniSettingsCard
import app.anibasic.android.ui.components.AniSettingsSectionLabel
import app.anibasic.android.ui.components.AniSettingsToggleRow
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.PreviewCanvasDark
import app.anibasic.android.ui.theme.PreviewCanvasLight
import app.anibasic.android.ui.theme.PreviewInkDark
import app.anibasic.android.ui.theme.PreviewInkLight
import app.anibasic.android.ui.theme.SwatchCheckInk
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = "appearance_top") {
                AniScreenHeader(
                    title = "Look & feel",
                    onBack = onBack,
                    subtitle = "Theme, surfaces, motion, layout and Discover sections. Changes stay on this device.",
                )
            }

            state.message?.let { message ->
                item(key = "appearance_message") {
                    Phase3NoticeCard(
                        label = "Notice",
                        text = message,
                        modifier = Modifier
                            .padding(horizontal = AniSpacingScale.space5)
                            .padding(bottom = AniSpacingScale.space3),
                    )
                }
            }

            // ---- Theme & colour -----------------------------------------------------------
            item(key = "theme_section") {
                Column {
                    AniSettingsSectionLabel("Theme & colour")
                    AniSettingsCard {
                        Text(
                            text = "Mode",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = ExtendedThemeMode.entries.map { it.label to it },
                            selected = s.themeMode,
                            onSelect = { viewModel.setThemeMode(it) },
                        )
                        Text(
                            text = "Accent",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1),
                        ) {
                            AccentPalette.entries.forEach { palette ->
                                val option = appearanceAccentOption(palette)
                                AniAccentSwatch(
                                    color = Color(option.argb.toInt()),
                                    selected = s.accentPalette == palette,
                                    onClick = { viewModel.setAccentPalette(palette) },
                                    contentDescription = option.description,
                                    label = option.label,
                                )
                            }
                        }
                        if (s.accentPalette == AccentPalette.CUSTOM) {
                            Text(
                                text = "Custom shade",
                                style = AniType.cardTitleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(
                                    top = AniSpacingScale.space4,
                                    bottom = AniSpacingScale.space2,
                                ),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1),
                            ) {
                                CustomAccentPresets.forEach { preset ->
                                    val option = customAccentOption(preset)
                                    AniAccentSwatch(
                                        color = Color(option.argb.toInt()),
                                        selected = s.customAccentArgb == preset.argb,
                                        onClick = { viewModel.setCustomAccentArgb(preset.argb) },
                                        contentDescription = option.description,
                                        label = option.label,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(AniSpacingScale.space3))
                        AniDivider()
                        Text(
                            text = "Resets mode, accent, background and ambient tint to the AniBasic defaults.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space2,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        AniActionPill(
                            label = "Reset theme & colours",
                            onClick = {
                                viewModel.requestReset(AppearanceResetTarget.THEME_AND_COLORS)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                    }
                }
            }

            // ---- Style --------------------------------------------------------------------
            item(key = "style_section") {
                Column {
                    AniSettingsSectionLabel("Surface style")
                    AniSettingsCard {
                        AppearanceStyle.entries.forEach { style ->
                            StyleCard(
                                style = style,
                                selected = s.style == style,
                                isDark = s.themeMode != ExtendedThemeMode.LIGHT,
                                onClick = { viewModel.setStylePreset(style) },
                            )
                        }
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniDivider()
                        Text(
                            text = "Background",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = BackgroundStyle.entries.map { it.label to it },
                            selected = s.backgroundStyle,
                            onSelect = { viewModel.setBackgroundStyle(it) },
                        )
                        AniSettingsToggleRow(
                            title = "Detail atmosphere",
                            description = "Tint the background of a details page with colours pulled from its poster.",
                            checked = s.dynamicDetailAtmosphere,
                            onCheckedChange = { viewModel.setDynamicDetailAtmosphere(it) },
                        )
                        AppearanceSlider(
                            label = "Ambient tint strength",
                            valueText = appearancePercentText(s.backgroundTintStrength),
                            value = s.backgroundTintStrength,
                            range = 0f..0.6f,
                            onChange = { viewModel.setBackgroundTintStrength(it) },
                        )
                        AniDivider()
                        Text(
                            text = "Chrome",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = GlassIntensity.entries.map { it.label to it },
                            selected = s.glassIntensity,
                            onSelect = { viewModel.setGlassIntensity(it) },
                        )
                        AppearanceSlider(
                            label = "Floating chrome opacity",
                            valueText = appearancePercentText(s.glassOpacity),
                            value = s.glassOpacity,
                            range = 0.4f..1f,
                            onChange = { viewModel.setGlassOpacity(it) },
                        )
                        AniSettingsToggleRow(
                            title = "Edge highlight",
                            description = "Specular rim around glass panes, floating bars and buttons.",
                            checked = s.glassBorderHighlight,
                            onCheckedChange = { viewModel.setGlassBorderHighlight(it) },
                        )
                        AniSettingsToggleRow(
                            title = "Depth shadow",
                            description = "Soft shadow beneath elevated cards and floating bars.",
                            checked = s.glassDepthShadow,
                            onCheckedChange = { viewModel.setGlassDepthShadow(it) },
                        )
                        AniDivider()
                        AppearanceSlider(
                            label = "Corner radius",
                            valueText = appearanceCornerRadiusText(s.cardCornerRadiusDp),
                            value = s.cardCornerRadiusDp.toFloat(),
                            range = 16f..24f,
                            steps = 0,
                            isInt = true,
                            onChange = {
                                viewModel.setCardCornerRadius(
                                    16.coerceAtLeast(it.roundToInt()).coerceAtMost(24),
                                )
                            },
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniActionPill(
                            label = "Reset surface style",
                            onClick = {
                                viewModel.requestReset(AppearanceResetTarget.SURFACE_STYLE)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                    }
                }
            }

            // ---- Motion -------------------------------------------------------------------
            item(key = "motion_section") {
                Column {
                    AniSettingsSectionLabel("Motion")
                    AniSettingsCard {
                        Text(
                            text = "Animation intensity",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = AnimationIntensity.entries.map { it.label to it },
                            selected = s.animationIntensity,
                            onSelect = { viewModel.setAnimationIntensity(it) },
                        )
                        AniSettingsToggleRow(
                            title = "Always reduce motion",
                            description = "Turn off fades and scale effects even if your device hasn't asked for it.",
                            checked = s.reducedMotionOverride,
                            onCheckedChange = { viewModel.setReducedMotionOverride(it) },
                        )
                    }
                }
            }

            // ---- Layout & typography ------------------------------------------------------
            item(key = "layout_section") {
                Column {
                    AniSettingsSectionLabel("Layout & typography")
                    AniSettingsCard {
                        Text(
                            text = "Layout density",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = LayoutDensity.entries.map { it.label to it },
                            selected = s.layoutDensity,
                            onSelect = { viewModel.setLayoutDensity(it) },
                        )
                        Text(
                            text = "Poster size",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = PosterSize.entries.map { it.label to it },
                            selected = s.posterSize,
                            onSelect = { viewModel.setPosterSize(it) },
                        )
                        Text(
                            text = "Poster shape",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = PosterAspectRatio.entries.map { it.label to it },
                            selected = s.posterAspectRatio,
                            onSelect = { viewModel.setPosterAspectRatio(it) },
                        )
                        Text(
                            text = "Poster display",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        Text(
                            text = "Used for the title tile while a poster loads or when none is available.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = AniSpacingScale.space2),
                        )
                        PillGroup(
                            options = PosterDisplay.entries.map { it.label to it },
                            selected = s.posterDisplay,
                            onSelect = { viewModel.setPosterDisplay(it) },
                        )
                        Text(
                            text = "Grid columns",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = GridColumns.entries.map { it.label to it },
                            selected = s.gridColumns,
                            onSelect = { viewModel.setGridColumns(it) },
                        )
                        Text(
                            text = "Font weight",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        PillGroup(
                            options = FontWeightPreset.entries.map { it.label to it },
                            selected = s.fontWeightPreset,
                            onSelect = { viewModel.setFontWeightPreset(it) },
                        )
                        AppearanceSlider(
                            label = "Text size",
                            valueText = appearancePercentText(s.fontScale),
                            value = s.fontScale,
                            range = 0.85f..1.25f,
                            onChange = { viewModel.setFontScale(it) },
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniActionPill(
                            label = "Reset layout & type",
                            onClick = {
                                viewModel.requestReset(AppearanceResetTarget.LAYOUT_AND_TYPE)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                    }
                }
            }

            // ---- Navigation ---------------------------------------------------------------
            item(key = "nav_section") {
                Column {
                    AniSettingsSectionLabel("Navigation bar")
                    AniSettingsCard {
                        Spacer(Modifier.height(AniSpacingScale.space3))
                        PillGroup(
                            options = NavBarStyle.entries.map { it.label to it },
                            selected = s.navBarStyle,
                            onSelect = { viewModel.setNavBarStyle(it) },
                        )
                        AniSettingsToggleRow(
                            title = "Show tab labels",
                            description = "Display text under each tab icon.",
                            checked = s.showNavLabels,
                            onCheckedChange = { viewModel.setShowNavLabels(it) },
                        )
                        Spacer(Modifier.height(AniSpacingScale.space1))
                    }
                }
            }

            // ---- Discover sections --------------------------------------------------------
            item(key = "sections_section") {
                Column {
                    AniSettingsSectionLabel("Discover sections")
                    Text(
                        text = "Switch a rail off to hide it, or move it up to change the order.",
                        style = AniType.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = AniSpacingScale.space5,
                            vertical = AniSpacingScale.space1,
                        ),
                    )
                    AniSettingsCard(modifier = Modifier.padding(top = AniSpacingScale.space2)) {
                        s.homeSections.forEachIndexed { index, config ->
                            HomeSectionRow(
                                config = config,
                                isFirst = index == 0,
                                onMoveUp = { viewModel.moveHomeSectionUp(config.type) },
                                onToggle = { viewModel.toggleHomeSection(config.type) },
                            )
                            if (index < s.homeSections.lastIndex) AniDivider()
                        }
                        Text(
                            text = "The featured hero is always shown and \"For You\" is added automatically from your library taste.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space2,
                                bottom = AniSpacingScale.space3,
                            ),
                        )
                    }
                }
            }

            // ---- Reset & restore ----------------------------------------------------------
            item(key = "reset_section") {
                Column {
                    AniSettingsSectionLabel("Reset & restore")
                    AniSettingsCard {
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniActionPill(
                            label = "Restore previous look",
                            onClick = { viewModel.restorePrevious() },
                            enabled = state.canRestorePrevious,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniActionPill(
                            label = "Reset everything",
                            onClick = {
                                viewModel.requestReset(AppearanceResetTarget.EVERYTHING)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        Text(
                            text = "Restoring brings back the look you had before your last appearance change. Resetting returns every theme, layout and Discover option to its AniBasic default.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                horizontal = AniSpacingScale.space1,
                                vertical = AniSpacingScale.space1,
                            ),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space1))
                    }
                }
            }
        }
    }

    state.pendingReset?.let { target ->
        DestructiveConfirmDialog(
            title = appearanceResetTitle(target),
            message = appearanceResetMessage(target),
            confirmLabel = appearanceResetConfirmLabel(target),
            busy = state.resetInProgress,
            error = state.resetError,
            onConfirm = { viewModel.confirmReset() },
            onDismiss = { viewModel.dismissReset() },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> PillGroup(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
    ) {
        options.forEach { (label, value) ->
            AniPill(
                label = label,
                selected = selected == value,
                onClick = { onSelect(value) },
            )
        }
    }
}

@Composable
private fun StyleCard(
    style: AppearanceStyle,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(AniRadius.control)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AniSpacingScale.space2)
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = shape, raised = selected)
            .then(
                if (selected) {
                    Modifier.border(width = 1.5.dp, color = accent, shape = shape)
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = AniSpacingScale.space3, vertical = AniSpacingScale.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StylePreview(style = style, isDark = isDark, accent = accent)
        Spacer(Modifier.width(AniSpacingScale.space3))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = style.label,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AniSpacingScale.space1))
            Text(
                text = style.subtitle,
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}

@Composable
private fun StylePreview(style: AppearanceStyle, isDark: Boolean, accent: Color) {
    val base = if (isDark) PreviewCanvasDark else PreviewCanvasLight
    val ink = if (isDark) PreviewInkDark else PreviewInkLight
    val cardColor = when (style) {
        AppearanceStyle.MINIMAL -> ink.copy(alpha = if (isDark) 0.08f else 0.07f)
        AppearanceStyle.LIQUID_GLASS -> ink.copy(alpha = if (isDark) 0.14f else 0.12f)
        AppearanceStyle.CINEMATIC -> accent.copy(alpha = 0.30f)
    }
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(if (style == AppearanceStyle.CINEMATIC) 14.dp else 10.dp))
            .background(base)
            .border(
                1.dp,
                ink.copy(alpha = 0.16f),
                RoundedCornerShape(if (style == AppearanceStyle.CINEMATIC) 14.dp else 10.dp),
            ),
    ) {
        if (style == AppearanceStyle.CINEMATIC) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.55f)),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(7.dp)
                .size(width = 24.dp, height = 14.dp)
                .clip(RoundedCornerShape(AniRadius.tiny))
                .then(
                    if (style == AppearanceStyle.LIQUID_GLASS) {
                        Modifier.background(
                            Brush.linearGradient(
                                listOf(
                                    ink.copy(alpha = 0.30f),
                                    ink.copy(alpha = 0.12f),
                                    accent.copy(alpha = 0.22f),
                                ),
                            ),
                            RoundedCornerShape(AniRadius.tiny),
                        )
                    } else {
                        Modifier.background(cardColor)
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (style == AppearanceStyle.LIQUID_GLASS) {
                        ink.copy(alpha = 0.42f)
                    } else {
                        ink.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(AniRadius.tiny),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 9.dp)
                .size(width = 12.dp, height = 3.dp)
                .clip(AniShapes.pill)
                .background(accent),
        )
    }
}

@Composable
private fun AppearanceSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    steps: Int = 0,
    isInt: Boolean = false,
) {
    Column(
        modifier = Modifier.padding(
            top = AniSpacingScale.space2,
            bottom = AniSpacingScale.space1,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = AniType.metadata,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
            )
        }
        Slider(
            value = value,
            onValueChange = { raw ->
                val next = if (isInt) raw.roundToInt().toFloat() else raw
                onChange(next)
            },
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            ),
        )
    }
}

@Composable
private fun HomeSectionRow(
    config: HomeSectionConfig,
    isFirst: Boolean,
    onMoveUp: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AniLayout.touchTargetMin)
            .padding(vertical = AniSpacingScale.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Disabled state comes from AniIconButton itself: no click, disabled() semantics,
        // 0.38 alpha and no press-scale animation on the first, immovable section.
        AniIconButton(
            icon = Icons.Rounded.ArrowUpward,
            contentDescription = "Move ${config.type.label} up",
            onClick = onMoveUp,
            enabled = !isFirst,
            tint = MaterialTheme.colorScheme.onSurface,
            size = 34.dp,
        )
        Spacer(Modifier.width(AniSpacingScale.space2))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = config.type.label,
                style = AniType.cardTitleSmall,
                color = if (config.visible) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (isFirst) {
                Text(
                    text = "Always shown",
                    style = AniType.tinyLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = config.visible,
            onCheckedChange = { onToggle() },
            enabled = !isFirst,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                disabledCheckedThumbColor = MaterialTheme.colorScheme.onPrimary,
                disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            ),
        )
    }
}
