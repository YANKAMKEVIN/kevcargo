package dev.kevin.kevcargo.ui.title

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.presentation.title.PortSummary
import dev.kevin.kevcargo.presentation.title.TitleEvent
import dev.kevin.kevcargo.presentation.title.TitleUiState
import dev.kevin.kevcargo.presentation.title.TitleViewModel
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.action_settings
import dev.kevin.kevcargo.resources.cargo_all_gone
import dev.kevin.kevcargo.resources.cargo_deck_description
import dev.kevin.kevcargo.resources.cargo_to_next
import dev.kevin.kevcargo.resources.lantern_light
import dev.kevin.kevcargo.resources.lantern_name
import dev.kevin.kevcargo.resources.lantern_state_lit
import dev.kevin.kevcargo.resources.lantern_state_unlit
import dev.kevin.kevcargo.resources.lantern_streak
import dev.kevin.kevcargo.resources.title_daily
import dev.kevin.kevcargo.resources.title_daily_done
import dev.kevin.kevcargo.resources.title_footnote
import dev.kevin.kevcargo.resources.title_name
import dev.kevin.kevcargo.resources.title_play
import dev.kevin.kevcargo.resources.title_port
import dev.kevin.kevcargo.resources.title_quai
import dev.kevin.kevcargo.resources.title_resume
import dev.kevin.kevcargo.resources.title_tagline
import dev.kevin.kevcargo.resources.titre
import dev.kevin.kevcargo.ui.components.AppButton
import dev.kevin.kevcargo.ui.components.ButtonStyle
import dev.kevin.kevcargo.ui.components.CargoDeck
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.LanternBadge
import dev.kevin.kevcargo.ui.components.LocalUiFeedback
import dev.kevin.kevcargo.ui.components.PaintedBackdrop
import dev.kevin.kevcargo.ui.components.RoundIconButton
import dev.kevin.kevcargo.ui.components.ScreenBackground
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TitleScreen(viewModel: TitleViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TitleScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil : un seul gros bouton, à hauteur de pouce (les trois quarts de l'écran). Le reste est discret :
 * la lanterne du jour en haut, le port et le quai du jour sous le bouton.
 */
@Composable
fun TitleScreenContent(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    ScreenBackground(Modifier.testTag("ecran-titre")) {
        PaintedBackdrop(Res.drawable.titre)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val heroTop = maxHeight * HERO_CENTER - Dimens.heroButtonHeight / 2
            TopBar(state, onEvent, Modifier.align(Alignment.TopCenter).padding(Spacing.m))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = maxHeight * TITLE_TOP, start = Spacing.l, end = Spacing.l)
                        .graphicsLayer {
                            alpha = rise.value
                            translationY = (1 - rise.value) * RISE_PX
                        },
            ) {
                // Le nom garde de l'air sur les côtés : il se réduit au lieu de remplir tout l'écran.
                BasicText(
                    stringResource(Res.string.title_name),
                    style = KevTheme.type.display.copy(textAlign = TextAlign.Center),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = TITLE_MIN_SP.sp, maxFontSize = TITLE_MAX_SP.sp),
                    modifier = Modifier.fillMaxWidth(TITLE_WIDTH).semantics { heading() },
                )
                Text(stringResource(Res.string.title_tagline), style = KevTheme.type.quote, textAlign = TextAlign.Center)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = heroTop)
                        .padding(horizontal = Spacing.l)
                        .widthIn(max = Dimens.menuMaxWidth)
                        .fillMaxWidth(),
            ) {
                HeroButton(state, onEvent)
                if (!state.isFirstLaunch) SecondaryRow(state, onEvent)
            }
            if (!state.isFirstLaunch) {
                NextReward(
                    state.port,
                    Modifier.align(Alignment.TopCenter).offset(y = heroTop - Dimens.rewardGap).padding(horizontal = Spacing.l),
                )
            }
            Text(
                stringResource(Res.string.title_footnote, state.version),
                style = KevTheme.type.caption,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.xs),
            )
        }
    }
}

