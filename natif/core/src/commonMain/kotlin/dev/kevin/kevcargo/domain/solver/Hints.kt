package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.rules.Rules

sealed interface HintResult {
    /** Les pas qui mènent au quai rangé depuis l'état actuel. */
    data class Path(
        val dirs: List<Dir>,
    ) : HintResult

    /** Le quai ne peut plus être rangé : il faut annuler. */
    data object Impasse : HintResult

    /** Trop de possibilités pour conclure dans le temps imparti. */
    data object Unknown : HintResult
}

object Hints {
    const val SEARCH_LIMIT = 600_000

    /** Si l'état est sur la solution enregistrée, la suite de cette solution ; sinon null. */
    fun fromSolution(
        def: LevelDef,
        state: GameState,
    ): List<Dir>? {
        val key = Rules.stateKey(state)
        var s = Rules.initialState(def.level)
        for (i in 0..def.optimal.size) {
            if (Rules.stateKey(s) == key) return def.optimal.drop(i)
            val d = def.optimal.getOrNull(i) ?: break
            s = Rules.step(def.level, s, d)?.state ?: break
        }
        return null
    }

    /** Indice complet : suite de la solution connue, sinon recherche par le solveur (à lancer hors du fil d'interface). */
    fun search(
        def: LevelDef,
        state: GameState,
        maxStates: Int = SEARCH_LIMIT,
        cancelled: () -> Boolean = { false },
    ): HintResult {
        fromSolution(def, state)?.let { return HintResult.Path(it) }
        val r = Solver.solve(def.level, state, maxStates, cancelled)
        return when {
            r.moves != null -> HintResult.Path(Dir.parse(r.moves))
            r.truncated -> HintResult.Unknown
            else -> HintResult.Impasse
        }
    }
}
