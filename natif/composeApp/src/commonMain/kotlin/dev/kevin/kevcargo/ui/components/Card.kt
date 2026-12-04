package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.OnPaper

/**
 * Carte sélectionnable (mondes, quais) : une étiquette de papier collée, filet épais en tête ([band] : noir,
 * ou jaune quand le quai est rangé). Elle glisse vers son ombre sous le doigt ; son contenu est à l'encre.
 */
@Composable
fun GameCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    band: Color = KevColors.Tar,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(PRESS_MS))
    Box(
        modifier =
            modifier
                .freightFace(KevColors.Label, sink = sink)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    feedback()
                    if (enabled) onClick()
                }.freightPadding()
                .graphicsLayer {
                    translationX = sink * Dimens.labelDropX.toPx() * PRESS_TRAVEL
                    translationY = sink * Dimens.labelDropY.toPx() * PRESS_TRAVEL
                }.drawWithContent {
                    drawContent()
                    drawRect(band, Offset.Zero, Size(size.width, Dimens.tileTop.toPx()))
                },
    ) {
        OnPaper { Box(content = content) }
    }
}

/** Panneau non cliquable : la plaque marine au filet jaune, comme celle du port. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.navyPlate(), content = content)
}

private const val PRESS_MS = 70
private const val PRESS_TRAVEL = 0.7f
