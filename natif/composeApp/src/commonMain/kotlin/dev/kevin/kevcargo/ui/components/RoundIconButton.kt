package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors

/**
 * Bouton à icône (retour, menu, annuler, indice) : une petite étiquette de fret carrée, icône à l'encre.
 * Cible de 52 dp. Un [tint] ou un [ring] d'alerte (corail) remplace l'encre et le filet.
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = KevColors.Foam,
    ring: Color = DEFAULT_RING,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(PRESS_MS))
    val paper = ring != DEFAULT_RING
    Box(
        modifier =
            modifier
                .size(Dimens.iconButton)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .freightFace(KevColors.Label, if (paper) ring else KevColors.LabelInk.copy(alpha = EDGE), sink = sink)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.freightPadding()
                .graphicsLayer {
                    translationX = sink * Dimens.labelDropX.toPx() * PRESS_TRAVEL
                    translationY = sink * Dimens.labelDropY.toPx() * PRESS_TRAVEL
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint =
                if (tint ==
                    KevColors.Foam
                ) {
                    KevColors.LabelInk
                } else {
                    tint
                },
            modifier = Modifier.size(Dimens.icon),
        )
    }
}

private const val PRESS_MS = 70
private const val PRESS_TRAVEL = 0.7f
private const val EDGE = 0.16f

/** Filet par défaut : sans demande d'alerte, l'étiquette garde son filet d'encre. */
val DEFAULT_RING = KevColors.Foam.copy(alpha = 0.3f)
private const val DISABLED_ALPHA = 0.38f
