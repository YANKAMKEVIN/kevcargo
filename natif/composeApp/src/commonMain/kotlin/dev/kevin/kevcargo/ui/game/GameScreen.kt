package dev.kevin.kevcargo.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.presentation.board.BoardSnapshot
import dev.kevin.kevcargo.presentation.game.GameEvent
import dev.kevin.kevcargo.presentation.game.GameUiState
import dev.kevin.kevcargo.presentation.game.GameViewModel
import dev.kevin.kevcargo.ui.board.BoardOverlays
import dev.kevin.kevcargo.ui.board.BoardView
import dev.kevin.kevcargo.ui.components.PaintedBackdrop
import dev.kevin.kevcargo.ui.components.ScreenBackground
import dev.kevin.kevcargo.ui.components.worldArt
import dev.kevin.kevcargo.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import dev.kevin.kit.ui.edgeSwipeBack
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    levelId: String,
    viewModel: GameViewModel = koinViewModel { parametersOf(levelId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onEvent(GameEvent.BackPressed) }
    GameScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = Modifier.edgeSwipeBack(LocalEdgeSwipeBack.current) { viewModel.onEvent(GameEvent.BackPressed) },
    )
}

/** Un quai : en-tête (quai, lanternes, pas), plateau de nuit, commandes à portée de pouce. */
@Composable
fun GameScreenContent(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenBackground(
        modifier.testTag("ecran-partie"),
        top = Color(state.world.palette.skyBottom),
        glow = Color(state.world.palette.glow),
    ) {
        PaintedBackdrop(worldArt(state.world.id), still = true, dim = BACKDROP_DIM)
        // Sous la pause, la victoire ou la carte d'un nouveau monde, le quai est caché au lecteur d'écran :
        // ses commandes ne doivent plus être atteignables derrière le voile.
        val covered = state.isPaused || state.win != null || state.intro != null
        Column(
            Modifier
                .fillMaxSize()
                .then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)
                .safeDrawingPadding()
                .padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            GameHud(state, onMenu = { onEvent(GameEvent.MenuClicked) })
            GameBanner(state)
            BoardView(
                def = state.def,
                world = state.world,
                board = state.board,
                overlays = BoardOverlays(state.hint, state.deadlock, state.coach),
                reducedMotion = state.reducedMotion,
                fast = state.fast,
                onSwipe = { onEvent(GameEvent.Swiped(it)) },
                onTap = { onEvent(GameEvent.CellTapped(it)) },
                modifier = Modifier.weight(1f).widthIn(max = Dimens.boardMaxWidth).fillMaxWidth(),
            )
            GameBar(state, onEvent)
        }
        GameToast(state.toast, Modifier.align(Alignment.TopCenter))
        state.intro?.let { IntroCard(it) { onEvent(GameEvent.IntroDismissed) } }
        if (state.isPaused) PauseSheet(onEvent)
        state.win?.let { WinOverlay(it, state.reducedMotion || state.fast, onEvent) }
    }
}

private const val BACKDROP_DIM = 0.62f

@Preview
@Composable
private fun GameScreenPreview() {
    val def = Levels.ALL[12]
    KevcargoTheme {
        Box(Modifier.fillMaxSize()) {
            GameScreenContent(
                state =
                    GameUiState(
                        def = def,
                        world = Worlds.of(def.world),
                        board = BoardSnapshot(Rules.initialState(def.level)),
                        moves = 12,
                        covered = 1,
                        goals = def.level.goals.size,
                        canUndo = true,
                    ),
                onEvent = {},
            )
        }
    }
}
