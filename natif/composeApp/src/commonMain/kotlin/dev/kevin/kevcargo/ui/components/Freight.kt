package dev.kevin.kevcargo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.OnPaper
import dev.kevin.kevcargo.ui.theme.Spacing

// La matière de la porte du conteneur : tôle ondulée, bande de danger, étiquettes de fret collées,
// plaques marine. Tout est dessiné (aucune image), calculé une fois par taille.

/**
 * Une étiquette collée : ombre dure décalée en bas à droite, papier [fill] aux coins presque droits, filet
 * [border] facultatif. [sink] (0 à 1) l'enfonce sous le doigt : elle glisse vers son ombre, qui se réduit.
 * L'étiquette occupe l'élément moins la place de son ombre ([Dimens.labelDropX], [Dimens.labelDropY]).
 */
fun Modifier.freightFace(
    fill: Color,
    border: Color? = null,
    sink: Float = 0f,
    shadow: Color = KevColors.HardShadow,
    raised: Boolean = true,
): Modifier =
    drawWithCache {
        val dx = if (raised) Dimens.labelDropX.toPx() else 0f
        val dy = if (raised) Dimens.labelDropY.toPx() else 0f
        val face = Size(size.width - dx, size.height - dy)
        val corner = CornerRadius(Dimens.labelCorner.toPx())
        val stroke = Stroke(Dimens.labelBorder.toPx())
        onDrawBehind {
            val at = Offset(dx * sink * PRESS_TRAVEL, dy * sink * PRESS_TRAVEL)
            if (raised) drawRoundRect(shadow, Offset(dx, dy), face, corner)
            drawRoundRect(fill, at, face, corner)
            if (border != null) drawRoundRect(border, at, face, corner, style = stroke)
        }
    }

/** Les marges d'un contenu posé sur [freightFace] : il reste sur l'étiquette, pas sur son ombre. */
fun Modifier.freightPadding(): Modifier = padding(end = Dimens.labelDropX, bottom = Dimens.labelDropY)

/** Les hachures jaune et noir de la bande de danger, sur toute la surface. */
fun Modifier.hazardStripes(): Modifier =
    drawWithCache {
        val band = Dimens.hazardBand.toPx()
        val stripes = Path()
        var x = -size.height
        while (x < size.width + size.height) {
            stripes.moveTo(x, size.height)
            stripes.lineTo(x + size.height, 0f)
            stripes.lineTo(x + size.height + band, 0f)
            stripes.lineTo(x + band, size.height)
            stripes.close()
            x += band * 2
        }
        onDrawBehind {
            drawRect(KevColors.Hazard)
            clipRect { drawPath(stripes, KevColors.Tar) }
        }
    }

/** La bande de danger, muette pour les lecteurs d'écran. */
@Composable
fun HazardStripe(modifier: Modifier = Modifier) {
    Box(modifier.clearAndSetSemantics {}.hazardStripes())
}

/**
 * La tôle ondulée du conteneur : orange, une onde sombre puis un reflet toutes les [Dimens.corrugation],
 * et deux traînées de rouille qui l'usent (en bas à gauche, en haut à droite).
 */
fun Modifier.corrugated(): Modifier =
    drawWithCache {
        val pitch = Dimens.corrugation.toPx()
        val groove = pitch * GROOVE
        val shine = pitch * SHINE
        val rustLow =
            Brush.radialGradient(
                listOf(KevColors.Rust.copy(alpha = RUST_LOW), Color.Transparent),
                Offset(size.width * RUST_LOW_X, size.height * RUST_LOW_Y),
                size.maxDimension * RUST_LOW_R,
            )
        val rustHigh =
            Brush.radialGradient(
                listOf(KevColors.Rust.copy(alpha = RUST_HIGH), Color.Transparent),
                Offset(size.width * RUST_HIGH_X, size.height * RUST_HIGH_Y),
                size.maxDimension * RUST_HIGH_R,
            )
        val dark = Color.Black.copy(alpha = GROOVE_ALPHA)
        val light = Color.White.copy(alpha = SHINE_ALPHA)
        onDrawBehind {
            drawRect(KevColors.Sheet)
            var x = 0f
            while (x < size.width) {
                drawRect(dark, Offset(x, 0f), Size(groove, size.height))
                drawRect(light, Offset(x + pitch * SHINE_AT, 0f), Size(shine, size.height))
                x += pitch
            }
            drawRect(rustLow)
            drawRect(rustHigh)
        }
    }

/** La plaque marine bordée d'un filet jaune à gauche (côté début de ligne) : port, compteurs, message. */
fun Modifier.navyPlate(): Modifier =
    drawBehind {
        drawRect(KevColors.Navy)
        val edge = Dimens.plateEdge.toPx()
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width - edge else 0f
        drawRect(KevColors.Hazard, Offset(x, 0f), Size(edge, size.height))
    }

/** Le code-barres d'une étiquette, dessiné à l'encre. Muet pour les lecteurs d'écran. */
@Composable
fun Barcode(
    modifier: Modifier = Modifier,
    ink: Color = KevColors.LabelInk,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        val unit = size.width / BARCODE_UNITS
        var x = 0
        BARCODE.forEachIndexed { i, w ->
            if (i % 2 == 0) drawRect(ink, Offset(x * unit, 0f), Size(w * unit, size.height))
            x += w
        }
    }
}

/**
 * Un bordereau de fret : papier blanc cassé, bande de danger en tête, ombre dure. Le contenu est imprimé à
 * l'encre ([OnPaper]).
 */
@Composable
fun FreightSlip(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier.drawWithCache {
            val dx = Dimens.slipDropX.toPx()
            val dy = Dimens.slipDropY.toPx()
            val face = Size(size.width - dx, size.height - dy)
            val corner = CornerRadius(Dimens.labelCorner.toPx())
            onDrawBehind {
                drawRoundRect(KevColors.HardShadow, Offset(dx, dy), face, corner)
                drawRoundRect(KevColors.Label, Offset.Zero, face, corner)
            }
        },
    ) {
        Column(Modifier.padding(end = Dimens.slipDropX, bottom = Dimens.slipDropY)) {
            HazardStripe(Modifier.fillMaxWidth().height(Dimens.slipStripe))
            Box(Modifier.padding(top = Spacing.s)) { OnPaper { content() } }
        }
    }
}

// Largeurs alternées barre / blanc du code-barres, en unités.
private val BARCODE = intArrayOf(2, 1, 1, 1, 3, 2, 1, 1, 2, 1, 1, 2, 3, 1, 1, 1, 2, 2, 1, 1, 3, 1, 1, 2, 2)
private val BARCODE_UNITS = BARCODE.sum().toFloat()
private const val PRESS_TRAVEL = 0.7f
private const val GROOVE = 0.22f
private const val SHINE = 0.08f
private const val SHINE_AT = 0.55f
private const val GROOVE_ALPHA = 0.22f
private const val SHINE_ALPHA = 0.1f
private const val RUST_LOW = 0.55f
private const val RUST_LOW_X = 0.18f
private const val RUST_LOW_Y = 0.96f
private const val RUST_LOW_R = 0.42f
private const val RUST_HIGH = 0.34f
private const val RUST_HIGH_X = 0.92f
private const val RUST_HIGH_Y = 0.28f
private const val RUST_HIGH_R = 0.3f
