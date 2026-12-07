package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.replace_body
import dev.kevin.kevcargo.resources.replace_confirm
import dev.kevin.kevcargo.resources.replace_resume
import dev.kevin.kevcargo.resources.replace_title
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui bloque les touches sous une fenêtre, sans masquer la sémantique de son contenu. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onTapOutside: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(KevColors.Scrim)
            .pointerInput(Unit) { detectTapGestures { onTapOutside() } }
            .safeDrawingPadding()
            .padding(Spacing.l),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Fenêtre qui surgit avec un petit rebond : un bordereau de fret, bande de danger en tête. */
@Composable
fun PopCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pop = remember { Animatable(POP_FROM) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) }
    FreightSlip(
        modifier
            .widthIn(max = Dimens.menuMaxWidth)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }.pointerInput(Unit) { detectTapGestures { } },
    ) {
        Box(Modifier.padding(start = Spacing.xl, end = Spacing.xl, bottom = Spacing.xl, top = Spacing.m)) { content() }
    }
}

/** « Tu as un quai en cours » : on n'écrase jamais une partie entamée sans demander. */
@Composable
fun ReplaceGameDialog(
    inProgressNumber: Int,
    inProgressName: String,
    onResume: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    Scrim(Modifier.testTag("partie-en-cours"), onTapOutside = onDismiss) {
        PopCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(Res.string.replace_title), style = KevTheme.type.title, modifier = Modifier.semantics { heading() })
                Text(
                    stringResource(Res.string.replace_body, inProgressNumber, inProgressName),
                    style = KevTheme.type.body,
                    textAlign = TextAlign.Center,
                )
                AppButton(
                    stringResource(Res.string.replace_resume, inProgressNumber),
                    onResume,
                    Modifier.fillMaxWidth().testTag("reprendre-en-cours"),
                    ButtonStyle.HERO,
                )
                AppButton(stringResource(Res.string.replace_confirm), onReplace, Modifier.fillMaxWidth().testTag("abandonner-en-cours"))
            }
        }
    }
}

private const val POP_FROM = 0.86f