@Composable
private fun HeroButton(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val label =
        if (state.isFirstLaunch) stringResource(Res.string.title_play) else stringResource(Res.string.title_quai, state.quaiNumber)
    val caption =
        when {
            state.isFirstLaunch -> null
            state.isResuming -> stringResource(Res.string.title_resume, state.quaiName)
            else -> state.quaiName
        }
    AppButton(label, { onEvent(TitleEvent.PlayClicked) }, Modifier.fillMaxWidth().testTag("jouer"), ButtonStyle.HERO, caption = caption)
}

@Composable
private fun SecondaryRow(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        AppButton(stringResource(Res.string.title_port), { onEvent(TitleEvent.PortClicked) }, Modifier.weight(1f).testTag("port"))
        AppButton(
            stringResource(if (state.isDailyDone) Res.string.title_daily_done else Res.string.title_daily),
            { onEvent(TitleEvent.DailyClicked) },
            Modifier.weight(1f).testTag("quai-du-jour"),
            caption = stringResource(Res.string.title_quai, state.dailyNumber),
        )
    }
}

/** La prochaine récompense, toujours visible : le pont du cargo et ce qu'il reste avant son départ. */
@Composable
private fun NextReward(
    port: PortSummary,
    modifier: Modifier = Modifier,
) {
    val text = cargoProgressText(port)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (port.destination != null) {
            CargoDeck(port.onDeck, port.size, pluralStringResource(Res.plurals.cargo_deck_description, port.onDeck, port.onDeck, port.size))
        }
        Text(text, style = KevTheme.type.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
fun cargoProgressText(port: PortSummary): String =
    port.destination?.let { pluralStringResource(Res.plurals.cargo_to_next, port.toNext, port.toNext, it) }
        ?: stringResource(Res.string.cargo_all_gone)

@Composable
private fun TopBar(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (!state.isFirstLaunch) StreakLantern(state, onEvent)
        Box(Modifier.weight(1f))
        RoundIconButton(
            KevIcons.Settings,
            stringResource(Res.string.action_settings),
            { onEvent(TitleEvent.SettingsClicked) },
            Modifier.testTag("reglages"),
        )
    }
}

/** Le rituel du jour : toucher la lanterne du port l'allume et prolonge la série. */
@Composable
private fun StreakLantern(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val label = stringResource(Res.string.lantern_light)
    // Une fois allumée, la lanterne n'invite plus à l'allumer : le lecteur d'écran dit ce qu'elle est.
    val name = if (state.canLight) label else stringResource(Res.string.lantern_name)
    val lit = stringResource(if (state.canLight) Res.string.lantern_state_unlit else Res.string.lantern_state_lit)
    val streak = pluralStringResource(Res.plurals.lantern_streak, state.streak, state.streak)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier =
            Modifier
                .defaultMinSize(minHeight = Dimens.touchTarget)
                .clickable(remember { MutableInteractionSource() }, indication = null, enabled = state.canLight, role = Role.Button) {
                    feedback()
                    onEvent(TitleEvent.LanternClicked)
                }.semantics(mergeDescendants = true) {
                    contentDescription = name
                    stateDescription = "$lit, $streak"
                }.testTag("lanterne"),
    ) {
        LanternBadge(lit = !state.canLight, calling = state.canLight)
        Text(if (state.canLight) label else streak, style = KevTheme.type.label)
    }
}

private const val RISE_MS = 500
private const val RISE_PX = 40f
private const val TITLE_TOP = 0.13f
private const val TITLE_WIDTH = 0.8f
private const val TITLE_MIN_SP = 34
private const val TITLE_MAX_SP = 48

/** Centre du gros bouton : aux trois quarts de la hauteur, sous le pouce. */
private const val HERO_CENTER = 0.75f

@Preview
@Composable
private fun TitleScreenPreview() {
    KevcargoTheme {
        Box {
            TitleScreenContent(
                TitleUiState(
                    quaiNumber = 14,
                    quaiName = "Cordages",
                    isFirstLaunch = false,
                    port = PortSummary(onDeck = 3, toNext = 7, cargo = "L’Étoile du Wouri", destination = "Dakar", departed = 1),
                    streak = 3,
                    version = "1.2.0",
                ),
                onEvent = {},
            )
        }
    }
}
