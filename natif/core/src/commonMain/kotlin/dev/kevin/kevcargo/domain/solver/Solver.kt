package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level
import dev.kevin.kevcargo.domain.model.PushEvent
import dev.kevin.kevcargo.domain.model.asMoves
import dev.kevin.kevcargo.domain.rules.Rules

data class SolveResult(
    /** Solution optimale en nombre de pas (lettres U/D/L/R), ou null. */
    val moves: String?,
    val pushes: Int,
    /** Nombre d'états explorés. */
    val explored: Int,
    /** La recherche a été coupée par la limite. */
    val truncated: Boolean,
)

/** Solveur du port : recherche en largeur, optimale en nombre de pas (même ordre d'exploration que le jeu web). */
object Solver {
    const val DEFAULT_LIMIT = 400_000

    /**
     * Cases d'où une caisse de bois ne peut plus jamais rejoindre une marque.
     * Calcul par « tirage » inverse depuis les marques, vannes et eau comptées comme du sol (sur-approximation sûre).
     */
    fun deadSquares(level: Level): BooleanArray {
        val alive = BooleanArray(level.size)
        val stack = ArrayDeque(level.goals)
        for (g in level.goals) alive[g] = true
        while (stack.isNotEmpty()) {
            val c = stack.removeLast()
            for (d in Dir.entries) {
                val prev = level.neighbor(c, d)
                val stand = if (prev >= 0) level.neighbor(prev, d) else -1
                if (!level.blocked(prev) && !level.blocked(stand) && !alive[prev]) {
                    alive[prev] = true
                    stack.addLast(prev)
                }
            }
        }
        return BooleanArray(level.size) { !alive[it] && !level.wall[it] }
    }

    /** L'élagage par cases mortes n'est valable que si chaque caisse de bois doit finir sur une marque. */
    fun pruneEnabled(level: Level): Boolean = level.waterCells.isEmpty() && level.startCrates.size == level.goals.size

    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements", "ReturnCount")
    fun solve(
        level: Level,
        start: GameState,
        maxStates: Int = DEFAULT_LIMIT,
        /** Interrompt la recherche (annulation d'une coroutine) : rend alors un résultat tronqué. */
        cancelled: () -> Boolean = { false },
    ): SolveResult {
        if (Rules.isSolved(level, start)) return SolveResult("", 0, 1, false)
        val dead = if (pruneEnabled(level)) deadSquares(level) else null
        val states = ArrayList<GameState>().apply { add(start) }
        val parent = ArrayList<Int>().apply { add(-1) }
        val via = ArrayList<Dir>().apply { add(Dir.U) }
        val pushed = ArrayList<Boolean>().apply { add(false) }
        val seen = HashSet<String>().apply { add(Rules.stateKey(start)) }
        var head = 0
        while (head < states.size) {
            if (head and CANCEL_MASK == 0 && cancelled()) return SolveResult(null, 0, states.size, true)
            val s = states[head]
            for (d in Dir.entries) {
                // Revenir sur ses pas sans avoir poussé ne mène jamais à un nouvel état utile.
                if (!pushed[head] && head > 0 && via[head] == d.opposite) continue
                val r = Rules.step(level, s, d) ?: continue
                val p = r.push
                if (dead != null && p != null && wastes(p, dead)) continue
                if (!seen.add(Rules.stateKey(r.state))) continue
                states.add(r.state)
                parent.add(head)
                via.add(d)
                pushed.add(p != null)
                val idx = states.size - 1
                if (Rules.isSolved(level, r.state)) return found(idx, parent, via, pushed, states.size)
                if (states.size >= maxStates) return SolveResult(null, 0, states.size, true)
            }
            head++
        }
        return SolveResult(null, 0, states.size, false)
    }

    /** Pousser une caisse de bois sur une case morte ne mène nulle part. */
    private fun wastes(
        p: PushEvent,
        dead: BooleanArray,
    ): Boolean = !p.sank && p.kind == CrateKind.BOIS && dead[p.to]

    private fun found(
        idx: Int,
        parent: List<Int>,
        via: List<Dir>,
        pushed: List<Boolean>,
        explored: Int,
    ): SolveResult {
        val moves = ArrayList<Dir>()
        var pushes = 0
        var i = idx
        while (i > 0) {
            moves.add(via[i])
            if (pushed[i]) pushes++
            i = parent[i]
        }
        moves.reverse()
        return SolveResult(moves.asMoves(), pushes, explored, false)
    }

    private const val CANCEL_MASK = 0x3ff
}
