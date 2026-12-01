package dev.kevin.kevcargo.presentation.navigation

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Une demande d'ouvrir [target] alors qu'une partie est en cours sur [inProgress]. */
data class PendingStart(
    val target: LevelDef,
    val inProgress: LevelDef,
    val replaceTop: Boolean,
)

/**
 * Garde-fou : on n'écrase jamais une partie en cours sans demander. Ouvrir un autre quai alors qu'un
 * quai est entamé passe par une confirmation ; rouvrir le quai entamé le reprend là où il en était.
 */
class GameStartGuard(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) {
    private val asked = MutableStateFlow<PendingStart?>(null)

    val pending: StateFlow<PendingStart?> = asked

    /** Ouvre le quai, ou demande confirmation si cela abandonnerait une partie entamée sur un autre quai. */
    fun request(
        def: LevelDef,
        replaceTop: Boolean = false,
    ) {
        val current = observeProgress().value.current
        val inProgress = current?.takeIf { it.levelId != def.id && it.trail.isNotEmpty() }?.let { Levels.byId(it.levelId) }
        if (inProgress != null) asked.value = PendingStart(def, inProgress, replaceTop) else go(def, replaceTop)
    }

    fun confirm() {
        val p = asked.value ?: return
        asked.value = null
        go(p.target, p.replaceTop)
    }

    /** Le joueur préfère reprendre sa partie entamée. */
    fun resumeInstead() {
        val p = asked.value ?: return
        asked.value = null
        go(p.inProgress, p.replaceTop)
    }

    fun dismiss() {
        asked.value = null
    }

    private fun go(
        def: LevelDef,
        replaceTop: Boolean,
    ) {
        val route = Route.Game(def.id)
        if (replaceTop) navigator.replace(route) else navigator.open(route)
    }
}
