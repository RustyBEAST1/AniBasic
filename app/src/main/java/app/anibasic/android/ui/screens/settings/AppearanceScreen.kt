package app.anibasic.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import app.anibasic.android.domain.model.PosterSize
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSwatchInk
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.theme.pressScale
import kotlin.math.roundToInt

private val CustomAccentPresets: List<Pair<String, Long>> = listOf(
    "Gold" to 0xFFF2CE7A,
    "Steel" to 0xFF8A99B2,
    "Ice" to 0xFF8FB8F0,
    "Sky" to 0xFF6DB6FF,
    "Jade" to 0xFF5CD6A4,
    "Amber" to 0xFFF0A94B,
    "Coral" to 0xFFFF6B7E,
    "Lagoon" to 0xFF4FD1C5,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.settings
    var showResetDialog by remember { mutableStateOf(false) }

    AniBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 44.dp),
        ) {
            item(key = "appearance_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AniIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APPEARANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Look & feel",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // ---- Theme & colour -----------------------------------------------------------
            item(key = "theme_section") {
                Column {
                    SectionLabel("Theme & colour")
                    SettingsCard {
                        Text(
                            text = "Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = ExtendedThemeMode.entries.map { it.label to it },
                            selected = s.themeMode,
                            onSelect = { viewModel.setThemeMode(it) },
                        )
                        Text(
                            text = "Accent",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AccentPalette.entries.forEach { preset ->
                                AccentDot(
                                    label = preset.label,
                                    color = Color(preset.darkHex.toInt()),
                                    selected = s.accentPalette == preset,
                                    onClick = { viewModel.setAccentPalette(preset) },
                                )
                            }
                        }
                        if (s.accentPalette == AccentPalette.CUSTOM) {
                            Text(
                                text = "Custom shade",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CustomAccentPresets.forEach { (label, argb) ->
                                    AccentDot(
                                        label = label,
                                        color = Color(argb.toInt()),
                                        selected = s.customAccentArgb == argb,
                                        onClick = { viewModel.setCustomAccentArgb(argb) },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        AniDivider()
                        Text(
                            text = "Resets mode, accent, background and ambient tint to the AniBasic defaults.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                        )
                        AniTonalButton(
                            text = "Reset theme & colours",
                            onClick = { viewModel.resetThemeAndColors() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            // ---- Style --------------------------------------------------------------------
            item(key = "style_section") {
                Column {
                    SectionLabel("Surface style")
                    SettingsCard {
                        AppearanceStyle.entries.forEach { style ->
                            StyleCard(
                                style = style,
                                selected = s.style == style,
                                isDark = s.themeMode != ExtendedThemeMode.LIGHT,
                                onClick = { viewModel.setStylePreset(style) },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AniDivider()
                        Text(
                            text = "Background",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = BackgroundStyle.entries.map { it.label to it },
                            selected = s.backgroundStyle,
                            onSelect = { viewModel.setBackgroundStyle(it) },
                        )
                        ToggleRow(
                            title = "Detail atmosphere",
                            description = "Tint the background of a details page with colours pulled from its poster.",
                            checked = s.dynamicDetailAtmosphere,
                            onCheckedChange = { viewModel.setDynamicDetailAtmosphere(it) },
                        )
                        AppearanceSlider(
                            label = "Ambient tint strength",
                            valueText = "${(s.backgroundTintStrength * 100).roundToInt()}%",
                            value = s.backgroundTintStrength,
                            range = 0f..0.6f,
                            onChange = { viewModel.setBackgroundTintStrength(it) },
                        )
                        AniDivider()
                        Text(
                            text = "Chrome",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = GlassIntensity.entries.map { it.label to it },
                            selected = s.glassIntensity,
                            onSelect = { viewModel.setGlassIntensity(it) },
                        )
                        AppearanceSlider(
                            label = "Floating chrome opacity",
                            valueText = "${(s.glassOpacity * 100).roundToInt()}%",
                            value = s.glassOpacity,
                            range = 0.4f..1f,
                            onChange = { viewModel.setGlassOpacity(it) },
                        )
                        ToggleRow(
                            title = "Edge highlight",
                            description = "Specular rim around glass panes, floating bars and buttons.",
                            checked = s.glassBorderHighlight,
                            onCheckedChange = { viewModel.setGlassBorderHighlight(it) },
                        )
                        ToggleRow(
                            title = "Depth shadow",
                            description = "Soft shadow beneath elevated cards and floating bars.",
                            checked = s.glassDepthShadow,
                            onCheckedChange = { viewModel.setGlassDepthShadow(it) },
                        )
                        AniDivider()
                        AppearanceSlider(
                            label = "Corner radius",
                            valueText = "${s.cardCornerRadiusDp} dp",
                            value = s.cardCornerRadiusDp.toFloat(),
                            range = 16f..24f,
                            steps = 0,
                            isInt = true,
                            onChange = { viewModel.setCardCornerRadius(16.coerceAtLeast(it.roundToInt()).coerceAtMost(24)) },
                        )
                        Spacer(Modifier.height(8.dp))
                        AniTonalButton(
                            text = "Reset surface style",
                            onClick = { viewModel.resetGlass() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            // ---- Motion -------------------------------------------------------------------
            item(key = "motion_section") {
                Column {
                    SectionLabel("Motion")
                    SettingsCard {
                        Text(
                            text = "Animation intensity",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = AnimationIntensity.entries.map { it.label to it },
                            selected = s.animationIntensity,
                            onSelect = { viewModel.setAnimationIntensity(it) },
                        )
                        ToggleRow(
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
                    SectionLabel("Layout & typography")
                    SettingsCard {
                        Text(
                            text = "Layout density",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = LayoutDensity.entries.map { it.label to it },
                            selected = s.layoutDensity,
                            onSelect = { viewModel.setLayoutDensity(it) },
                        )
                        Text(
                            text = "Poster size",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = PosterSize.entries.map { it.label to it },
                            selected = s.posterSize,
                            onSelect = { viewModel.setPosterSize(it) },
                        )
                        Text(
                            text = "Poster shape",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = PosterAspectRatio.entries.map { it.label to it },
                            selected = s.posterAspectRatio,
                            onSelect = { viewModel.setPosterAspectRatio(it) },
                        )
                        Text(
                            text = "Poster display",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        Text(
                            text = "Used for the title tile while a poster loads or when none is available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        PillGroup(
                            options = app.anibasic.android.domain.model.PosterDisplay.entries.map { it.label to it },
                            selected = s.posterDisplay,
                            onSelect = { viewModel.setPosterDisplay(it) },
                        )
                        Text(
                            text = "Grid columns",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = GridColumns.entries.map { it.label to it },
                            selected = s.gridColumns,
                            onSelect = { viewModel.setGridColumns(it) },
                        )
                        Text(
                            text = "Font weight",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                        )
                        PillGroup(
                            options = FontWeightPreset.entries.map { it.label to it },
                            selected = s.fontWeightPreset,
                            onSelect = { viewModel.setFontWeightPreset(it) },
                        )
                        AppearanceSlider(
                            label = "Text size",
                            valueText = "${(s.fontScale * 100).roundToInt()}%",
                            value = s.fontScale,
                            range = 0.85f..1.25f,
                            onChange = { viewModel.setFontScale(it) },
                        )
                        Spacer(Modifier.height(6.dp))
                        AniTonalButton(
                            text = "Reset layout & type",
                            onClick = { viewModel.resetLayoutAndTypography() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            // ---- Navigation ---------------------------------------------------------------
            item(key = "nav_section") {
                Column {
                    SectionLabel("Navigation bar")
                    SettingsCard {
                        Spacer(Modifier.height(12.dp))
                        PillGroup(
                            options = NavBarStyle.entries.map { it.label to it },
                            selected = s.navBarStyle,
                            onSelect = { viewModel.setNavBarStyle(it) },
                        )
                        ToggleRow(
                            title = "Show tab labels",
                            description = "Display text under each tab icon.",
                            checked = s.showNavLabels,
                            onCheckedChange = { viewModel.setShowNavLabels(it) },
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            // ---- Discover sections --------------------------------------------------------
            item(key = "sections_section") {
                Column {
                    SectionLabel("Discover sections")
                    Text(
                        text = "Switch a rail off to hide it, or move it up to change the order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 4.dp),
                    )
                    SettingsCard(modifier = Modifier.padding(top = 10.dp)) {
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
                        )
                    }
                }
            }

            // ---- Reset & restore ----------------------------------------------------------
            item(key = "reset_section") {
                Column {
                    SectionLabel("Reset & restore")
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AniTonalButton(
                            text = "Restore previous look",
                            onClick = { viewModel.restorePrevious() },
                            enabled = state.canRestorePrevious,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        AniTonalButton(
                            text = "Reset everything",
                            onClick = { showResetDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Restoring brings back the look you had before your last appearance change. Resetting returns every theme, layout and Discover option to its AniBasic default.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Reset appearance?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = "Every theme, accent, layout, navigation and Discover section choice goes back to its default. You can still restore your previous look straight afterwards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAll()
                    },
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
private fun AccentDot(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(AniRadius.compact))
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = "$label accent"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(AniSwatchInk),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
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
            .padding(top = 10.dp)
            .pressScale(interactionSource, 0.985f)
            .aniSurface(
                shape = shape,
                floating = selected,
                elevated = selected,
                shadow = false,
            )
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StylePreview(style = style, isDark = isDark, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = style.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.bodySmall,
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
            .border(1.dp, ink.copy(alpha = 0.16f), RoundedCornerShape(if (style == AppearanceStyle.CINEMATIC) 14.dp else 10.dp)),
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
                    color = if (style == AppearanceStyle.LIQUID_GLASS) ink.copy(alpha = 0.42f) else ink.copy(alpha = 0.12f),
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
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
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
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AniIconButton(
            icon = Icons.Rounded.ArrowUpward,
            contentDescription = "Move ${config.type.label} up",
            onClick = { if (!isFirst) onMoveUp() },
            tint = if (isFirst) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            size = 34.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = config.type.label,
                style = MaterialTheme.typography.titleMedium,
                color = if (config.visible) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (isFirst) {
                Text(
                    text = "Always shown",
                    style = MaterialTheme.typography.labelSmall,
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

