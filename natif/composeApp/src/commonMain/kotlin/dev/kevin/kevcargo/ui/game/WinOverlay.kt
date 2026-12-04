package dev.kevin.kevcargo.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcargo.presentation.game.GameEvent
import dev.kevin.kevcargo.presentation.game.Performance
import dev.kevin.kevcargo.presentation.game.WinUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.cargo_deck_description
import dev.kevin.kevcargo.resources.stars_description
import dev.kevin.kevcargo.resources.win_close
import dev.kevin.kevcargo.resources.win_daily
import dev.kevin.kevcargo.resources.win_departure
import dev.kevin.kevcargo.resources.win_done
import dev.kevin.kevcargo.resources.win_ending
import dev.kevin.kevcargo.resources.win_helped
import dev.kevin.kevcargo.resources.win_home
import dev.kevin.kevcargo.resources.win_next
import dev.kevin.kevcargo.resources.win_perfect
import dev.kevin.kevcargo.resources.win_port
import dev.kevin.kevcargo.resources.win_record
import dev.kevin.kevcargo.resources.win_replay
import dev.kevin.kevcargo.resources.win_titles
import dev.kevin.kevcargo.ui.components.AppButton
import dev.kevin.kevcargo.ui.components.ButtonStyle
import dev.kevin.kevcargo.ui.components.CargoDeck
import dev.kevin.kevcargo.ui.components.CargoShip
import dev.kevin.kevcargo.ui.components.STAR_STEP_MS
import dev.kevin.kevcargo.ui.components.StarRow
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import dev.kevin.kevcargo.ui.title.cargoProgressText
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Un élément de la victoire, qui surgit à son tour (un toutes les 300 ms) avec un petit rebond. */
@Composable
private fun Staged(
    index: Int,
    instant: Boolean,
    content: @Composable () -> Unit,
) {
    val k = remember { Animatable(if (instant) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!instant) {
            delay(index * STAGE_MS)
            k.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Box(
        Modifier.graphicsLayer {
            alpha = k.value.coerceIn(0f, 1f)
            val s = STAGE_FROM + (1 - STAGE_FROM) * k.value
            scaleX = s
            scaleY = s
        },
    ) { content() }
}

/**
 * Quai rangé. Le plateau reste visible (Kev saute, l'aube se lève) ; la fête monte par le bas sans rien
 * bloquer : les boutons répondent tout de suite, les éléments surgissent l'un après l'autre.
 * Titre qui change d'un quai à l'autre, étoiles, phrase qui nomme la performance, prochaine récompense.
 */
@Composable
fun WinOverlay(
    win: WinUiState,
    instant: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    SCRIM_FROM to KevColors.Deep.copy(alpha = 0.86f),
                    1f to KevColors.Deep,
                ),
            ).pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding()
            .padding(Spacing.l)
            .testTag("victoire"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            val titles = stringArrayResource(Res.array.win_titles)
            Staged(0, instant) {
                Text(
                    titles.getOrElse(win.titleVariant) { titles.firstOrNull().orEmpty() },
                    style = KevTheme.type.display.copy(fontSize = KevTheme.type.title.fontSize * TITLE_SCALE),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }.testTag("victoire-titre"),
                )
            }
            StarRow(
                win.stars,
                pluralStringResource(Res.plurals.stars_description, win.stars, win.stars),
                size = Dimens.starBig,
                animate = !instant,
                startDelayMs = STAGE_MS,
                onStar = { onEvent(GameEvent.StarShown(it)) },
                modifier = Modifier.testTag("victoire-etoiles"),
            )
            Staged(STARS_STAGES + 1, instant) { PerformanceLine(win) }
            Staged(STARS_STAGES + 2, instant) { Reward(win, instant, onEvent) }
            Buttons(win, onEvent)
        }
    }
}

@Composable
private fun PerformanceLine(win: WinUiState) {
    val phrase =
        when (win.performance) {
            Performance.PERFECT -> pluralStringResource(Res.plurals.win_perfect, win.moves, win.moves)
            Performance.CLOSE -> stringResource(Res.string.win_close, win.moves, win.optimal)
            Performance.DONE -> stringResource(Res.string.win_done, win.moves, win.optimal)
            Performance.HELPED -> stringResource(Res.string.win_helped)
        }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(phrase, style = KevTheme.type.body, textAlign = TextAlign.Center, modifier = Modifier.testTag("victoire-phrase"))
        if (win.isRecord) Text(stringResource(Res.string.win_record), style = KevTheme.type.label)
        if (win.isDailyDone) Text(stringResource(Res.string.win_daily), style = KevTheme.type.label)
    }
}

/** La prochaine récompense : le conteneur qui tombe sur le pont, ou le cargo qui largue les amarres. */
@Composable
private fun Reward(
    win: WinUiState,
    instant: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    val departure = win.departureCargo
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (departure != null) {
            val sail = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(if (instant) 0L else (STARS_STAGES + 3) * STAGE_MS)
                onEvent(GameEvent.DepartureShown)
                if (!instant) sail.animateTo(1f, tween(SAIL_MS))
            }
            val text = stringResource(Res.string.win_departure, departure, win.departureDestination.orEmpty())
            CargoShip(win.port.size, text, Modifier.fillMaxWidth().height(Dimens.portHeight * SHIP_SCALE), sail = sail.value)
            Text(text, style = KevTheme.type.heading, textAlign = TextAlign.Center, modifier = Modifier.testTag("depart"))
        } else if (win.port.destination != null) {
            CargoDeck(
                win.port.onDeck,
                win.port.size,
                pluralStringResource(Res.plurals.cargo_deck_description, win.port.onDeck, win.port.onDeck, win.port.size),
                arriving = win.isFirst && !instant,
                arriveDelayMs = (STARS_STAGES + 3) * STAGE_MS,
            )
        }
        Text(cargoProgressText(win.port), style = KevTheme.type.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Buttons(
    win: WinUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val next = win.nextNumber
    val (label, caption) =
        when {
            win.isEnding -> stringResource(Res.string.win_ending) to null
            next != null -> stringResource(Res.string.win_next, next) to win.nextName
            else -> stringResource(Res.string.win_port) to null
        }
    AppButton(label, { onEvent(GameEvent.NextClicked) }, Modifier.fillMaxWidth().testTag("suivant"), ButtonStyle.HERO, caption = caption)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        AppButton(stringResource(Res.string.win_replay), { onEvent(GameEvent.ReplayClicked) }, Modifier.weight(1f).testTag("rejouer"))
        AppButton(stringResource(Res.string.win_home), { onEvent(GameEvent.HomeClicked) }, Modifier.weight(1f).testTag("accueil"))
    }
}

private const val STAGE_MS = STAR_STEP_MS
private const val STAGE_FROM = 0.8f
private const val STARS_STAGES = 3
private const val SCRIM_FROM = 0.3f
private const val TITLE_SCALE = 1.35f
private const val SAIL_MS = 2200
private const val SHIP_SCALE = 0.7f
