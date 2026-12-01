package dev.kevin.kevcargo.ui.ending

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.presentation.ending.EndingEvent
import dev.kevin.kevcargo.presentation.ending.EndingUiState
import dev.kevin.kevcargo.presentation.ending.EndingViewModel
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.ending_body
import dev.kevin.kevcargo.resources.ending_home
import dev.kevin.kevcargo.resources.ending_port
import dev.kevin.kevcargo.resources.ending_stats
import dev.kevin.kevcargo.resources.ending_title
import dev.kevin.kevcargo.resources.fin
import dev.kevin.kevcargo.ui.components.AppButton
import dev.kevin.kevcargo.ui.components.ButtonStyle
import dev.kevin.kevcargo.ui.components.PaintedBackdrop
import dev.kevin.kevcargo.ui.components.ScreenBackground
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EndingScreen(viewModel: EndingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EndingScreenContent(state, viewModel::onEvent)
}

/** L'aube : la toile de fin, le bilan de la nuit. */
@Composable
fun EndingScreenContent(
    state: EndingUiState,
    onEvent: (EndingEvent) -> Unit,
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    ScreenBackground(Modifier.testTag("ecran-fin")) {
        PaintedBackdrop(Res.drawable.fin)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl)
                    .graphicsLayer { alpha = rise.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.Bottom),
        ) {
            Text(
                stringResource(Res.string.ending_title),
                style = KevTheme.type.display,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(Res.string.ending_body), style = KevTheme.type.quote, textAlign = TextAlign.Center)
            Text(
                stringResource(Res.string.ending_stats, state.quais, state.stars, state.maxStars, state.moves.toInt()),
                style = KevTheme.type.body,
                textAlign = TextAlign.Center,
            )
            AppButton(
                stringResource(Res.string.ending_port),
                { onEvent(EndingEvent.PortClicked) },
                Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("fin-port"),
                ButtonStyle.HERO,
            )
            AppButton(
                stringResource(Res.string.ending_home),
                { onEvent(EndingEvent.HomeClicked) },
                Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("fin-accueil"),
            )
        }
    }
}

private const val RISE_MS = 900

@Preview
@Composable
private fun EndingScreenPreview() {
    KevcargoTheme { EndingScreenContent(EndingUiState(180, 210, 70, 5200), onEvent = {}) }
}
