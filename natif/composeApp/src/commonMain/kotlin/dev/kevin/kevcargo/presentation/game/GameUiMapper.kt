package dev.kevin.kevcargo.presentation.game

import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.solver.Deadlock
import dev.kevin.kevcargo.domain.usecase.WinSummary
import dev.kevin.kevcargo.presentation.title.TitleViewModel

/** Nombre de titres de victoire différents (voir `win_titles`). */
const val WIN_TITLES = 8

/** L'écran de victoire d'une partie : titre variable, performance nommée, prochaine récompense. */
fun winUiState(
    session: Session,
    w: WinSummary,
): WinUiState {
    val def = session.def
    val optimal = def.optimal.size
    val performance =
        when {
            session.hints > 0 -> Performance.HELPED
            session.moves <= optimal -> Performance.PERFECT
            session.moves <= ProgressRules.twoStarLimit(optimal) -> Performance.CLOSE
            else -> Performance.DONE
        }
    return WinUiState(
        titleVariant = (def.number + session.moves).mod(WIN_TITLES),
        stars = w.stars,
        moves = session.moves,
        optimal = optimal,
        performance = performance,
        isRecord = w.improved && !w.first,
        isFirst = w.first,
        port = TitleViewModel.portSummary(w.port),
        departureCargo = w.departure?.name,
        departureDestination = w.departure?.destination,
        isDailyDone = w.dailyDone,
        nextNumber = w.next?.number,
        nextName = w.next?.name,
        isEnding = w.ending,
    )
}

fun Deadlock.toUiState(): DeadlockUiState =
    when (this) {
        is Deadlock.Corner -> DeadlockUiState(DeadlockKind.CORNER, cell, walls)
        is Deadlock.NoLantern -> DeadlockUiState(DeadlockKind.NO_LANTERN, cell)
    }
