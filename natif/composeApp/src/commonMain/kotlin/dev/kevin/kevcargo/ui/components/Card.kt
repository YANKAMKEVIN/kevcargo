package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors

/** Carte sélectionnable (mondes, quais) : s'enfonce sous le doigt, liseré de la couleur d'accent. */
@Composable
fun GameCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = KevColors.Foam.copy(alpha = 0.22f),
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PRESSED_SCALE else 1f)
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(shape)
                .background(Brush.verticalGradient(listOf(KevColors.Panel, KevColors.Night2)))
                .border(Dimens.border, accent, shape)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    feedback()
                    if (enabled) onClick()
                },
        content = content,
    )
}

/** Panneau non cliquable, même matière que les cartes. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(Brush.verticalGradient(listOf(KevColors.Panel, KevColors.Night2)))
                .border(Dimens.border, KevColors.Foam.copy(alpha = 0.16f), shape),
        content = content,
    )
}

private const val PRESSED_SCALE = 0.97f
