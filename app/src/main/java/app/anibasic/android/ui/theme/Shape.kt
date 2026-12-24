package app.anibasic.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Global AniBasic shape scale used by the Smoked Gold system.
 *
 * Every surface in the app maps onto one of these five roles instead of inventing a radius:
 * - [compact] 12dp: inner bones, tiny thumbnails, nested chips
 * - [control] 16dp: inputs, small buttons, list rows, dropdowns
 * - [card] 20dp: default cards and media tiles (follows the user's card radius preference, 16..24dp)
 * - [panel] 24dp: large panels, hero blocks, bottom sheets' content containers
 * - [sheet] 28dp: top corners of bottom sheets and dialogs
 *
 * Pills and badges use [AniShapes.pill] (fully rounded); the floating bottom navigation uses
 * [AniShapes.nav] (also fully rounded).
 */
object AniRadius {
    /** 6dp: tiny thumbnails, skeleton lines and miniature bars. */
    val tiny: Dp = 6.dp
    val compact: Dp = 12.dp
    val control: Dp = 16.dp
    val card: Dp = 20.dp
    val panel: Dp = 24.dp
    val sheet: Dp = 28.dp
}

object AniShapes {
    /** Fully rounded pill: badges, filter chips, selected navigation indicator. */
    val pill: Shape = RoundedCornerShape(percent = 50)

    /** Floating bottom navigation container. */
    val nav: Shape = RoundedCornerShape(percent = 50)

    /** Bottom sheet with 28dp top corners only. */
    val sheet: Shape = RoundedCornerShape(topStart = AniRadius.sheet, topEnd = AniRadius.sheet)
}

/** Default Material shape mapping (card radius 20dp) used before [AppShapes.from] is provided. */
val AniBasicShapes = Shapes(
    extraSmall = RoundedCornerShape(AniRadius.compact),
    small = RoundedCornerShape(AniRadius.control),
    medium = RoundedCornerShape(AniRadius.card),
    large = RoundedCornerShape(AniRadius.panel),
    extraLarge = RoundedCornerShape(AniRadius.sheet),
)
