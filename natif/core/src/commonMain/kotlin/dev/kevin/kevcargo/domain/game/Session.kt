package dev.kevin.kevcargo.domain.game

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.MoveResult
import dev.kevin.kevcargo.domain.model.asMoves
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.domain.solver.Deadlock
import dev.kevin.kevcargo.domain.solver.DeadlockDetector
import dev.kevin.kevcargo.domain.solver.PathFinder

/** Partie en cours sur un quai : état, historique (annulation illimitée et gratuite), compteurs. */
class Session(
    val def: LevelDef,
) {
    private data class Entry(
        val state: GameState,
        val moves: Int,
        val pushes: Int,
        val trail: List<Dir>,
    )

    private val detector = DeadlockDetector(def.level)
    private val history = ArrayList<Entry>()

    var state: GameState = Rules.initialState(def.level)
        private set
    var moves = 0
        private set
    var pushes = 0
        private set
    var undos = 0
        private set
    var hints = 0
        private set
    var sunk = 0
        private set

    /** Suite des pas joués depuis le départ (après annulations), pour reprendre la partie. */
    var trail: List<Dir> = emptyList()
        private set

    /** Impasse certaine dans l'état actuel (caisse coincée), ou null. */
    var deadlock: Deadlock? = null
        private set

    val solved: Boolean get() = Rules.isSolved(def.level, state)

    val canUndo: Boolean get() = history.isNotEmpty()

    val covered: Int get() = Rules.goalsCovered(def.level, state)

    /** Joue un pas ; retourne le résultat ou null si bloqué (ou quai déjà rangé). */
    fun move(dir: Dir): MoveResult? {
        if (solved) return null
        val r = Rules.step(def.level, state, dir) ?: return null
        history.add(Entry(state, moves, pushes, trail))
        state = r.state
        moves++
        trail = trail + dir
        if (r.push != null) {
            pushes++
            if (r.push.sank) sunk++
            deadlock = if (solved) null else detector.find(state)
        }
        return r
    }

    fun undo(): Boolean {
        val e = history.removeLastOrNull() ?: return false
        restore(e)
        undos++
        return true
    }

    /** Revient au départ ; l'annulation suivante rend l'état d'avant. */
    fun restart(): Boolean {
        if (history.isEmpty()) return false
        history.add(Entry(state, moves, pushes, trail))
        restore(Entry(Rules.initialState(def.level), 0, 0, emptyList()))
        return true
    }

    fun useHint() {
        hints++
    }

    fun pathTo(cell: Int): List<Dir>? = PathFinder.find(def.level, state, cell)

    /** Ce qu'il faut enregistrer pour reprendre cette partie plus tard. */
    fun saved(): SavedSession = SavedSession(def.id, trail.asMoves(), hints)

    private fun restore(e: Entry) {
        state = e.state
        moves = e.moves
        pushes = e.pushes
        trail = e.trail
        deadlock = if (solved) null else detector.find(state)
    }

    companion object {
        /** Reprend une partie enregistrée en rejouant ses pas ; null si elle est incohérente ou déjà finie. */
        fun resume(
            def: LevelDef,
            saved: SavedSession,
        ): Session? {
            if (saved.levelId != def.id) return null
            val s = Session(def)
            for (d in Dir.parse(saved.trail)) s.move(d) ?: return null
            if (s.solved) return null
            repeat(saved.hints) { s.useHint() }
            return s
        }
    }
}

/** Partie en cours enregistrée : le quai et les pas joués (assez pour tout rejouer). */
data class SavedSession(
    val levelId: String,
    val trail: String,
    val hints: Int,
) {
    companion object {
        const val MAX_TRAIL = 4000
    }
}
