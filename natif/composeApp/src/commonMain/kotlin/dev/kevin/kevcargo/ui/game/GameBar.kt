package dev.kevin.kevcargo.ui.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.presentation.game.GameEvent
import dev.kevin.kevcargo.presentation.game.GameUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.action_hint
import dev.kevin.kevcargo.resources.action_hint_short
import dev.kevin.kevcargo.resources.action_restart
import dev.kevin.kevcargo.resources.action_restart_short
import dev.kevin.kevcargo.resources.action_undo
import dev.kevin.kevcargo.resources.action_undo_short
import dev.kevin.kevcargo.resources.dir_down
import dev.kevin.kevcargo.resources.dir_left
import dev.kevin.kevcargo.resources.dir_right
import dev.kevin.kevcargo.resources.dir_up
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.RoundIconButton
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Commandes de partie, sous le pouce : annuler (gratuit, illimité ; il bat quand une caisse est coincée),
 * recommencer, indice. Les flèches s'ajoutent au centre si le joueur les a demandées dans les réglages.
 */
@Composable
fun GameBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Command(
            KevIcons.Undo,
            stringResource(Res.string.action_undo),
            stringResource(Res.string.action_undo_short),
            "annuler",
            enabled = state.canUndo && state.win == null,
            calling = state.deadlock != null && !state.reducedMotion,
            alert = state.deadlock != null,
        ) { onEvent(GameEvent.UndoClicked) }
        Command(
            KevIcons.Restart,
            stringResource(Res.string.action_restart),
            stringResource(Res.string.action_restart_short),
            "recommencer",
            enabled = state.canUndo && state.win == null,
        ) { onEvent(GameEvent.RestartClicked) }
        if (state.showDpad) Dpad { onEvent(GameEvent.Swiped(it)) }
        Command(
            KevIcons.Hint,
            stringResource(Res.string.action_hint),
            stringResource(Res.string.action_hint_short),
            "indice",
            enabled = !state.isHintBusy && state.win == null,
        ) { onEvent(GameEvent.HintClicked) }
    }
}

@Composable
private fun Command(
    icon: ImageVector,
    description: String,
    caption: String,
    tag: String,
    enabled: Boolean,
    calling: Boolean = false,
    alert: Boolean = false,
    onClick: () -> Unit,
) {
    // Le battement n'existe que pendant l'appel : sans lui, aucune image n'est redessinée au repos.
    val beat = if (calling) pulse() else null
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        RoundIconButton(
            icon,
            description,
            onClick,
            Modifier.testTag(tag).graphicsLayer {
                val k = beat?.value ?: 1f
                scaleX = k
                scaleY = k
            },
            enabled = enabled,
            tint = if (alert) KevColors.Coral else KevColors.Foam,
            ring = if (alert) KevColors.Coral else KevColors.Foam.copy(alpha = 0.3f),
        )
        Text(caption, style = KevTheme.type.caption.copy(color = KevColors.FoamDim), modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
private fun pulse(): State<Float> =
    rememberInfiniteTransition(label = "appel")
        .animateFloat(1f, PULSE_SCALE, infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse), label = "battement")

/** Croix directionnelle (option d'accessibilité) : un pas par appui. */
@Composable
private fun Dpad(onStep: (Dir) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        RoundIconButton(KevIcons.Left, stringResource(Res.string.dir_left), { onStep(Dir.L) }, Modifier.testTag("fleche-L"))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            RoundIconButton(KevIcons.Up, stringResource(Res.string.dir_up), { onStep(Dir.U) }, Modifier.testTag("fleche-U"))
            RoundIconButton(KevIcons.Down, stringResource(Res.string.dir_down), { onStep(Dir.D) }, Modifier.testTag("fleche-D"))
        }
        RoundIconButton(KevIcons.Right, stringResource(Res.string.dir_right), { onStep(Dir.R) }, Modifier.testTag("fleche-R"))
    }
}

private const val PULSE_SCALE = 1.16f
private const val PULSE_MS = 420
