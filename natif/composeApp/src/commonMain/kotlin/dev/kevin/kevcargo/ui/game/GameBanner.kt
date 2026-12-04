package dev.kevin.kevcargo.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcargo.presentation.game.DeadlockKind
import dev.kevin.kevcargo.presentation.game.GameUiState
import dev.kevin.kevcargo.presentation.game.ToastKind
import dev.kevin.kevcargo.presentation.game.ToastUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.deadlock_corner
import dev.kevin.kevcargo.resources.deadlock_no_lantern
import dev.kevin.kevcargo.resources.tip_1
import dev.kevin.kevcargo.resources.tip_2
import dev.kevin.kevcargo.resources.tip_3
import dev.kevin.kevcargo.resources.toast_hint_cost
import dev.kevin.kevcargo.resources.toast_impasse
import dev.kevin.kevcargo.resources.toast_no_hint
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.navyPlate
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * La ligne sous l'en-tête. Une impasse y est dite en clair dès qu'elle se crée (croix et phrase, pas
 * seulement une couleur) ; sinon, sur les premiers quais, une astuce d'une ligne.
 */
@Composable
fun GameBanner(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().defaultMinSize(minHeight = Dimens.touchTarget),
        contentAlignment = Alignment.Center,
    ) {
        val deadlock = state.deadlock
        when {
            deadlock != null && state.win == null -> {
                val text =
                    stringResource(if (deadlock.kind == DeadlockKind.CORNER) Res.string.deadlock_corner else Res.string.deadlock_no_lantern)
                val shape = RoundedCornerShape(Dimens.cardRadius)
                Row(
                    Modifier
                        .clip(shape)
                        .background(KevColors.Deep.copy(alpha = 0.92f))
                        .border(Dimens.borderThick, KevColors.Coral, shape)
                        .padding(horizontal = Spacing.m, vertical = Spacing.s)
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                        .testTag("impasse"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Icon(KevIcons.Cross, contentDescription = null, tint = KevColors.Coral, modifier = Modifier.size(Dimens.icon))
                    Text(text, style = KevTheme.type.body)
                }
            }
            state.tip > 0 && state.win == null -> {
                val tip =
                    when (state.tip) {
                        1 -> Res.string.tip_1
                        2 -> Res.string.tip_2
                        else -> Res.string.tip_3
                    }
                Text(stringResource(tip), style = KevTheme.type.quote, textAlign = TextAlign.Center, modifier = Modifier.testTag("astuce"))
            }
        }
    }
}

/** Message bref (indice impossible, coût d'un indice) : surgit en haut, s'efface seul, ne bloque rien. */
@Composable
fun GameToast(
    toast: ToastUiState?,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf<ToastUiState?>(null) }
    LaunchedEffect(toast?.seq) {
        shown = toast
        if (toast != null) {
            delay(TOAST_MS)
            shown = null
        }
    }
    AnimatedVisibility(
        visible = shown != null,
        enter = fadeIn() + slideInVertically { -it } + scaleIn(initialScale = 0.9f),
        exit = fadeOut(),
        modifier = modifier.safeDrawingPadding().padding(top = Dimens.iconButton + Spacing.xl, start = Spacing.l, end = Spacing.l),
    ) {
        val kind = (shown ?: toast)?.kind ?: ToastKind.NO_HINT
        val text =
            when (kind) {
                ToastKind.IMPASSE -> Res.string.toast_impasse
                ToastKind.NO_HINT -> Res.string.toast_no_hint
                ToastKind.HINT_COST -> Res.string.toast_hint_cost
            }
        // La plaque marine au filet jaune, texte imprimé en capitales ; le lecteur d'écran lit la phrase.
        val phrase = stringResource(text)
        Text(
            phrase.uppercase(),
            style = KevTheme.type.mono.copy(fontSize = KevTheme.type.tag.fontSize * TOAST_SCALE),
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .widthIn(max = Dimens.toastMaxWidth)
                    .navyPlate()
                    .padding(start = Spacing.l + Dimens.plateEdge, end = Spacing.l, top = Spacing.m, bottom = Spacing.m)
                    .testTag("message")
                    .clearAndSetSemantics {
                        contentDescription = phrase
                        liveRegion = LiveRegionMode.Polite
                    },
        )
    }
}

private const val TOAST_MS = 3200L
private const val TOAST_SCALE = 0.82f
