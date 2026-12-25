package app.anibasic.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Global AniBasic shape scale, retuned for Gilded Night.
 *
 * Every surface in the app maps onto one of these roles instead of inventing a radius:
 * - [tiny] 6dp: inner bones, skeleton lines, miniature bars
 * - [compact] 10dp: compact controls, chips, nested thumbnails (roadmap: 10-12dp)
 * - [control] 12dp: inputs, small buttons, list rows, dropdowns
 * - [card] 16dp: standard content cards and media tiles (roadmap: 16dp)
 * - [featured] 20dp: featured cards, spotlights, floating controls (roadmap: 20-24dp)
 * - [panel] 24dp: large panels, hero blocks, bottom sheets (roadmap: 20-24dp)
 * - [sheet] 24dp: top corners of bottom sheets and dialogs
 * - [dock] 28dp: floating bottom navigation dock (roadmap: 28dp)
 *
 * Pills and badges use [AniShapes.pill] (fully rounded). The user's card radius preference
 * (`cardCornerRadiusDp`, 16..24dp) still maps onto Material's `medium` role through
 * [AppShapes.from]; the fixed roles above stay independent.
 */
object AniRadius {
    /** 6dp: tiny thumbnails, skeleton lines and miniature bars. */
    val tiny: Dp = 6.dp

    /** 10dp: compact controls, chips and nested thumbnails. */
    val compact: Dp = 10.dp

    /** 12dp: inputs, small buttons, list rows and dropdowns. */
    val control: Dp = 12.dp

    /** 16dp: standard content cards and media tiles. */
    val card: Dp = 16.dp

    /** 20dp: featured cards, spotlights and floating controls. */
    val featured: Dp = 20.dp

    /** 24dp: large panels, hero blocks and sheets. */
    val panel: Dp = 24.dp

    /** 24dp: top corners of bottom sheets and dialogs. */
    val sheet: Dp = 24.dp

    /** 28dp: floating bottom navigation dock. */
    val dock: Dp = 28.dp
}

object AniShapes {
    /** Fully rounded pill: badges, filter chips, selected navigation indicator. */
    val pill: Shape = RoundedCornerShape(percent = 50)

    /** Floating bottom navigation container (28dp). */
    val nav: Shape = RoundedCornerShape(AniRadius.dock)

    /** Standard content card shape (16dp). */
    val card: Shape = RoundedCornerShape(AniRadius.card)

    /** Compact control shape (12dp). */
    val control: Shape = RoundedCornerShape(AniRadius.control)

    /** Featured card / floating control shape (20dp). */
    val featured: Shape = RoundedCornerShape(AniRadius.featured)

    /** Bottom sheet with 24dp top corners only. */
    val sheet: Shape = RoundedCornerShape(topStart = AniRadius.sheet, topEnd = AniRadius.sheet)
}

/** Default Material shape mapping (card radius 16dp) used before [AppShapes.from] is provided. */
val AniBasicShapes = Shapes(
    extraSmall = RoundedCornerShape(AniRadius.compact),
    small = RoundedCornerShape(AniRadius.control),
    medium = RoundedCornerShape(AniRadius.card),
    large = RoundedCornerShape(AniRadius.panel),
    extraLarge = RoundedCornerShape(AniRadius.sheet),
)
