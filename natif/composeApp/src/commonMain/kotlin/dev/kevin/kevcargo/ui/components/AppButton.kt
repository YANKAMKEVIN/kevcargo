package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing

/** Les rangs de bouton : HERO (le gros bouton jaune, un seul par écran), NORMAL, GHOST. */
enum class ButtonStyle { HERO, NORMAL, GHOST }

/**
 * Bouton en pilule. S'enfonce sous le doigt dès la première image (ressort), joue le son d'interface
 * et un effleurement haptique. Le bouton HERO porte la seule couleur d'action du jeu : le jaune lanterne.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.NORMAL,
    enabled: Boolean = true,
    caption: String? = null,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val hero = style == ButtonStyle.HERO
    val fill =
        when (style) {
            ButtonStyle.HERO -> Brush.verticalGradient(listOf(KevColors.LanternLight, KevColors.Lantern, KevColors.LanternDeep))
            ButtonStyle.NORMAL -> Brush.verticalGradient(listOf(KevColors.PanelLight, KevColors.Panel))
            ButtonStyle.GHOST -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        }
    val border =
        when (style) {
            ButtonStyle.HERO -> KevColors.LanternLight
            ButtonStyle.NORMAL -> KevColors.Foam.copy(alpha = 0.28f)
            ButtonStyle.GHOST -> KevColors.Foam.copy(alpha = 0.35f)
        }
    val textStyle = if (hero) KevTheme.type.hero else KevTheme.type.button
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .shadow(if (style == ButtonStyle.GHOST) 0.dp else Spacing.s, CircleShape, clip = false)
                .clip(CircleShape)
                .background(fill)
                .border(if (hero) Dimens.borderThick else Dimens.border, border, CircleShape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.defaultMinSize(
                    minWidth = if (hero) Dimens.heroButtonMinWidth else Dimens.touchTarget,
                    minHeight = if (hero) Dimens.heroButtonHeight else Dimens.buttonHeight,
                ).padding(horizontal = Spacing.xl, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        if (caption == null) {
            Text(text, style = textStyle, textAlign = TextAlign.Center)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, style = textStyle, textAlign = TextAlign.Center)
                Text(
                    caption,
                    style = KevTheme.type.bodySmall.copy(color = if (hero) KevColors.Ink else KevColors.FoamDim),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val PRESSED_SCALE = 0.95f
private const val DISABLED_ALPHA = 0.4f
