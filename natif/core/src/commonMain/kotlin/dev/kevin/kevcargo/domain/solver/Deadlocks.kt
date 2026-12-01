package dev.kevin.kevcargo.domain.solver

import dev.kevin.kevcargo.domain.model.Crate
import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.GameState
import dev.kevin.kevcargo.domain.model.Level

/** Pourquoi le quai ne peut plus être rangé depuis l'état actuel. */
sealed interface Deadlock {
    val crateId: Int
    val cell: Int

    /** Caisse coincée dans un coin : deux murs ([walls]) interdisent de la pousser dans les deux axes. */
    data class Corner(
        override val crateId: Int,
        override val cell: Int,
        val walls: List<Int>,
    ) : Deadlock

    /** Caisse de bois sur une case d'où aucune lanterne n'est plus atteignable (le long d'un mur, par exemple). */
    data class NoLantern(
        override val crateId: Int,
        override val cell: Int,
    ) : Deadlock
}

/**
 * Détection d'impasse au moment où elle se crée. Ne signale que des impasses certaines
 * (jamais de fausse alerte) : le reste est du ressort de l'indice, qui interroge le solveur.
 */
class DeadlockDetector(
    private val level: Level,
) {
    private val dead: BooleanArray? = if (Solver.pruneEnabled(level)) Solver.deadSquares(level) else null

    fun find(state: GameState): Deadlock? {
        val stuck = state.crates.filter { !level.goal[it.pos] && cornerWalls(it) != null }
        // Il doit rester assez de caisses libres pour couvrir chaque lanterne.
        if (stuck.isNotEmpty() && state.crates.size - stuck.size < level.goals.size) {
            val c = stuck.first()
            return Deadlock.Corner(c.id, c.pos, cornerWalls(c).orEmpty())
        }
        val map = dead ?: return null
        return state.crates
            .firstOrNull { it.kind == CrateKind.BOIS && map[it.pos] }
            ?.let { Deadlock.NoLantern(it.id, it.pos) }
    }

    /** Les deux murs qui bloquent la caisse (un par axe), ou null si elle peut encore bouger sur un axe. */
    private fun cornerWalls(crate: Crate): List<Int>? {
        val horizontal = wallBeside(crate.pos, Dir.L, Dir.R) ?: return null
        val vertical = wallBeside(crate.pos, Dir.U, Dir.D) ?: return null
        return listOf(horizontal, vertical)
    }

    /**
     * Un mur d'un côté suffit à bloquer tout l'axe : on ne peut ni pousser la caisse vers lui,
     * ni se placer à sa place pour la pousser dans l'autre sens.
     */
    private fun wallBeside(
        pos: Int,
        a: Dir,
        b: Dir,
    ): Int? {
        for (d in listOf(a, b)) {
            val n = level.neighbor(pos, d)
            if (n >= 0 && level.wall[n]) return n
        }
        // Bord de la grille (quai sans mur d'enceinte) : bloqué aussi, sans case de mur à montrer.
        return if (level.neighbor(pos, a) < 0 || level.neighbor(pos, b) < 0) pos else null
    }
}
