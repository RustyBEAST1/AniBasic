package app.anibasic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.LocalAniInsets

/**
 * Shared application shell scaffold (Gilded Night, Phase 2).
 *
 * Owns the things that must be identical on every route so screens never duplicate them:
 * - the deep-charcoal root canvas drawn behind the system bars (screens paint their colour world
 *   and artwork backdrop on top through [AniScreenScaffold] / [AniBackground]);
 * - the horizontal safe-drawing inset so content never sits under a display cutout or side system
 *   bar in landscape (vertical insets stay per-screen: headers, [AniInsets.contentBottom]);
 * - the floating dock slot: bottom-centre, capped at [AniLayout.dockMaxWidth], with consistent
 *   side margins, the measured system navigation-bar inset plus the dock bottom margin;
 * - the single source of truth for [AniInsets]: the measured dock height, whether the dock is
 *   visible on this route and the navigation-bar inset are published through [LocalAniInsets],
 *   so scrollable screens just read `LocalAniInsets.current.contentBottom` and never hard-code
 *   a dock reservation.
 *
 * This is the only inset override in the app; there is no second inset system.
 */
@Composable
fun AniAppScaffold(
    modifier: Modifier = Modifier,
    dockVisible: Boolean = true,
    dock: (@Composable () -> Unit)? = null,
    dockSideMargin: Dp = AniLayout.dockSideMargin,
    dockBottomMargin: Dp = AniLayout.dockBottomMargin,
    content: @Composable () -> Unit,
) {
    val parentInsets = LocalAniInsets.current
    val density = LocalDensity.current
    // System navigation-bar inset (gesture handle or three-button bar) measured from the window.
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var measuredDockHeight by remember { mutableStateOf(AniLayout.dockHeight) }
    val dockHeight = if (dockVisible) {
        maxOf(measuredDockHeight, AniLayout.dockHeight)
    } else {
        AniLayout.dockHeight
    }
    val shellInsets = remember(parentInsets, dockVisible, navigationBarBottom, dockHeight, dockBottomMargin) {
        parentInsets.copy(
            contentBottom = AniLayout.bottomClearance(
                dockVisible = dockVisible,
                navigationBarBottom = navigationBarBottom,
                dockHeight = dockHeight,
                dockBottomMargin = dockBottomMargin,
            ),
            dockVisible = dockVisible,
            dockHeight = dockHeight,
            navigationBarBottom = navigationBarBottom,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            CompositionLocalProvider(LocalAniInsets provides shellInsets) {
                content()
            }
        }

        val dockContent = dock
        if (dockVisible && dockContent != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = AniLayout.dockMaxWidth)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(
                        start = dockSideMargin,
                        end = dockSideMargin,
                        bottom = navigationBarBottom + dockBottomMargin,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            val height = with(density) { size.height.toDp() }
                            val clamped = maxOf(height, AniLayout.dockHeight)
                            if (clamped > measuredDockHeight + 0.5.dp || clamped < measuredDockHeight - 0.5.dp) {
                                measuredDockHeight = clamped
                            }
                        },
                ) {
                    dockContent()
                }
            }
        }
    }
}

/**
 * Per-screen scaffold used by every screen as its root: the colour-world background plus the
 * screen's content. It delegates to [AniBackground], so backdrop artwork, ambient glow, AMOLED
 * and Minimal behaviour are unchanged.
 *
 * Set [applyStatusBarInset] only for screens whose own header does not apply a status-bar inset
 * (for example Calendar): the background still fills behind the status bar while content starts
 * below it. Bottom scroll clearance always comes from [LocalAniInsets].current.contentBottom.
 */
@Composable
fun AniScreenScaffold(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    artworkUrl: String? = null,
    applyStatusBarInset: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    AniBackground(modifier = modifier, glowColor = glowColor, artworkUrl = artworkUrl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (applyStatusBarInset) Modifier.statusBarsPadding() else Modifier),
            content = content,
        )
    }
}
