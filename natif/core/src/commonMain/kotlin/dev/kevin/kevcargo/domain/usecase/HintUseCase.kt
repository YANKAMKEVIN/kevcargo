package dev.kevin.kevcargo.domain.usecase

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.solver.HintResult
import dev.kevin.kevcargo.domain.solver.Hints
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Indice du maître de quai : la suite de la solution connue si l'état y est encore, sinon le solveur,
 * lancé hors du fil d'interface (le jeu ne gèle pas) et interrompu si le joueur passe à autre chose.
 */
class GetHintUseCase(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val maxStates: Int = Hints.SEARCH_LIMIT,
) {
    suspend operator fun invoke(
        def: LevelDef,
        state: GameState,
    ): HintResult {
        Hints.fromSolution(def, state)?.let { return HintResult.Path(it) }
        return withContext(dispatcher) {
            val ctx = coroutineContext
            Hints.search(def, state, maxStates) { !ctx.isActive }
        }
    }
}
