package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.LocalOnPaper
import dev.kevin.kevcargo.ui.theme.Spacing

/** Les rangs de bouton : HERO (l'étiquette jaune, une seule par écran), NORMAL (étiquette blanche), GHOST. */
enum class ButtonStyle { HERO, NORMAL, GHOST }

/**
 * Bouton du jeu : une étiquette de fret collée, aux coins presque droits, avec son ombre dure. Elle glisse
 * vers son ombre sous le doigt, joue le son d'interface et un effleurement. HERO porte la seule couleur
 * d'action, le jaune de danger ; GHOST n'est qu'un filet, pour les choix discrets. Le nom est imprimé en
 * capitales ; le lecteur d'écran le lit tel qu'écrit.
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
    val sink by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(PRESS_MS))
    val hero = style == ButtonStyle.HERO
    val ghostInk = if (LocalOnPaper.current) KevColors.LabelInk else KevColors.Foam
    val face =
        when (style) {
            ButtonStyle.HERO -> Modifier.freightFace(KevColors.Hazard, sink = sink)
            ButtonStyle.NORMAL -> Modifier.freightFace(KevColors.Label, KevColors.LabelInk.copy(alpha = EDGE), sink = sink)
            ButtonStyle.GHOST -> Modifier.freightFace(KevColors.Transparent, ghostInk.copy(alpha = GHOST_EDGE), sink = sink, raised = false)
        }
    val ink = if (style == ButtonStyle.GHOST) ghostInk else KevColors.LabelInk
    val textStyle = (if (hero) KevTheme.type.hero else KevTheme.type.button).copy(color = ink, textAlign = TextAlign.Center)
    Box(
        modifier =
            modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .then(face)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.defaultMinSize(
                    minWidth = if (hero) Dimens.heroButtonMinWidth else Dimens.touchTarget,
                    minHeight = if (hero) Dimens.heroButtonHeight else Dimens.buttonHeight,
                ).then(if (style == ButtonStyle.GHOST) Modifier else Modifier.freightPadding())
                .graphicsLayer {
                    translationX = sink * Dimens.labelDropX.toPx() * PRESS_TRAVEL
                    translationY = sink * Dimens.labelDropY.toPx() * PRESS_TRAVEL
                }.padding(horizontal = Spacing.l, vertical = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text.uppercase(), style = textStyle, modifier = Modifier.clearAndSetSemantics { contentDescription = text })
            if (caption != null) {
                Text(
                    caption.uppercase(),
                    style = KevTheme.type.tagLine.copy(color = ink, textAlign = TextAlign.Center),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = caption },
                )
            }
        }
    }
}

private const val PRESS_MS = 70
private const val PRESS_TRAVEL = 0.7f
private const val DISABLED_ALPHA = 0.4f
private const val EDGE = 0.16f
private const val GHOST_EDGE = 0.55f
