package app.anibasic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniBorders
import app.anibasic.android.ui.theme.AniGlassVariant
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.AniBasicTheme
import app.anibasic.android.ui.theme.GildedNightPalette
import app.anibasic.android.ui.theme.aniContentSurface

/**
 * Preview-only showcase for the Gilded Night design system (Phase 1).
 *
 * These composables are never wired into navigation or production screens; they exist so Android
 * Studio previews and future component work can inspect the shared tokens, typography roles and
 * glass material variants without fake app data.
 */
@Preview(name = "Gilded Night - tokens and type", widthDp = 400, heightDp = 900, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun GildedNightTokensPreview() {
    AniBasicTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GildedNightPalette.Background)
                .padding(AniSpacingScale.space5),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
        ) {
            Text(
                text = "Gilded Night",
                style = AniType.screenTitle,
                color = GildedNightPalette.TextPrimary,
            )
            Text(
                text = "Section title",
                style = AniType.sectionTitle,
                color = GildedNightPalette.TextPrimary,
            )
            Text(
                text = "Card title",
                style = AniType.cardTitle,
                color = GildedNightPalette.TextPrimary,
            )
            Text(
                text = "Body copy stays on solid, readable content surfaces.",
                style = AniType.body,
                color = GildedNightPalette.TextSecondary,
            )
            Text(
                text = "METADATA · 12SP",
                style = AniType.metadata,
                color = GildedNightPalette.TextMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                ColorSwatch("BG", GildedNightPalette.Background)
                ColorSwatch("Surf", GildedNightPalette.Surface)
                ColorSwatch("Raised", GildedNightPalette.SurfaceRaised)
                ColorSwatch("Gold", GildedNightPalette.Gold)
                ColorSwatch("Soft", GildedNightPalette.GoldSoft)
                ColorSwatch("Deep", GildedNightPalette.GoldDeep)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aniContentSurface(shape = MaterialTheme.shapes.medium)
                    .padding(AniSpacingScale.space4),
            ) {
                Text(
                    text = "Content surface (solid, not glass)",
                    style = AniType.cardTitle,
                    color = GildedNightPalette.TextPrimary,
                )
            }
        }
    }
}

@Preview(name = "Gilded Night - glass variants", widthDp = 400, heightDp = 900, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun GildedNightGlassVariantsPreview() {
    AniBasicTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF243247), GildedNightPalette.Background, Color(0xFF8A6E3A)),
                    ),
                )
                .padding(AniSpacingScale.space5),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
            ) {
                for (variant in AniGlassVariant.entries) {
                    AniGlassSurface(
                        variant = variant,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            horizontal = AniSpacingScale.space4,
                            vertical = AniSpacingScale.space3,
                        ),
                        ambientTint = when (variant) {
                            AniGlassVariant.DOCK -> GildedNightPalette.Gold
                            AniGlassVariant.FLOATING_CONTROL -> Color(0xFF8FB8F0)
                            AniGlassVariant.SHEET -> Color(0xFF7D9B76)
                            AniGlassVariant.POPOVER -> Color(0xFFC66E94)
                            AniGlassVariant.INDICATOR -> GildedNightPalette.GoldSoft
                        },
                    ) {
                        Text(
                            text = "Glass · ${variant.name}",
                            style = AniType.cardTitleSmall,
                            color = GildedNightPalette.TextPrimary,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Gilded Night - shapes and spacing", widthDp = 400, heightDp = 500, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun GildedNightShapesPreview() {
    AniBasicTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GildedNightPalette.Background)
                .padding(AniSpacingScale.space5),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
        ) {
            val radii = listOf(
                "compact 10" to AniRadius.compact,
                "control 12" to AniRadius.control,
                "card 16" to AniRadius.card,
                "featured 20" to AniRadius.featured,
                "panel 24" to AniRadius.panel,
                "dock 28" to AniRadius.dock,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                for ((label, radius) in radii) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(GildedNightPalette.SurfaceRaised, androidx.compose.foundation.shape.RoundedCornerShape(radius))
                            .border(AniBorders.hairline, AniBorders.subtle, androidx.compose.foundation.shape.RoundedCornerShape(radius)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label.substringAfter(' '),
                            style = AniType.tinyLabel,
                            color = GildedNightPalette.TextSecondary,
                        )
                    }
                }
            }
            for (step in listOf(4, 8, 12, 16, 20, 24, 32)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
                ) {
                    Text(
                        text = "${step}dp",
                        style = AniType.metadata,
                        color = GildedNightPalette.TextMuted,
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .fillMaxWidth(step / 40f)
                            .background(GildedNightPalette.GoldDeep, androidx.compose.foundation.shape.RoundedCornerShape(AniRadius.tiny)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(color, androidx.compose.foundation.shape.RoundedCornerShape(AniRadius.compact))
                .border(AniBorders.hairline, AniBorders.strong, androidx.compose.foundation.shape.RoundedCornerShape(AniRadius.compact)),
        )
        Text(
            text = label,
            style = AniType.tinyLabel,
            color = GildedNightPalette.TextMuted,
        )
    }
}
