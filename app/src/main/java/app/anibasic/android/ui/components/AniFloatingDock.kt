package app.anibasic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniGlassVariant
import app.anibasic.android.ui.theme.AniIconSize
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.GildedNightPalette
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.pressScale
import app.anibasic.android.ui.theme.rememberReducedMotion

/** One destination in the floating Gilded Night dock. */
data class AniDockDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Gilded Night floating bottom dock (Phase 2).
 *
 * One centred, rounded-rect smoked glass bar ([AniGlassVariant.DOCK] on [AniShapes.nav]) with
 * five evenly distributed destinations. The selected destination gets a compact gold-tinted
 * raised indicator tile ([AniGlassVariant.INDICATOR]) plus a short gold underline, a slight scale
 * change and a semibold label, so selection never relies on colour alone. Icons and labels are
 * porcelain [GildedNightPalette.TextPrimary] when selected and [GildedNightPalette.DockInactive]
 * when idle on dark worlds (light worlds keep their own ink/muted colours).
 *
 * Placement, side margins, navigation-bar inset and scroll clearance are owned by
 * [AniAppScaffold]; this composable only draws the bar itself and measures its own height
 * (it can grow slightly at large font scales, and the scaffold picks that up).
 *
 * Motion: the indicator tile and underline use a restrained spring; under reduced motion
 * [AppMotion.duration] returns 0ms and the spring is replaced by an instant switch. The dock
 * does not blur or sample content behind it.
 */
@Composable
fun AniFloatingDock(
    destinations: List<AniDockDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    compact: Boolean = false,
) {
    val appearance = LocalAppearanceSettings.current
    val reducedMotion = rememberReducedMotion()
    val surfaces = LocalAniSurfaces.current
    val world = LocalAniWorld.current
    val accent = world.accent
    val motionMillis = AppMotion.duration(DOCK_TINT_MS, appearance)
    val selectionSpec: FiniteAnimationSpec<Float> = remember(reducedMotion) {
        if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        }
    }
    val labelsVisible = showLabels && !compact
    val selectedColor = if (surfaces.isDark) GildedNightPalette.TextPrimary else world.onBackground
    val idleColor = if (surfaces.isDark) GildedNightPalette.DockInactive else world.muted
    val tileShape = AniShapes.featured

    AniGlassSurface(
        variant = AniGlassVariant.DOCK,
        modifier = modifier,
        shape = AniShapes.nav,
        contentPadding = PaddingValues(AniLayout.dockInnerPadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val selected = currentRoute == destination.route
                val selection by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = selectionSpec,
                    label = "dockSelection",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) selectedColor else idleColor,
                    animationSpec = tween(motionMillis),
                    label = "dockContent",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AniLayout.dockTileMinHeight)
                        .pressScale(interactionSource, 0.96f)
                        .selectable(
                            selected = selected,
                            onClick = { onNavigate(destination.route) },
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = null,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Gold-tinted raised segment behind the active destination. Always composed and
                    // driven in the draw phase (graphicsLayer) so selection changes do not
                    // recompose the dock on every animation frame.
                    AniGlassSurface(
                        variant = AniGlassVariant.INDICATOR,
                        shape = tileShape,
                        ambientTint = accent,
                        modifier = Modifier
                            .matchParentSize()
                            .padding(1.dp)
                            .graphicsLayer {
                                alpha = selection
                                val scale = 0.90f + 0.10f * selection
                                scaleX = scale
                                scaleY = scale
                            },
                        content = {},
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = if (labelsVisible) null else destination.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(if (compact) AniIconSize.lg else AniIconSize.md)
                                .graphicsLayer {
                                    val scale = 0.94f + 0.08f * selection
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                        if (labelsVisible) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(if (labelsVisible) 3.dp else 4.dp))
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.dp)
                                .graphicsLayer {
                                    alpha = selection
                                    scaleX = 0.4f + 0.6f * selection
                                }
                                .background(accent, AniShapes.pill),
                        )
                    }
                }
            }
        }
    }
}

/** Base motion duration for dock selection colour changes; scaled by [AppMotion.duration]. */
private const val DOCK_TINT_MS = 220
