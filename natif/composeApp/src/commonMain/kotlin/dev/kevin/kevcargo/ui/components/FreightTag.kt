package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing

/**
 * Une étiquette de fret de l'accueil : le nom de l'action, sa ligne de manifeste dessous, son code-barres au
 * bout. [main] : l'étiquette jaune, nom au pochoir, posée de travers (−1°). Le biais n'est qu'un dessin : la
 * place et la cible tactile restent droites. Le nom et la ligne se resserrent plutôt que d'être coupés ;
 * le lecteur d'écran lit « nom, ligne ».
 */
@Composable
fun FreightTag(
    name: String,
    line: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    main: Boolean = false,
    minHeight: Dp = if (main) Dimens.tagMain else Dimens.tag,
    barcode: Boolean = true,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(PRESS_MS))
    val nameStyle = if (main) KevTheme.type.hero else KevTheme.type.tag
    Row(
        modifier
            .drawWithContent { if (main) rotate(TILT) { this@drawWithContent.drawContent() } else drawContent() }
            .freightFace(
                if (main) KevColors.Hazard else KevColors.Label,
                if (main) null else KevColors.LabelInk.copy(alpha = EDGE),
                sink = sink,
            ).clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                feedback()
                onClick()
            }.semantics { contentDescription = "$name, $line" }
            .defaultMinSize(minHeight = minHeight)
            .freightPadding()
            .graphicsLayer {
                translationX = sink * Dimens.labelDropX.toPx() * PRESS_TRAVEL
                translationY = sink * Dimens.labelDropY.toPx() * PRESS_TRAVEL
            }.padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Fitted(name.uppercase(), nameStyle, MIN_NAME.sp)
            Fitted(line.uppercase(), KevTheme.type.tagLine, MIN_LINE.sp)
        }
        if (barcode) Barcode(Modifier.size(Dimens.barcodeWidth, Dimens.barcodeHeight))
    }
}

/** Une ligne qui se resserre jusqu'à [min] pour tenir sur la largeur, sans être coupée. */
@Composable
private fun Fitted(
    text: String,
    style: TextStyle,
    min: TextUnit,
) {
    BasicText(
        text,
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(min, style.fontSize, STEP.sp),
    )
}

private const val TILT = -1f
private const val PRESS_MS = 70
private const val PRESS_TRAVEL = 0.7f
private const val EDGE = 0.16f
private const val MIN_NAME = 12
private const val MIN_LINE = 9
private const val STEP = 0.5f
